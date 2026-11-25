package ro.sfera.meteo.model

import kotlin.math.roundToInt

/**
 * Date de exemplu pentru Etapa 1: exact valorile din imaginea
 * „02-Zi-ora-12”: miercuri 25 noiembrie 2026, ora 12:00, Popești-Leordeni,
 * parțial înnorat. Vor fi înlocuite cu date reale în Etapa 6.
 */
object MockWeather {

    private const val SUNRISE_MIN = 7 * 60 + 23 // 07:23
    private const val SUNSET_MIN = 16 * 60 + 41 // 16:41
    private const val NOW_MIN = 12 * 60 // 12:00

    val state: MainUiState by lazy {
        MainUiState(
            location = "Popești-Leordeni",
            sun = SunInfo(sunrise = "07:23", sunset = "16:41", daylight = "9 h 18 min"),
            phase = DayPhase.Day,
            orbStyle = OrbStyleKey.Sun,
            rays = rays(),
            current = CurrentWeather(
                temperature = 6,
                feelsLike = 4,
                min = 2,
                max = 9,
                condition = "Parțial înnorat",
                windDirection = "NV",
                windDegrees = 315f,
                windKmh = 12,
                humidity = 78,
                icon = WeatherIcon.Sun,
            ),
            summary = "Ploaie ușoară de la ora 17:00",
            hours = hours(),
            daysSummary = "Ploaie de vineri după-amiază până sâmbătă după-amiază. " +
                "Ninsoare slabă joi, 3 decembrie.",
            days = days(),
        )
    }

    /**
     * Razele pentru 12:00: 9 ore de lumină → 9 raze; 4 aprinse, a 5-a pe jumătate.
     * (Calculul complet, cu teste, vine în Etapa 2.)
     */
    private fun rays(): RayState {
        val daylight = (SUNSET_MIN - SUNRISE_MIN).toFloat()
        val count = maxOf(4, (daylight / 60f).roundToInt())
        val progress = ((NOW_MIN - SUNRISE_MIN) / daylight).coerceIn(0f, 1f) * count
        return RayState(
            fills = List(count) { i -> (progress - i).coerceIn(0f, 1f) },
            warm = false,
        )
    }

    private fun hours(): List<HourForecast> {
        val base = listOf(
            WeatherIcon.PartlyDay, WeatherIcon.PartlyDay, WeatherIcon.Cloud, WeatherIcon.Cloud,
            WeatherIcon.Rain, WeatherIcon.Rain, WeatherIcon.Cloud, WeatherIcon.PartlyDay,
        )
        val temps = listOf(7, 7, 6, 5, 4, 4, 3, 2)
        val rain = listOf(0, 5, 15, 35, 60, 70, 30, 10)
        val wind = listOf(12, 14, 15, 16, 18, 17, 13, 10)
        return List(8) { i ->
            val hour = 13 + i
            // După apus (16:41) sau înainte de răsărit: varianta de noapte.
            val isNight = hour * 60 > SUNSET_MIN || hour * 60 < SUNRISE_MIN
            val icon = when {
                isNight && base[i] == WeatherIcon.PartlyDay -> WeatherIcon.PartlyNight
                isNight && base[i] == WeatherIcon.Sun -> WeatherIcon.Moon
                else -> base[i]
            }
            HourForecast(
                time = "%02d:00".format(hour),
                icon = icon,
                temperature = temps[i],
                precipitationPercent = rain[i],
                windKmh = wind[i],
            )
        }
    }

    private fun days(): List<DayForecast> {
        data class Row(val icon: WeatherIcon, val label: String, val min: Int, val max: Int, val rain: Int)
        val rows = listOf(
            Row(WeatherIcon.PartlyDay, "Parțial înnorat", -1, 6, 10),
            Row(WeatherIcon.Rain, "Averse", 2, 4, 55),
            Row(WeatherIcon.Rain, "Averse", 3, 8, 61),
            Row(WeatherIcon.Rain, "Ploaie", -4, 4, 91),
            Row(WeatherIcon.Cloud, "Mai mult înnorat", -5, -1, 15),
            Row(WeatherIcon.Sun, "Însorit", -6, -1, 0),
            Row(WeatherIcon.Sun, "Mai mult însorit", -5, 2, 0),
            Row(WeatherIcon.PartlyDay, "Nori trecători", -4, 3, 10),
            Row(WeatherIcon.Snow, "Ninsoare slabă", -3, 1, 65),
            Row(WeatherIcon.Cloud, "Mai mult înnorat", -4, 2, 25),
            Row(WeatherIcon.PartlyDay, "Nori trecători", -3, 4, 10),
            Row(WeatherIcon.Sun, "Însorit", -4, 5, 0),
            Row(WeatherIcon.Rain, "Ploaie ușoară", 0, 6, 60),
            Row(WeatherIcon.Cloud, "Înnorat", -1, 5, 30),
        )
        val start = java.time.LocalDate.of(2026, 11, 25)
        val names = mapOf(
            java.time.DayOfWeek.MONDAY to "Lun", java.time.DayOfWeek.TUESDAY to "Mar",
            java.time.DayOfWeek.WEDNESDAY to "Mie", java.time.DayOfWeek.THURSDAY to "Joi",
            java.time.DayOfWeek.FRIDAY to "Vin", java.time.DayOfWeek.SATURDAY to "Sâm",
            java.time.DayOfWeek.SUNDAY to "Dum",
        )
        return rows.mapIndexed { i, r ->
            val date = start.plusDays(i.toLong())
            DayForecast(
                date = "%02d/%02d".format(date.dayOfMonth, date.monthValue),
                name = when (i) {
                    0 -> "Azi"
                    1 -> "Mâine"
                    else -> names.getValue(date.dayOfWeek)
                },
                icon = r.icon,
                precipitationPercent = r.rain,
                label = r.label,
                max = r.max,
                min = r.min,
            )
        }
    }
}
