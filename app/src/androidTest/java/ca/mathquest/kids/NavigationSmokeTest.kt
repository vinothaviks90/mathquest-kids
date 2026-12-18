package ca.mathquest.kids

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented smoke tests (require an emulator or device — see
 * TEST-REPORT.md for execution status in the build environment).
 */
@RunWith(AndroidJUnit4::class)
class NavigationSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesToSplashThenOnboardingOrMap() {
        // Splash brand shows first.
        composeRule.onNodeWithText("MathQuest Kids").assertIsDisplayed()
        // After the splash delay, either onboarding (fresh install) or the map.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Start the adventure!").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Choose your world 🌍").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun onboardingReachesAgeSelection() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Start the adventure!").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Start the adventure!").performClick()
        composeRule.onNodeWithText("How old is your explorer?").assertIsDisplayed()
        composeRule.onNodeWithText("Little Explorers").assertIsDisplayed()
    }
}
