package app.orbcast.weather.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.domain.Texts

/** Textele în limba curentă a aplicației (furnizate în MainActivity după configurație). */
val LocalTexts = staticCompositionLocalOf<Texts> { RoTexts }
