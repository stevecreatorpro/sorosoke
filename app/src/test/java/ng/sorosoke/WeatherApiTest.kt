package ng.sorosoke

import ng.sorosoke.data.Place
import ng.sorosoke.data.WeatherApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherApiTest {
    private val lagos = Place("Lagos", "Lagos", 6.52, 3.38)

    private fun json(nulls: Boolean = false) = """
    {"current":{"time":"2026-11-16T14:15","temperature_2m":${if (nulls) "null" else "31.6"},"weather_code":63,
      "relative_humidity_2m":78,"wind_speed_10m":12.4},
     "hourly":{"time":["2026-11-16T13:00","2026-11-16T14:00","2026-11-16T15:00"],
      "temperature_2m":[31.0,31.5,${if (nulls) "null" else "30.2"}],
      "precipitation_probability":[10,80,null],"weather_code":[2,63,61]},
     "daily":{"time":["2026-11-16","2026-11-17"],"weather_code":[63,0],
      "temperature_2m_max":[33.1,${if (nulls) "null" else "34.0"}],"temperature_2m_min":[24.2,23.8],
      "precipitation_probability_max":[90,${if (nulls) "null" else "5"}],"precipitation_sum":[25.0,null]}}
    """

    @Test fun parsesForecastStartingAtCurrentHour() {
        val f = WeatherApi.parse(json(), lagos, 0L)
        assertEquals(32, f.tempC)
        assertEquals(63, f.code)
        assertEquals("14:00", f.hours.first().time)
        assertEquals(2, f.hours.size)
        assertEquals(2, f.days.size)
        assertEquals(34, f.days[1].maxC)
    }

    @Test fun nullValuesDoNotCrash() {
        val f = WeatherApi.parse(json(nulls = true), lagos, 0L)
        assertEquals(0, f.tempC)
        assertEquals(0, f.hours[1].rainChance)
        assertEquals(0.0, f.days[1].rainMm, 0.0)
    }

    @Test fun phrasesCoverAllCodes() {
        for (code in -1..100) Phrases.conditionRes(code) // must never throw
        assertEquals(R.string.c_heavy_rain, Phrases.conditionRes(65))
        assertEquals(R.string.c_thunder, Phrases.conditionRes(95))
        assertTrue(Phrases.isHeavyRain(0, 25.0))
    }
}
