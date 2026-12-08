package io.github.alfagideon.wifibooster.ota

import android.content.Context
import android.content.pm.PackageManager
import io.github.alfagideon.wifibooster.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Клиент OTA-обновлений.
 *
 * Схема полностью автономна и не зависит от сторонних сервисов:
 *   1. Манифест лежит на GitHub Pages ЭТОГО ЖЕ репозитория: [BuildConfig.OTA_BASE_URL]/ota/manifest.json
 *   2. APK лежит на GitHub Pages (или в Releases) того же репозитория.
 *   3. Перед установкой обязательно проверяется SHA-256 файла и подпись APK
 *      (тем же сертификатом, что и текущая установленная версия).
 */
class OtaClient(private val context: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.MINUTES)
        .followRedirects(true)
        .build()

    /**
     * Каналы обновлений в порядке приоритета. Все — инфраструктура этого же
     * репозитория: GitHub Pages и GitHub Releases. Сторонних сервисов нет.
     */
    private val manifestUrls: List<String> = listOf(
        "${BuildConfig.OTA_BASE_URL.trimEnd('/')}/ota/manifest.json",
        "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest/download/manifest.json"
    )

    fun currentVersionCode(): Long = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode
        else @Suppress("DEPRECATION") info.versionCode.toLong()
    }.getOrDefault(0L)

    fun currentVersionName(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    }.getOrDefault("?")

    suspend fun checkForUpdate(): OtaState = withContext(Dispatchers.IO) {
        var lastError: String? = null

        for (url in manifestUrls) {
            val manifest = try {
                fetchManifest(url)
            } catch (e: Exception) {
                lastError = e.message ?: "нет сети"
                null
            }

            if (manifest != null) {
                return@withContext if (manifest.versionCode > currentVersionCode()) {
                    OtaState.Available(manifest)
                } else {
                    OtaState.UpToDate(currentVersionName())
                }
            }
        }

        OtaState.Error("Не удалось проверить обновления: ${lastError ?: "нет сети"}")
    }

    private fun fetchManifest(url: String): UpdateManifest? {
        val req = Request.Builder()
            .url("$url?t=${System.currentTimeMillis()}")
            .header("Cache-Control", "no-cache")
            .build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            return UpdateManifest.parse(body)
        }
    }

    suspend fun download(
        manifest: UpdateManifest,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "ota").apply { mkdirs() }
        val target = File(dir, "update-${manifest.versionCode}.apk")
        if (target.exists() && target.sha256() == manifest.sha256) return@withContext target

        val tmp = File(dir, "download.tmp")
        val req = Request.Builder().url(manifest.apkUrl).build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code} при загрузке APK")
            val body = resp.body ?: throw IllegalStateException("Пустой APK")
            val total = body.contentLength().takeIf { it > 0 } ?: manifest.sizeBytes

            body.byteStream().use { input ->
                tmp.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                }
            }
        }

        val actual = tmp.sha256()
        if (actual != manifest.sha256) {
            tmp.delete()
            throw SecurityException("Контрольная сумма не совпала — обновление отклонено")
        }

        if (target.exists()) target.delete()
        tmp.renameTo(target)
        target
    }

    /**
     * Проверяет, что скачанный APK подписан тем же сертификатом, что и установленное
     * приложение. На Android 9+ используется SigningInfo, ниже — старый API подписей.
     */
    fun verifySignature(apk: File): Boolean = runCatching {
        val pm = context.packageManager

        if (android.os.Build.VERSION.SDK_INT >= 28) {
            val flags = PackageManager.GET_SIGNING_CERTIFICATES
            @Suppress("DEPRECATION")
            val archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return@runCatching false
            val newSigners = archive.signingInfo?.apkContentsSigners ?: return@runCatching false
            @Suppress("DEPRECATION")
            val current = pm.getPackageInfo(context.packageName, flags)
            val oldSigners = current.signingInfo?.apkContentsSigners ?: return@runCatching false

            newSigners.isNotEmpty() && oldSigners.isNotEmpty() &&
                newSigners[0].toByteArray().contentEquals(oldSigners[0].toByteArray())
        } else {
            @Suppress("DEPRECATION")
            val flags = PackageManager.GET_SIGNATURES
            @Suppress("DEPRECATION")
            val archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return@runCatching false
            @Suppress("DEPRECATION")
            val current = pm.getPackageInfo(context.packageName, flags)
            val a = archive.signatures
            val b = current.signatures

            a != null && b != null && a.isNotEmpty() && b.isNotEmpty() &&
                a[0].toByteArray().contentEquals(b[0].toByteArray())
        }
    }.getOrDefault(false)

    private fun File.sha256(): String {
        val md = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
