package io.github.alfagideon.wifibooster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alfagideon.wifibooster.BuildConfig
import io.github.alfagideon.wifibooster.data.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(store: SettingsStore, onOpenUpdates: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var autoUpdates by remember { mutableStateOf(true) }
    var gateway by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val s = store.settings.first()
        autoUpdates = s.autoCheckUpdates
        gateway = s.customGateway
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Настройки", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SectionCard(title = "Обновления") {
            OutlinedButton(onClick = onOpenUpdates, modifier = Modifier.fillMaxWidth()) {
                Text("Экран обновлений")
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Проверять при запуске")
                    Text("OTA-канал: ${BuildConfig.OTA_BASE_URL}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = autoUpdates, onCheckedChange = {
                    autoUpdates = it
                    scope.launch { store.setAutoUpdates(it) }
                })
            }
        }

        SectionCard(title = "Адрес роутера") {
            Text(
                "Обычно 192.168.0.1 или 192.168.1.1 — указан на наклейке роутера. " +
                    "Если оставить пустым, приложение само определит шлюз по Wi-Fi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = gateway,
                onValueChange = { gateway = it },
                label = { Text("Адрес шлюза (например, 192.168.0.1)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { scope.launch { store.setCustomGateway(gateway.trim()) } }) {
                Text("Сохранить")
            }
        }

        SectionCard(title = "О приложении") {
            Text("Версия ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            Text("Подпись: ${BuildConfig.SIGNING_CERT_SHA256.take(16)}…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Приложение не содержит рекламы и телеметрии. Все настройки хранятся только на устройстве.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
