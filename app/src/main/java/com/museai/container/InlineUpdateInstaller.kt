package com.museai.container

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest

const val MAX_UPDATE_BYTES = 64L * 1024L * 1024L

sealed interface InlineUpdateState {
    data object Idle : InlineUpdateState
    data class Downloading(val percent: Int) : InlineUpdateState
    data object Checking : InlineUpdateState
    data object Ready : InlineUpdateState
    data object PermissionNeeded : InlineUpdateState
    data object InstallerOpened : InlineUpdateState
    data class Failed(val message: String) : InlineUpdateState
}

internal object InlineUpdateInstaller {
    suspend fun download(
        context: Context,
        update: AppUpdateInfo,
        onProgress: suspend (Int) -> Unit,
        onChecking: suspend () -> Unit
    ): File = withContext(Dispatchers.IO) {
        val canonical = "${GitHubUpdateManager.RELEASES_PAGE}/download/v${update.latestVersion}/NexMuse.apk"
        require(update.latestVersion.matches(Regex("""[0-9]+\.[0-9]+\.[0-9]+""")) &&
            update.apkDownloadUrl == canonical && update.apkSizeBytes in 1L..MAX_UPDATE_BYTES
        ) { "Informasi unduhan NexMuse tidak valid." }
        val directory = File(context.cacheDir, "verified-updates")
        check(directory.isDirectory || directory.mkdirs()) { "Penyimpanan sementara tidak tersedia." }
        val file = File.createTempFile("NexMuse-", ".apk", directory)
        var keep = false
        try {
            var url = URI(canonical)
            repeat(5) {
                currentCoroutineContext().ensureActive()
                require(GitHubUpdateManager.isReleaseUrl(url)) { "Alamat unduhan update tidak valid." }
                val connection = (url.toURL().openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "NexMuse-Android")
                    setRequestProperty("Accept-Encoding", "identity")
                }
                try {
                    when (connection.responseCode) {
                        200 -> {
                            val length = connection.contentLengthLong
                            require(length < 0 || length == update.apkSizeBytes) { "Ukuran APK tidak sesuai." }
                            val digest = file.outputStream().buffered().use { out ->
                                connection.inputStream.buffered().use { input ->
                                    copyUpdate(input, out, update.apkSizeBytes, onProgress)
                                }
                            }
                            onChecking()
                            require(update.sha256 == null || update.sha256 == digest) {
                                "Checksum APK tidak cocok. Unduhan dibatalkan."
                            }
                            verifyArchive(context, file, update)
                            currentCoroutineContext().ensureActive()
                            keep = true
                            // Prune old downloads, never the APK associated with this update.
                            directory.listFiles()?.filter {
                                it != file && it.lastModified() < System.currentTimeMillis() - 86_400_000L
                            }?.forEach { it.delete() }
                            return@withContext file
                        }
                        301, 302, 303, 307, 308 -> {
                            val location = connection.getHeaderField("Location")
                                ?: error("Alamat unduhan berikutnya tidak tersedia.")
                            url = url.resolve(location)
                        }
                        else -> error("Unduhan gagal. Periksa koneksi dan coba lagi.")
                    }
                } finally {
                    connection.disconnect()
                }
            }
            error("Terlalu banyak pengalihan unduhan.")
        } finally {
            if (!keep) file.delete()
        }
    }

    fun installerIntent(context: Context, file: File): Intent {
        require(file.isFile && file.parentFile?.canonicalFile == File(context.cacheDir, "verified-updates").canonicalFile)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updatefiles", file)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    @Suppress("DEPRECATION")
    private fun verifyArchive(context: Context, apk: File, update: AppUpdateInfo) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES
        val current = pm.getPackageInfo(context.packageName, flags)
        val candidate = pm.getPackageArchiveInfo(apk.absolutePath, flags)
            ?: error("Berkas unduhan bukan APK Android yang valid.")
        require(candidate.packageName == context.packageName &&
            candidate.versionName == update.latestVersion &&
            versionCode(candidate) == update.versionCode.toLong() && versionCode(candidate) > versionCode(current)
        ) { "Paket atau versi APK tidak cocok dengan NexMuse yang terpasang." }
        val installedSigners = signers(current)
        require(installedSigners.isNotEmpty() && signers(candidate) == installedSigners) {
            "Tanda tangan APK berbeda dari NexMuse yang terpasang."
        }
    }

    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        return signatures.orEmpty().map { it.toCharsString() }.toSet()
    }
}

internal suspend fun copyUpdate(
    input: InputStream,
    output: OutputStream,
    expectedBytes: Long,
    onProgress: suspend (Int) -> Unit
): String {
    require(expectedBytes in 1L..MAX_UPDATE_BYTES)
    val sha = MessageDigest.getInstance("SHA-256")
    var read = 0L
    var percent = -1
    val buffer = ByteArray(32 * 1024)
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = input.read(buffer)
        if (count == -1) break
        read += count
        require(read <= expectedBytes) { "Ukuran APK melebihi informasi rilis." }
        output.write(buffer, 0, count)
        sha.update(buffer, 0, count)
        val progress = (read * 100 / expectedBytes).toInt()
        if (progress != percent) {
            percent = progress
            onProgress(progress)
        }
    }
    require(read == expectedBytes) { "Unduhan belum lengkap. Coba lagi." }
    return sha.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
