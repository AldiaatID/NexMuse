package com.museai.container

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.util.Properties

@Immutable
data class AppUpdateInfo(
    val latestVersion: String,
    val releaseTitle: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String,
    val apkDownloadUrl: String,
    val versionCode: Int,
    val sha256: String?
)

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data object NoRelease : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubUpdateManager {
    const val REPOSITORY = "AldiaatID/NexMuse"
    const val RELEASES_PAGE = "https://github.com/$REPOSITORY/releases"
    private const val UPDATE_MANIFEST = "$RELEASES_PAGE/latest/download/update.properties"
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

    suspend fun checkForUpdate(
        currentVersion: String,
        currentVersionCode: Int
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val metadata = readReleaseManifest()
            if (metadata == null) {
                UpdateCheckResult.NoRelease
            } else {
                readUpdateInfo(metadata, currentVersion, currentVersionCode)
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.localizedMessage ?: "Gagal terhubung ke GitHub")
        }
    }

    private fun readReleaseManifest(): Properties? {
        var url = URI(UPDATE_MANIFEST)
        repeat(5) {
            require(isReleaseUrl(url)) { "Alamat update GitHub tidak valid." }
            val conn = (url.toURL().openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "NexMuse-Android")
            }
            try {
                when (val code = conn.responseCode) {
                    HttpURLConnection.HTTP_OK -> return Properties().apply {
                        conn.inputStream.bufferedReader(Charsets.UTF_8).use(::load)
                    }
                    HttpURLConnection.HTTP_NOT_FOUND -> return null
                    301, 302, 303, 307, 308 -> {
                        val destination = conn.getHeaderField("Location") ?: error("Alamat rilis GitHub tidak ditemukan.")
                        url = url.resolve(destination)
                    }
                    else -> error("Pengecekan update gagal. Coba lagi atau buka Releases.")
                }
            } finally {
                conn.disconnect()
            }
        }
        error("Terlalu banyak pengalihan saat mengecek update.")
    }

    internal fun isReleaseUrl(url: URI): Boolean =
        url.scheme == "https" && url.userInfo == null && (url.port == -1 || url.port == 443) &&
            when (url.host) {
                "github.com" -> url.path.startsWith("/$REPOSITORY/releases/")
                "release-assets.githubusercontent.com", "objects.githubusercontent.com" -> true
                else -> false
            }

    internal fun readUpdateInfo(
        metadata: Properties,
        currentVersion: String,
        currentVersionCode: Int
    ): UpdateCheckResult {
        val version = metadata.getProperty("versionName", "")
        val versionCode = metadata.getProperty("versionCode")?.toIntOrNull()
        val size = metadata.getProperty("sizeBytes")?.toLongOrNull()
        val sha256 = metadata.getProperty("sha256")?.trim()?.lowercase()
        if (!version.matches(Regex("""[0-9]+\.[0-9]+\.[0-9]+""")) ||
            versionCode == null || versionCode <= 0 || size == null || size !in 1L..MAX_UPDATE_BYTES ||
            (sha256 != null && !sha256.matches(Regex("[0-9a-f]{64}")))
        ) {
            return UpdateCheckResult.Error("Informasi rilis GitHub tidak valid.")
        }
        if (versionCode <= currentVersionCode) return UpdateCheckResult.UpToDate(currentVersion)

        val tag = "v$version"
        return UpdateCheckResult.Available(
            AppUpdateInfo(
                latestVersion = version,
                releaseTitle = "NexMuse $tag",
                apkSizeBytes = size,
                releasePageUrl = "$RELEASES_PAGE/tag/$tag",
                apkDownloadUrl = "$RELEASES_PAGE/download/$tag/$APK_FILENAME",
                versionCode = versionCode,
                sha256 = sha256
            )
        )
    }
}
