package io.github.alfagideon.wifibooster.ota

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import java.io.File

/**
 * Установка APK «изнутри приложения» через PackageInstaller —
 * системный диалог подтверждения показывается, но скачивать и открывать
 * файл вручную пользователю не нужно.
 */
object OtaInstaller {

    const val ACTION_INSTALL_RESULT = "io.github.alfagideon.wifibooster.INSTALL_RESULT"

    fun install(context: Context, apk: File): Result<Unit> = runCatching {
        require(apk.exists()) { "Файл обновления не найден" }

        val intent = Intent(context, InstallResultReceiver::class.java).apply {
            action = ACTION_INSTALL_RESULT
        }
        val flags = if (Build.VERSION.SDK_INT >= 31) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pending = PendingIntent.getBroadcast(context, 0, intent, flags)

        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        ).apply {
            setAppPackageName(context.packageName)
        }

        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    input.copyTo(out, 64 * 1024)
                    session.fsync(out)
                }
            }
            session.commit(pending.intentSender)
        }
    }
}

/** Ловит результат установки, чтобы показать пользователю понятный итог. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        val prefs = context.getSharedPreferences("ota", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("last_install_status", status)
            .putString("last_install_message", message)
            .putLong("last_install_at", System.currentTimeMillis())
            .apply()
    }
}
