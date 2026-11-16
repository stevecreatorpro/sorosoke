package ng.sorosoke.data

data class Place(val name: String, val region: String, val lat: Double, val lon: Double)

data class HourForecast(val time: String, val tempC: Int, val rainChance: Int, val code: Int)

data class DayForecast(val date: String, val code: Int, val maxC: Int, val minC: Int, val rainChance: Int, val rainMm: Double)

data class Forecast(
    val place: Place,
    val tempC: Int,
    val code: Int,
    val humidity: Int,
    val windKmh: Int,
    val hours: List<HourForecast>,
    val days: List<DayForecast>,
    val fetchedAtMillis: Long,
)
