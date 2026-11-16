package ng.sorosoke

import android.content.Context
import ng.sorosoke.data.Forecast
import java.util.Calendar

/**
 * Turns weather numbers into ready-written sentences in the chosen language.
 * Every sentence lives in res/values-xx/strings.xml so native speakers can review it.
 */
object Phrases {

    /** Open-Meteo / WMO weather codes. */
    fun conditionRes(code: Int): Int = when (code) {
        0, 1 -> R.string.c_clear
        2, 3 -> R.string.c_cloudy
        45, 48 -> R.string.c_fog
        51, 53, 55, 56, 57 -> R.string.c_drizzle
        61, 66, 80 -> R.string.c_rain
        63, 65, 67, 81, 82 -> R.string.c_heavy_rain
        95, 96, 99 -> R.string.c_thunder
        else -> R.string.c_unknown
    }

    fun emoji(code: Int): String = when (code) {
        0, 1 -> "☀️"
        2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        in 51..57 -> "🌦️"
        in 61..67, in 80..82 -> "🌧️"
        in 95..99 -> "⛈️"
        else -> "🌡️"
    }

    fun isRainy(code: Int) = code in 51..67 || code in 80..82 || code in 95..99
    fun isHeavyRain(code: Int, mm: Double) = code in listOf(63, 65, 67, 81, 82, 95, 96, 99) || mm >= 20.0

    private fun isHarmattanSeason(): Boolean {
        val m = Calendar.getInstance().get(Calendar.MONTH) // 0 = January
        return m == Calendar.NOVEMBER || m == Calendar.DECEMBER || m <= Calendar.MARCH
    }

    fun adviceRes(f: Forecast): Int {
        val today = f.days.firstOrNull()
        val rainSoon = isRainy(f.code) || f.hours.take(6).any { it.rainChance >= 60 } || (today?.rainChance ?: 0) >= 70
        return when {
            rainSoon -> R.string.advice_rain
            (today?.maxC ?: f.tempC) >= 36 -> R.string.advice_hot
            isHarmattanSeason() && (f.code == 45 || f.code == 48 || f.humidity < 30) -> R.string.advice_harmattan
            else -> R.string.advice_ok
        }
    }

    /** The full sentence that is shown and read aloud. */
    fun spokenSummary(ctx: Context, f: Forecast): String {
        val cond = ctx.getString(conditionRes(f.code))
        return ctx.getString(R.string.summary, f.place.name, cond, f.tempC) + " " + ctx.getString(adviceRes(f))
    }
}
