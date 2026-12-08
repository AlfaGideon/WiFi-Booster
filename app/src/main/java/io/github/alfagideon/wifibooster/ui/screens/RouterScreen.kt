package io.github.alfagideon.wifibooster.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alfagideon.wifibooster.router.AdminPanelDirectory
import io.github.alfagideon.wifibooster.router.AdminEndpoint
import io.github.alfagideon.wifibooster.router.TuningStep
import io.github.alfagideon.wifibooster.ui.BoosterViewModel
import io.github.alfagideon.wifibooster.wifi.ChannelAdvisor

@Composable
fun RouterScreen(vm: BoosterViewModel) {
    val ctx = LocalContext.current
    val conn = vm.connection.collectAsStateWithLifecycleCompat().value
    val scan = vm.scan.collectAsStateWithLifecycleCompat().value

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
            "Приложение открывает тот же веб-интерфейс, что и браузер, только удобнее: " +
                "с сохранением адреса шлюза и подсказками, что менять безопасно.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SectionCard(title = "Точки входа") {
            AdminPanelDirectory.candidates(conn.gateway).forEach { ep ->
                EndpointRow(ep) {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ep.url)))
                }
            }
        }

        SectionCard(title = "Безопасная настройка, шаг за шагом") {
            val rec24 = scan.rec24
            val steps = if (rec24 != null) {
                io.github.alfagideon.wifibooster.router.SafeTuning.plan(
                    rec24.band, rec24.channel, rec24.widthMhz
                )
            } else {
                io.github.alfagideon.wifibooster.router.SafeTuning.plan(
                    ChannelAdvisor.BAND_24, 6, 20
                )
            }
            steps.forEach { StepRow(it) }
            Spacer(Modifier.height(8.dp))
            Text(
                "Все изменения делаются в родной админке роутера. Приложение не прошивает " +
                    "устройство и не отправляет команды сброса/перезагрузки.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionCard(title = "Правила, чтобы не сломать роутер") {
            Rule("Не обновляйте прошивку по Wi-Fi — только по кабелю, и только с сайта производителя.")
            Rule("Перед любыми изменениями сохраните экспорт настроек (Backup).")
            Rule("Меняйте по одному параметру и проверяйте связь.")
            Rule("Не отключайте DHCP и не меняйте подсеть, если не уверены — можно потерять доступ к админке.")
            Rule("Для VPN используйте штатный клиент роутера, если он есть.")
        }
    }
}

@Composable
private fun EndpointRow(ep: AdminEndpoint, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(ep.kind.title, fontWeight = FontWeight.Medium) },
        supportingContent = {
            Text(ep.url + " · " + ep.kind.hint, style = MaterialTheme.typography.bodySmall)
        },
        trailingContent = {
            IconButton(onClick = onClick) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Открыть")
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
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
