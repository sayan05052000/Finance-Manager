package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.AppUpdateChecker
import com.samiy.financemanager.ui.model.UiUpdateInfo
import java.io.File
import javax.swing.SwingUtilities

/**
 * Isolated Windows self-update helper handling `version.json` checks,
 * EXE download with MZ-header validation, and installer launching.
 */
object DesktopAppUpdater {
    fun checkLatest(currentVersion: String): Result<UiUpdateInfo?> = runCatching {
        val found = AppUpdateChecker.fetchLatestUpdate(
            currentVersion = currentVersion,
            currentAndroidCode = 0,
            isAndroid = false
        ) ?: return@runCatching null
        UiUpdateInfo(
            latestVersion = found.latestVersion,
            releaseNotes = found.releaseNotes,
            downloadUrl = found.downloadUrl,
            fallbackUrl = found.fallbackUrl,
            isWindows = true
        )
    }

    fun downloadInstaller(
        update: UiUpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = runCatching {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "FinanceManagerUpdate")
        val destExe = File(tempDir, "FinanceManager-${update.latestVersion}.exe")
        val downloaded = AppUpdateChecker.downloadInstallerFile(
            primaryUrl = update.downloadUrl,
            fallbackUrl = update.fallbackUrl,
            destFile = destExe,
            expectedMinBytes = 10_000_000L,
            onProgress = { pct -> SwingUtilities.invokeLater { onProgress(pct) } }
        )
        val magic = ByteArray(2)
        downloaded.inputStream().use { it.read(magic) }
        if (magic[0] != 'M'.code.toByte() || magic[1] != 'Z'.code.toByte()) {
            downloaded.delete()
            throw IllegalStateException("Download was blocked or incomplete — click Open Download Page below")
        }
        downloaded
    }
}
