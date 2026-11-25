package ro.sfera.meteo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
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
        setContent {
            SferaTheme {
                val vm: WeatherViewModel = viewModel()
                // Se oprește singur când aplicația nu e în prim-plan (ticker-ul nu mai rulează).
                val state by vm.state.collectAsStateWithLifecycle()
                val demo by vm.demo.collectAsStateWithLifecycle()
                MainScreen(
                    state = state,
                    demo = demo,
                    onDemoChange = { new -> vm.updateDemo { new } },
                )
            }
        }
    }
}
