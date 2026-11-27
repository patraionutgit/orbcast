package app.orbcast.weather.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import app.orbcast.weather.OrbcastApp
import app.orbcast.weather.domain.Redraws
import app.orbcast.weather.domain.SunCalc
import java.time.Instant
import java.time.ZoneId

/**
 * The widget's offline redraws (section 21.3): an inexact alarm at the
 * next full hour or day-phase boundary (sunrise/sunset), computed by
 * [Redraws]. Requires no special permissions (no exact alarms).
 */
object WidgetUpdates {

    const val ACTION_TICK = "app.orbcast.weather.action.WIDGET_TICK"

    /** Redraws all widgets (each redraw also schedules the next one). */
    suspend fun refreshAll(context: Context) {
        OrbcastWidget().updateAll(context)
    }

    /** Schedules the next redraw; does nothing if there is no widget on screen. */
    suspend fun scheduleNext(context: Context) {
        val app = context.applicationContext
        val alarms = app.getSystemService(AlarmManager::class.java) ?: return
        val intent = PendingIntent.getBroadcast(
            app,
            0,
            Intent(app, WidgetTickReceiver::class.java).setAction(ACTION_TICK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (GlanceAppWidgetManager(app).getGlanceIds(OrbcastWidget::class.java).isEmpty()) {
            alarms.cancel(intent)
            return
        }
        val cached = (app as? OrbcastApp)?.container?.repository?.cached?.first()
        val zone = cached?.forecast?.zone ?: ZoneId.systemDefault()
        val next = Redraws.next(Instant.now(), zone) { date ->
            cached?.forecast?.sunFor(date) ?: SunCalc.sunTimes(date, 44.38, 26.17)
        }
        // A few seconds after the boundary, so the computed day phase is surely the new one.
        alarms.set(AlarmManager.RTC, next.toEpochMilli() + 5_000, intent)
    }
}

/**
 * Receives the redraw alarm and changes of time, time zone, date and phone
 * reboot, then redraws the widgets (local recalculation, no network).
 */
class WidgetTickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                WidgetUpdates.refreshAll(context)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
