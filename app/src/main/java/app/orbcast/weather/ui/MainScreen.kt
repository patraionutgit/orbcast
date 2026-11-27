package app.orbcast.weather.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import app.orbcast.weather.BuildConfig
import app.orbcast.weather.data.Place
import app.orbcast.weather.data.SavedPlace
import app.orbcast.weather.domain.DemoSettings
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.model.MainUiState
import app.orbcast.weather.model.MockWeather
import app.orbcast.weather.ui.components.CitySearchDialog
import app.orbcast.weather.ui.components.ConfirmDialog
import app.orbcast.weather.ui.components.LocationsDrawer
import app.orbcast.weather.ui.components.DailyCard
import app.orbcast.weather.ui.components.DemoSheet
import app.orbcast.weather.ui.components.Header
import app.orbcast.weather.ui.components.HourlyCard
import app.orbcast.weather.ui.components.LocalBackdrop
import app.orbcast.weather.ui.components.OrbSection
import app.orbcast.weather.ui.components.SkyBackground
import app.orbcast.weather.ui.components.TestAdBanner
import app.orbcast.weather.ui.components.TestAdBannerHeight
import app.orbcast.weather.ui.components.TestAdToggle
import app.orbcast.weather.ui.components.orbStyle
import app.orbcast.weather.ui.effects.LocalEffectTime
import app.orbcast.weather.ui.effects.ScreenWeatherEffects
import app.orbcast.weather.ui.effects.rememberEffectClock
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastTheme

/**
 * Ecranul principal (secțiunea 4): fundal fix (cer + efecte) și, peste el,
 * conținutul scrollabil: antet, sferă, rezumat, 8 ore, 7 zile.
 *
 * Locațiile salvate (secțiunea 20): butonul de meniu deschide sertarul „Locațiile mele”
 * (75% din lățime); swipe dreapta → stânga trece de la „Locația mea” la locațiile
 * salvate, fiecare cu cerul, sfera și razele ei.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    modifier: Modifier = Modifier,
    demo: DemoSettings = DemoSettings(),
    onDemoChange: (DemoSettings) -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    search: SearchState = SearchState(),
    onSearchQuery: (String) -> Unit = {},
    onMyLocation: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    testAdEnabled: Boolean = false,
    onToggleTestAd: () -> Unit = {},
    /** Toate paginile; null = doar [state] (preview-uri și teste). */
    pages: List<LocationPage>? = null,
    savedPlaces: List<SavedPlace> = emptyList(),
    onSavePlace: (Place) -> Unit = {},
    onPreviewPlace: (Place) -> Unit = {},
    onRemovePlace: (String) -> Unit = {},
    onReorderPlaces: (List<String>) -> Unit = {},
    initialDrawerOpen: Boolean = false,
) {
    val allPages = pages ?: listOf(LocationPage(LocationPage.MY_LOCATION, PageKind.MyLocation, state))
    val texts = LocalTexts.current
    val scope = rememberCoroutineScope()
    var showDemo by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    /** Rezultatul ales din căutare, cât timp se întreabă dacă se salvează. */
    var placeToConfirm by remember { mutableStateOf<Place?>(null) }
    /** Pagina la care trebuie să ajungem după ce apare în listă (ex. o locație abia salvată). */
    var pendingKey by remember { mutableStateOf<String?>(null) }

    val pagerState = rememberPagerState { allPages.size }
    val drawerState = rememberDrawerState(if (initialDrawerOpen) DrawerValue.Open else DrawerValue.Closed)
    val currentKey = allPages.getOrNull(pagerState.currentPage)?.key ?: LocationPage.MY_LOCATION

    LaunchedEffect(pendingKey, allPages) {
        val key = pendingKey ?: return@LaunchedEffect
        val index = allPages.indexOfFirst { it.key == key }
        if (index >= 0) {
            pagerState.animateScrollToPage(index)
            pendingKey = null
        }
    }

    if (showDemo) {
        DemoSheet(settings = demo, onChange = onDemoChange, onDismiss = { showDemo = false })
    }
    if (showSearch) {
        CitySearchDialog(
            state = search,
            onQueryChange = onSearchQuery,
            onSelect = { place ->
                showSearch = false
                val id = SavedPlace.from(place).id
                if (allPages.any { it.key == id }) {
                    // Deja salvată: mergem direct la pagina ei.
                    onCloseSearch()
                    pendingKey = id
                } else {
                    placeToConfirm = place
                }
            },
            onMyLocation = {
                showSearch = false
                onMyLocation()
                pendingKey = LocationPage.MY_LOCATION
            },
            onDismiss = {
                showSearch = false
                onCloseSearch()
            },
        )
    }
    placeToConfirm?.let { place ->
        ConfirmDialog(
            question = texts.saveLocationQuestion(place.name),
            confirmLabel = texts.save,
            dismissLabel = texts.justView,
            onConfirm = {
                placeToConfirm = null
                onSavePlace(place)
                pendingKey = SavedPlace.from(place).id
            },
            onDismissButton = {
                placeToConfirm = null
                onPreviewPlace(place)
                pendingKey = LocationPage.PREVIEW
            },
            onDismissRequest = {
                placeToConfirm = null
                onCloseSearch()
            },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Deschis doar din butonul de meniu; glisarea închide (nu se bate cu swipe-ul între pagini).
        gesturesEnabled = drawerState.isOpen,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        drawerContent = {
            LocationsDrawer(
                myLocationName = allPages.first().state.location,
                places = savedPlaces,
                currentKey = currentKey,
                myLocationKey = LocationPage.MY_LOCATION,
                onSelect = { key ->
                    scope.launch { drawerState.close() }
                    pendingKey = key
                },
                onRemove = onRemovePlace,
                onReorder = onReorderPlaces,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .widthIn(max = 420.dp)
                    .semantics { paneTitle = texts.myLocations },
            )
        },
        modifier = modifier,
    ) {
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                key = { allPages.getOrNull(it)?.key ?: it },
                modifier = Modifier.fillMaxSize(),
            ) { index ->
                val page = allPages.getOrNull(index) ?: return@HorizontalPager
                LocationPageContent(
                    state = page.state,
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    onMenu = { scope.launch { drawerState.open() } },
                    onLongPressTitle = { showDemo = true },
                    onSearch = { showSearch = true },
                    testAdEnabled = testAdEnabled,
                    onToggleTestAd = onToggleTestAd,
                    pageCount = allPages.size,
                    pageIndex = index,
                )
            }
            // Banda de reclamă: fixă jos, doar când e pornită (implicit OPRITĂ).
            if (testAdEnabled) TestAdBanner(Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** O pagină din swipe: cerul, efectele și conținutul unei locații. */
@Composable
private fun LocationPageContent(
    state: MainUiState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onMenu: () -> Unit,
    onLongPressTitle: () -> Unit,
    onSearch: () -> Unit,
    testAdEnabled: Boolean,
    onToggleTestAd: () -> Unit,
    pageCount: Int,
    pageIndex: Int,
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // Un singur ceas pentru toate efectele paginii; la cer senin nu e nimic de animat.
    val effectTime = rememberEffectClock(running = state.category != WeatherCategory.Clear)
    // Ce se vede estompat prin carduri: cerul + efectele, desenate din nou la mărimea ecranului.
    val backdrop: (@Composable () -> Unit)? = if (state.category == WeatherCategory.Clear) {
        null
    } else {
        {
            Box(Modifier.fillMaxSize()) {
                SkyBackground(state.phase, Modifier.fillMaxSize())
                ScreenWeatherEffects(state.category, state.phase.isNight, Modifier.fillMaxSize())
            }
        }
    }
    CompositionLocalProvider(LocalEffectTime provides effectTime, LocalBackdrop provides backdrop) {
        MainContent(
            state = state,
            scroll = scroll,
            modifier = Modifier,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onMenu = onMenu,
            onLongPressTitle = onLongPressTitle,
            onSearch = onSearch,
            testAdEnabled = testAdEnabled,
            onToggleTestAd = onToggleTestAd,
            pageCount = pageCount,
            pageIndex = pageIndex,
        ) { y -> scope.launch { scroll.animateScrollTo(y) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainContent(
    state: MainUiState,
    scroll: ScrollState,
    modifier: Modifier,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onMenu: () -> Unit,
    onLongPressTitle: () -> Unit,
    onSearch: () -> Unit,
    testAdEnabled: Boolean,
    onToggleTestAd: () -> Unit,
    pageCount: Int,
    pageIndex: Int,
    scrollTo: (Int) -> Unit,
) {
    var hourlyCardY by remember { mutableFloatStateOf(0f) }
    val pullState = rememberPullToRefreshState()
    // Scheletul discret de până la primele date: cardurile pulsează ușor.
    val skeletonAlpha = if (state.isPlaceholder) {
        val pulse = rememberInfiniteTransition(label = "skeleton")
        pulse.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.8f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "skeleton-alpha",
        ).value
    } else {
        1f
    }

    Box(modifier.fillMaxSize()) {
        SkyBackground(state.phase, Modifier.fillMaxSize())
        ScreenWeatherEffects(state.category, state.phase.isNight, Modifier.fillMaxSize())

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = pullState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = isRefreshing,
                    containerColor = Color(0xFF1E2A5A),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Pe tablete și în landscape conținutul nu se întinde pe toată lățimea.
                Column(Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()) {
                    Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                    Header(
                        location = state.location,
                        sun = state.sun,
                        onMenu = onMenu,
                        onSearch = onSearch,
                        onLongPressTitle = onLongPressTitle,
                        pageCount = pageCount,
                        pageIndex = pageIndex,
                    )
                    OrbSection(
                        current = state.current,
                        rays = state.rays,
                        style = orbStyle(state.orbStyle),
                        category = state.category,
                    )
                    // Ținta de atingere a rezumatului are 48 dp; spațiile din jur compensează,
                    // ca textul să stea unde e în design (8 deasupra, 14 dedesubt).
                    Spacer(Modifier.height(2.dp))
                    SummaryLink(
                        text = state.summary,
                        onClick = { scrollTo(hourlyCardY.toInt()) },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp),
                    )
                    // „Actualizat acum X min”: doar când datele sunt vechi sau actualizarea a eșuat.
                    state.status?.let { status ->
                        Text(
                            text = status,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 2.dp)
                                .alpha(0.85f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    HourlyCard(
                        hours = state.hours,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .alpha(skeletonAlpha)
                            .onGloballyPositioned { hourlyCardY = it.positionInParent().y },
                    )
                    Spacer(Modifier.height(16.dp))
                    DailyCard(
                        summary = state.daysSummary,
                        days = state.days,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .alpha(skeletonAlpha),
                    )
                    // Atribuirea cerută de licența CC BY 4.0 a datelor Open-Meteo (secțiunea 3).
                    // Atribuirea Open-Meteo și, în versiunea de test, butonul pentru reclama de test.
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WeatherDataAttribution()
                        if (BuildConfig.DEBUG) TestAdToggle(testAdEnabled, onToggleTestAd)
                    }
                    Spacer(Modifier.height(12.dp))
                    // Loc pentru banda de reclamă, ca ultimul rând să nu fie acoperit (doar când e pornită).
                    if (testAdEnabled) Spacer(Modifier.height(TestAdBannerHeight))
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                }
            }
        }
    }
}

/** Adresa sursei datelor, deschisă de rândul de atribuire. */
private const val OPEN_METEO_URL = "https://open-meteo.com"

/**
 * „Date meteo: Open-Meteo.com”: rând mic și discret (12 sp, opacitate 0,7) sub
 * cardul de 14 zile; la atingere deschide open-meteo.com în browser.
 */
@Composable
private fun WeatherDataAttribution(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { runCatching { uriHandler.openUri(OPEN_METEO_URL) } }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = LocalTexts.current.weatherDataAttribution,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.alpha(0.7f),
        )
    }
}

/** Lățimea maximă a conținutului (cardurile nu se întind pe toată tableta). */
private val MaxContentWidth = 560.dp

/**
 * Rândul-rezumat: 17/600, centrat, subliniat la 4 dp sub linia de bază,
 * apăsabil (țintă minimă 48 dp). Dacă nu încape (font mărit, ecran îngust),
 * trece pe două rânduri, cu sublinierea sub fiecare.
 */
@Composable
private fun SummaryLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout = it },
            modifier = Modifier
                .padding(vertical = 4.dp)
                .drawBehind {
                    val l = layout ?: return@drawBehind
                    val stroke = 1.2.dp.toPx()
                    for (line in 0 until l.lineCount) {
                        val y = l.getLineBaseline(line) + 4.dp.toPx()
                        drawLine(Color.White, Offset(l.getLineLeft(line), y), Offset(l.getLineRight(line), y), strokeWidth = stroke)
                    }
                },
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun MainScreenPreview() {
    OrbcastTheme { MainScreen(MockWeather.reference) }
}

@Preview(widthDp = 390, heightDp = 1860, showBackground = true)
@Composable
private fun MainScreenFullPreview() {
    OrbcastTheme { MainScreen(MockWeather.reference, Modifier.fillMaxWidth()) }
}
