package ro.sfera.meteo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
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
import ro.sfera.meteo.data.AppSettings
import ro.sfera.meteo.data.CachedForecast
import ro.sfera.meteo.data.Coordinates
import ro.sfera.meteo.data.LocationProvider
import ro.sfera.meteo.data.Place
import ro.sfera.meteo.data.PlaceSearch
import ro.sfera.meteo.data.SavedLocation
import ro.sfera.meteo.data.WeatherRepository
import ro.sfera.meteo.data.distanceKmTo
import ro.sfera.meteo.domain.DemoSettings
import ro.sfera.meteo.domain.DemoTime
import ro.sfera.meteo.domain.SunCalc
import ro.sfera.meteo.domain.Texts
import ro.sfera.meteo.model.MainUiState
import ro.sfera.meteo.model.UiStateBuilder
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** Starea căutării de oraș. */
data class SearchState(
    val query: String = "",
    val results: List<Place> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
)

/**
 * Starea ecranului principal (MVVM + UDF). Combină:
 * - un ticker la fiecare minut (momentul zilei, razele, orele, fără request nou);
 * - modul demo;
 * - ultimele date din cache (afișate instant la pornire și offline);
 * - starea reîmprospătării (la deschidere, la revenire dacă datele sunt vechi, pull-to-refresh);
 * - limba dispozitivului.
 */
class WeatherViewModel(
    private val repository: WeatherRepository,
    private val location: LocationProvider,
    private val placeSearch: PlaceSearch,
    private val settings: AppSettings,
) : ViewModel() {

    /** Bannerul de reclamă de test (implicit OPRIT), păstrat în DataStore. */
    val testAdEnabled: StateFlow<Boolean> = settings.testAdEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun toggleTestAd() {
        viewModelScope.launch { settings.setTestAdEnabled(!testAdEnabled.value) }
    }

    private data class RefreshState(
        val isRefreshing: Boolean = false,
        val failed: Boolean = false,
    )

    private val _demo = MutableStateFlow(DemoSettings())
    val demo: StateFlow<DemoSettings> = _demo.asStateFlow()

    private val _texts = MutableStateFlow(Texts.forLocale(Locale.getDefault()))

    private val refreshState = MutableStateFlow(RefreshState())
    val isRefreshing: StateFlow<Boolean> = refreshState
        .map { it.isRefreshing }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _search = MutableStateFlow(SearchState())
    val search: StateFlow<SearchState> = _search.asStateFlow()

    /** Setat după ce UI-ul a aflat dacă avem permisiunea de locație (o singură dată per ViewModel). */
    var started: Boolean = false
        private set

    private var refreshJob: Job? = null
    private var searchJob: Job? = null

    private val minuteTicks = flow {
        while (true) {
            emit(Instant.now())
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    val state: StateFlow<MainUiState> =
        combine(minuteTicks, _demo, repository.cached, refreshState, _texts, ::build)
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = build(Instant.now(), DemoSettings(), null, RefreshState(isRefreshing = true), _texts.value),
            )

    fun updateDemo(transform: (DemoSettings) -> DemoSettings) = _demo.update(transform)

    /** Limba dispozitivului (sau cea aleasă pentru aplicație în setările Android). */
    fun setLocale(locale: Locale) {
        _texts.value = Texts.forLocale(locale)
    }

    /** Prima pornire: UI-ul a verificat sau a cerut permisiunea de locație. */
    fun start() {
        if (started) return
        started = true
        refresh()
    }

    /** Pull-to-refresh sau după ce s-a răspuns la cererea de permisiune. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        launchRefresh { runRefresh(ignorePinned = false) }
    }

    /** La revenirea în aplicație: reîmprospătează doar dacă datele au peste 30 de minute. */
    fun refreshIfStale() {
        if (!started) return
        viewModelScope.launch {
            val cached = repository.cached.first()
            if (cached == null || Duration.between(cached.fetchedAt, Instant.now()) > STALE_AFTER) refresh()
        }
    }

    // --- Căutarea de oraș ---

    /** Textul din căutare s-a schimbat: sugestii după o scurtă pauză de tastare. */
    fun onSearchQuery(query: String) {
        _search.update { it.copy(query = query, failed = false) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _search.update { it.copy(results = emptyList(), loading = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            _search.update { it.copy(loading = true) }
            try {
                val results = placeSearch.search(query, _texts.value.language, searchCountry())
                _search.update { it.copy(results = results, loading = false, failed = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _search.update { it.copy(results = emptyList(), loading = false, failed = true) }
            }
        }
    }

    /** Țara curentă pentru căutare, aflată o singură dată per ViewModel. */
    private var countryCode: String? = null

    /**
     * Țara în care se află utilizatorul: din locația GPS (reverse geocoding), altfel din
     * ultima locație salvată, apoi din regiunea telefonului.
     */
    private suspend fun searchCountry(): String? {
        countryCode?.let { return it }
        val coords = location.lastKnownLocation() ?: repository.savedLocation()?.coordinates
        val code = coords?.let { location.countryCode(it) }
            ?: Locale.getDefault().country.takeIf { it.length == 2 }
        return code?.uppercase().also { countryCode = it }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _search.value = SearchState()
    }

    /** Un oraș ales din sugestii: rămâne fixat (și după repornire) până la „Locația mea”. */
    fun selectPlace(place: Place) {
        clearSearch()
        launchRefresh { repository.refresh(SavedLocation(place.coordinates, place.name, pinned = true)).isSuccess }
    }

    /** Înapoi la locația telefonului. */
    fun useMyLocation() {
        clearSearch()
        launchRefresh { runRefresh(ignorePinned = true) }
    }

    private fun launchRefresh(block: suspend () -> Boolean) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            refreshState.update { it.copy(isRefreshing = true) }
            val ok = block()
            refreshState.value = RefreshState(isRefreshing = false, failed = !ok)
        }
    }

    private suspend fun runRefresh(ignorePinned: Boolean): Boolean {
        val saved = repository.savedLocation()
        // Oraș ales din căutare: rămâne până la „Locația mea”.
        if (saved != null && saved.pinned && !ignorePinned) return repository.refresh(saved).isSuccess
        val here = location.currentLocation()
        val target: SavedLocation = when {
            // Fără locație (permisiune refuzată / fără semnal): ultima salvată, apoi locația de test.
            here == null -> saved?.copy(pinned = false) ?: DEFAULT_LOCATION
            // Aproape de locația salvată: păstrăm numele, fără geocoding nou.
            saved != null && saved.name.isNotEmpty() && here.distanceKmTo(saved.coordinates) < 2.0 ->
                SavedLocation(here, saved.name)
            // Fără nume: UI-ul afișează „Locația curentă” în limba dispozitivului.
            else -> SavedLocation(here, location.placeName(here).orEmpty())
        }
        return repository.refresh(target).isSuccess
    }

    private fun build(
        now: Instant,
        demo: DemoSettings,
        cached: CachedForecast?,
        refresh: RefreshState,
        texts: Texts,
    ): MainUiState {
        if (cached == null) {
            // Încă nu avem date: cer, sferă și raze reale pentru locația implicită, cifre-schelet.
            val zone = ZoneId.systemDefault()
            val c = DEFAULT_LOCATION.coordinates
            val sunFor = { d: LocalDate -> SunCalc.sunTimes(d, c.latitude, c.longitude) }
            val local = DemoTime.resolve(demo, LocalDateTime.ofInstant(now, zone), zone, sunFor)
            return UiStateBuilder.placeholder(
                placeName = DEFAULT_LOCATION.name,
                sun = sunFor(local.toLocalDate()),
                zone = zone,
                now = local,
                message = if (refresh.failed) texts.loadFailed else texts.loadingWeather,
                texts = texts,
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
            refresh.failed -> texts.offlineUpdated(texts.ago(age))
            age > STALE_AFTER -> texts.updated(texts.ago(age))
            else -> null
        }
        return UiStateBuilder.build(
            forecast = forecast,
            placeName = cached.location.name.ifEmpty { texts.currentLocation },
            texts = texts,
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
        private const val SEARCH_DEBOUNCE_MS = 250L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as SferaApp).container
                WeatherViewModel(container.repository, container.location, container.placeSearch, container.settings)
            }
        }
    }
}
