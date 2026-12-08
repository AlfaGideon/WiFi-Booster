package io.github.alfagideon.wifibooster.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alfagideon.wifibooster.router.RouterCatalog
import io.github.alfagideon.wifibooster.router.RouterDetector
import io.github.alfagideon.wifibooster.router.RouterModel

/** Карточка «какой у меня роутер» + базовые логины и пароли свёрнутым списком. */
@Composable
fun RouterDetectionCard(
    detection: RouterDetector.Result?,
    detecting: Boolean,
    onDetect: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    Card {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Ваш роутер", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

            when {
                detecting -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Определяем модель…", style = MaterialTheme.typography.bodySmall)
                }

                detection?.model != null -> {
                    Text(
                        detection.model.vendor,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(detection.model.model, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    when {
                                        detection.confidence >= 75 -> "уверенность: высокая"
                                        detection.confidence >= 45 -> "уверенность: средняя"
                                        else -> "уверенность: низкая"
                                    }
                                )
                            }
                        )
                        if (detection.gatewayMac != null) {
                            AssistChip(onClick = {}, label = { Text(detection.gatewayMac) })
                        }
                    }

                    if (detection.evidence.isNotEmpty()) {
                        Text(
                            detection.evidence.take(3).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text("Логин по умолчанию: ${detection.model.defaultLogin}",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Пароль по умолчанию: ${detection.model.defaultPassword}",
                        style = MaterialTheme.typography.bodySmall)
                    if (detection.model.note.isNotBlank()) {
                        Text(detection.model.note, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenAdmin) { Text("Открыть админку") }
                        OutlinedButton(onClick = onDetect) { Text("Определить снова") }
                    }
                }

                else -> {
                    Text("Модель не определена", fontWeight = FontWeight.Medium)
                    Text(
                        "Не удалось прочитать название из админки. Укажите адрес роутера вручную " +
                            "или найдите свой роутер в списке ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onDetect) { Text("Определить модель") }
                        OutlinedButton(onClick = onOpenAdmin) { Text("Открыть админку") }
                    }
                }
            }
        }
    }
}

/**
 * Свёрнутый справочник заводских логинов и паролей.
 * Свёрнут по умолчанию; внутри — аккордеон по производителям.
 */
@Composable
fun DefaultCredentialsSection() {
    var expanded by remember { mutableStateOf(false) }
    var openVendor by remember { mutableStateOf<String?>(null) }

    Card {
        Column(Modifier.padding(18.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Базовые логины и пароли", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Заводские значения по производителям — по умолчанию свёрнуто",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(Modifier.padding(top = 10.dp)) {
                    RouterCatalog.grouped().forEach { (vendor, items) ->
                        VendorRow(
                            vendor = vendor,
                            models = items,
                            isOpen = openVendor == vendor,
                            onToggle = { openVendor = if (openVendor == vendor) null else vendor }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Пароль действует, только если его не меняли. Если не подходит — " +
                            "смотрите наклейку на корпусе роутера или делайте сброс кнопкой Reset " +
                            "(удерживать 10 секунд при включённом питании).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun VendorRow(
    vendor: String,
    models: List<RouterModel>,
    isOpen: Boolean,
    onToggle: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(vendor, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("${models.size}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(
                if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = isOpen) {
            Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                models.forEach { model ->
                    Column {
                        Text(model.model, style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("логин: ${model.defaultLogin}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace)
                            Text("пароль: ${model.defaultPassword}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace)
                        }
                        if (model.note.isNotBlank()) {
                            Text(model.note, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
