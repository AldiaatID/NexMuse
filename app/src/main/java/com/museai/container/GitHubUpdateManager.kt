package com.museai.container

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Immutable
data class AppUpdateInfo(
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubUpdateManager {
    const val REPOSITORY = "AldiaatID/NexMuse"
    const val RELEASES_PAGE = "https://github.com/$REPOSITORY/releases"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
    private const val APK_FILENAME = "NexMuse.apk"

    fun getInstalledVersionName(context: Context): String {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.trim().orEmpty().ifEmpty { "1.0.0" }
        }.getOrDefault("1.0.0")
    }

    suspend fun checkForUpdate(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "NexMuse-Android/$currentVersion")
            }

            try {
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("GitHub merespons HTTP $code")
                }

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                if (!tag.matches(Regex("""v[0-9]+(?:\.[0-9]+)*"""))) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }

                val latestNumeric = extractNumericVersion(tag)
                if (!isNewerVersion(latestNumeric, currentVersion)) {
                    return@withContext UpdateCheckResult.UpToDate(currentVersion)
                }

                val assets = json.optJSONArray("assets")
                val expectedApkUrl = "$RELEASES_PAGE/download/$tag/$APK_FILENAME"
                var apkFound = false
                var apkSize = 0L
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val item = assets.optJSONObject(i) ?: continue
                        val name = item.optString("name", "")
                        if (name == APK_FILENAME && item.optString("browser_download_url") == expectedApkUrl) {
                            apkFound = true
                            apkSize = item.optLong("size", 0L)
                            break
                        }
                    }
                }

                if (!apkFound) {
                    return@withContext UpdateCheckResult.Error("Rilis $tag belum memiliki file APK")
                }

                val title = json.optString("name", "").trim().ifEmpty { "NexMuse $tag" }
                val notes = json.optString("body", "").trim()

                UpdateCheckResult.Available(
                    AppUpdateInfo(
                        latestVersion = latestNumeric,
                        releaseTitle = title,
                        releaseNotes = notes,
                        apkSizeBytes = apkSize,
                        releasePageUrl = "$RELEASES_PAGE/tag/$tag"
                    )
                )
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.localizedMessage ?: "Gagal terhubung ke GitHub")
        }
    }

    private fun extractNumericVersion(raw: String): String {
        val match = Regex("""(\d+(?:\.\d+)*)""").find(raw)
        return match?.groupValues?.getOrNull(1) ?: raw.trimStart('v', 'V')
    }

    internal fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = extractNumericVersion(latest).split(".").map { it.toIntOrNull() ?: 0 }
        val currentParts = extractNumericVersion(current).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }
}
