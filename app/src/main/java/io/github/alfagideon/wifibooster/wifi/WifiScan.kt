package io.github.alfagideon.wifibooster.wifi

import android.content.Context
import android.net.wifi.WifiManager
import io.github.alfagideon.wifibooster.wifi.ChannelAdvisor.Neighbor

/**
 * Сканирование эфира через WifiManager.
 * Android 9+ ограничивает частоту сканов и требует разрешение на геолокацию —
 * поэтому все ошибки обрабатываем мягко и показываем подсказку в UI.
 */
object WifiScan {

    data class ScanResult(
        val neighbors: List<Neighbor>,
        val error: String? = null
    )

    fun scan(context: Context): ScanResult {
        val wm = context.applicationContext.getSystemService(WifiManager::class.java)
            ?: return ScanResult(emptyList(), "Wi-Fi недоступен на этом устройстве")

        if (!wm.isWifiEnabled) {
            return ScanResult(emptyList(), "Wi-Fi выключен — включите его, чтобы просканировать эфир")
        }

        @Suppress("DEPRECATION")
        val results = runCatching { wm.scanResults }.getOrElse {
            return ScanResult(emptyList(), "Нет доступа к результатам сканирования (нужно разрешение на геолокацию)")
        }

        if (results.isEmpty()) {
            return ScanResult(emptyList(), "Пока нет данных сканирования — нажмите «Сканировать» ещё раз")
        }

        // Свою сеть тоже оставляем: она занимает канал, и её нужно учитывать при выборе.
        val neighbors = results.mapNotNull { r ->
            val freq = r.frequency
            if (ChannelAdvisor.bandOf(freq) == null) return@mapNotNull null
            Neighbor(
                ssid = r.SSID.orEmpty().ifBlank { "(скрытая сеть)" },
                bssid = r.BSSID.orEmpty(),
                frequencyMhz = freq,
                rssiDbm = r.level
            )
        }

        return ScanResult(neighbors)
    }
}
