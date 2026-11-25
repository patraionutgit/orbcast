package ro.sfera.meteo.model

/** Ce iconiță de vreme se desenează (secțiunea 14). */
enum class WeatherIcon { Sun, Moon, PartlyDay, PartlyNight, Cloud, Rain, Snow }

/** Momentul zilei, care decide cerul din fundal (secțiunea 6). */
enum class DayPhase { Night, Dawn, Day, Dusk }

/** Cheia de aspect a sferei (umplere + glow), secțiunea 7. */
enum class OrbStyleKey { SunClear, Sun, Warm, Moon, Pearl, PearlNight, Rain, RainNight, Snow, SnowNight }

data class SunInfo(
    val sunrise: String,
    val sunset: String,
    val daylight: String,
)

data class CurrentWeather(
    val temperature: Int,
    val feelsLike: Int,
    val min: Int,
    val max: Int,
    val condition: String,
    val windDirection: String,
    /** Direcția din care bate vântul, în grade (0 = nord). */
    val windDegrees: Float,
    val windKmh: Int,
    val humidity: Int,
    val icon: WeatherIcon,
)

/** Starea razelor: câte sunt și cât e umplută fiecare (0..1). */
data class RayState(
    val fills: List<Float>,
    /** Nuanța caldă (#FFC48A) la răsărit/apus, altfel #FFE08A. */
    val warm: Boolean,
) {
    val count: Int get() = fills.size
}

data class HourForecast(
    val time: String,
    val icon: WeatherIcon,
    val temperature: Int,
    val precipitationPercent: Int,
    val windKmh: Int,
)

data class DayForecast(
    val date: String,
    val name: String,
    val icon: WeatherIcon,
    val precipitationPercent: Int,
    val label: String,
    val max: Int,
    val min: Int,
)

data class MainUiState(
    val location: String,
    val sun: SunInfo,
    val phase: DayPhase,
    val orbStyle: OrbStyleKey,
    /** null noaptea: razele dispar și sfera devine lună. */
    val rays: RayState?,
    val current: CurrentWeather,
    val summary: String,
    val hours: List<HourForecast>,
    val daysSummary: String,
    val days: List<DayForecast>,
)
