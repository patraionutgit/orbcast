package app.orbcast.weather.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/** A day mentioned in a sentence; each language phrases it its own way. */
sealed interface DayRef {
    data object Today : DayRef
    data object Tomorrow : DayRef
    /** Within the next 6 days: „vineri” / "on Friday". */
    data class Weekday(val date: LocalDate) : DayRef
    /** Further out: „joi, 3 decembrie” / "on Thursday, December 3". */
    data class Dated(val date: LocalDate) : DayRef

    companion object {
        fun of(date: LocalDate, today: LocalDate, alwaysWithDate: Boolean = false): DayRef =
            when (val days = ChronoUnit.DAYS.between(today, date)) {
                0L -> Today
                1L -> Tomorrow
                else -> if (days in 2..6 && !alwaysWithDate) Weekday(date) else Dated(date)
            }
    }
}

/**
 * All app texts, in one language. Implementations: [RoTexts], [EnTexts].
 * They are pure Kotlin (no Android resources), so the logic can be tested in
 * both languages.
 */
interface Texts {
    /** Language code, for APIs ("ro", "en"). */
    val language: String

    // --- Weather ---
    fun condition(kind: ConditionKind): String
    /** Daily list: „Însorit” / "Sunny" instead of „Senin” / "Clear". */
    fun dailyCondition(kind: ConditionKind): String = condition(kind)

    // --- Calendar ---
    val today: String
    val tomorrow: String
    fun weekdayShort(day: DayOfWeek): String
    fun shortDate(date: LocalDate): String
    fun longDate(date: LocalDate): String

    // --- Summary line and 14-day summary ---
    fun precipitationFrom(label: String, hour: Int): String
    val precipitationGeneric: String
    fun noPrecipitationHours(hours: Int): String
    /** Short form in the 2×2 widget: "Rain from 17:00". */
    fun precipitationFromShort(label: String, hour: Int): String
    val rainShort: String
    val snowShort: String
    /** Widgets, when no precipitation is coming. */
    val noPrecipitationToday: String
    val noHourlyData: String
    fun rainOn(day: DayRef): String
    fun rainFromTo(from: DayRef, to: DayRef): String
    fun snowOn(label: String, day: DayRef): String
    fun noPrecipitationDays(days: Int): String

    // --- Wind ---
    fun windShort(sector: Int): String
    fun windName(sector: Int): String

    // --- Data freshness ---
    fun ago(duration: Duration): String
    fun updated(ago: String): String
    fun offlineUpdated(ago: String): String

    // --- States ---
    val loadingWeather: String
    val loadFailed: String
    val loadingCondition: String
    val currentLocation: String

    // --- Header ---
    fun sunLine(sunrise: String, sunset: String, daylight: String): String
    val menu: String
    val searchCity: String

    // --- Orb and cards ---
    fun feelsLike(temperature: String): String
    fun describeNow(
        temperature: String, feelsLike: String, condition: String, min: String, max: String,
        windName: String, wind: String, humidity: String,
    ): String
    val next8Hours: String
    val next14Days: String
    val more: String

    // --- Saved locations (section 20) ---
    val myLocations: String
    val noSavedLocations: String
    val reorderHint: String
    val removeLocationQuestion: String
    val yes: String
    val no: String
    fun saveLocationQuestion(name: String): String
    val save: String
    val justView: String
    fun removeLocation(name: String): String
    val moveUp: String
    val moveDown: String
    fun pageOf(index: Int, count: Int): String
    val closeMenu: String
    val addLocation: String
    val next24Hours: String
    val next7Days: String
    val less: String
    val expandedState: String
    val collapsedState: String
    fun describeHour(time: String, condition: String, temperature: String, precipitation: String, wind: String): String
    fun describeDay(name: String, date: String, condition: String, max: String, min: String, precipitation: Int?): String
    /** Day row details: "Max wind". */
    val maxWind: String
    /** "3.2 mm" / "3,2 mm". */
    fun millimeters(mm: Double): String
    /** TalkBack, when a day's details are open. */
    fun describeDayDetails(precipitation: Int, amount: String?, wind: String?, windName: String): String
    val showDetails: String
    val hideDetails: String

    // --- Demo mode ---
    val demoTitle: String
    val demoReset: String
    val demoTime: String
    val demoTimeReal: String
    val demoTimeFixed: String
    val demoMoment: String
    val demoDate: String
    val demoWeather: String
    fun demoMomentName(moment: DemoMoment): String

    // --- City search ---
    val searchHint: String
    val myLocation: String
    val noResults: String
    val searchFailed: String
    val searchTooShort: String
    val back: String
    val clear: String

    // --- Attribution (CC BY 4.0 license of the Open-Meteo data) ---
    val weatherDataAttribution: String

    // --- Test ad (section 20; test build only) ---
    val testAdTurnOn: String
    val testAdTurnOff: String
    val adPlaceholder: String
    val adOnState: String
    val adOffState: String

    // --- Widget ---
    /** The widget before the first data. */
    val widgetEmpty: String
    /** "Wind NW 12 km/h · Humidity 78%". */
    fun windHumidity(direction: String, wind: String, humidity: String): String
    /** "Sunrise 07:23 · Sunset 16:41 · 9 h 18 min" (without "of daylight"). */
    fun sunLineShort(sunrise: String, sunset: String, daylight: String): String
    /** TalkBack description of the widget: "Popești-Leordeni, 6 degrees, partly cloudy, low 2, high 9". */
    fun describeWidget(place: String, temperature: String, condition: String, min: String, max: String): String

    companion object {
        /** Romanian for Romanian-language devices; English for any other language. */
        fun forLocale(locale: Locale): Texts = if (locale.language == "ro") RoTexts else EnTexts
    }
}
