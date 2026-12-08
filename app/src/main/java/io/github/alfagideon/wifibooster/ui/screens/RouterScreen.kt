package io.github.alfagideon.wifibooster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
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
import io.github.alfagideon.wifibooster.data.SettingsStore
import io.github.alfagideon.wifibooster.router.AdminPanelDirectory
import io.github.alfagideon.wifibooster.router.RouterDetector
import io.github.alfagideon.wifibooster.router.SafeTuning
import io.github.alfagideon.wifibooster.router.TuningStep
import io.github.alfagideon.wifibooster.ui.BoosterViewModel
import io.github.alfagideon.wifibooster.wifi.ChannelAdvisor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun RouterScreen(
    vm: BoosterViewModel,
    store: SettingsStore,
    onOpenAdminPanel: () -> Unit
) {
    val conn = vm.connection.collectAsStateWithLifecycleCompat().value
    val scan = vm.scan.collectAsStateWithLifecycleCompat().value
    val scope = rememberCoroutineScope()

    var customGateway by remember { mutableStateOf("") }
    var savedNote by remember { mutableStateOf<String?>(null) }

    var detection by remember { mutableStateOf<RouterDetector.Result?>(null) }
    var detecting by remember { mutableStateOf(false) }

    suspend fun runDetection() {
        val host = conn.gateway ?: return
        detecting = true
        detection = RouterDetector.detect(host)
        detecting = false
    }

    LaunchedEffect(Unit) {
        customGateway = store.settings.first().customGateway
    }

    // Как только шлюз определён — сразу выясняем модель роутера.
    LaunchedEffect(conn.gateway) {
        if (conn.gateway != null) runDetection()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Админ-панель роутера", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text(
            "Открывается прямо в приложении — так же, как в браузере, но без переключения " +
                "между окнами. Адрес берётся из реального шлюза вашего Wi-Fi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        RouterDetectionCard(
            detection = detection,
            detecting = detecting,
            onDetect = { scope.launch { runDetection() } },
            onOpenAdmin = onOpenAdminPanel
        )

        Card {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Текущий шлюз", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)

                Text(
                    conn.gateway ?: "не определён",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (conn.localIp != null) {
                    Text("Мой IP: ${conn.localIp}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Button(onClick = onOpenAdminPanel, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Public, contentDescription = null,
                        modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Открыть админ-панель")
                }

                Text(
                    "Если 192.168.0.1 и 192.168.1.1 не подходят — приложение само переберёт " +
                        "типовые адреса и откроет тот, который ответил.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DefaultCredentialsSection()

        SectionCard(title = "Свой адрес шлюза") {
            OutlinedTextField(
                value = customGateway,
                onValueChange = {
                    customGateway = it
                    savedNote = null
                },
                label = { Text("Например 192.168.1.1") },
                supportingText = { Text("Посмотрите наклейку на роутере или в настройках Wi-Fi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    scope.launch {
                        store.setCustomGateway(customGateway.trim())
                        vm.refreshConnection()
                        savedNote = "Сохранено: ${AdminPanelDirectory.urlFor(customGateway)}"
                    }
                }) { Text("Сохранить") }

                OutlinedButton(onClick = {
                    customGateway = ""
                    scope.launch { store.setCustomGateway("") }
                    savedNote = "Используется адрес из Wi-Fi подключения"
                }) { Text("Сбросить") }
            }
            savedNote?.let {
                Text(it, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        }

        SectionCard(title = "Безопасная настройка, шаг за шагом") {
            val rec24 = scan.rec24
            val steps: List<TuningStep> = if (rec24 != null) {
                SafeTuning.plan(rec24.band, rec24.channel, rec24.widthMhz)
            } else {
                SafeTuning.plan(ChannelAdvisor.BAND_24, 6, 20)
            }
            steps.forEach { StepRow(it) }
            Spacer(Modifier.height(8.dp))
            Text(
                "Все изменения делаются в открытой админке роутера. Приложение не прошивает " +
                    "устройство и не отправляет команды сброса/перезагрузки.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionCard(title = "Правила, чтобы не сломать роутер") {
            Rule("Не обновляйте прошивку по Wi-Fi — только по кабелю и только с сайта производителя.")
            Rule("Перед изменениями сохраните экспорт настроек (Backup).")
            Rule("Меняйте по одному параметру и проверяйте связь.")
            Rule("Не отключайте DHCP и не меняйте подсеть, если не уверены.")
            Rule("Для VPN используйте штатный клиент роутера, если он есть.")
        }
    }
}

@Composable
private fun StepRow(step: TuningStep) {
    Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = when (step.risk) {
                TuningStep.Risk.NONE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                TuningStep.Risk.LOW -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                TuningStep.Risk.MEDIUM -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
            },
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                step.risk.name,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall
            )
        }
        Column {
            Text(step.title, fontWeight = FontWeight.Medium)
            Text(step.detail, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Rule(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Security, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}
