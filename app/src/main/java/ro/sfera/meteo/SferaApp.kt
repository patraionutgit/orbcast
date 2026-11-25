package ro.sfera.meteo

import android.app.Application
import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.create
import ro.sfera.meteo.data.ForecastCache
import ro.sfera.meteo.data.LocationProvider
import ro.sfera.meteo.data.OpenMeteoApi
import ro.sfera.meteo.data.RefreshWorker
import ro.sfera.meteo.data.WeatherRepository
import java.util.concurrent.TimeUnit

class SferaApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        RefreshWorker.schedule(this)
    }
}

/** Dependențele aplicației, construite manual (fără framework de DI). */
class AppContainer(context: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val api: OpenMeteoApi = Retrofit.Builder()
        .baseUrl(OpenMeteoApi.BASE_URL)
        .client(http)
        .build()
        .create()

    val repository = WeatherRepository(api, ForecastCache(context))
    val location = LocationProvider(context)
}
