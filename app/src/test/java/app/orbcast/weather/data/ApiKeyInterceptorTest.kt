package app.orbcast.weather.data

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiKeyInterceptorTest {

    private val url = "https://api.open-meteo.com/v1/forecast?latitude=44.38&longitude=26.17".toHttpUrl()

    /** Free plan: an empty key is not added, the request stays unchanged. */
    @Test fun emptyKeyLeavesUrlUnchanged() {
        assertEquals(url, ApiKeyInterceptor.withApiKey(url, ""))
        assertEquals(url, ApiKeyInterceptor.withApiKey(url, "   "))
        assertNull(ApiKeyInterceptor.withApiKey(url, "").queryParameter("apikey"))
    }

    /** Paid plan: `apikey=` is appended to the query, the other parameters stay. */
    @Test fun keyIsAppended() {
        val withKey = ApiKeyInterceptor.withApiKey(url, " MY_KEY ")
        assertEquals("MY_KEY", withKey.queryParameter("apikey"))
        assertEquals("44.38", withKey.queryParameter("latitude"))
    }

    /** No duplicates if the request already has a key. */
    @Test fun existingKeyIsReplaced() {
        val withKey = ApiKeyInterceptor.withApiKey(url.newBuilder().addQueryParameter("apikey", "old").build(), "new")
        assertEquals(listOf("new"), withKey.queryParameterValues("apikey"))
    }
}
