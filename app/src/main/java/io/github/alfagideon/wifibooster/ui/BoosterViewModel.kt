package io.github.alfagideon.wifibooster.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.alfagideon.wifibooster.router.RouterDiscovery
import io.github.alfagideon.wifibooster.wifi.ChannelAdvisor
import io.github.alfagideon.wifibooster.wifi.WifiScan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ConnectionInfo(
    val ssid: String? = null,
    val gateway: String? = null,
    val localIp: String? = null,
    val rssi: Int? = null,
    val linkSpeedMbps: Int? = null
) {
    val signalQuality: Int?
        get() = rssi?.let { ((it + 100) * 2).coerceIn(0, 100) }
}

data class ScanUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val neighbors: List<ChannelAdvisor.Neighbor> = emptyList(),
    val rec24: ChannelAdvisor.Recommendation? = null,
    val rec5: ChannelAdvisor.Recommendation? = null
)

class BoosterViewModel(app: Application) : AndroidViewModel(app) {

    private val _connection = MutableStateFlow(ConnectionInfo())
    val connection: StateFlow<ConnectionInfo> = _connection.asStateFlow()

    private val _scan = MutableStateFlow(ScanUiState())
    val scan: StateFlow<ScanUiState> = _scan.asStateFlow()

    fun refreshConnection() {
        val ctx = getApplication<Application>()
        _connection.value = ConnectionInfo(
            ssid = RouterDiscovery.currentSsid(ctx),
            gateway = RouterDiscovery.currentGateway(ctx)?.host,
            localIp = RouterDiscovery.currentGateway(ctx)?.localIp,
            rssi = RouterDiscovery.currentRssi(ctx),
            linkSpeedMbps = RouterDiscovery.currentLinkSpeedMbps(ctx)
        )
    }

    fun scanAir() {
        if (_scan.value.loading) return
        viewModelScope.launch {
            _scan.value = _scan.value.copy(loading = true, error = null)
            val result = withContext(Dispatchers.IO) { WifiScan.scan(getApplication()) }
            if (result.error != null) {
                _scan.value = _scan.value.copy(loading = false, error = result.error)
                return@launch
            }
                        _scan.value = ScanUiState(
                loading = false,
                neighbors = result.neighbors,
                rec24 = ChannelAdvisor.recommend(ChannelAdvisor.BAND_24, result.neighbors),
                rec5 = ChannelAdvisor.recommend(ChannelAdvisor.BAND_5, result.neighbors)
            )
        }
    }
}
