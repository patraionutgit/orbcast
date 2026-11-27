package app.orbcast.weather.domain

/** Visual weather categories (section 9). */
enum class WeatherCategory {
    Clear, PartlyCloudy, Cloudy, Rain, Snow;

    val isPrecipitation: Boolean get() = this == Rain || this == Snow
}

/** Phenomena that deserve their own effects in the future. */
enum class WeatherSpecial { None, Fog, Storm }

/** Weather condition, language-independent; the text comes from [Texts]. */
enum class ConditionKind {
    Clear, MostlyClear, PartlyCloudy, Cloudy, Fog,
    Drizzle, FreezingDrizzle, LightRain, Rain, HeavyRain, FreezingRain,
    LightSnow, Snow, HeavySnow, Showers, HeavyShowers, SnowShowers,
    Thunderstorm, ThunderstormHail,
}

/** A translated WMO code: visual category, condition and special phenomenon. */
data class WeatherCondition(
    val code: Int,
    val category: WeatherCategory,
    val kind: ConditionKind,
    val special: WeatherSpecial = WeatherSpecial.None,
)

/** Which weather icon is drawn. */
enum class WeatherIcon { Sun, Moon, PartlyDay, PartlyNight, Cloud, Rain, Snow }

/** Mapping of WMO codes → category, condition, icon (section 14). */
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
            // Unknown code: the most neutral option.
            else -> WeatherCategory.Cloudy to ConditionKind.Cloudy
        }
        val special = when (kind) {
            ConditionKind.Fog -> WeatherSpecial.Fog
            ConditionKind.Thunderstorm, ConditionKind.ThunderstormHail -> WeatherSpecial.Storm
            else -> WeatherSpecial.None
        }
        return WeatherCondition(code, category, kind, special)
    }

    /** Text of the current condition (in the orb). At night, codes 1–2 become "Mostly clear". */
    fun currentLabel(code: Int, isNight: Boolean, texts: Texts): String =
        if (isNight && (code == 1 || code == 2)) texts.condition(ConditionKind.MostlyClear)
        else texts.condition(condition(code).kind)

    /** Text in the 14-day list ("Sunny" instead of "Clear"). */
    fun dailyLabel(code: Int, texts: Texts): String = texts.dailyCondition(condition(code).kind)

    /** The small icon (hours, days). At night: sun → moon, partly cloudy → moon + cloud. */
    fun icon(category: WeatherCategory, isNight: Boolean): WeatherIcon = when (category) {
        WeatherCategory.Clear -> if (isNight) WeatherIcon.Moon else WeatherIcon.Sun
        WeatherCategory.PartlyCloudy -> if (isNight) WeatherIcon.PartlyNight else WeatherIcon.PartlyDay
        WeatherCategory.Cloudy -> WeatherIcon.Cloud
        WeatherCategory.Rain -> WeatherIcon.Rain
        WeatherCategory.Snow -> WeatherIcon.Snow
    }

    /** The large icon in the orb: sun/moon for clear and partly cloudy (section 7). */
    fun orbIcon(category: WeatherCategory, isNight: Boolean): WeatherIcon = when (category) {
        WeatherCategory.Clear, WeatherCategory.PartlyCloudy -> if (isNight) WeatherIcon.Moon else WeatherIcon.Sun
        WeatherCategory.Cloudy -> WeatherIcon.Cloud
        WeatherCategory.Rain -> WeatherIcon.Rain
        WeatherCategory.Snow -> WeatherIcon.Snow
    }

    /** The condition an icon represents (for TalkBack descriptions). */
    fun kindOf(icon: WeatherIcon): ConditionKind = when (icon) {
        WeatherIcon.Sun, WeatherIcon.Moon -> ConditionKind.Clear
        WeatherIcon.PartlyDay, WeatherIcon.PartlyNight -> ConditionKind.PartlyCloudy
        WeatherIcon.Cloud -> ConditionKind.Cloudy
        WeatherIcon.Rain -> ConditionKind.Rain
        WeatherIcon.Snow -> ConditionKind.Snow
    }
}
