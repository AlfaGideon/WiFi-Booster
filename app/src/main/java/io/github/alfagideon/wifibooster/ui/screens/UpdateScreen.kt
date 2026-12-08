package io.github.alfagideon.wifibooster.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alfagideon.wifibooster.ota.OtaState
import io.github.alfagideon.wifibooster.ota.OtaViewModel

@Composable
fun UpdateScreen(vm: OtaViewModel) {
    val ctx = LocalContext.current
    val state = vm.state.collectAsStateWithLifecycleCompat().value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Обновление по воздуху", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text(
            "Приложение само проверяет обновления на своём канале и устанавливает их " +
                "внутри себя — без перехода по сторонним ссылкам и без ручного скачивания APK.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SectionCard(title = "Версия") {
            Text("Установлено: ${vm.currentVersion}", fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { vm.checkManually() }) { Text("Проверить обновления") }
        }

        when (val s = state) {
            is OtaState.Idle -> SectionCard(title = "Статус") {
                Text("Проверка выполняется автоматически при запуске.",
                    style = MaterialTheme.typography.bodySmall)
            }

            is OtaState.Checking -> Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Проверяем обновления…")
            }

            is OtaState.UpToDate -> SectionCard(title = "Обновлений нет") {
                Text("У вас последняя версия (${s.currentVersion}).",
                    style = MaterialTheme.typography.bodySmall)
            }

            is OtaState.Available -> SectionCard(title = "Доступна версия ${s.manifest.versionName}") {
                if (s.manifest.changelog.isNotEmpty()) {
                    s.manifest.changelog.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    "Размер: %.1f МБ · SHA-256 проверяется перед установкой".format(
                        s.manifest.sizeBytes / 1024.0 / 1024.0
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.fetch(s.manifest) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Скачать и установить")
                }
            }

            is OtaState.Downloading -> SectionCard(title = "Загрузка обновления") {
                LinearProgressIndicator(
                    progress = s.progress / 100f,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text("${s.progress}%  ·  ${s.bytes / 1024 / 1024} / ${s.total / 1024 / 1024} МБ",
                    style = MaterialTheme.typography.bodySmall)
            }

            is OtaState.ReadyToInstall -> SectionCard(title = "Обновление проверено") {
                Text(
                    "SHA-256 и подпись совпадают. Нажмите кнопку — откроется системный установщик.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.installNow(s.apkPath) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Установить обновление") }
            }

            is OtaState.Error -> SectionCard(title = "Ошибка") {
                Text(s.message, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { vm.dismissError() }) { Text("Закрыть") }
            }
        }

        SectionCard(title = "Если установка не запускается") {
            Text(
                "Android требует разрешение «Установка неизвестных приложений» для WiFi Booster. " +
                    "Откройте настройки и включите его — после обновления разрешение можно выключить.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = android.net.Uri.parse("package:${ctx.packageName}")
                }
                runCatching { ctx.startActivity(intent) }
            }) { Text("Открыть разрешение") }
        }
    }
}
