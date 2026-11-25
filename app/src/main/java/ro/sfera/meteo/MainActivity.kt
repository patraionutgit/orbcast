package ro.sfera.meteo

import android.Manifest
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ro.sfera.meteo.ui.MainScreen
import ro.sfera.meteo.ui.WeatherViewModel
import ro.sfera.meteo.ui.theme.SferaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Cerul e mereu închis la culoare sus: iconițe albe în barele de sistem.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val location = (application as SferaApp).container.location

        setContent {
            SferaTheme {
                val vm: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)
                // Se opresc singure când aplicația nu e în prim-plan (ticker-ul nu mai rulează).
                val state by vm.state.collectAsStateWithLifecycle()
                val demo by vm.demo.collectAsStateWithLifecycle()
                val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()

                // Locația aproximativă: cerută o singură dată, la prima pornire; refuzul nu
                // blochează aplicația (se folosește ultima locație salvată) și nu mai insistăm.
                val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    vm.start()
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

                MainScreen(
                    state = state,
                    demo = demo,
                    onDemoChange = { new -> vm.updateDemo { new } },
                    isRefreshing = refreshing,
                    onRefresh = vm::refresh,
                )
            }
        }
    }

    private companion object {
        const val KEY_LOCATION_ASKED = "location_asked"
    }
}
