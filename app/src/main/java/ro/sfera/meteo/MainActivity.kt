package ro.sfera.meteo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ro.sfera.meteo.model.MockWeather
import ro.sfera.meteo.ui.MainScreen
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
                // Etapa 1: date de exemplu, fără rețea.
                MainScreen(MockWeather.state)
            }
        }
    }
}
