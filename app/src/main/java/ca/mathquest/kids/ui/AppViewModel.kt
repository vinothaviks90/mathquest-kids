package ca.mathquest.kids.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.mathquest.kids.audio.Narrator
import ca.mathquest.kids.audio.SoundManager
import ca.mathquest.kids.data.db.ChildProfileEntity
import ca.mathquest.kids.data.repo.AppSettings
import ca.mathquest.kids.data.repo.ProfileRepository
import ca.mathquest.kids.data.repo.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val profileRepo: ProfileRepository,
    private val settingsRepo: SettingsRepository,
    private val sound: SoundManager,
    private val narrator: Narrator
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val profiles: StateFlow<List<ChildProfileEntity>> = profileRepo.profiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** True once the first profiles emission arrived (splash routing). */
    val profilesLoaded = kotlinx.coroutines.flow.MutableStateFlow(false)

    init {
        viewModelScope.launch { profiles.collect { profilesLoaded.value = true } }
    }

    val currentProfile: StateFlow<ChildProfileEntity?> =
        combine(profiles, settings) { list, s ->
            list.firstOrNull { it.id == s.currentProfileId } ?: list.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        // Keep the audio engines in sync with persisted settings.
        viewModelScope.launch {
            settings.collect { s ->
                sound.effectsEnabled = s.soundEffects
                if (sound.musicEnabled != s.music) sound.musicEnabled = s.music
                narrator.enabled = s.narration
            }
        }
    }

    fun selectProfile(id: Long) {
        viewModelScope.launch { settingsRepo.setCurrentProfile(id) }
    }

    fun createProfile(nickname: String, ageGroupId: String, avatarId: Int, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = profileRepo.create(nickname, ageGroupId, avatarId)
            settingsRepo.setCurrentProfile(id)
            onCreated(id)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepo.update(transform, settings.value) }
    }

    fun playTap() = sound.tap()
    fun speak(text: String) = narrator.speak(text)
}
