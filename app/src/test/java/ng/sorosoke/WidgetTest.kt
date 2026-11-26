package ng.sorosoke

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import ng.sorosoke.data.DayForecast
import ng.sorosoke.data.Forecast
import ng.sorosoke.data.HourForecast
import ng.sorosoke.data.Place
import ng.sorosoke.widget.WeatherWidget
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class WidgetTest {
    private val app: Context = ApplicationProvider.getApplicationContext()
    private val forecast = Forecast(
        place = Place("Kano", "Kano State", 12.0, 8.5), tempC = 34, code = 0, humidity = 17, windKmh = 12,
        hours = listOf(HourForecast("10:00", 33, 0, 0)),
        days = listOf("2026-11-26", "2026-11-27", "2026-11-28").map { DayForecast(it, 0, 35, 22, 0, 0.0) },
        fetchedAtMillis = 0L,
    )

    private fun inLanguage(tag: String): Context {
        val c = Configuration(app.resources.configuration); c.setLocale(Locale(tag)); return app.createConfigurationContext(c)
    }

    @Test fun smallWidgetShowsTemperatureAndSpeakButton() = runGlanceAppWidgetUnitTest {
        setAppWidgetSize(DpSize(120.dp, 60.dp))
        setContext(app)
        provideComposable { WeatherWidget().Content(forecast, inLanguage("en")) }
        onNode(hasText("34°")).assertExists()
        onNode(hasText("🔊")).assertExists()
    }

    @Test fun largeWidgetShowsPlaceAdviceAndDaysInHausa() = runGlanceAppWidgetUnitTest {
        setAppWidgetSize(DpSize(300.dp, 180.dp))
        setContext(app)
        val ha = inLanguage("ha")
        provideComposable { WeatherWidget().Content(forecast, ha) }
        onNode(hasText("Kano")).assertExists()
        onNode(hasText("Saurara")).assertExists() // "Hear am" in Hausa
        onNode(hasText(ha.getString(Phrases.adviceRes(forecast)))).assertExists()
        onAllNodes(hasText("35°/22°")).assertCountEquals(3) // next 3 days
    }

    @Test fun widgetWithoutForecastShowsLoading() = runGlanceAppWidgetUnitTest {
        setAppWidgetSize(DpSize(120.dp, 60.dp))
        setContext(app)
        provideComposable { WeatherWidget().Content(null, inLanguage("en")) }
        onNode(hasText("Loading weather…")).assertExists()
    }
}
