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
 * Redesenările widget-ului fără rețea (secțiunea 21.3): o alarmă inexactă la
 * următoarea oră întreagă sau graniță de moment (răsărit/apus), calculată de
 * [Redraws]. Nu cere permisiuni speciale (fără alarme exacte).
 */
object WidgetUpdates {

    const val ACTION_TICK = "app.orbcast.weather.action.WIDGET_TICK"

    /** Redesenează toate widget-urile (fiecare redesenare programează și următoarea). */
    suspend fun refreshAll(context: Context) {
        OrbcastWidget().updateAll(context)
    }

    /** Programează următoarea redesenare; nu face nimic dacă nu e niciun widget pe ecran. */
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
        // Câteva secunde după graniță, ca momentul calculat să fie sigur cel nou.
        alarms.set(AlarmManager.RTC, next.toEpochMilli() + 5_000, intent)
    }
}

/**
 * Primește alarma de redesenare și schimbările de oră, fus orar, dată și repornirea
 * telefonului, apoi redesenează widget-urile (recalculare locală, fără rețea).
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
