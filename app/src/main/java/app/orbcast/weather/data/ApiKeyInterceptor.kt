package app.orbcast.weather.data

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds `apikey=` to every Open-Meteo request, ONLY if the key is set
 * (paid plan). On the free plan the key is empty and requests stay unchanged.
 * The rest of the code knows nothing about the plan.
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
