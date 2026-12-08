package io.github.alfagideon.wifibooster.ota

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class OtaViewModel(app: Application) : AndroidViewModel(app) {

    private val client = OtaClient(app)

    private val _state = MutableStateFlow<OtaState>(OtaState.Idle)
    val state: StateFlow<OtaState> = _state.asStateFlow()

    val currentVersion: String = client.currentVersionName()

    /** true, если системе разрешено ставить APK из этого приложения. */
    fun canInstallPackages(): Boolean {
        if (android.os.Build.VERSION.SDK_INT < 26) return true
        return getApplication<Application>().packageManager.canRequestPackageInstalls()
    }

    init {
        // OTA «по воздуху»: проверяем при каждом запуске, без действий пользователя.
        check()
    }

    fun check() {
        if (_state.value is OtaState.Downloading) return
        viewModelScope.launch {
            _state.value = OtaState.Checking
            val result = client.checkForUpdate()
            // При авто-проверке не пугаем пользователя сетевой ошибкой.
            _state.value = when (result) {
                is OtaState.Error -> OtaState.Idle
                else -> result
            }
        }
    }

    fun checkManually() {
        if (_state.value is OtaState.Downloading) return
        viewModelScope.launch {
            _state.value = OtaState.Checking
            _state.value = client.checkForUpdate()
        }
    }

    /**
     * Скачивает и проверяет обновление, но НЕ устанавливает: установку
     * пользователь подтверждает диалогом (Android всё равно показывает свой).
     */
    fun fetch(manifest: UpdateManifest) {
        if (_state.value is OtaState.Downloading) return
        viewModelScope.launch {
            try {
                _state.value = OtaState.Downloading(0, 0, manifest.sizeBytes)
                val apk = client.download(manifest) { done, total ->
                    val pct = if (total > 0) ((done * 100) / total).toInt() else 0
                    _state.value = OtaState.Downloading(pct, done, total)
                }

                val signatureOk = withContext(Dispatchers.IO) { client.verifySignature(apk) }
                if (!signatureOk) {
                    apk.delete()
                    _state.value = OtaState.Error(
                        "Подпись APK не совпадает с установленным приложением — обновление отклонено."
                    )
                    return@launch
                }

                _state.value = OtaState.ReadyToInstall(manifest, apk.absolutePath)
            } catch (e: Exception) {
                _state.value = OtaState.Error(e.message ?: "Ошибка загрузки обновления")
            }
        }
    }

    /** Запускает системный установщик для уже проверенного APK. */
    fun installNow(apkPath: String) {
        OtaInstaller.install(getApplication(), File(apkPath)).onFailure {
            _state.value = OtaState.Error("Не удалось запустить установку: ${it.message}")
        }
    }

    fun dismissError() {
        if (_state.value is OtaState.Error) _state.value = OtaState.Idle
    }
}
