package ca.mathquest.kids.ui.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.mathquest.kids.audio.Narrator
import ca.mathquest.kids.audio.SoundManager
import ca.mathquest.kids.data.repo.CompletionGrant
import ca.mathquest.kids.data.repo.ProgressRepository
import ca.mathquest.kids.data.repo.SettingsRepository
import ca.mathquest.kids.domain.curriculum.Curriculum
import ca.mathquest.kids.domain.engine.DailyChallenge
import ca.mathquest.kids.domain.engine.LevelOutcome
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.domain.model.InteractiveData
import ca.mathquest.kids.domain.model.LevelDef
import ca.mathquest.kids.domain.model.Question
import ca.mathquest.kids.domain.questions.Generators
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

enum class GamePhase { LOADING, DISCOVER, ANSWERING, FEEDBACK, FINISHED }

data class GameUiState(
    val phase: GamePhase = GamePhase.LOADING,
    val level: LevelDef? = null,
    val questions: List<Question> = emptyList(),
    val index: Int = 0,
    val wrongPicks: Set<Int> = emptySet(),
    val revealedCorrect: Boolean = false,
    val lastCorrect: Boolean = false,
    val correctCount: Int = 0,
    val hintShown: Boolean = false,
    val hintsUsedTotal: Int = 0,
    val countTaps: Set<Int> = emptySet(),
    val orderTapped: List<Int> = emptyList(),
    val orderMistakes: Int = 0,
    val secondsLeft: Int? = null,
    val grant: CompletionGrant? = null,
    val outcome: LevelOutcome? = null,
    val error: String? = null
) {
    val question: Question? get() = questions.getOrNull(index)
    val total: Int get() = questions.size
}

/**
 * Runs one level session: Discover (concept intro) → questions with
 * encouraging feedback → completion with idempotent rewards.
 * Handles app backgrounding naturally: all state lives in the ViewModel +
 * SavedStateHandle (including the completion event id), so a recreated
 * screen resumes the same session and can never double-pay rewards.
 */
class GameViewModel(
    private val progress: ProgressRepository,
    private val profileRepo: ca.mathquest.kids.data.repo.ProfileRepository,
    private val settingsRepo: SettingsRepository,
    private val sound: SoundManager,
    private val narrator: Narrator,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val levelId: String = savedStateHandle["levelId"] ?: ""
    private val eventId: String = savedStateHandle["eventId"] ?: UUID.randomUUID().toString().also {
        savedStateHandle["eventId"] = it
    }

    private val _state = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private var profileId: Long = -1
    private var questionShownAt: Long = 0
    private var sessionStartedAt: Long = 0
    private var wrongAttemptsThisQuestion = 0
    private var timerJob: Job? = null
    private var relaxedMode = false

    init {
        viewModelScope.launch { start() }
    }

    private suspend fun start() {
        val settings = settingsRepo.settings.first()
        relaxedMode = settings.relaxedMode
        var pid = settings.currentProfileId
        if (pid <= 0) pid = profileRepo.allOnce().firstOrNull()?.id ?: -1
        profileId = pid
        val profile = profileId.takeIf { it > 0 }?.let { profileRepo.get(it) }
        val profileGroup = AgeGroup.fromId(profile?.ageGroup ?: AgeGroup.A.id)
        val level: LevelDef? = when {
            levelId.startsWith("daily") -> DailyChallenge.levelFor(LocalDate.now(), profileGroup)
            else -> Curriculum.levelById(levelId)
        }
        if (level == null || profileId <= 0) {
            _state.update { it.copy(phase = GamePhase.FINISHED, error = "This adventure could not be found.") }
            return
        }
        val rng = Random(System.nanoTime())
        val questions: List<Question> = when {
            levelId.startsWith("daily") -> DailyChallenge.questionsFor(LocalDate.now(), profileGroup)
            level.isBoss -> {
                val world = Curriculum.world(level.worldId)
                val tiers = world.skills.associateWith { tierFor(it, level) }
                world.skills.flatMap { skill ->
                    List(4) { Generators.generate(skill, level.group, tiers.getValue(skill), rng) }
                }.take(level.questionCount)
            }
            else -> {
                val tier = tierFor(level.skill, level)
                List(level.questionCount) { Generators.generate(level.skill, level.group, tier, rng) }
            }
        }
        // De-duplicate identical prompts within a session.
        val deduped = questions.distinctBy { it.prompt + it.correctAnswer }
        sessionStartedAt = System.currentTimeMillis()
        questionShownAt = sessionStartedAt
        _state.update {
            it.copy(
                phase = GamePhase.DISCOVER, level = level, questions = deduped,
                secondsLeft = if (relaxedMode || level.group == AgeGroup.A) null else deduped.size * 20
            )
        }
        startTimerIfNeeded()
    }

    private suspend fun tierFor(skill: ca.mathquest.kids.domain.model.Skill, level: LevelDef): Int {
        val mastery = progress.masteryFor(profileId, skill)
        return if (mastery.attempts > 0) mastery.tier else level.baseTier
    }

    private fun startTimerIfNeeded() {
        if (_state.value.secondsLeft == null) return
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val s = _state.value
                if (s.phase == GamePhase.FINISHED) break
                val left = (s.secondsLeft ?: break) - 1
                _state.update { it.copy(secondsLeft = left) }
                if (left <= 0) { finishSession(); break }
            }
        }
    }

    fun beginQuestions() {
        _state.update { it.copy(phase = GamePhase.ANSWERING) }
        questionShownAt = System.currentTimeMillis()
        narrateCurrent()
    }

    fun narrateCurrent() {
        _state.value.question?.let { narrator.speak(it.prompt) }
    }

    fun showHint() {
        _state.update { if (!it.hintShown) it.copy(hintShown = true, hintsUsedTotal = it.hintsUsedTotal + 1) else it }
    }

    /** Multiple-choice answer (TAP_ANSWER and CATCH modes). */
    fun choose(choiceIndex: Int) {
        val s = _state.value
        if (s.phase != GamePhase.ANSWERING) return
        val q = s.question ?: return
        if (q.interactive != null) return
        if (choiceIndex in s.wrongPicks) return
        if (choiceIndex == q.correctIndex) {
            sound.correct()
            recordAttempt(correct = true)
            _state.update { it.copy(phase = GamePhase.FEEDBACK, lastCorrect = true, correctCount = it.correctCount + 1, revealedCorrect = true) }
        } else {
            sound.tryAgain()
            wrongAttemptsThisQuestion++
            if (wrongAttemptsThisQuestion >= 2) {
                // Second miss: teach, don't punish — reveal + explain.
                recordAttempt(correct = false)
                _state.update {
                    it.copy(
                        phase = GamePhase.FEEDBACK, lastCorrect = false,
                        wrongPicks = it.wrongPicks + choiceIndex, revealedCorrect = true
                    )
                }
            } else {
                _state.update { it.copy(wrongPicks = it.wrongPicks + choiceIndex, hintShown = true) }
            }
        }
    }

    /** COUNT_TAP: toggle a counted object. */
    fun toggleCount(index: Int) {
        val s = _state.value
        if (s.phase != GamePhase.ANSWERING) return
        _state.update {
            val next = if (index in it.countTaps) it.countTaps - index else it.countTaps + index
            it.copy(countTaps = next)
        }
        sound.tap()
    }

    /** ORDER_TAP: tap the next number. */
    fun tapOrdered(value: Int) {
        val s = _state.value
        if (s.phase != GamePhase.ANSWERING) return
        val data = s.question?.interactive as? InteractiveData.OrderTap ?: return
        val expected = data.numbers[s.orderTapped.size]
        if (value == expected) {
            sound.tap()
            val newTapped = s.orderTapped + value
            if (newTapped.size == data.numbers.size) {
                val correct = s.orderMistakes <= 1
                if (correct) sound.correct()
                recordAttempt(correct = correct)
                _state.update {
                    it.copy(
                        phase = GamePhase.FEEDBACK, lastCorrect = correct, orderTapped = newTapped,
                        correctCount = it.correctCount + if (correct) 1 else 0, revealedCorrect = true
                    )
                }
            } else {
                _state.update { it.copy(orderTapped = newTapped) }
            }
        } else {
            sound.tryAgain()
            _state.update { it.copy(orderMistakes = it.orderMistakes + 1) }
        }
    }

    fun next() {
        val s = _state.value
        if (s.phase != GamePhase.FEEDBACK) return
        wrongAttemptsThisQuestion = 0
        if (s.index + 1 >= s.questions.size) {
            finishSession()
        } else {
            _state.update {
                it.copy(
                    index = it.index + 1, phase = GamePhase.ANSWERING,
                    wrongPicks = emptySet(), revealedCorrect = false,
                    hintShown = false, countTaps = emptySet(),
                    orderTapped = emptyList(), orderMistakes = 0
                )
            }
            questionShownAt = System.currentTimeMillis()
            narrateCurrent()
        }
    }

    private fun recordAttempt(correct: Boolean) {
        val s = _state.value
        val q = s.question ?: return
        val responseMs = System.currentTimeMillis() - questionShownAt
        viewModelScope.launch {
            progress.recordAttempt(
                profileId = profileId, skill = q.skill, levelId = s.level?.id ?: levelId,
                correct = correct, hintUsed = s.hintShown, responseMs = responseMs,
                trapTag = if (correct) null else q.trapTag
            )
        }
    }

    private fun finishSession() {
        val s = _state.value
        if (s.phase == GamePhase.FINISHED) return
        timerJob?.cancel()
        val level = s.level ?: return
        val durationSec = ((System.currentTimeMillis() - sessionStartedAt) / 1000).toInt()
        val outcome = LevelOutcome(
            questionsAnswered = s.questions.size,
            correctAnswers = s.correctCount,
            hintsUsed = s.hintsUsedTotal,
            durationSeconds = durationSec
        )
        _state.update { it.copy(phase = GamePhase.FINISHED, outcome = outcome) }
        viewModelScope.launch {
            val grant = progress.completeLevel(eventId, profileId, level, outcome)
            _state.update { it.copy(grant = grant) }
            if (grant.stars > 0) sound.celebration()
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        // Session time is recorded by completeLevel; an abandoned session's
        // answered questions were already recorded per-question.
        super.onCleared()
    }
}
