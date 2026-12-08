package io.github.alfagideon.wifibooster.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alfagideon.wifibooster.router.RouterKind
import io.github.alfagideon.wifibooster.router.VpnGuide
import io.github.alfagideon.wifibooster.router.VpnOption

@Composable
fun VpnScreen() {
    var kind by remember { mutableStateOf(RouterKind.UNKNOWN) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("VPN через роутер", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text(
            "Цель: VPN работает на роутере, а не на телефоне — тогда его получают все устройства " +
                "в сети, и не нужно ставить приложения. Выберите свой роутер:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRowCompat {
            RouterKind.entries.forEach { k ->
                FilterChip(
                    selected = kind == k,
                    onClick = { kind = k },
                    label = { Text(k.title) }
                )
            }
        }

        VpnGuide.options(kind).forEach { OptionCard(it) }

        SectionCard(title = "Честно о ограничениях") {
            Text(
                "Включить VPN «одной кнопкой» на любом роутере невозможно: у большинства " +
                    "прошивок нет API для этого. Чтобы не сломать систему, приложение ведёт по " +
                    "штатным настройкам. Если роутер не умеет VPN-клиент — самый безопасный путь " +
                    "отдельный мини-роутер, основной при этом не трогаем вообще.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun OptionCard(option: VpnOption) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(option.title, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(
                    onClick = {},
                    label = { Text(option.routerSupport) }
                )
            }
            option.steps.forEachIndexed { i, s ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${i + 1}.", color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall)
                    Text(s, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("Риск: " + option.risk, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowCompat(content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}
