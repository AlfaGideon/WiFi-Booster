package io.github.alfagideon.wifibooster.router

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.wifi.WifiManager
import java.net.Inet4Address

/** Определяет шлюз (адрес роутера) и локальный IP текущего Wi-Fi подключения. */
object RouterDiscovery {

    data class Gateway(val host: String, val localIp: String?)

    fun currentGateway(context: Context): Gateway? {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
        val network = cm.activeNetwork ?: return null
        val lp: LinkProperties = cm.getLinkProperties(network) ?: return null

        val gateway = lp.routes
            .firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress

        val local = lp.linkAddresses
            .firstOrNull { it.address is Inet4Address }
            ?.address?.hostAddress

        return gateway?.let { Gateway(it, local) }
    }

    fun currentSsid(context: Context): String? {
        val wm = context.applicationContext.getSystemService(WifiManager::class.java) ?: return null
        val info = wm.connectionInfo ?: return null
        val ssid = info.ssid?.trim('"') ?: return null
        return ssid.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
    }

    fun currentRssi(context: Context): Int? {
        val wm = context.applicationContext.getSystemService(WifiManager::class.java) ?: return null
        val rssi = wm.connectionInfo?.rssi ?: return null
        return rssi.takeIf { it in -127..0 }
    }

    fun currentLinkSpeedMbps(context: Context): Int? {
        val wm = context.applicationContext.getSystemService(WifiManager::class.java) ?: return null
        val speed = wm.connectionInfo?.linkSpeed ?: return null
        return speed.takeIf { it > 0 }
    }
}
