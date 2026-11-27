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
 * Reîmprospătare periodică (~1 h) a cache-ului, ca datele să fie proaspete la
 * deschidere (și, mai târziu, pentru widget). În fundal nu cere locația
 * (ar trebui permisiune de fundal): folosește ultima locație salvată.
 */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as OrbcastApp).container.repository
        val location = repository.savedLocation()
        val main = location?.let { repository.refresh(it).isSuccess } ?: true
        // Și locațiile salvate, ca paginile lor să fie proaspete la deschidere.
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
