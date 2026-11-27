package app.orbcast.weather.model

import app.orbcast.weather.domain.DayPhase
import app.orbcast.weather.domain.NextEvent
import app.orbcast.weather.domain.OrbStyleKey
import app.orbcast.weather.domain.RayState
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.domain.WeatherIcon

/** Textele antetului despre soare, deja formatate. */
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
    /** „NV”. */
    val windDirection: String,
    /** „nord-vest”, pentru TalkBack. */
    val windDirectionName: String,
    /** Direcția din care bate vântul, în grade (0 = nord). */
    val windDegrees: Float,
    /** „12 km/h”. */
    val wind: String,
    /** „78%”. */
    val humidity: String,
    val icon: WeatherIcon,
)

data class HourForecast(
    val time: String,
    val icon: WeatherIcon,
    val temperature: String,
    /** „15%”. */
    val precipitation: String,
    /** „15 km/h”. */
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
)

/** Tot ce afișează ecranul principal, gata formatat. */
data class MainUiState(
    val location: String,
    val sun: SunInfo,
    val phase: DayPhase,
    /** Categoria vremii curente: decide norii (și, din Etapa 5, ploaia/ninsoarea). */
    val category: WeatherCategory,
    val orbStyle: OrbStyleKey,
    /** null noaptea: razele dispar și sfera devine lună. */
    val rays: RayState?,
    val current: CurrentWeather,
    val summary: String,
    /** Evenimentul următor din widget-uri (același text ca [summary] când urmează precipitații). */
    val nextEvent: NextEvent = NextEvent("", "", null),
    val hours: List<HourForecast>,
    val daysSummary: String,
    val days: List<DayForecast>,
    /** Text mic sub rezumat când datele sunt vechi sau ultima actualizare a eșuat. */
    val status: String? = null,
    /** Încă nu există date: cifrele sunt un schelet discret. */
    val isPlaceholder: Boolean = false,
)
