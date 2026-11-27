package app.orbcast.weather.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import app.orbcast.weather.OrbcastApp
import java.util.concurrent.TimeUnit

/**
 * Periodic (~1 h) cache refresh, so the data is fresh on
 * open (and, later, for the widget). In the background it doesn't request the location
 * (that would need background permission): it uses the last saved location.
 */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as OrbcastApp).container.repository
        val location = repository.savedLocation()
        val main = location?.let { repository.refresh(it).isSuccess } ?: true
        // Also the saved locations, so their pages are fresh on open.
        repository.places.first().forEach { repository.refreshPlace(it.place) }
        return if (main) Result.success() else Result.retry()
    }

    companion object {
        private const val NAME = "forecast-refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(1, TimeUnit.HOURS)
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
