package app.orbcast.weather.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** App preferences, kept across restarts. */
class AppSettings(context: Context) {

    private val store = context.applicationContext.settingsStore

    /** The test ad banner (test build only); OFF by default. */
    val testAdEnabled: Flow<Boolean> = store.data.map { it[TEST_AD] ?: false }

    suspend fun setTestAdEnabled(enabled: Boolean) {
        store.edit { it[TEST_AD] = enabled }
    }

    private companion object {
        val TEST_AD = booleanPreferencesKey("test_ad_enabled")
    }
}
