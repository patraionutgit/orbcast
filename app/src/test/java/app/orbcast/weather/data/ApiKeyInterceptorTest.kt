package app.orbcast.weather.data

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiKeyInterceptorTest {

    private val url = "https://api.open-meteo.com/v1/forecast?latitude=44.38&longitude=26.17".toHttpUrl()

    /** Planul gratuit: cheia goală nu se adaugă, cererea rămâne neschimbată. */
    @Test fun emptyKeyLeavesUrlUnchanged() {
        assertEquals(url, ApiKeyInterceptor.withApiKey(url, ""))
        assertEquals(url, ApiKeyInterceptor.withApiKey(url, "   "))
        assertNull(ApiKeyInterceptor.withApiKey(url, "").queryParameter("apikey"))
    }

    /** Planul plătit: `apikey=` se adaugă la query, restul parametrilor rămân. */
    @Test fun keyIsAppended() {
        val withKey = ApiKeyInterceptor.withApiKey(url, " CHEIA_MEA ")
        assertEquals("CHEIA_MEA", withKey.queryParameter("apikey"))
        assertEquals("44.38", withKey.queryParameter("latitude"))
    }

    /** Fără dubluri dacă cererea are deja o cheie. */
    @Test fun existingKeyIsReplaced() {
        val withKey = ApiKeyInterceptor.withApiKey(url.newBuilder().addQueryParameter("apikey", "veche").build(), "noua")
        assertEquals(listOf("noua"), withKey.queryParameterValues("apikey"))
    }
}
