package ro.sfera.meteo.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import ro.sfera.meteo.domain.RoTexts
import ro.sfera.meteo.domain.Texts

/** Textele în limba curentă a aplicației (furnizate în MainActivity după configurație). */
val LocalTexts = staticCompositionLocalOf<Texts> { RoTexts }
