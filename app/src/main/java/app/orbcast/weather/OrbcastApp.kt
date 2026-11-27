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

/** App dependencies, built by hand (no DI framework). */
class AppContainer(context: Context) {

    // The Open-Meteo URLs and key come from a single place: local.properties → BuildConfig.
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

    // After every refresh (from the app or from RefreshWorker), the widget is redrawn.
    val repository = WeatherRepository(
        api = api,
        cache = ForecastCache(context),
        saved = SavedPlaces(context),
        onUpdated = { WidgetUpdates.refreshAll(appContext) },
    )
    val location = LocationProvider(context)
    val settings = AppSettings(context)

    /** The list of major cities bundled with the app, read only once, on the first search. */
    private val bundledCities by lazy {
        appContext.assets.open("cities.json").bufferedReader().use { PlaceSearch.parseBundled(it.readText()) }
    }
    val placeSearch = PlaceSearch(geocoding) { bundledCities }
}
