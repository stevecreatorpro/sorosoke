package ng.sorosoke.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/** Talks to the free Open-Meteo APIs (no API key needed). Uses only the Android SDK, to keep the APK small. */
object WeatherApi {

    /** Open-Meteo sometimes sends null; NaN.roundToInt() would crash, so fall back to a default. */
    private fun org.json.JSONArray.intAt(i: Int, default: Int = 0): Int {
        val d = optDouble(i)
        return if (d.isNaN()) default else d.roundToInt()
    }
    private fun JSONObject.intOf(key: String, default: Int = 0): Int {
        val d = optDouble(key)
        return if (d.isNaN()) default else d.roundToInt()
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchRaw(place: Place): String = withContext(Dispatchers.IO) {
        get(
            "https://api.open-meteo.com/v1/forecast?latitude=${place.lat}&longitude=${place.lon}" +
                "&current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m" +
                "&hourly=temperature_2m,precipitation_probability,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum" +
                "&timezone=Africa%2FLagos&forecast_days=7"
        )
    }

    fun parse(raw: String, place: Place, fetchedAt: Long): Forecast {
        val root = JSONObject(raw)
        val cur = root.getJSONObject("current")
        val hourly = root.getJSONObject("hourly")
        val daily = root.getJSONObject("daily")

        val curTime = cur.getString("time").take(13) // "2026-11-16T14"
        val hTimes = hourly.getJSONArray("time")
        var start = 0
        for (i in 0 until hTimes.length()) if (hTimes.getString(i).take(13) == curTime) { start = i; break }
        val hours = (start until minOf(start + 24, hTimes.length())).map { i ->
            HourForecast(
                time = hTimes.getString(i).drop(11).take(5),
                tempC = hourly.getJSONArray("temperature_2m").intAt(i),
                rainChance = hourly.getJSONArray("precipitation_probability").intAt(i),
                code = hourly.getJSONArray("weather_code").optInt(i, -1),
            )
        }
        val dTimes = daily.getJSONArray("time")
        val days = (0 until dTimes.length()).map { i ->
            DayForecast(
                date = dTimes.getString(i),
                code = daily.getJSONArray("weather_code").optInt(i, -1),
                maxC = daily.getJSONArray("temperature_2m_max").intAt(i),
                minC = daily.getJSONArray("temperature_2m_min").intAt(i),
                rainChance = daily.getJSONArray("precipitation_probability_max").intAt(i),
                rainMm = daily.getJSONArray("precipitation_sum").optDouble(i, 0.0).let { if (it.isNaN()) 0.0 else it },
            )
        }
        return Forecast(
            place = place,
            tempC = cur.intOf("temperature_2m"),
            code = cur.optInt("weather_code", -1),
            humidity = cur.intOf("relative_humidity_2m"),
            windKmh = cur.intOf("wind_speed_10m"),
            hours = hours,
            days = days,
            fetchedAtMillis = fetchedAt,
        )
    }

    /** Town search, limited to Nigeria. */
    suspend fun searchPlaces(query: String): List<Place> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val json = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name=$q&count=10&countryCode=NG"))
        val results = json.optJSONArray("results") ?: return@withContext emptyList()
        (0 until results.length()).map { i ->
            val r = results.getJSONObject(i)
            Place(r.getString("name"), r.optString("admin1", "Nigeria"), r.getDouble("latitude"), r.getDouble("longitude"))
        }
    }
}
