package com.museai.container

import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Properties

class InlineUpdateInstallerTest {
    @Test fun exactLengthProducesExpectedChecksumAndProgress() = runBlocking {
        val bytes = "abc".toByteArray()
        val output = ByteArrayOutputStream()
        val progress = mutableListOf<Int>()
        val hash = copyUpdate(bytes.inputStream(), output, 3) { progress.add(it) }
        assertEquals("abc", output.toString("UTF-8"))
        assertEquals(listOf(100), progress)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash)
    }

    @Test fun rejectsBothBounds() = runBlocking {
        val bytes = "abc".toByteArray()
        for (expected in listOf(2L, 4L)) {
            val output = ByteArrayOutputStream()
            val result = runCatching { copyUpdate(bytes.inputStream(), output, expected) {} }
            assertTrue(result.isFailure)
            assertTrue(output.size().toLong() <= expected)
        }
    }

    @Test fun manifestRejectsMalformedDigestAndExcessiveSize() {
        val metadata = Properties().apply {
            setProperty("versionName", "1.5.8")
            setProperty("versionCode", "17")
            setProperty("sizeBytes", "1234")
            setProperty("sha256", "not-a-digest")
        }
        assertTrue(GitHubUpdateManager.readUpdateInfo(metadata, "1.5.7", 16) is UpdateCheckResult.Error)
        metadata.setProperty("sha256", "a".repeat(64))
        val result = GitHubUpdateManager.readUpdateInfo(metadata, "1.5.7", 16) as UpdateCheckResult.Available
        assertEquals("a".repeat(64), result.info.sha256)
        assertEquals(17, result.info.versionCode)
        metadata.setProperty("sizeBytes", (MAX_UPDATE_BYTES + 1).toString())
        assertTrue(GitHubUpdateManager.readUpdateInfo(metadata, "1.5.7", 16) is UpdateCheckResult.Error)
    }
}
