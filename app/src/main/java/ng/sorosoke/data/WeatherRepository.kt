package ng.sorosoke.data

import android.content.Context

/**
 * Fetches forecasts and keeps the last one on the phone, so the app still works offline.
 * The cache is the raw API JSON (a few KB) kept in SharedPreferences.
 */
class WeatherRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("sorosoke", Context.MODE_PRIVATE)

    var place: Place
        get() = Place(
            prefs.getString("place_name", "Lagos")!!,
            prefs.getString("place_region", "Lagos")!!,
            prefs.getFloat("place_lat", 6.5244f).toDouble(),
            prefs.getFloat("place_lon", 3.3792f).toDouble(),
        )
        set(p) {
            prefs.edit()
                .putString("place_name", p.name).putString("place_region", p.region)
                .putFloat("place_lat", p.lat.toFloat()).putFloat("place_lon", p.lon.toFloat())
                .apply()
        }

    var languageChosen: Boolean
        get() = prefs.getBoolean("language_chosen", false)
        set(v) = prefs.edit().putBoolean("language_chosen", v).apply()

    /** Returns a fresh forecast, or throws if the network fails. Saves it to the cache on success. */
    suspend fun refresh(p: Place = place): Forecast {
        val raw = WeatherApi.fetchRaw(p)
        val now = System.currentTimeMillis()
        val forecast = WeatherApi.parse(raw, p, now)
        prefs.edit().putString("cache_json", raw).putLong("cache_time", now)
            .putString("cache_place", "${p.lat},${p.lon}").commit()
        ng.sorosoke.widget.WeatherWidget.refreshAll(appContext)
        return forecast
    }

    fun cached(p: Place = place): Forecast? {
        val raw = prefs.getString("cache_json", null) ?: return null
        if (prefs.getString("cache_place", null) != "${p.lat},${p.lon}") return null
        return runCatching { WeatherApi.parse(raw, p, prefs.getLong("cache_time", 0)) }.getOrNull()
    }
}
