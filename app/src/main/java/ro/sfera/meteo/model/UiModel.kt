package ro.sfera.meteo.model

import ro.sfera.meteo.domain.DayPhase
import ro.sfera.meteo.domain.OrbStyleKey
import ro.sfera.meteo.domain.RayState
import ro.sfera.meteo.domain.WeatherCategory
import ro.sfera.meteo.domain.WeatherIcon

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
    val windKmh: Int,
    val humidity: Int,
    val icon: WeatherIcon,
)

data class HourForecast(
    val time: String,
    val icon: WeatherIcon,
    val temperature: String,
    val precipitationPercent: Int,
    val windKmh: Int,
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
    val hours: List<HourForecast>,
    val daysSummary: String,
    val days: List<DayForecast>,
)
