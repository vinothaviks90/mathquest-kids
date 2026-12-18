package ca.mathquest.kids.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import ca.mathquest.kids.MathQuestApp
import ca.mathquest.kids.di.AppContainer
import ca.mathquest.kids.ui.game.GameViewModel
import ca.mathquest.kids.ui.home.HomeViewModel
import ca.mathquest.kids.ui.parent.ParentViewModel

/**
 * ViewModel creation wired to the manual [AppContainer]. Each screen scopes
 * its ViewModel to the current navigation destination (the default
 * ViewModelStoreOwner inside a NavHost), exactly like a DI-provided factory.
 */
@Composable
fun <T : ViewModel> containerViewModel(modelClass: Class<T>, create: (AppContainer, CreationExtras) -> T): T {
    val context = LocalContext.current
    val app = context.applicationContext as MathQuestApp
    val factory = remember(app) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <M : ViewModel> create(modelClass: Class<M>, extras: CreationExtras): M =
                create(app.container, extras) as M
        }
    }
    return viewModel(modelClass = modelClass, factory = factory)
}

@Composable
fun appViewModel(): AppViewModel = containerViewModel(AppViewModel::class.java) { c, _ ->
    AppViewModel(c.profileRepository, c.settingsRepository, c.soundManager, c.narrator)
}

@Composable
fun homeViewModel(): HomeViewModel = containerViewModel(HomeViewModel::class.java) { c, _ ->
    HomeViewModel(c.progressRepository, c.profileRepository, c.settingsRepository)
}

@Composable
fun parentViewModel(): ParentViewModel = containerViewModel(ParentViewModel::class.java) { c, _ ->
    ParentViewModel(c.progressRepository, c.profileRepository, c.backupRepository, c.settingsRepository)
}

@Composable
fun gameViewModel(): GameViewModel = containerViewModel(GameViewModel::class.java) { c, extras ->
    GameViewModel(
        c.progressRepository, c.profileRepository, c.settingsRepository,
        c.soundManager, c.narrator, extras.createSavedStateHandle()
    )
}
