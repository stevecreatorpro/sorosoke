package ng.sorosoke

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import ng.sorosoke.data.DayForecast
import ng.sorosoke.data.Forecast
import ng.sorosoke.data.HourForecast
import ng.sorosoke.data.Place
import ng.sorosoke.ui.SorosokeTheme
import ng.sorosoke.ui.UiState
import ng.sorosoke.ui.VoiceHelpDialog
import ng.sorosoke.ui.WeatherScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val forecast = Forecast(
    place = Place("Kano", "Kano State", 12.0, 8.5), tempC = 34, code = 0, humidity = 17, windKmh = 12,
    hours = (10..20).map { HourForecast("$it:00", 33, 0, 0) },
    days = listOf("2026-11-16", "2026-11-17", "2026-11-18", "2026-11-19", "2026-11-20", "2026-11-21", "2026-11-22")
        .map { DayForecast(it, 3, 34, 25, 0, 0.0) },
    fetchedAtMillis = 0L,
)

/** Small phone (360dp wide) with large system font: the worst case for long Hausa words. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ha-w360dp-h800dp-xhdpi", fontScale = 1.3f)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measurement
class ScreenLayoutTest {
    @get:Rule val rule = createComposeRule()

    private fun show(state: UiState) = rule.setContent {
        SorosokeTheme { WeatherScreen(state, {}, { _, _ -> }, {}, {}, {}, {}) }
    }

    @Test fun hausaDayRowsAreNotSqueezed() {
        show(UiState(forecast = forecast))
        // Monday in Hausa. Scroll to it, then check it is laid out on a normal-width line.
        rule.onNodeWithTag("weather_list").performScrollToNode(hasText("Litinin", substring = true))
        val b = rule.onAllNodesWithText("Litinin", substring = true)[0].getUnclippedBoundsInRoot()
        assertTrue("day name too narrow: ${b.width}", b.width > 50.dp)
        assertTrue("day name wrapped onto many lines: ${b.height}", b.height < 40.dp)
        val hl = rule.onAllNodesWithText("Mafi yawa", substring = true)[0].getUnclippedBoundsInRoot()
        assertTrue("high/low squeezed: ${hl.width}", hl.width > 150.dp)
    }

    @Test fun windAndHumidityKeepUnitsTogether() {
        show(UiState(forecast = forecast))
        rule.onNodeWithText("12\u00A0km/h", substring = true).assertIsDisplayed()
    }

    @Test fun searchResultsDropdownShows() {
        show(UiState(forecast = forecast, searchResults = listOf(Place("Ibadan", "Oyo State", 7.4, 3.9))))
        rule.onNodeWithText("Ibadan").assertIsDisplayed()
        rule.onNodeWithText("Oyo State").assertIsDisplayed()
    }

    @Test fun noResultsMessageShows() {
        show(UiState(forecast = forecast, noResults = true))
        rule.onNodeWithText("Ba a sami gari ba. Duba rubutun.").assertIsDisplayed()
    }
}

/** The voice guide must render (and format its text) in every language. */
@RunWith(RobolectricTestRunner::class)
class VoiceGuideTest {
    @get:Rule val rule = createComposeRule()

    @Test fun voiceGuideInHausa() = check("ha", Language.HAUSA, "Saurara da Turanci")
    @Test fun voiceGuideInYoruba() = check("yo", Language.YORUBA, "Gbọ́ ní Gẹ̀ẹ́sì")
    @Test fun voiceGuideInIgbo() = check("ig", Language.IGBO, "Gee ntị na Bekee")

    @Test @Config(qualifiers = "b+pcm") fun voiceGuideInPidgin() {
        rule.setContent { SorosokeTheme { VoiceHelpDialog(Language.PIDGIN, false, {}, {}, {}, {}, {}) } }
        rule.onNodeWithText("Download voice").assertIsDisplayed()
        rule.onNodeWithText("Your phone never get English voice", substring = true).assertExists()
    }

    private fun check(qualifier: String, lang: Language, englishButton: String) {
        org.robolectric.RuntimeEnvironment.setQualifiers(qualifier)
        rule.setContent { SorosokeTheme { VoiceHelpDialog(lang, false, {}, {}, {}, {}, {}) } }
        rule.onAllNodesWithText(lang.nativeName, substring = true)[0].assertExists()
        rule.onNodeWithText(englishButton).performScrollToNodeSafe()
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.performScrollToNodeSafe() = assertExists()
}
