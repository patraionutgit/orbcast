package app.orbcast.weather.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import app.orbcast.weather.OrbcastApp
import app.orbcast.weather.data.AppSettings
import app.orbcast.weather.data.CachedForecast
import app.orbcast.weather.data.Coordinates
import app.orbcast.weather.data.LocationProvider
import app.orbcast.weather.data.Place
import app.orbcast.weather.data.PlaceSearch
import app.orbcast.weather.data.SavedLocation
import app.orbcast.weather.data.SavedPlace
import app.orbcast.weather.data.WeatherRepository
import app.orbcast.weather.data.distanceKmTo
import app.orbcast.weather.domain.DemoSettings
import app.orbcast.weather.domain.DemoTime
import app.orbcast.weather.domain.SunCalc
import app.orbcast.weather.domain.Texts
import app.orbcast.weather.model.MainUiState
import app.orbcast.weather.model.UiStateBuilder
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** What kind of page is in the main screen's swipe (section 20). */
enum class PageKind { MyLocation, Saved, Preview }

/** A swipe page: "My location", a saved location or one that is only being viewed. */
data class LocationPage(val key: String, val kind: PageKind, val state: MainUiState) {
    companion object {
        const val MY_LOCATION = "me"
        const val PREVIEW = "preview"
    }
}

/** City search state. */
data class SearchState(
    val query: String = "",
    val results: List<Place> = emptyList(),
    val loading: Boolean = false,
    val failed: Boolean = false,
)

/**
 * Main screen state (MVVM + UDF). Combines:
 * - a ticker every minute (time of day, rays, hours, no new request);
 * - demo mode;
 * - the latest cached data (shown instantly on launch and offline);
 * - the refresh state (on open, on return if the data is stale, pull-to-refresh);
 * - the device language.
 */
class WeatherViewModel(
    private val repository: WeatherRepository,
    private val location: LocationProvider,
    private val placeSearch: PlaceSearch,
    private val settings: AppSettings,
) : ViewModel() {

    /** The test ad banner (OFF by default), persisted in DataStore. */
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

    /** Set once the UI has found out whether we have location permission (only once per ViewModel). */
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

    /** The location only viewed from search (not saved), with its data once it arrives. */
    private data class Preview(val place: Place, val cached: CachedForecast? = null, val failed: Boolean = false)

    private val preview = MutableStateFlow<Preview?>(null)

    /** Saved locations whose last refresh failed. */
    private val placeFailures = MutableStateFlow<Set<String>>(emptySet())

    /** Saved locations, in drawer order. */
    val savedPlaces: StateFlow<List<SavedPlace>> = repository.places
        .map { list -> list.map { it.place } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val state: StateFlow<MainUiState> =
        combine(minuteTicks, _demo, repository.cached, refreshState, _texts, ::build)
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = build(Instant.now(), DemoSettings(), null, RefreshState(isRefreshing = true), _texts.value),
            )

    /** The swipe pages: "My location", then the saved locations, then the viewed one. */
    val pages: StateFlow<List<LocationPage>> =
        combine(
            state,
            combine(minuteTicks, _demo, repository.places, preview, combine(_texts, placeFailures, ::Pair)) {
                now, demo, places, shown, (texts, failures) ->
                val saved = places.map { (place, cached) ->
                    LocationPage(
                        key = place.id,
                        kind = PageKind.Saved,
                        state = buildPage(now, demo, cached, place.id in failures, texts, SavedLocation(place.coordinates, place.name)),
                    )
                }
                // A viewed location that has since been saved doesn't appear twice.
                val extra = shown?.takeIf { s -> places.none { it.place.id == SavedPlace.from(s.place).id } }?.let { s ->
                    LocationPage(
                        key = LocationPage.PREVIEW,
                        kind = PageKind.Preview,
                        state = buildPage(now, demo, s.cached, s.failed, texts, SavedLocation(s.place.coordinates, s.place.name)),
                    )
                }
                saved + listOfNotNull(extra)
            },
        ) { me, others -> listOf(LocationPage(LocationPage.MY_LOCATION, PageKind.MyLocation, me)) + others }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = listOf(LocationPage(LocationPage.MY_LOCATION, PageKind.MyLocation, state.value)),
            )

    fun updateDemo(transform: (DemoSettings) -> DemoSettings) = _demo.update(transform)

    /** The device language (or the one chosen for the app in the Android settings). */
    fun setLocale(locale: Locale) {
        _texts.value = Texts.forLocale(locale)
    }

    /** First start: the UI has checked or requested location permission. */
    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            // Old versions "pinned" the city chosen from search; now it becomes a saved location.
            repository.savedLocation()?.takeIf { it.pinned && it.name.isNotEmpty() }?.let {
                repository.addPlace(SavedPlace(it.name, it.coordinates.latitude, it.coordinates.longitude))
            }
            refresh()
        }
    }

    /** Pull-to-refresh, or after the permission request has been answered. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        launchRefresh {
            val ok = runRefresh()
            refreshPlaces(onlyStale = false)
            ok
        }
    }

    /** Refreshes the saved locations (in parallel); on failure the page shows "Offline · updated…". */
    private suspend fun refreshPlaces(onlyStale: Boolean) = coroutineScope {
        repository.places.first()
            .filter { !onlyStale || it.cached == null || Duration.between(it.cached.fetchedAt, Instant.now()) > STALE_AFTER }
            .map { entry -> async { refreshPlace(entry.place) } }
            .awaitAll()
    }

    private suspend fun refreshPlace(place: SavedPlace) {
        val ok = repository.refreshPlace(place).isSuccess
        placeFailures.update { if (ok) it - place.id else it + place.id }
    }

    /** On returning to the app: refreshes only if the data is older than 30 minutes. */
    fun refreshIfStale() {
        if (!started) return
        viewModelScope.launch {
            val cached = repository.cached.first()
            if (cached == null || Duration.between(cached.fetchedAt, Instant.now()) > STALE_AFTER) refresh()
            else refreshPlaces(onlyStale = true)
        }
    }

    // --- City search ---

    /** The search text changed: suggestions after a short typing pause. */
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

    /** The current country for search, determined only once per ViewModel. */
    private var countryCode: String? = null

    /**
     * The country the user is in: from the GPS location (reverse geocoding), otherwise from
     * the last saved location, then from the phone's region.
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

    // --- Saved locations (section 20) ---

    /** "Save" after search: the location goes to the end of the list and gets its own data. */
    fun savePlace(place: Place) {
        clearSearch()
        val saved = SavedPlace.from(place)
        preview.update { p -> p?.takeIf { SavedPlace.from(it.place).id != saved.id } }
        viewModelScope.launch {
            repository.addPlace(saved)
            refreshPlace(saved)
        }
    }

    /** "Just view": a temporary, unsaved page at the end. */
    fun previewPlace(place: Place) {
        clearSearch()
        preview.value = Preview(place)
        viewModelScope.launch {
            val result = repository.preview(place.coordinates, place.name)
            preview.update { p ->
                if (p?.place != place) p
                else Preview(place, result.getOrNull(), failed = result.isFailure)
            }
        }
    }

    fun removePlace(id: String) {
        viewModelScope.launch { repository.removePlace(id) }
    }

    fun reorderPlaces(ids: List<String>) {
        viewModelScope.launch { repository.reorderPlaces(ids) }
    }

    /** Back to the phone's location. */
    fun useMyLocation() {
        clearSearch()
        launchRefresh { runRefresh() }
    }

    private fun launchRefresh(block: suspend () -> Boolean) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            refreshState.update { it.copy(isRefreshing = true) }
            val ok = block()
            refreshState.value = RefreshState(isRefreshing = false, failed = !ok)
        }
    }

    /** "My location" (the first page): always from GPS. */
    private suspend fun runRefresh(): Boolean {
        val saved = repository.savedLocation()?.takeUnless { it.pinned }
        val here = location.currentLocation()
        val target: SavedLocation = when {
            // No location (permission denied / no signal): the last saved one, then the test location.
            here == null -> saved?.copy(pinned = false) ?: DEFAULT_LOCATION
            // Close to the saved location: keep the name, no new geocoding.
            saved != null && saved.name.isNotEmpty() && here.distanceKmTo(saved.coordinates) < 2.0 ->
                SavedLocation(here, saved.name)
            // No name: the UI shows "Current location" in the device language.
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
    ): MainUiState = buildPage(now, demo, cached, refresh.failed, texts, DEFAULT_LOCATION)

    /**
     * One page: the sky, orb and rays based on the location's sunrise/sunset and time zone.
     * No data yet: real sky and rays for [fallback], skeleton numbers.
     */
    private fun buildPage(
        now: Instant,
        demo: DemoSettings,
        cached: CachedForecast?,
        failed: Boolean,
        texts: Texts,
        fallback: SavedLocation,
    ): MainUiState {
        if (cached == null) {
            val zone = ZoneId.systemDefault()
            val c = fallback.coordinates
            val sunFor = { d: LocalDate -> SunCalc.sunTimes(d, c.latitude, c.longitude) }
            val local = DemoTime.resolve(demo, LocalDateTime.ofInstant(now, zone), zone, sunFor)
            return UiStateBuilder.placeholder(
                placeName = fallback.name,
                sun = sunFor(local.toLocalDate()),
                zone = zone,
                now = local,
                message = if (failed) texts.loadFailed else texts.loadingWeather,
                texts = texts,
            )
        }

        val forecast = cached.forecast
        val zone = forecast.zone
        val realNow = LocalDateTime.ofInstant(now, zone)
        val sceneNow = DemoTime.resolve(demo, realNow, zone, forecast::sunFor)
        // Data is always taken from today; only the time comes from demo (another date has no forecast).
        val dataNow = realNow.toLocalDate().atTime(sceneNow.toLocalTime())
        val age = Duration.between(cached.fetchedAt, now)
        val status = when {
            failed -> texts.offlineUpdated(texts.ago(age))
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
        /** The test location from the spec, used until the first real location. */
        val DEFAULT_LOCATION = SavedLocation(Coordinates(44.38, 26.17), "Popești-Leordeni")
        private val STALE_AFTER: Duration = Duration.ofMinutes(30)
        private const val SEARCH_DEBOUNCE_MS = 250L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as OrbcastApp).container
                WeatherViewModel(container.repository, container.location, container.placeSearch, container.settings)
            }
        }
    }
}
