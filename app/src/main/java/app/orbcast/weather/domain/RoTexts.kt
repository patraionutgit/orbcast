package app.orbcast.weather.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate

/** Romanian texts (diacritics with a comma below: ș, ț). */
object RoTexts : Texts {

    override val language = "ro"

    override fun condition(kind: ConditionKind): String = when (kind) {
        ConditionKind.Clear -> "Senin"
        ConditionKind.MostlyClear -> "Mai mult senin"
        ConditionKind.PartlyCloudy -> "Parțial înnorat"
        ConditionKind.Cloudy -> "Înnorat"
        ConditionKind.Fog -> "Ceață"
        ConditionKind.Drizzle -> "Burniță"
        ConditionKind.FreezingDrizzle -> "Burniță înghețată"
        ConditionKind.LightRain -> "Ploaie ușoară"
        ConditionKind.Rain -> "Ploaie"
        ConditionKind.HeavyRain -> "Ploaie torențială"
        ConditionKind.FreezingRain -> "Ploaie înghețată"
        ConditionKind.LightSnow -> "Ninsoare slabă"
        ConditionKind.Snow -> "Ninsoare"
        ConditionKind.HeavySnow -> "Ninsoare abundentă"
        ConditionKind.Showers -> "Averse"
        ConditionKind.HeavyShowers -> "Averse puternice"
        ConditionKind.SnowShowers -> "Averse de ninsoare"
        ConditionKind.Thunderstorm -> "Furtună"
        ConditionKind.ThunderstormHail -> "Furtună cu grindină"
    }

    override fun dailyCondition(kind: ConditionKind): String = when (kind) {
        ConditionKind.Clear -> "Însorit"
        ConditionKind.MostlyClear -> "Mai mult însorit"
        else -> condition(kind)
    }

    override val today = "Azi"
    override val tomorrow = "Mâine"

    private val weekdayShort = mapOf(
        DayOfWeek.MONDAY to "Lun", DayOfWeek.TUESDAY to "Mar", DayOfWeek.WEDNESDAY to "Mie",
        DayOfWeek.THURSDAY to "Joi", DayOfWeek.FRIDAY to "Vin", DayOfWeek.SATURDAY to "Sâm",
        DayOfWeek.SUNDAY to "Dum",
    )
    private val weekdayLong = mapOf(
        DayOfWeek.MONDAY to "luni", DayOfWeek.TUESDAY to "marți", DayOfWeek.WEDNESDAY to "miercuri",
        DayOfWeek.THURSDAY to "joi", DayOfWeek.FRIDAY to "vineri", DayOfWeek.SATURDAY to "sâmbătă",
        DayOfWeek.SUNDAY to "duminică",
    )
    private val months = listOf(
        "ianuarie", "februarie", "martie", "aprilie", "mai", "iunie",
        "iulie", "august", "septembrie", "octombrie", "noiembrie", "decembrie",
    )

    override fun weekdayShort(day: DayOfWeek) = weekdayShort.getValue(day)
    override fun shortDate(date: LocalDate) = "%02d/%02d".format(date.dayOfMonth, date.monthValue)
    override fun longDate(date: LocalDate) = "${date.dayOfMonth} ${months[date.monthValue - 1]}"

    /** „azi”, „mâine”, „vineri”, „joi, 3 decembrie” (no preposition, as in the mock-up). */
    private fun ref(day: DayRef): String = when (day) {
        DayRef.Today -> "azi"
        DayRef.Tomorrow -> "mâine"
        is DayRef.Weekday -> weekdayLong.getValue(day.date.dayOfWeek)
        is DayRef.Dated -> "${weekdayLong.getValue(day.date.dayOfWeek)}, ${longDate(day.date)}"
    }

    override fun precipitationFrom(label: String, hour: Int) = "$label de la ora %02d:00".format(hour)
    override val precipitationGeneric = "Precipitații"
    override fun precipitationFromShort(label: String, hour: Int) = "$label de la %02d:00".format(hour)
    override val rainShort = "Ploaie"
    override val snowShort = "Ninsoare"
    override val noPrecipitationToday = "Fără precipitații azi"
    override fun noPrecipitationHours(hours: Int) = when {
        hours == 1 -> "Fără precipitații în următoarea oră"
        else -> "Fără precipitații în următoarele ${count(hours, "ore")}"
    }
    override val noHourlyData = "Fără date pentru orele următoare"
    override fun rainOn(day: DayRef) = "Ploaie ${ref(day)}."
    override fun rainFromTo(from: DayRef, to: DayRef) = "Ploaie de ${ref(from)} până ${ref(to)}."
    override fun snowOn(label: String, day: DayRef) = "$label ${ref(day)}."
    override fun noPrecipitationDays(days: Int) = "Fără precipitații în următoarele ${count(days, "zile")}."

    private val windShort = listOf("N", "NE", "E", "SE", "S", "SV", "V", "NV")
    private val windNames = listOf("nord", "nord-est", "est", "sud-est", "sud", "sud-vest", "vest", "nord-vest")
    override fun windShort(sector: Int) = windShort[sector]
    override fun windName(sector: Int) = windNames[sector]

    override fun ago(duration: Duration): String {
        val minutes = duration.toMinutes().coerceAtLeast(0)
        return when {
            minutes < 1 -> "acum câteva secunde"
            minutes < 60 -> "acum $minutes min"
            minutes < 24 * 60 -> (minutes / 60).let { if (it == 1L) "acum 1 oră" else "acum ${count(it, "ore")}" }
            else -> (minutes / (24 * 60)).let { if (it == 1L) "acum 1 zi" else "acum ${count(it, "zile")}" }
        }
    }
    override fun updated(ago: String) = "Actualizat $ago"
    override fun offlineUpdated(ago: String) = "Fără conexiune · actualizat $ago"

    /** „3 ore”, „21 de ore”: in Romanian, from 20 on „de” is inserted. */
    private fun count(n: Number, noun: String): String {
        val v = n.toLong()
        return if (v % 100 in 1..19) "$v $noun" else "$v de $noun"
    }

    override val loadingWeather = "Se încarcă vremea…"
    override val loadFailed = "Nu am putut încărca vremea. Trage în jos ca să reîncerci."
    override val loadingCondition = "Se încarcă…"
    override val currentLocation = "Locația curentă"

    override fun sunLine(sunrise: String, sunset: String, daylight: String) =
        "Răsărit $sunrise · Apus $sunset · $daylight de soare"
    override val menu = "Meniu"
    override val searchCity = "Caută oraș"

    override fun feelsLike(temperature: String) = "Se simte ca $temperature"
    override fun describeNow(
        temperature: String, feelsLike: String, condition: String, min: String, max: String,
        windName: String, wind: String, humidity: String,
    ) = "Acum $temperature grade, se simte ca $feelsLike, ${condition.lowercase()}, " +
        "minim $min, maxim $max, vânt din $windName $wind, umiditate $humidity"
    override val next8Hours = "Următoarele 8 ore"
    override val next14Days = "Următoarele 14 zile"
    override val more = "Mai mult"
    override val myLocations = "Locațiile mele"
    override val noSavedLocations = "Nicio locație salvată încă. Caută un oraș și salvează-l."
    override val reorderHint = "Ține apăsat și trage pentru a schimba ordinea"
    override val removeLocationQuestion = "Dorești să ștergi locația din lista ta?"
    override val yes = "Da"
    override val no = "Nu"
    override fun saveLocationQuestion(name: String) = "Salvezi $name în locațiile tale?"
    override val save = "Salvează"
    override val justView = "Doar vizualizează"
    override fun removeLocation(name: String) = "Șterge $name"
    override val moveUp = "Mută mai sus"
    override val moveDown = "Mută mai jos"
    override fun pageOf(index: Int, count: Int) = "Locația $index din $count"
    override val addLocation = "Adaugă locație"
    override val closeMenu = "Închide meniul"
    override val next24Hours = "Următoarele 24 de ore"
    override val next7Days = "Următoarele 7 zile"
    override val less = "Mai puțin"
    override val expandedState = "Extins"
    override val collapsedState = "Restrâns"
    override fun describeHour(time: String, condition: String, temperature: String, precipitation: String, wind: String) =
        "Ora $time, ${condition.lowercase()}, $temperature grade, șanse de precipitații $precipitation, vânt $wind"
    override fun describeDay(name: String, date: String, condition: String, max: String, min: String, precipitation: Int?) =
        "$name, $date, $condition, maxim $max, minim $min grade" +
            (precipitation?.let { ", șanse de precipitații $it%" } ?: "")
    override val maxWind = "Vânt maxim"
    override fun millimeters(mm: Double) = "%.1f mm".format(java.util.Locale.US, mm).replace('.', ',')
    override fun describeDayDetails(precipitation: Int, amount: String?, wind: String?, windName: String) =
        "Șanse de precipitații $precipitation%" + (amount?.let { ", $it" } ?: "") +
            (wind?.let { ", vânt de până la $it" + (if (windName.isNotEmpty()) " din $windName" else "") } ?: "")
    override val showDetails = "Arată detaliile"
    override val hideDetails = "Ascunde detaliile"

    override val demoTitle = "Mod demo"
    override val demoReset = "Resetează"
    override val demoTime = "Oră"
    override val demoTimeReal = "reală"
    override val demoTimeFixed = "fixă"
    override val demoMoment = "Moment"
    override val demoDate = "Dată"
    override val demoWeather = "Vreme"
    override fun demoMomentName(moment: DemoMoment) = when (moment) {
        DemoMoment.Auto -> "auto"
        DemoMoment.Dawn -> "răsărit"
        DemoMoment.Day -> "zi"
        DemoMoment.Dusk -> "apus"
        DemoMoment.Night -> "noapte"
    }

    override val searchHint = "Caută un oraș"
    override val myLocation = "Locația mea"
    override val noResults = "Niciun oraș găsit"
    override val searchFailed = "Căutarea nu a reușit. Verifică conexiunea."
    override val searchTooShort = "Scrie cel puțin o literă"
    override val back = "Înapoi"
    override val clear = "Șterge"

    override val weatherDataAttribution = "Date meteo: Open-Meteo.com"
    override val testAdTurnOn = "Pornește reclama (test)"
    override val testAdTurnOff = "Oprește reclama (test)"
    override val adPlaceholder = "Spațiu publicitar"
    override val adOnState = "reclamă pornită"
    override val adOffState = "reclamă oprită"

    override val widgetEmpty = "Atinge pentru a încărca vremea"
    override fun windHumidity(direction: String, wind: String, humidity: String) = "Vânt $direction $wind · Umiditate $humidity"
    override fun sunLineShort(sunrise: String, sunset: String, daylight: String) = "Răsărit $sunrise · Apus $sunset · $daylight"
    override fun describeWidget(place: String, temperature: String, condition: String, min: String, max: String) =
        "$place, $temperature grade, ${condition.lowercase()}, minim $min, maxim $max"
}
