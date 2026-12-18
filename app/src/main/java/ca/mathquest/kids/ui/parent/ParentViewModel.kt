package ca.mathquest.kids.ui.parent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ca.mathquest.kids.data.backup.BackupRepository
import ca.mathquest.kids.data.db.AttemptEntity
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

@OptIn(ExperimentalCoroutinesApi::class)
class ParentViewModel(
    private val progress: ProgressRepository,
    private val profileRepo: ProfileRepository,
    val backup: BackupRepository,
    settingsRepo: SettingsRepository
) : ViewModel() {

    private val profileIdFlow = settingsRepo.settings.map { it.currentProfileId }

    val recentAttempts: StateFlow<List<AttemptEntity>> = profileIdFlow.flatMapLatest { id ->
        if (id > 0) progress.recentAttempts(id, 12) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun resetProgress(profileId: Long, onDone: () -> Unit) {
        viewModelScope.launch { progress.resetProfile(profileId); onDone() }
    }

    fun deleteProfile(profileId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            progress.resetProfile(profileId)
            profileRepo.delete(profileId)
            onDone()
        }
    }

    fun changeGroup(profileId: Long, groupId: String) {
        viewModelScope.launch {
            val profile = profileRepo.get(profileId) ?: return@launch
            profileRepo.update(profile.copy(ageGroup = groupId))
        }
    }
}
