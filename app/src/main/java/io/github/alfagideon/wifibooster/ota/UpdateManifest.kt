package io.github.alfagideon.wifibooster.ota

import org.json.JSONObject

/**
 * Манифест OTA-обновления, который публикуется в ветку gh-pages этим же репозиторием.
 * Никаких сторонних сервисов: адрес канала зашит в приложение (BuildConfig.OTA_BASE_URL).
 */
data class UpdateManifest(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val changelog: List<String>,
    val publishedAt: String,
    val mandatory: Boolean
) {
    companion object {
        fun parse(raw: String): UpdateManifest {
            val o = JSONObject(raw)
            val log = o.optJSONArray("changelog")
            val items = buildList {
                if (log != null) for (i in 0 until log.length()) add(log.optString(i))
            }
            return UpdateManifest(
                versionName = o.getString("version"),
                versionCode = o.getInt("versionCode"),
                apkUrl = o.getString("apkUrl"),
                sha256 = o.getString("sha256").lowercase(),
                sizeBytes = o.optLong("size", 0L),
                changelog = items,
                publishedAt = o.optString("publishedAt", ""),
                mandatory = o.optBoolean("mandatory", false)
            )
        }
    }
}

sealed interface OtaState {
    data object Idle : OtaState
    data object Checking : OtaState
    data class UpToDate(val currentVersion: String) : OtaState
    data class Available(val manifest: UpdateManifest) : OtaState
    data class Downloading(val progress: Int, val bytes: Long, val total: Long) : OtaState
    data class ReadyToInstall(val manifest: UpdateManifest, val apkPath: String) : OtaState
    data class Error(val message: String) : OtaState
}
