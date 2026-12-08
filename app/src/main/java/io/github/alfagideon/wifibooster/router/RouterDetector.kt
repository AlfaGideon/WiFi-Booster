package io.github.alfagideon.wifibooster.router

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Определение модели роутера без root и без внешних сервисов.
 *
 * Что используем:
 *  1. Ответ админки: заголовок `Server`, `WWW-Authenticate` (realm), `<title>`, meta,
 *     пути к статике (`/luci-static/`, `/webfig/`, `tplinkwifi`, `miwifi` и т.п.).
 *  2. MAC-адрес шлюза из /proc/net/arp -> производитель по таблице OUI.
 *
 * Оба сигнала независимы: даже если админка прячет название, вендор по MAC обычно виден.
 */
object RouterDetector {

    private val http = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    data class Result(
        val host: String,
        val model: RouterModel?,
        val confidence: Int,
        val evidence: List<String>,
        val gatewayMac: String? = null
    )

    suspend fun detect(host: String): Result = withContext(Dispatchers.IO) {
        val evidence = mutableListOf<String>()
        val haystack = StringBuilder()
        var capturedCookie: String? = null

        // 1. HTTP-отпечаток
        runCatching {
            val req = Request.Builder()
                .url(AdminPanelDirectory.urlFor(host))
                .header("User-Agent", "Mozilla/5.0 (Android) WiFiBooster/1.0")
                .build()

            http.newCall(req).execute().use { resp ->
                evidence += "HTTP ${resp.code}"

                resp.header("Server")?.let {
                    evidence += "Server: $it"
                    haystack.append(' ').append(it)
                }
                resp.header("WWW-Authenticate")?.let {
                    evidence += "Auth: $it"
                    haystack.append(' ').append(it)
                }
                resp.header("Set-Cookie")?.let {
                    haystack.append(' ').append(it)
                    capturedCookie = it.substringBefore(';')
                }

                // Читаем только первые ~200 КБ, чтобы не тянуть прошивку целиком.
                resp.body?.byteStream()?.use { input ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0
                    while (total < 200_000) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        haystack.append(String(buf, 0, read, Charsets.UTF_8))
                        total += read
                    }
                }
            }
        }.onFailure { evidence += "HTTP ошибка: ${it.message}" }

        // 2. Второй проход: с cookie первого ответа часто открывается форма входа,
        //    в которой видно название модели и путь к статике.
        runCatching {
            val cookies = capturedCookie ?: return@runCatching
            val req = Request.Builder()
                .url(AdminPanelDirectory.urlFor(host))
                .header("Cookie", cookies)
                .header("User-Agent", "Mozilla/5.0 (Android) WiFiBooster/1.0")
                .build()
            http.newCall(req).execute().use { resp ->
                resp.body?.byteStream()?.use { input ->
                    val buf = ByteArray(32 * 1024)
                    var total = 0
                    while (total < 120_000) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        haystack.append(' ').append(String(buf, 0, read, Charsets.UTF_8))
                        total += read
                    }
                }
            }
        }

        // 3. MAC шлюза
        val mac = gatewayMac(host)
        if (mac != null) evidence += "MAC шлюза: $mac"

        val byHttp = RouterCatalog.detect(haystack.toString().lowercase())
        val byMac = RouterCatalog.vendorByMac(mac)

        val model = when {
            byHttp != null && byMac != null && byHttp.model.vendor.equals(byMac.vendor, true) ->
                byHttp.model to minOf(100, byHttp.confidence + 10)
            byHttp != null -> byHttp.model to byHttp.confidence
            byMac != null -> byMac to 45
            else -> null to 0
        }

        Result(
            host = host,
            model = model.first,
            confidence = model.second,
            evidence = evidence,
            gatewayMac = mac
        )
    }

    /** MAC-адрес шлюза из ARP-таблицы (на Android читается без root). */
    fun gatewayMac(host: String): String? = runCatching {
        val arp = File("/proc/net/arp")
        if (!arp.canRead()) return null

        arp.readLines().drop(1).firstOrNull { line ->
            line.split(Regex("\\s+")).firstOrNull() == host
        }?.split(Regex("\\s+"))?.getOrNull(3)
            ?.takeIf { it.matches(Regex("([0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}")) }
    }.getOrNull()
}
