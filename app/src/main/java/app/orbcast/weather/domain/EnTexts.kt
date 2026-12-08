package app.orbcast.weather.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate

/** English texts; also the fallback for any device language other than Romanian. */
object EnTexts : Texts {

    override val language = "en"

    override fun condition(kind: ConditionKind): String = when (kind) {
        ConditionKind.Clear -> "Clear"
        ConditionKind.MostlyClear -> "Mostly clear"
        ConditionKind.PartlyCloudy -> "Partly cloudy"
        ConditionKind.Cloudy -> "Cloudy"
        ConditionKind.Fog -> "Fog"
        ConditionKind.Drizzle -> "Drizzle"
        ConditionKind.FreezingDrizzle -> "Freezing drizzle"
        ConditionKind.LightRain -> "Light rain"
        ConditionKind.Rain -> "Rain"
        ConditionKind.HeavyRain -> "Heavy rain"
        ConditionKind.FreezingRain -> "Freezing rain"
        ConditionKind.LightSnow -> "Light snow"
        ConditionKind.Snow -> "Snow"
        ConditionKind.HeavySnow -> "Heavy snow"
        ConditionKind.Showers -> "Showers"
        ConditionKind.HeavyShowers -> "Heavy showers"
        ConditionKind.SnowShowers -> "Snow showers"
        ConditionKind.Thunderstorm -> "Thunderstorm"
        ConditionKind.ThunderstormHail -> "Thunderstorm with hail"
    }

    override fun dailyCondition(kind: ConditionKind): String = when (kind) {
        ConditionKind.Clear -> "Sunny"
        ConditionKind.MostlyClear -> "Mostly sunny"
        else -> condition(kind)
    }

    override val today = "Today"
    override val tomorrow = "Tomorrow"

    private val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    override fun weekdayShort(day: DayOfWeek) = weekday(day).take(3)
    private fun weekday(day: DayOfWeek) = day.name.lowercase().replaceFirstChar { it.uppercase() }
    override fun shortDate(date: LocalDate) = "%02d/%02d".format(date.dayOfMonth, date.monthValue)
    override fun longDate(date: LocalDate) = "${months[date.monthValue - 1]} ${date.dayOfMonth}"

    /** "tomorrow", "Friday", "Thursday, December 3". */
    private fun bare(day: DayRef): String = when (day) {
        DayRef.Today -> "today"
        DayRef.Tomorrow -> "tomorrow"
        is DayRef.Weekday -> weekday(day.date.dayOfWeek)
        is DayRef.Dated -> "${weekday(day.date.dayOfWeek)}, ${longDate(day.date)}"
    }

    /** "today", "tomorrow", "on Friday", "on Thursday, December 3". */
    private fun on(day: DayRef): String = when (day) {
        DayRef.Today, DayRef.Tomorrow -> bare(day)
        else -> "on ${bare(day)}"
    }

    override fun precipitationFrom(label: String, hour: Int) = "$label from %02d:00".format(hour)
    override val precipitationGeneric = "Precipitation"
    override fun precipitationFromShort(label: String, hour: Int) = "$label from %02d:00".format(hour)
    override val rainShort = "Rain"
    override val snowShort = "Snow"
    override val noPrecipitationToday = "No precipitation today"
    override fun noPrecipitationHours(hours: Int) =
        if (hours == 1) "No precipitation in the next hour" else "No precipitation in the next $hours hours"
    override val noHourlyData = "No data for the coming hours"
    override fun rainOn(day: DayRef) = "Rain ${on(day)}."
    override fun rainFromTo(from: DayRef, to: DayRef) = "Rain from ${bare(from)} to ${bare(to)}."
    override fun snowOn(label: String, day: DayRef) = "$label ${on(day)}."
    override fun noPrecipitationDays(days: Int) = "No precipitation in the next $days days."

    private val windShort = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    private val windNames = listOf("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west")
    override fun windShort(sector: Int) = windShort[sector]
    override fun windName(sector: Int) = windNames[sector]

    override fun ago(duration: Duration): String {
        val minutes = duration.toMinutes().coerceAtLeast(0)
        return when {
            minutes < 1 -> "a few seconds ago"
            minutes < 60 -> "$minutes min ago"
            minutes < 24 * 60 -> (minutes / 60).let { if (it == 1L) "1 hour ago" else "$it hours ago" }
            else -> (minutes / (24 * 60)).let { if (it == 1L) "1 day ago" else "$it days ago" }
        }
    }
    override fun updated(ago: String) = "Updated $ago"
    override fun offlineUpdated(ago: String) = "Offline · updated $ago"

    override val loadingWeather = "Loading the weather…"
    override val loadFailed = "Couldn't load the weather. Pull down to try again."
    override val loadingCondition = "Loading…"
    override val currentLocation = "Current location"

    override fun sunLine(sunrise: String, sunset: String, daylight: String) =
        "Sunrise $sunrise · Sunset $sunset · $daylight of daylight"
    override val menu = "Menu"
    override val searchCity = "Search city"

    override fun feelsLike(temperature: String) = "Feels like $temperature"
    override fun describeNow(
        temperature: String, feelsLike: String, condition: String, min: String, max: String,
        windName: String, wind: String, humidity: String,
    ) = "Now $temperature degrees, feels like $feelsLike, ${condition.lowercase()}, " +
        "low $min, high $max, wind from the $windName $wind, humidity $humidity"
    override val next8Hours = "Next 8 hours"
    override val next14Days = "Next 14 days"
    override val more = "More"
    override val myLocations = "My locations"
    override val noSavedLocations = "No saved locations yet. Search for a city and save it."
    override val reorderHint = "Press and hold, then drag to reorder"
    override val removeLocationQuestion = "Remove this location from your list?"
    override val yes = "Yes"
    override val no = "No"
    override fun saveLocationQuestion(name: String) = "Save $name to your locations?"
    override val save = "Save"
    override val justView = "Just view"
    override fun removeLocation(name: String) = "Remove $name"
    override val moveUp = "Move up"
    override val moveDown = "Move down"
    override fun pageOf(index: Int, count: Int) = "Location $index of $count"
    override val closeMenu = "Close menu"
    override val addLocation = "Add location"
    override val next24Hours = "Next 24 hours"
    override val next7Days = "Next 7 days"
    override val less = "Less"
    override val expandedState = "Expanded"
    override val collapsedState = "Collapsed"
    override fun describeHour(time: String, condition: String, temperature: String, precipitation: String, wind: String) =
        "$time, ${condition.lowercase()}, $temperature degrees, chance of precipitation $precipitation, wind $wind"
    override fun describeDay(name: String, date: String, condition: String, max: String, min: String, precipitation: Int?) =
        "$name, $date, $condition, high $max, low $min degrees" +
            (precipitation?.let { ", chance of precipitation $it%" } ?: "")
    override val maxWind = "Max wind"
    override fun millimeters(mm: Double) = "%.1f mm".format(java.util.Locale.US, mm)
    override fun describeDayDetails(precipitation: Int, amount: String?, wind: String?, windName: String) =
        "Chance of precipitation $precipitation%" + (amount?.let { ", $it" } ?: "") +
            (wind?.let { ", wind up to $it" + (if (windName.isNotEmpty()) " from the $windName" else "") } ?: "")
    override val showDetails = "Show details"
    override val hideDetails = "Hide details"

    override val demoTitle = "Demo mode"
    override val demoReset = "Reset"
    override val demoTime = "Time"
    override val demoTimeReal = "real"
    override val demoTimeFixed = "fixed"
    override val demoMoment = "Moment"
    override val demoDate = "Date"
    override val demoWeather = "Weather"
    override fun demoMomentName(moment: DemoMoment) = when (moment) {
        DemoMoment.Auto -> "auto"
        DemoMoment.Dawn -> "sunrise"
        DemoMoment.Day -> "day"
        DemoMoment.Dusk -> "sunset"
        DemoMoment.Night -> "night"
    }

    override val searchHint = "Search for a city"
    override val myLocation = "My location"
    override val noResults = "No city found"
    override val searchFailed = "Search failed. Check your connection."
    override val searchTooShort = "Type at least one letter"
    override val back = "Back"
    override val clear = "Clear"

    override val weatherDataAttribution = "Weather data: Open-Meteo.com"
    override val testAdTurnOn = "Turn on test ad"
    override val testAdTurnOff = "Turn off test ad"
    override val adPlaceholder = "Ad space"
    override val adOnState = "ad on"
    override val adOffState = "ad off"

    override val widgetEmpty = "Tap to load the weather"
    override fun windHumidity(direction: String, wind: String, humidity: String) = "Wind $direction $wind · Humidity $humidity"
    override fun sunLineShort(sunrise: String, sunset: String, daylight: String) = "Sun $sunrise–$sunset · $daylight"
    override fun describeWidget(place: String, temperature: String, condition: String, min: String, max: String) =
        "$place, $temperature degrees, ${condition.lowercase()}, low $min, high $max"
}
