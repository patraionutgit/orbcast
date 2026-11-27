package app.orbcast.weather.data

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adaugă `apikey=` la fiecare cerere Open-Meteo, DOAR dacă cheia e completată
 * (planul plătit). Pe planul gratuit cheia e goală și cererile rămân neschimbate.
 * Restul codului nu știe nimic de plan.
 */
class ApiKeyInterceptor(private val apiKey: String) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        return chain.proceed(request.newBuilder().url(withApiKey(request.url, apiKey)).build())
    }

    companion object {
        fun withApiKey(url: HttpUrl, apiKey: String): HttpUrl =
            if (apiKey.isBlank()) url else url.newBuilder().setQueryParameter("apikey", apiKey.trim()).build()
    }
}
