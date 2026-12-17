package com.example

import com.example.util.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerVersionTest {

    @Test
    fun sanitizeVersionName_stripsPrefixesAndBetaLabels() {
        assertEquals("31.2", AppUpdateChecker.sanitizeVersionName("v31.2"))
        assertEquals("31.2", AppUpdateChecker.sanitizeVersionName("V31.2"))
        assertEquals("1.0.8", AppUpdateChecker.sanitizeVersionName("Sürüm: v1.0.8-beta"))
        assertEquals("31.0", AppUpdateChecker.sanitizeVersionName("  31.0  "))
    }

    @Test
    fun isVersionNewer_comparesSemanticComponentsCorrectly() {
        assertTrue(AppUpdateChecker.isVersionNewer("v31.2", "31.0"))
        assertTrue(AppUpdateChecker.isVersionNewer("1.10.0", "1.9.9"))
        assertTrue(AppUpdateChecker.isVersionNewer("31.0.1", "31.0"))
        assertFalse(AppUpdateChecker.isVersionNewer("v31.0-beta", "31.0"))
        assertFalse(AppUpdateChecker.isVersionNewer("30.9", "31.0"))
        assertFalse(AppUpdateChecker.isVersionNewer("", "31.0"))
    }

    @Test
    fun formatBytes_formatsKilobytesAndMegabytes() {
        assertEquals("0 MB", AppUpdateChecker.formatBytes(0L))
        assertEquals("512 KB", AppUpdateChecker.formatBytes(512L * 1024L))
        assertEquals("2.5 MB", AppUpdateChecker.formatBytes((2.5 * 1024.0 * 1024.0).toLong()))
    }

    @Test
    fun claimAutoInstallSlot_preventsDuplicateInstallerLaunchAndRespectsFlag() {
        val downloadId = 9001L
        AppUpdateChecker.clearAutoInstallSlot(downloadId)

        assertFalse(AppUpdateChecker.claimAutoInstallSlot(downloadId, autoInstallEnabled = false, fileExists = true))
        assertFalse(AppUpdateChecker.claimAutoInstallSlot(downloadId, autoInstallEnabled = true, fileExists = false))
        assertTrue(AppUpdateChecker.claimAutoInstallSlot(downloadId, autoInstallEnabled = true, fileExists = true))
        // Second trigger (e.g., DownloadCompleteReceiver after progress poller) must be suppressed
        assertFalse(AppUpdateChecker.claimAutoInstallSlot(downloadId, autoInstallEnabled = true, fileExists = true))

        AppUpdateChecker.clearAutoInstallSlot(downloadId)
        assertTrue(AppUpdateChecker.claimAutoInstallSlot(downloadId, autoInstallEnabled = true, fileExists = true))
        AppUpdateChecker.clearAutoInstallSlot(downloadId)
    }

    @Test
    fun shouldShowStartupUpdateDialog_respectsSkipSnoozeAndNewerVersions() {
        val now = 1_000_000L
        val tomorrow = now + AppUpdateChecker.DEFAULT_SNOOZE_DURATION_MS

        // Normal update prompt
        assertTrue(
            AppUpdateChecker.shouldShowStartupUpdateDialog(
                latestVersion = "v31.2",
                skippedVersion = "",
                snoozedVersion = "",
                snoozedUntilMillis = 0L,
                nowMillis = now,
                isDownloading = false
            )
        )

        // Suppressed while active download is already running
        assertFalse(
            AppUpdateChecker.shouldShowStartupUpdateDialog(
                latestVersion = "v31.2",
                skippedVersion = "",
                snoozedVersion = "",
                snoozedUntilMillis = 0L,
                nowMillis = now,
                isDownloading = true
            )
        )

        // Skipped version is suppressed, but newer version breaks skip
        assertFalse(
            AppUpdateChecker.shouldShowStartupUpdateDialog(
                latestVersion = "v31.2",
                skippedVersion = "31.2",
                snoozedVersion = "",
                snoozedUntilMillis = 0L,
                nowMillis = now,
                isDownloading = false
            )
        )
        assertTrue(
            AppUpdateChecker.shouldShowStartupUpdateDialog(
                latestVersion = "v31.3",
                skippedVersion = "31.2",
                snoozedVersion = "",
                snoozedUntilMillis = 0L,
                nowMillis = now,
                isDownloading = false
            )
        )

        // Snoozed version is suppressed until deadline, resumes afterwards, and newer version shows immediately
        assertFalse(
            AppUpdateChecker.shouldShowStartupUpdateDialog(
                latestVersion = "31.2",
                skippedVersion = "",
                snoozedVersion = "v31.2",
                snoozedUntilMillis = tomorrow,
                nowMillis = now + 60_000L,
                isDownloading = false
            )
        )
        assertTrue(
            AppUpdateChecker.shouldShowStartupUpdateDialog(
                latestVersion = "31.2",
                skippedVersion = "",
                snoozedVersion = "v31.2",
                snoozedUntilMillis = tomorrow,
                nowMillis = tomorrow + 1L,
                isDownloading = false
            )
        )
        assertTrue(
            AppUpdateChecker.shouldShowStartupUpdateDialog(
                latestVersion = "31.3",
                skippedVersion = "",
                snoozedVersion = "31.2",
                snoozedUntilMillis = tomorrow,
                nowMillis = now + 60_000L,
                isDownloading = false
            )
        )
    }

    @Test
    fun formatDownloadErrorReason_returnsReadableTurkishMessage() {
        val httpError = AppUpdateChecker.formatDownloadErrorReason(404)
        assertTrue(httpError.contains("404"))
        val unknownError = AppUpdateChecker.formatDownloadErrorReason(-1)
        assertTrue(unknownError.contains("İndirme başarısız oldu"))
    }
}
