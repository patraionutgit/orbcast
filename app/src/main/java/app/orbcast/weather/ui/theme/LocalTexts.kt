package app.orbcast.weather.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.domain.Texts

/** Texts in the app's current language (provided in MainActivity based on the configuration). */
val LocalTexts = staticCompositionLocalOf<Texts> { RoTexts }
