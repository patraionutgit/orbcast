package app.orbcast.weather.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

/** O zi menționată într-o propoziție; fiecare limbă o formulează în felul ei. */
sealed interface DayRef {
    data object Today : DayRef
    data object Tomorrow : DayRef
    /** În următoarele 6 zile: „vineri” / „on Friday”. */
    data class Weekday(val date: LocalDate) : DayRef
    /** Mai departe: „joi, 3 decembrie” / „on Thursday, December 3”. */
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
 * Toate textele aplicației, într-o limbă. Implementări: [RoTexts], [EnTexts].
 * Sunt Kotlin pur (fără resurse Android), ca logica să poată fi testată în
 * ambele limbi.
 */
interface Texts {
    /** Codul limbii, pentru API-uri („ro”, „en”). */
    val language: String

    // --- Vremea ---
    fun condition(kind: ConditionKind): String
    /** Lista pe zile: „Însorit” / „Sunny” în loc de „Senin” / „Clear”. */
    fun dailyCondition(kind: ConditionKind): String = condition(kind)

    // --- Calendar ---
    val today: String
    val tomorrow: String
    fun weekdayShort(day: DayOfWeek): String
    fun shortDate(date: LocalDate): String
    fun longDate(date: LocalDate): String

    // --- Rândul-rezumat și rezumatul pe 14 zile ---
    fun precipitationFrom(label: String, hour: Int): String
    val precipitationGeneric: String
    fun noPrecipitationHours(hours: Int): String
    /** Forma scurtă din widget-ul 2×2: „Ploaie de la 17:00”. */
    fun precipitationFromShort(label: String, hour: Int): String
    val rainShort: String
    val snowShort: String
    /** Widget-uri, când nu urmează precipitații. */
    val noPrecipitationToday: String
    val noHourlyData: String
    fun rainOn(day: DayRef): String
    fun rainFromTo(from: DayRef, to: DayRef): String
    fun snowOn(label: String, day: DayRef): String
    fun noPrecipitationDays(days: Int): String

    // --- Vânt ---
    fun windShort(sector: Int): String
    fun windName(sector: Int): String

    // --- Prospețimea datelor ---
    fun ago(duration: Duration): String
    fun updated(ago: String): String
    fun offlineUpdated(ago: String): String

    // --- Stări ---
    val loadingWeather: String
    val loadFailed: String
    val loadingCondition: String
    val currentLocation: String

    // --- Antet ---
    fun sunLine(sunrise: String, sunset: String, daylight: String): String
    val menu: String
    val searchCity: String

    // --- Sfera și cardurile ---
    fun feelsLike(temperature: String): String
    fun describeNow(
        temperature: String, feelsLike: String, condition: String, min: String, max: String,
        windName: String, wind: String, humidity: String,
    ): String
    val next8Hours: String
    val next14Days: String
    val more: String

    // --- Locațiile salvate (secțiunea 20) ---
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
    val next24Hours: String
    val next7Days: String
    val less: String
    val expandedState: String
    val collapsedState: String
    fun describeHour(time: String, condition: String, temperature: String, precipitation: String, wind: String): String
    fun describeDay(name: String, date: String, condition: String, max: String, min: String, precipitation: Int?): String

    // --- Modul demo ---
    val demoTitle: String
    val demoReset: String
    val demoTime: String
    val demoTimeReal: String
    val demoTimeFixed: String
    val demoMoment: String
    val demoDate: String
    val demoWeather: String
    fun demoMomentName(moment: DemoMoment): String

    // --- Căutarea de oraș ---
    val searchHint: String
    val myLocation: String
    val noResults: String
    val searchFailed: String
    val searchTooShort: String
    val back: String
    val clear: String

    // --- Atribuire (licența CC BY 4.0 a datelor Open-Meteo) ---
    val weatherDataAttribution: String

    // --- Reclama de test (secțiunea 20; doar în versiunea de test) ---
    val testAdTurnOn: String
    val testAdTurnOff: String
    val adPlaceholder: String
    val adOnState: String
    val adOffState: String

    // --- Widget ---
    /** Widget-ul înainte de primele date. */
    val widgetEmpty: String
    /** „Vânt NV 12 km/h · Umiditate 78%”. */
    fun windHumidity(direction: String, wind: String, humidity: String): String
    /** „Răsărit 07:23 · Apus 16:41 · 9 h 18 min” (fără „de soare”). */
    fun sunLineShort(sunrise: String, sunset: String, daylight: String): String
    /** Descrierea TalkBack a widget-ului: „Popești-Leordeni, 6 grade, parțial înnorat, minim 2, maxim 9”. */
    fun describeWidget(place: String, temperature: String, condition: String, min: String, max: String): String

    companion object {
        /** Româna pentru dispozitive în română; engleza pentru orice altă limbă. */
        fun forLocale(locale: Locale): Texts = if (locale.language == "ro") RoTexts else EnTexts
    }
}
