package app.orbcast.weather.model

import app.orbcast.weather.domain.DayPhase
import app.orbcast.weather.domain.NextEvent
import app.orbcast.weather.domain.OrbStyleKey
import app.orbcast.weather.domain.RayState
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.domain.WeatherIcon

/** The header's sun texts, already formatted. */
data class SunInfo(
    val sunrise: String,
    val sunset: String,
    val daylight: String,
)

data class CurrentWeather(
    val temperature: String,
    val feelsLike: String,
    val min: String,
    val max: String,
    val condition: String,
    /** "NW". */
    val windDirection: String,
    /** "north-west", for TalkBack. */
    val windDirectionName: String,
    /** Direction the wind blows from, in degrees (0 = north). */
    val windDegrees: Float,
    /** "12 km/h". */
    val wind: String,
    /** "78%". */
    val humidity: String,
    val icon: WeatherIcon,
)

data class HourForecast(
    val time: String,
    val icon: WeatherIcon,
    val temperature: String,
    /** "15%". */
    val precipitation: String,
    /** "15 km/h". */
    val wind: String,
)

data class DayForecast(
    val date: String,
    val name: String,
    val icon: WeatherIcon,
    val precipitationPercent: Int,
    val label: String,
    val max: String,
    val min: String,
    /** "3.2 mm"; null when unknown. */
    val precipitationAmount: String? = null,
    /** "18 km/h"; null when unknown. */
    val wind: String? = null,
    /** "NW". */
    val windDirection: String = "",
    /** "north-west", for TalkBack. */
    val windDirectionName: String = "",
)

/** Everything the main screen shows, ready formatted. */
data class MainUiState(
    val location: String,
    val sun: SunInfo,
    val phase: DayPhase,
    /** Current weather category: decides the clouds (and, from Stage 5, the rain/snow). */
    val category: WeatherCategory,
    val orbStyle: OrbStyleKey,
    /** null at night: the rays disappear and the orb becomes the moon. */
    val rays: RayState?,
    val current: CurrentWeather,
    val summary: String,
    /** The next event in the widgets (same text as [summary] when precipitation is coming). */
    val nextEvent: NextEvent = NextEvent("", "", null),
    val hours: List<HourForecast>,
    val daysSummary: String,
    val days: List<DayForecast>,
    /** Small text under the summary when the data is old or the last update failed. */
    val status: String? = null,
    /** No data yet: the numbers are a subtle skeleton. */
    val isPlaceholder: Boolean = false,
)
