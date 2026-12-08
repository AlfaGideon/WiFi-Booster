package io.github.alfagideon.wifibooster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alfagideon.wifibooster.ui.BoosterViewModel
import io.github.alfagideon.wifibooster.ui.ConnectionInfo
import io.github.alfagideon.wifibooster.wifi.ChannelAdvisor

@Composable
fun HomeScreen(
    vm: BoosterViewModel,
    onOpenRouter: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val connState = vm.connection.collectAsStateWithLifecycleCompat()
    val conn = connState.value
    val scan = vm.scan.collectAsStateWithLifecycleCompat().value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("WiFi Booster", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(
            "Диагностика эфира, подбор канала и управление роутером",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ConnectionCard(conn, onOpenRouter)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile(
                icon = Icons.Default.Speed,
                title = "Тест скорости",
                subtitle = "Проверить реальную скорость",
                modifier = Modifier.weight(1f),
                onClick = onOpenSpeed
            )
            ActionTile(
                icon = Icons.Default.Wifi,
                title = "VPN через роутер",
                subtitle = "Пошаговый гид",
                modifier = Modifier.weight(1f),
                onClick = onOpenVpn
            )
        }

        SectionCard(title = "Рекомендации каналов") {
            if (scan.rec24 == null) {
                Text(
                    "Нажмите «Сканировать эфир», чтобы увидеть загруженность каналов и получить рекомендации.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ChannelRow(scan.rec24!!)
                Spacer(Modifier.height(8.dp))
                ChannelRow(scan.rec5!!)
            }
            if (scan.error != null) {
                Spacer(Modifier.height(8.dp))
                Text(scan.error!!, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.scanAir() }, enabled = !scan.loading) {
                    if (scan.loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text("Сканировать эфир")
                }
                OutlinedButton(onClick = { onOpenSettings() }) { Text("Настройки") }
            }
        }

        SectionCard(title = "Что реально даёт ускорение") {
            Bullet("Свободный канал и правильная ширина — самый заметный прирост стабильности.")
            Bullet("5 ГГц для тяжёлых устройств: скорость в 2–3 раза выше, чем на 2.4 ГГц.")
            Bullet("Отключение legacy 802.11b/g освобождает эфирное время.")
            Bullet("Приложение не меняет тариф и не «разгоняет» скорость сверх возможностей провайдера.")
        }
    }
}

@Composable
private fun ConnectionCard(conn: ConnectionInfo, onOpenRouter: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Текущее подключение", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(conn.ssid ?: "Не подключено к Wi-Fi", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)

            conn.signalQuality?.let { q ->
                LinearProgressIndicator(
                    progress = q / 100f,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Сигнал: $q%  •  ${conn.rssi} dBm  •  ${conn.linkSpeedMbps ?: "?"} Мбит/с",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow("Шлюз (роутер)", conn.gateway ?: "не определён")
            InfoRow("Мой IP", conn.localIp ?: "не определён")

            Spacer(Modifier.height(4.dp))
            Button(onClick = onOpenRouter, modifier = Modifier.fillMaxWidth()) {
                Text("Открыть админ-панель роутера")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ChannelRow(rec: ChannelAdvisor.Recommendation) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Badge(rec.band)
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Канал ${rec.channel} · ${rec.widthMhz} МГц", fontWeight = FontWeight.SemiBold)
            Text(rec.explanation, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (rec.alternatives.isNotEmpty()) {
                Text("Запасные: " + rec.alternatives.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Badge(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp), onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
