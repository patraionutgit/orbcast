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

/** A clock stopped at 0: the static frame used by default (previews, "reduce motion"). */
private val StoppedClock: FloatState = mutableFloatStateOf(0f)

/**
 * The time (in seconds) that drives all weather effects. Read only in the
 * draw phase (`time.floatValue` in Canvas), so a new frame redraws
 * without recomposition.
 */
val LocalEffectTime = staticCompositionLocalOf { StoppedClock }

/**
 * The shared effects clock (section 16):
 * - runs only while the app is visible (Lifecycle STARTED);
 * - stops at a static frame if "Remove animations" is on
 *   (Settings.Global.ANIMATOR_DURATION_SCALE == 0); the setting is re-read on
 *   every return to the app;
 * - doesn't run at all when [running] is false (clear sky: nothing to animate).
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

/** false when the user has chosen "Remove animations" in the accessibility settings. */
fun animationsEnabled(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
