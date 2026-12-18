package ca.mathquest.kids

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ca.mathquest.kids.ui.appViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ca.mathquest.kids.domain.model.AgeGroup
import ca.mathquest.kids.ui.AppViewModel
import ca.mathquest.kids.ui.game.GameScreen
import ca.mathquest.kids.ui.home.MapScreen
import ca.mathquest.kids.ui.home.ProgressScreen
import ca.mathquest.kids.ui.home.WorldScreen
import ca.mathquest.kids.ui.onboarding.AgeSelectScreen
import ca.mathquest.kids.ui.onboarding.AvatarScreen
import ca.mathquest.kids.ui.onboarding.PlacementScreen
import ca.mathquest.kids.ui.onboarding.SplashScreen
import ca.mathquest.kids.ui.onboarding.WelcomeScreen
import ca.mathquest.kids.ui.parent.BackupScreen
import ca.mathquest.kids.ui.parent.ParentDashboardScreen
import ca.mathquest.kids.ui.parent.ParentGateScreen
import ca.mathquest.kids.ui.parent.SettingsScreen
import ca.mathquest.kids.ui.theme.MathQuestTheme
import kotlinx.coroutines.delay
import java.time.LocalDate

object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val AGE = "age"
    const val PLACEMENT = "placement"
    const val AVATAR = "avatar/{groupId}"
    const val MAP = "map"
    const val WORLD = "world/{worldId}"
    const val GAME = "game/{levelId}"
    const val PROGRESS = "progress"
    const val PARENT_GATE = "parentGate"
    const val PARENT = "parent"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    fun avatar(groupId: String) = "avatar/$groupId"
    fun world(worldId: String) = "world/$worldId"
    fun game(levelId: String) = "game/$levelId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MathQuestTheme {
                Surface(Modifier.fillMaxSize()) {
                    MathQuestNavGraph()
                }
            }
        }
    }
}

@Composable
fun MathQuestNavGraph(appVm: AppViewModel = appViewModel()) {
    val nav: NavHostController = rememberNavController()
    val profilesLoaded by appVm.profilesLoaded.collectAsState()
    val profiles by appVm.profiles.collectAsState()
    val currentProfile by appVm.currentProfile.collectAsState()
    var parentUnlocked by remember { mutableStateOf(false) }

    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen()
            LaunchedEffect(profilesLoaded) {
                if (profilesLoaded) {
                    delay(700)
                    val dest = if (profiles.isEmpty()) Routes.WELCOME else Routes.MAP
                    nav.navigate(dest) { popUpTo(Routes.SPLASH) { inclusive = true } }
                }
            }
        }
        composable(Routes.WELCOME) {
            WelcomeScreen(
                appVm = appVm,
                onStart = { nav.navigate(Routes.AGE) },
                onPickProfile = { id ->
                    appVm.selectProfile(id)
                    nav.navigate(Routes.MAP) { popUpTo(Routes.WELCOME) { inclusive = true } }
                }
            )
        }
        composable(Routes.AGE) {
            AgeSelectScreen(
                onChosen = { group -> nav.navigate(Routes.avatar(group.id)) },
                onPlacement = { nav.navigate(Routes.PLACEMENT) }
            )
        }
        composable(Routes.PLACEMENT) {
            PlacementScreen(onDone = { group ->
                nav.navigate(Routes.avatar(group.id)) {
                    popUpTo(Routes.PLACEMENT) { inclusive = true }
                }
            })
        }
        composable(Routes.AVATAR) { entry ->
            val groupId = entry.arguments?.getString("groupId") ?: AgeGroup.A.id
            AvatarScreen(
                suggestedGroup = AgeGroup.fromId(groupId),
                appVm = appVm,
                onCreated = {
                    nav.navigate(Routes.MAP) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.MAP) {
            MapScreen(
                appVm = appVm,
                onWorld = { nav.navigate(Routes.world(it)) },
                onDaily = {
                    val group = currentProfile?.let { AgeGroup.fromId(it.ageGroup) } ?: AgeGroup.A
                    nav.navigate(Routes.game("daily-${group.id}-${LocalDate.now()}"))
                },
                onProgress = { nav.navigate(Routes.PROGRESS) },
                onParent = { nav.navigate(Routes.PARENT_GATE) },
                onSettings = { nav.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.WORLD) { entry ->
            val worldId = entry.arguments?.getString("worldId") ?: "jungle"
            WorldScreen(
                worldId = worldId, appVm = appVm,
                onLevel = { nav.navigate(Routes.game(it)) },
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.GAME) { entry ->
            val levelId = entry.arguments?.getString("levelId") ?: ""
            GameScreen(
                levelId = levelId, appVm = appVm,
                onExit = { nav.popBackStack(Routes.MAP, false) },
                onReplay = {
                    nav.popBackStack()
                    nav.navigate(Routes.game(levelId))
                }
            )
        }
        composable(Routes.PROGRESS) {
            ProgressScreen(appVm = appVm, onBack = { nav.popBackStack() })
        }
        composable(Routes.PARENT_GATE) {
            if (parentUnlocked) {
                LaunchedEffect(Unit) {
                    nav.navigate(Routes.PARENT) { popUpTo(Routes.PARENT_GATE) { inclusive = true } }
                }
            } else {
                ParentGateScreen(
                    onPassed = {
                        parentUnlocked = true
                        nav.navigate(Routes.PARENT) { popUpTo(Routes.PARENT_GATE) { inclusive = true } }
                    },
                    onBack = { nav.popBackStack() }
                )
            }
        }
        composable(Routes.PARENT) {
            ParentDashboardScreen(
                appVm = appVm,
                onBack = { parentUnlocked = false; nav.popBackStack(Routes.MAP, false) },
                onBackup = { nav.navigate(Routes.BACKUP) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(appVm = appVm, onBack = { nav.popBackStack() })
        }
        composable(Routes.BACKUP) {
            BackupScreen(appVm = appVm, onBack = { nav.popBackStack() })
        }
    }
}
