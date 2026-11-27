package app.orbcast.weather

import android.Manifest
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.orbcast.weather.domain.Texts
import app.orbcast.weather.ui.MainScreen
import app.orbcast.weather.ui.WeatherViewModel
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The sky is always dark at the top: white icons in the system bars.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val location = (application as OrbcastApp).container.location

        setContent {
            // App language = device language (or the one chosen for the app in settings).
            val locale = LocalConfiguration.current.locales[0]
            val texts = remember(locale) { Texts.forLocale(locale) }

            OrbcastTheme {
                val vm: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)
                LaunchedEffect(locale) { vm.setLocale(locale) }

                // These stop on their own when the app isn't in the foreground (the ticker stops running).
                val state by vm.state.collectAsStateWithLifecycle()
                val demo by vm.demo.collectAsStateWithLifecycle()
                val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()
                val search by vm.search.collectAsStateWithLifecycle()
                val testAd by vm.testAdEnabled.collectAsStateWithLifecycle()
                val pages by vm.pages.collectAsStateWithLifecycle()
                val savedPlaces by vm.savedPlaces.collectAsStateWithLifecycle()

                // Approximate location: requested only once, on first launch; a denial doesn't
                // block the app (the last saved location is used) and we don't ask again.
                val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    vm.start()
                }
                // Requested explicitly from search ("My location"): if granted, we switch back to the phone's location.
                val myLocationPermission =
                    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                        if (granted) vm.useMyLocation()
                    }
                LaunchedEffect(Unit) {
                    if (!vm.started) {
                        val prefs = getPreferences(MODE_PRIVATE)
                        when {
                            location.hasPermission() -> vm.start()
                            prefs.getBoolean(KEY_LOCATION_ASKED, false) -> vm.start()
                            else -> {
                                prefs.edit().putBoolean(KEY_LOCATION_ASKED, true).apply()
                                permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        }
                    }
                }
                LifecycleResumeEffect(Unit) {
                    vm.refreshIfStale()
                    onPauseOrDispose { }
                }

                CompositionLocalProvider(LocalTexts provides texts) {
                    MainScreen(
                        state = state,
                        demo = demo,
                        onDemoChange = { new -> vm.updateDemo { new } },
                        isRefreshing = refreshing,
                        onRefresh = vm::refresh,
                        search = search,
                        onSearchQuery = vm::onSearchQuery,
                        onMyLocation = {
                            if (location.hasPermission()) vm.useMyLocation()
                            else myLocationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        onCloseSearch = vm::clearSearch,
                        testAdEnabled = testAd,
                        onToggleTestAd = vm::toggleTestAd,
                        pages = pages,
                        savedPlaces = savedPlaces,
                        onSavePlace = vm::savePlace,
                        onPreviewPlace = vm::previewPlace,
                        onRemovePlace = vm::removePlace,
                        onReorderPlaces = vm::reorderPlaces,
                    )
                }
            }
        }
    }

    private companion object {
        const val KEY_LOCATION_ASKED = "location_asked"
    }
}
