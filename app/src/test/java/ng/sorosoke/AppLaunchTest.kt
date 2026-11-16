package ng.sorosoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Launches the real MainActivity on a simulated phone (Robolectric), the same path as tapping the icon. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AppLaunchTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun launchShowsLogoAndLanguagePicker() {
        rule.onNodeWithText("Sorosoke").assertIsDisplayed()
        for (name in listOf("Naijá Pidgin", "Hausa", "Yorùbá", "Igbo", "English")) {
            rule.onNodeWithText(name).performScrollTo().assertIsDisplayed()
        }
    }

    @Test fun pickingLanguageOpensWeatherScreen() {
        rule.onNodeWithText("English").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Search town or city").assertIsDisplayed()
    }
}
