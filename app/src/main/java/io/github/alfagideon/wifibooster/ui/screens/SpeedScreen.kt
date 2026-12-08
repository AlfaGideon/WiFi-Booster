package io.github.alfagideon.wifibooster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alfagideon.wifibooster.ui.BoosterViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private data class SpeedResult(
    val downMbps: Double = 0.0,
    val latencyMs: Long? = null,
    val bytes: Long = 0,
    val seconds: Double = 0.0,
    val error: String? = null,
    val finished: Boolean = false
)

@Composable
fun SpeedScreen(vm: BoosterViewModel) {
    val conn = vm.connection.collectAsStateWithLifecycleCompat().value
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf(SpeedResult()) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Тест скорости", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Замер скорости канала напрямую (без внешних приложений). " +
                "Используется публичный CDN, поэтому результат зависит и от интернета, и от Wi-Fi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SectionCard(title = "Соединение") {
            Text(conn.ssid ?: "—", fontWeight = FontWeight.SemiBold)
            Text(
                "RSSI ${conn.rssi ?: "?"} dBm · PHY ${conn.linkSpeedMbps ?: "?"} Мбит/с",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (result.downMbps > 0) "%.1f".format(result.downMbps) else "—",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("Мбит/с (загрузка)", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)

                result.latencyMs?.let {
                    Text("Задержка: $it мс", style = MaterialTheme.typography.bodyMedium)
                }
                if (result.finished) {
                    Text(
                        "Скачано ${result.bytes / 1024 / 1024} МБ за %.1f с".format(result.seconds),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                result.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = !running,
                    onClick = {
                        running = true
                        result = SpeedResult()
                        scope.launch {
                            result = measure()
                            running = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (running) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Идёт замер…")
                    } else {
                        Text("Начать тест")
                    }
                }
            }
        }

        SectionCard(title = "Как читать результат") {
            Text(
                "Если скорость по Wi-Fi заметно ниже, чем по кабелю (или чем тариф): " +
                    "дело в канале, помехах или ширине канала. Перейдите на 5 ГГц, поставьте " +
                    "рекомендованный канал и повторите замер.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private suspend fun measure(): SpeedResult = withContext(Dispatchers.IO) {
    val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    try {
        // 1. Задержка: 3 HEAD-запроса
        val latencies = (1..3).mapNotNull {
            runCatching {
                val start = System.nanoTime()
                client.newCall(Request.Builder().url("https://speed.cloudflare.com/__down?bytes=1").head().build())
                    .execute().use { resp -> resp.isSuccessful }
                (System.nanoTime() - start) / 1_000_000
            }.getOrNull()
        }
        val latency = latencies.minOrNull()

        // 2. Скачиваем ~10 МБ и считаем скорость
        val url = "https://speed.cloudflare.com/__down?bytes=${10 * 1024 * 1024}"
        val start = System.nanoTime()
        var total = 0L
        client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext SpeedResult(error = "HTTP ${resp.code}")
            resp.body?.byteStream()?.use { input ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                }
            }
        }
        val seconds = (System.nanoTime() - start) / 1_000_000_000.0
        val mbps = if (seconds > 0) (total * 8.0) / seconds / 1_000_000.0 else 0.0
        SpeedResult(
            downMbps = mbps,
            latencyMs = latency,
            bytes = total,
            seconds = seconds,
            finished = true
        )
    } catch (e: Exception) {
        SpeedResult(error = "Не удалось выполнить замер: ${e.message}")
    }
}
