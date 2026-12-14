package com.museai.container

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.util.Properties

class GitHubUpdateManagerTest {
    @Test
    fun manifestOpensApkForTheNewerStableRelease() {
        val result = GitHubUpdateManager.readUpdateInfo(
            manifest("1.5.4", "13"), currentVersion = "1.5.3", currentVersionCode = 12
        ) as UpdateCheckResult.Available
        assertEquals("1.5.4", result.info.latestVersion)
        assertEquals(
            "https://github.com/AldiaatID/NexMuse/releases/download/v1.5.4/NexMuse.apk",
            result.info.apkDownloadUrl
        )
    }

    @Test
    fun sameOrOlderVersionCodeDoesNotOfferAnUpdate() {
        for (code in listOf("12", "13")) {
            assertEquals(
                UpdateCheckResult.UpToDate("1.5.4"),
                GitHubUpdateManager.readUpdateInfo(manifest("1.5.4", code), "1.5.4", 13)
            )
        }
    }

    @Test
    fun malformedManifestCannotSupplyAnotherDownloadLocation() {
        assertTrue(
            GitHubUpdateManager.readUpdateInfo(manifest("https://example.net/apk", "14"), "1.5.4", 13)
                is UpdateCheckResult.Error
        )
    }

    @Test
    fun redirectsStayOnOfficialHttpsReleaseHosts() {
        assertTrue(GitHubUpdateManager.isReleaseUrl(URI("https://github.com/AldiaatID/NexMuse/releases/tag/v1.5.4")))
        assertTrue(GitHubUpdateManager.isReleaseUrl(URI("https://release-assets.githubusercontent.com/path")))
        assertFalse(GitHubUpdateManager.isReleaseUrl(URI("http://github.com/AldiaatID/NexMuse/releases/tag/v1.5.4")))
        assertFalse(GitHubUpdateManager.isReleaseUrl(URI("https://github.com/other/app/releases/latest")))
        assertFalse(GitHubUpdateManager.isReleaseUrl(URI("https://release-assets.githubusercontent.com.example.net/path")))
    }

    private fun manifest(version: String, code: String) = Properties().apply {
        setProperty("versionName", version)
        setProperty("versionCode", code)
        setProperty("sizeBytes", "1730000")
    }
}
