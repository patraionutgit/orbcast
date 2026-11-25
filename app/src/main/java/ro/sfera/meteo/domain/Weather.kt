package ro.sfera.meteo.domain

/** Categoriile vizuale de vreme (secțiunea 9). */
enum class WeatherCategory {
    Clear, PartlyCloudy, Cloudy, Rain, Snow;

    val isPrecipitation: Boolean get() = this == Rain || this == Snow
}

/** Fenomene care merită pe viitor efecte proprii. */
enum class WeatherSpecial { None, Fog, Storm }

/** Un cod WMO tradus: categorie vizuală, text și fenomen special. */
data class WeatherCondition(
    val code: Int,
    val category: WeatherCategory,
    val label: String,
    val special: WeatherSpecial = WeatherSpecial.None,
)

/** Ce iconiță de vreme se desenează. */
enum class WeatherIcon { Sun, Moon, PartlyDay, PartlyNight, Cloud, Rain, Snow }

/** Maparea codurilor WMO → categorie, text, iconiță (secțiunea 14). */
object WeatherCodes {

    fun condition(code: Int): WeatherCondition {
        val (category, label, special) = when (code) {
            0 -> Triple(WeatherCategory.Clear, "Senin", WeatherSpecial.None)
            1 -> Triple(WeatherCategory.Clear, "Mai mult senin", WeatherSpecial.None)
            2 -> Triple(WeatherCategory.PartlyCloudy, "Parțial înnorat", WeatherSpecial.None)
            3 -> Triple(WeatherCategory.Cloudy, "Înnorat", WeatherSpecial.None)
            45, 48 -> Triple(WeatherCategory.Cloudy, "Ceață", WeatherSpecial.Fog)
            51, 53, 55 -> Triple(WeatherCategory.Rain, "Burniță", WeatherSpecial.None)
            56, 57 -> Triple(WeatherCategory.Rain, "Burniță înghețată", WeatherSpecial.None)
            61 -> Triple(WeatherCategory.Rain, "Ploaie ușoară", WeatherSpecial.None)
            63 -> Triple(WeatherCategory.Rain, "Ploaie", WeatherSpecial.None)
            65 -> Triple(WeatherCategory.Rain, "Ploaie torențială", WeatherSpecial.None)
            66, 67 -> Triple(WeatherCategory.Rain, "Ploaie înghețată", WeatherSpecial.None)
            71 -> Triple(WeatherCategory.Snow, "Ninsoare slabă", WeatherSpecial.None)
            73 -> Triple(WeatherCategory.Snow, "Ninsoare", WeatherSpecial.None)
            75, 77 -> Triple(WeatherCategory.Snow, "Ninsoare abundentă", WeatherSpecial.None)
            80, 81 -> Triple(WeatherCategory.Rain, "Averse", WeatherSpecial.None)
            82 -> Triple(WeatherCategory.Rain, "Averse puternice", WeatherSpecial.None)
            85, 86 -> Triple(WeatherCategory.Snow, "Averse de ninsoare", WeatherSpecial.None)
            95 -> Triple(WeatherCategory.Rain, "Furtună", WeatherSpecial.Storm)
            96, 99 -> Triple(WeatherCategory.Rain, "Furtună cu grindină", WeatherSpecial.Storm)
            // Cod necunoscut: cea mai neutră variantă.
            else -> Triple(WeatherCategory.Cloudy, "Înnorat", WeatherSpecial.None)
        }
        return WeatherCondition(code, category, label, special)
    }

    /** Textul stării curente (în sferă). Noaptea, codurile 1–2 devin „Mai mult senin”. */
    fun currentLabel(code: Int, isNight: Boolean): String =
        if (isNight && (code == 1 || code == 2)) "Mai mult senin" else condition(code).label

    /** Textul din lista pe 14 zile: „Însorit” în loc de „Senin”. */
    fun dailyLabel(code: Int): String = when (code) {
        0 -> "Însorit"
        1 -> "Mai mult însorit"
        else -> condition(code).label
    }

    /** Iconița mică (ore, zile). Noaptea: soare → lună, parțial înnorat → lună + nor. */
    fun icon(category: WeatherCategory, isNight: Boolean): WeatherIcon = when (category) {
        WeatherCategory.Clear -> if (isNight) WeatherIcon.Moon else WeatherIcon.Sun
        WeatherCategory.PartlyCloudy -> if (isNight) WeatherIcon.PartlyNight else WeatherIcon.PartlyDay
        WeatherCategory.Cloudy -> WeatherIcon.Cloud
        WeatherCategory.Rain -> WeatherIcon.Rain
        WeatherCategory.Snow -> WeatherIcon.Snow
    }

    /** Iconița mare din sferă: soare/lună pentru senin și parțial înnorat (secțiunea 7). */
    fun orbIcon(category: WeatherCategory, isNight: Boolean): WeatherIcon = when (category) {
        WeatherCategory.Clear, WeatherCategory.PartlyCloudy -> if (isNight) WeatherIcon.Moon else WeatherIcon.Sun
        WeatherCategory.Cloudy -> WeatherIcon.Cloud
        WeatherCategory.Rain -> WeatherIcon.Rain
        WeatherCategory.Snow -> WeatherIcon.Snow
    }
}
