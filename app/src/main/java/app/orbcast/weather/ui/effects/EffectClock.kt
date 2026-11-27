package app.orbcast.weather.ui.effects

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.isActive

/** Un ceas oprit la 0: cadrul static folosit implicit (preview-uri, „reduce motion”). */
private val StoppedClock: FloatState = mutableFloatStateOf(0f)

/**
 * Timpul (în secunde) după care se mișcă toate efectele meteo. Se citește doar
 * în faza de desen (`time.floatValue` în Canvas), ca un cadru nou să redeseneze
 * fără recompunere.
 */
val LocalEffectTime = staticCompositionLocalOf { StoppedClock }

/**
 * Ceasul comun al efectelor (secțiunea 16):
 * - merge doar cât timp aplicația e vizibilă (Lifecycle STARTED);
 * - se oprește la un cadru static dacă „Elimină animațiile” e activ
 *   (Settings.Global.ANIMATOR_DURATION_SCALE == 0); setarea se recitește la
 *   fiecare revenire în aplicație;
 * - nu rulează deloc când [running] e false (cer senin: nimic de animat).
 */
@Composable
fun rememberEffectClock(running: Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    LaunchedEffect(running, lifecycle) {
        if (!running) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (!animationsEnabled(context)) {
                time.floatValue = 0f
                return@repeatOnLifecycle
            }
            val base = time.floatValue
            val start = withFrameNanos { it }
            while (isActive) {
                withFrameNanos { now -> time.floatValue = base + (now - start) / 1_000_000_000f }
            }
        }
    }
    return time
}

/** false când utilizatorul a ales „Elimină animațiile” în setările de accesibilitate. */
fun animationsEnabled(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
