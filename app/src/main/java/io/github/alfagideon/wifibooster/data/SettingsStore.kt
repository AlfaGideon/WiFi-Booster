package io.github.alfagideon.wifibooster.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wifi_booster_settings")

data class AppSettings(
    val autoCheckUpdates: Boolean = true,
    val customGateway: String = "",
    val routerKind: String = "UNKNOWN",
    val channelsInMbps: Boolean = true
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val AUTO_UPDATES = booleanPreferencesKey("auto_updates")
        val GATEWAY = stringPreferencesKey("custom_gateway")
        val ROUTER = stringPreferencesKey("router_kind")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            autoCheckUpdates = p[Keys.AUTO_UPDATES] ?: true,
            customGateway = p[Keys.GATEWAY] ?: "",
            routerKind = p[Keys.ROUTER] ?: "UNKNOWN"
        )
    }

    suspend fun setAutoUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_UPDATES] = enabled }
    }

    suspend fun setCustomGateway(gateway: String) {
        context.dataStore.edit { it[Keys.GATEWAY] = gateway }
    }

    suspend fun setRouterKind(kind: String) {
        context.dataStore.edit { it[Keys.ROUTER] = kind }
    }
}
