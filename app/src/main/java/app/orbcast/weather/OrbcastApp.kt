package app.orbcast.weather

import android.app.Application
import android.content.Context
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.create
import app.orbcast.weather.data.ApiKeyInterceptor
import app.orbcast.weather.data.AppSettings
import app.orbcast.weather.data.ForecastCache
import app.orbcast.weather.data.GeocodingApi
import app.orbcast.weather.data.PlaceSearch
import app.orbcast.weather.data.SavedPlaces
import app.orbcast.weather.data.LocationProvider
import app.orbcast.weather.data.OpenMeteoApi
import app.orbcast.weather.data.RefreshWorker
import app.orbcast.weather.data.WeatherRepository
import app.orbcast.weather.widget.WidgetUpdates
import java.util.concurrent.TimeUnit

class OrbcastApp : Application() {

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
