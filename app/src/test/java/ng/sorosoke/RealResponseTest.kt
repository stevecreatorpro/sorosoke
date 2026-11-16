package ng.sorosoke

import ng.sorosoke.data.Place
import ng.sorosoke.data.WeatherApi
import org.junit.Assert.assertEquals
import org.junit.Test

/** Parses a real Open-Meteo response captured for Kano. */
class RealResponseTest {
    @Test fun parsesRealKanoResponse() {
        val raw = javaClass.classLoader!!.getResource("kano.json").readText()
        val f = WeatherApi.parse(raw, Place("Kano", "Kano State", 12.0, 8.5), 0L)
        assertEquals(7, f.days.size)
        assert(f.hours.isNotEmpty())
    }
}
