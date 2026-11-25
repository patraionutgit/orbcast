package ro.sfera.meteo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ro.sfera.meteo.SferaApp
import ro.sfera.meteo.data.CachedForecast
import ro.sfera.meteo.data.Coordinates
import ro.sfera.meteo.data.LocationProvider
import ro.sfera.meteo.data.SavedLocation
import ro.sfera.meteo.data.WeatherRepository
import ro.sfera.meteo.data.distanceKmTo
import ro.sfera.meteo.domain.DemoSettings
import ro.sfera.meteo.domain.DemoTime
import ro.sfera.meteo.domain.RoFormat
import ro.sfera.meteo.domain.SunCalc
import ro.sfera.meteo.model.MainUiState
import ro.sfera.meteo.model.UiStateBuilder
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Starea ecranului principal (MVVM + UDF). Combină:
 * - un ticker la fiecare minut (momentul zilei, razele, orele, fără request nou);
 * - modul demo;
 * - ultimele date din cache (afișate instant la pornire și offline);
 * - starea reîmprospătării (la deschidere, la revenire dacă datele sunt vechi, pull-to-refresh).
 */
class WeatherViewModel(
    private val repository: WeatherRepository,
    private val location: LocationProvider,
) : ViewModel() {

    private data class RefreshState(
        val isRefreshing: Boolean = false,
        val failed: Boolean = false,
    )

    private val _demo = MutableStateFlow(DemoSettings())
    val demo: StateFlow<DemoSettings> = _demo.asStateFlow()

    private val refreshState = MutableStateFlow(RefreshState())
    val isRefreshing: StateFlow<Boolean> = refreshState
        .map { it.isRefreshing }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Setat după ce UI-ul a aflat dacă avem permisiunea de locație (o singură dată per ViewModel). */
    var started: Boolean = false
        private set

    private val minuteTicks = flow {
        while (true) {
            emit(Instant.now())
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val state: StateFlow<MainUiState> =
        combine(minuteTicks, _demo, repository.cached, refreshState, ::build)
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = build(Instant.now(), DemoSettings(), null, RefreshState(isRefreshing = true)),
            )

    fun updateDemo(transform: (DemoSettings) -> DemoSettings) = _demo.update(transform)

    /** Prima pornire: UI-ul a verificat sau a cerut permisiunea de locație. */
    fun start() {
        if (started) return
        started = true
        refresh()
    }

    /** Pull-to-refresh sau după ce s-a răspuns la cererea de permisiune. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            refreshState.update { it.copy(isRefreshing = true) }
            val ok = runRefresh()
            refreshState.value = RefreshState(isRefreshing = false, failed = !ok)
        }
    }

    private var refreshJob: Job? = null

    /** La revenirea în aplicație: reîmprospătează doar dacă datele au peste 30 de minute. */
    fun refreshIfStale() {
        if (!started) return
        viewModelScope.launch {
            val cached = repository.cached.first()
            if (cached == null || Duration.between(cached.fetchedAt, Instant.now()) > STALE_AFTER) refresh()
        }
    }

    private suspend fun runRefresh(): Boolean {
        val saved = repository.savedLocation()
        val here = location.currentLocation()
        val target: SavedLocation = when {
            // Fără locație (permisiune refuzată / fără semnal): ultima salvată, apoi locația de test.
            here == null -> saved ?: DEFAULT_LOCATION
            // Aproape de locația salvată: păstrăm numele, fără geocoding nou.
            saved != null && saved.name.isNotEmpty() && here.distanceKmTo(saved.coordinates) < 2.0 ->
                SavedLocation(here, saved.name)
            else -> SavedLocation(here, location.placeName(here) ?: "Locația curentă")
        }
        return repository.refresh(target).isSuccess
    }

    private fun build(now: Instant, demo: DemoSettings, cached: CachedForecast?, refresh: RefreshState): MainUiState {
        if (cached == null) {
            // Încă nu avem date: cer, sferă și raze reale pentru locația implicită, cifre-schelet.
            val zone = ZoneId.systemDefault()
            val c = DEFAULT_LOCATION.coordinates
            val sunFor = { d: java.time.LocalDate -> SunCalc.sunTimes(d, c.latitude, c.longitude) }
            val local = DemoTime.resolve(demo, LocalDateTime.ofInstant(now, zone), zone, sunFor)
            return UiStateBuilder.placeholder(
                placeName = DEFAULT_LOCATION.name,
                sun = sunFor(local.toLocalDate()),
                zone = zone,
                now = local,
                message = if (refresh.failed) {
                    "Nu am putut încărca vremea. Trage în jos ca să reîncerci."
                } else {
                    "Se încarcă vremea…"
                },
            )
        }

        val forecast = cached.forecast
        val zone = forecast.zone
        val realNow = LocalDateTime.ofInstant(now, zone)
        val sceneNow = DemoTime.resolve(demo, realNow, zone, forecast::sunFor)
        // Datele se aleg mereu de azi; din demo se ia doar ora (o altă dată nu are prognoză).
        val dataNow = realNow.toLocalDate().atTime(sceneNow.toLocalTime())
        val age = Duration.between(cached.fetchedAt, now)
        val status = when {
            refresh.failed -> "Fără conexiune · actualizat ${RoFormat.ago(age)}"
            age > STALE_AFTER -> "Actualizat ${RoFormat.ago(age)}"
            else -> null
        }
        return UiStateBuilder.build(
            forecast = forecast,
            placeName = cached.location.name.ifEmpty { "Locația curentă" },
            dataNow = dataNow,
            sceneNow = sceneNow,
            weatherCodeOverride = demo.weatherCode,
            status = status,
        )
    }

    companion object {
        /** Locația de test din specificație, folosită până la prima locație reală. */
        val DEFAULT_LOCATION = SavedLocation(Coordinates(44.38, 26.17), "Popești-Leordeni")
        private val STALE_AFTER: Duration = Duration.ofMinutes(30)

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SferaApp).container
                WeatherViewModel(container.repository, container.location)
            }
        }
    }
}
