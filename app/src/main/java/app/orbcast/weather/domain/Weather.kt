package app.orbcast.weather.domain

/** Categoriile vizuale de vreme (secțiunea 9). */
enum class WeatherCategory {
    Clear, PartlyCloudy, Cloudy, Rain, Snow;

    val isPrecipitation: Boolean get() = this == Rain || this == Snow
}

/** Fenomene care merită pe viitor efecte proprii. */
enum class WeatherSpecial { None, Fog, Storm }

/** Starea vremii, independentă de limbă; textul vine din [Texts]. */
enum class ConditionKind {
    Clear, MostlyClear, PartlyCloudy, Cloudy, Fog,
    Drizzle, FreezingDrizzle, LightRain, Rain, HeavyRain, FreezingRain,
    LightSnow, Snow, HeavySnow, Showers, HeavyShowers, SnowShowers,
    Thunderstorm, ThunderstormHail,
}

/** Un cod WMO tradus: categorie vizuală, stare și fenomen special. */
data class WeatherCondition(
    val code: Int,
    val category: WeatherCategory,
    val kind: ConditionKind,
    val special: WeatherSpecial = WeatherSpecial.None,
)

/** Ce iconiță de vreme se desenează. */
enum class WeatherIcon { Sun, Moon, PartlyDay, PartlyNight, Cloud, Rain, Snow }

/** Maparea codurilor WMO → categorie, stare, iconiță (secțiunea 14). */
object WeatherCodes {

    fun condition(code: Int): WeatherCondition {
        val (category, kind) = when (code) {
            0 -> WeatherCategory.Clear to ConditionKind.Clear
            1 -> WeatherCategory.Clear to ConditionKind.MostlyClear
            2 -> WeatherCategory.PartlyCloudy to ConditionKind.PartlyCloudy
            3 -> WeatherCategory.Cloudy to ConditionKind.Cloudy
            45, 48 -> WeatherCategory.Cloudy to ConditionKind.Fog
            51, 53, 55 -> WeatherCategory.Rain to ConditionKind.Drizzle
            56, 57 -> WeatherCategory.Rain to ConditionKind.FreezingDrizzle
            61 -> WeatherCategory.Rain to ConditionKind.LightRain
            63 -> WeatherCategory.Rain to ConditionKind.Rain
            65 -> WeatherCategory.Rain to ConditionKind.HeavyRain
            66, 67 -> WeatherCategory.Rain to ConditionKind.FreezingRain
            71 -> WeatherCategory.Snow to ConditionKind.LightSnow
            73 -> WeatherCategory.Snow to ConditionKind.Snow
            75, 77 -> WeatherCategory.Snow to ConditionKind.HeavySnow
            80, 81 -> WeatherCategory.Rain to ConditionKind.Showers
            82 -> WeatherCategory.Rain to ConditionKind.HeavyShowers
            85, 86 -> WeatherCategory.Snow to ConditionKind.SnowShowers
            95 -> WeatherCategory.Rain to ConditionKind.Thunderstorm
            96, 99 -> WeatherCategory.Rain to ConditionKind.ThunderstormHail
            // Cod necunoscut: cea mai neutră variantă.
            else -> WeatherCategory.Cloudy to ConditionKind.Cloudy
        }
        val special = when (kind) {
            ConditionKind.Fog -> WeatherSpecial.Fog
            ConditionKind.Thunderstorm, ConditionKind.ThunderstormHail -> WeatherSpecial.Storm
            else -> WeatherSpecial.None
        }
        return WeatherCondition(code, category, kind, special)
    }

    /** Textul stării curente (în sferă). Noaptea, codurile 1–2 devin „Mai mult senin”. */
    fun currentLabel(code: Int, isNight: Boolean, texts: Texts): String =
        if (isNight && (code == 1 || code == 2)) texts.condition(ConditionKind.MostlyClear)
        else texts.condition(condition(code).kind)

    /** Textul din lista pe 14 zile („Însorit” în loc de „Senin”). */
    fun dailyLabel(code: Int, texts: Texts): String = texts.dailyCondition(condition(code).kind)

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

    /** Starea reprezentată de o iconiță (pentru descrierile TalkBack). */
    fun kindOf(icon: WeatherIcon): ConditionKind = when (icon) {
        WeatherIcon.Sun, WeatherIcon.Moon -> ConditionKind.Clear
        WeatherIcon.PartlyDay, WeatherIcon.PartlyNight -> ConditionKind.PartlyCloudy
        WeatherIcon.Cloud -> ConditionKind.Cloudy
        WeatherIcon.Rain -> ConditionKind.Rain
        WeatherIcon.Snow -> ConditionKind.Snow
    }
}
