package ng.sorosoke.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import android.content.Intent
import ng.sorosoke.MainActivity
import ng.sorosoke.Phrases
import ng.sorosoke.R
import ng.sorosoke.data.Forecast
import ng.sorosoke.data.WeatherRepository
import ng.sorosoke.notify.Notifier
import java.text.SimpleDateFormat
import java.util.Locale

private val Green = ColorProvider(Color(0xFF0B7A3B))
private val White = ColorProvider(Color.White)
private val Faded = ColorProvider(Color(0xCCFFFFFF))
private val Gold = ColorProvider(Color(0xFFFFC83D))
private val Ink = ColorProvider(Color.Black)

/**
 * Home-screen widget: today's weather in the app's language, with a 🔊 button that reads it aloud.
 * Small (2×1): cap, temperature, speak button. Wider/taller: conditions, advice, next 3 days.
 */
class WeatherWidget : GlanceAppWidget() {

    companion object {
        private val SMALL = DpSize(110.dp, 48.dp)
        private val SMALL_TALL = DpSize(110.dp, 90.dp) // 2×1 on most launchers is ~100 dp tall
        private val MEDIUM = DpSize(250.dp, 48.dp)
        private val LARGE = DpSize(250.dp, 150.dp)

        /** Redraw every placed widget (call after a new forecast or a language change). */
        suspend fun refreshAll(context: Context) {
            runCatching { WeatherWidget().updateAll(context) }
        }
    }

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, SMALL_TALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val forecast = WeatherRepository(context).cached()
        val strings = Notifier.localized(context)
        provideContent { Content(forecast, strings) }
    }

    @Composable
    internal fun Content(f: Forecast?, l: Context) {
        val size = LocalSize.current
        val ctx = LocalContext.current
        val open = actionStartActivity<MainActivity>()
        val speak = actionStartService(Intent(ctx, SpeakService::class.java), isForegroundService = true)
        Box(
            GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_bg)).padding(10.dp).clickable(open),
        ) {
            if (f == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(ImageProvider(R.drawable.sorosoke_logo), null, GlanceModifier.size(36.dp))
                    Spacer(GlanceModifier.width(8.dp))
                    Text(l.getString(R.string.loading), style = TextStyle(color = White, fontSize = 14.sp))
                }
                return@Box
            }
            Column(GlanceModifier.fillMaxSize()) {
                val compact = size.width < MEDIUM.width
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Image(ImageProvider(R.drawable.sorosoke_logo), null, GlanceModifier.size(if (compact) 26.dp else 36.dp))
                    Spacer(GlanceModifier.width(4.dp))
                    // One line only, so the speak button always has room.
                    Text(
                        if (compact) "${f.tempC}°" else "${Phrases.emoji(f.code)} ${f.tempC}°",
                        style = TextStyle(color = White, fontSize = if (compact) 22.sp else 26.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    if (size.width >= MEDIUM.width) {
                        Spacer(GlanceModifier.width(8.dp))
                        Column(GlanceModifier.defaultWeight()) {
                            Text(f.place.name, style = TextStyle(color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                            Text(l.getString(Phrases.conditionRes(f.code)), style = TextStyle(color = Faded, fontSize = 12.sp), maxLines = 1)
                        }
                    } else {
                        Spacer(GlanceModifier.defaultWeight())
                    }
                    SpeakButton(l, speak, compact = compact)
                }
                if (compact && size.height >= 90.dp) {
                    Spacer(GlanceModifier.height(4.dp))
                    Text("${Phrases.emoji(f.code)} ${f.place.name}", style = TextStyle(color = Faded, fontSize = 12.sp), maxLines = 1)
                }
                if (size.height >= LARGE.height) {
                    Spacer(GlanceModifier.height(6.dp))
                    Text(l.getString(Phrases.adviceRes(f)), style = TextStyle(color = White, fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 2)
                    Spacer(GlanceModifier.height(6.dp))
                    Row(GlanceModifier.fillMaxWidth()) {
                        f.days.take(3).forEachIndexed { i, d ->
                            if (i > 0) Spacer(GlanceModifier.width(6.dp))
                            Column(GlanceModifier.defaultWeight().background(ImageProvider(R.drawable.widget_day)).padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(dayName(d.date), style = TextStyle(color = Faded, fontSize = 11.sp), maxLines = 1)
                                Text("${Phrases.emoji(d.code)} ${d.maxC}°/${d.minC}°", style = TextStyle(color = White, fontSize = 12.sp), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun SpeakButton(l: Context, speak: androidx.glance.action.Action, compact: Boolean) {
        Box(
            GlanceModifier.background(ImageProvider(R.drawable.widget_btn)).padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 6.dp).clickable(speak),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (compact) "🔊" else "🔊 " + l.getString(R.string.hear_am), style = TextStyle(color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }

    private fun dayName(date: String): String = runCatching {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)!!
        val loc = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
        SimpleDateFormat("EEE", loc).format(d)
    }.getOrDefault(date)
}

class WeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeatherWidget()
}
