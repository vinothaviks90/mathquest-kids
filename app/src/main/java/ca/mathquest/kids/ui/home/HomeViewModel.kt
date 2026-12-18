package ca.mathquest.kids.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.mathquest.kids.data.db.CosmeticUnlockEntity
import ca.mathquest.kids.data.db.DailyActivityEntity
import ca.mathquest.kids.data.db.LevelProgressEntity
import ca.mathquest.kids.data.db.SkillMasteryEntity
import ca.mathquest.kids.data.db.WalletEntity
import ca.mathquest.kids.data.repo.ProfileRepository
import ca.mathquest.kids.data.repo.ProgressRepository
import ca.mathquest.kids.data.repo.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Shared home-state for map / world / progress screens, all keyed to the
 *  currently selected profile. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val progress: ProgressRepository,
    private val profileRepo: ProfileRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    private val profileIdFlow = settingsRepo.settings.map { it.currentProfileId }

    val wallet: StateFlow<WalletEntity?> = profileIdFlow.flatMapLatest { id ->
        if (id > 0) progress.wallet(id) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val levelProgress: StateFlow<List<LevelProgressEntity>> = profileIdFlow.flatMapLatest { id ->
        if (id > 0) progress.levelProgress(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val masteries: StateFlow<List<SkillMasteryEntity>> = profileIdFlow.flatMapLatest { id ->
        if (id > 0) progress.masteries(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cosmetics: StateFlow<List<CosmeticUnlockEntity>> = profileIdFlow.flatMapLatest { id ->
        if (id > 0) progress.cosmetics(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val achievements = profileIdFlow.flatMapLatest { id ->
        if (id > 0) progress.achievements(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayActivity: StateFlow<DailyActivityEntity?> = profileIdFlow.flatMapLatest { id ->
        val today = LocalDate.now().toEpochDay()
        if (id > 0) progress.dailyRange(id, today, today).map { it.firstOrNull() } else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val weekActivity: StateFlow<List<DailyActivityEntity>> = profileIdFlow.flatMapLatest { id ->
        val today = LocalDate.now().toEpochDay()
        if (id > 0) progress.dailyRange(id, today - 6, today) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun buyCosmetic(profileId: Long, itemId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(progress.buyCosmetic(profileId, itemId)) }
    }

    fun equipBackground(profileId: Long, backgroundId: String?) {
        viewModelScope.launch {
            val profile = profileRepo.get(profileId) ?: return@launch
            profileRepo.update(profile.copy(backgroundId = backgroundId))
        }
    }

    fun equipHat(profileId: Long, hatId: String?) {
        viewModelScope.launch {
            val profile = profileRepo.get(profileId) ?: return@launch
            profileRepo.update(profile.copy(hatId = hatId))
        }
    }
}
