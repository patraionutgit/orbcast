package ro.sfera.meteo

import android.app.Application
import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.create
import ro.sfera.meteo.data.ApiKeyInterceptor
import ro.sfera.meteo.data.AppSettings
import ro.sfera.meteo.data.ForecastCache
import ro.sfera.meteo.data.GeocodingApi
import ro.sfera.meteo.data.PlaceSearch
import ro.sfera.meteo.data.SavedPlaces
import ro.sfera.meteo.data.LocationProvider
import ro.sfera.meteo.data.OpenMeteoApi
import ro.sfera.meteo.data.RefreshWorker
import ro.sfera.meteo.data.WeatherRepository
import ro.sfera.meteo.widget.WidgetUpdates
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

    // Adresele și cheia Open-Meteo vin dintr-un singur loc: local.properties → BuildConfig.
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(ApiKeyInterceptor(BuildConfig.WEATHER_API_KEY))
        .build()

    private val api: OpenMeteoApi = Retrofit.Builder()
        .baseUrl(BuildConfig.WEATHER_BASE_URL)
        .client(http)
        .build()
        .create()

    private val geocoding: GeocodingApi = Retrofit.Builder()
        .baseUrl(BuildConfig.WEATHER_GEOCODING_URL)
        .client(http)
        .build()
        .create()

    private val appContext = context.applicationContext

    // După fiecare reîmprospătare (din aplicație sau din RefreshWorker), widget-ul se redesenează.
    val repository = WeatherRepository(
        api = api,
        cache = ForecastCache(context),
        saved = SavedPlaces(context),
        onUpdated = { WidgetUpdates.refreshAll(appContext) },
    )
    val location = LocationProvider(context)
    val settings = AppSettings(context)

    /** Lista de orașe mari inclusă în aplicație, citită o singură dată, la prima căutare. */
    private val bundledCities by lazy {
        appContext.assets.open("cities.json").bufferedReader().use { PlaceSearch.parseBundled(it.readText()) }
    }
    val placeSearch = PlaceSearch(geocoding) { bundledCities }
}
