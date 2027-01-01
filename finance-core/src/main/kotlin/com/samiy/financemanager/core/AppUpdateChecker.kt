package com.samiy.financemanager.core

import kotlinx.serialization.Serializable
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection

@Serializable
data class AppUpdateManifest(
    val latestVersion: SafeString = "",
    val androidVersionCode: SafeInt = 0,
    val releaseNotes: SafeString = "",
    val androidUrl: SafeString = "",
    val windowsUrl: SafeString = "",
    val androidFallbackUrl: SafeString = "",
    val windowsFallbackUrl: SafeString = ""
)

data class AvailableAppUpdate(
    val latestVersion: String,
    val androidVersionCode: Int,
    val releaseNotes: String,
    val downloadUrl: String,
    val fallbackUrl: String
)

object AppUpdateChecker {
    const val DEFAULT_MANIFEST_URL =
        "https://raw.githubusercontent.com/sayan05052000/Finance-Manager/master/version.json"
    const val DEFAULT_API_MANIFEST_URL =
        "https://api.github.com/repos/sayan05052000/Finance-Manager/contents/version.json?ref=master"
    const val DEFAULT_ANDROID_FALLBACK_URL =
        "https://drive.usercontent.google.com/download?id=1XEK1G39SEQIWLiQretKb01taeVyLZAXZ&export=download&confirm=t"
    const val DEFAULT_WINDOWS_FALLBACK_URL =
        "https://drive.usercontent.google.com/download?id=1DVGjEqpDOsI28hkUK-PP0RhW3CeD3BRr&export=download&confirm=t"
    private val DRIVE_UC_ID_REGEX = Regex("""[?&]id=([A-Za-z0-9_-]+)""")

    @JvmStatic
    fun normalizeDirectDownloadUrl(rawUrl: String): String {
        val url = rawUrl.trim()
        if (url.contains("drive.google.com/uc", ignoreCase = true)) {
            val fileId = DRIVE_UC_ID_REGEX.find(url)?.groupValues?.getOrNull(1)
            if (!fileId.isNullOrBlank()) {
                return "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=t"
            }
        }
        if (url.contains("drive.usercontent.google.com/download", ignoreCase = true) && !url.contains("confirm=", ignoreCase = true)) {
            val sep = if (url.contains('?')) "&" else "?"
            return "${url}${sep}confirm=t"
        }
        return url
    }
    const val CHECK_COOLDOWN_MS = 12L * 60L * 60L * 1000L

    @JvmStatic
    fun compareVersions(remote: String, current: String): Int {
        val rParts = remote.trim().removePrefix("v").split('.').map {
            it.takeWhile(Char::isDigit).toIntOrNull() ?: 0
        }
        val cParts = current.trim().removePrefix("v").split('.').map {
            it.takeWhile(Char::isDigit).toIntOrNull() ?: 0
        }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val cv = cParts.getOrElse(i) { 0 }
            if (rv != cv) return rv.compareTo(cv)
        }
        return 0
    }

    @JvmStatic
    fun parseManifest(rawJson: String): AppUpdateManifest? {
        if (rawJson.isBlank()) return null
        return FinanceCoreJson.decodeOrNull<AppUpdateManifest>(rawJson)
    }

    @JvmStatic
    fun checkManifest(
        rawJson: String,
        currentVersion: String,
        currentAndroidCode: Int,
        isAndroid: Boolean
    ): AvailableAppUpdate? {
        val m = parseManifest(rawJson) ?: return null
        val remoteVer = m.latestVersion.trim()
        if (remoteVer.isEmpty()) return null

        val hasNewerVersion = compareVersions(remoteVer, currentVersion) > 0
        val hasNewerCode = isAndroid && m.androidVersionCode > 0 && currentAndroidCode > 0 &&
            m.androidVersionCode > currentAndroidCode
        if (!hasNewerVersion && !hasNewerCode) return null

        val primary = if (isAndroid) m.androidUrl.trim() else m.windowsUrl.trim()
        val fallback = normalizeDirectDownloadUrl(
            if (isAndroid) {
                m.androidFallbackUrl.trim().ifBlank { DEFAULT_ANDROID_FALLBACK_URL }
            } else {
                m.windowsFallbackUrl.trim().ifBlank { DEFAULT_WINDOWS_FALLBACK_URL }
            }
        )
        val chosenUrl = normalizeDirectDownloadUrl(primary.ifBlank { fallback })
        if (chosenUrl.isBlank()) return null

        return AvailableAppUpdate(
            latestVersion = remoteVer,
            androidVersionCode = m.androidVersionCode,
            releaseNotes = m.releaseNotes.trim(),
            downloadUrl = chosenUrl,
            fallbackUrl = fallback
        )
    }

    @JvmStatic
    fun fetchLatestUpdate(
        currentVersion: String,
        currentAndroidCode: Int = 0,
        isAndroid: Boolean,
        manifestUrl: String = DEFAULT_MANIFEST_URL
    ): AvailableAppUpdate? {
        val urlsToCheck = if (manifestUrl == DEFAULT_MANIFEST_URL) {
            listOf(DEFAULT_MANIFEST_URL to null, DEFAULT_API_MANIFEST_URL to "application/vnd.github.raw")
        } else {
            listOf(manifestUrl to null)
        }
        var lastError: Exception? = null
        var anyParsed = false
        for ((url, acceptHeader) in urlsToCheck) {
            try {
                val sep = if (url.contains('?')) "&" else "?"
                val rawJson = readTextWithRedirects("$url${sep}_t=${System.currentTimeMillis()}", acceptHeader)
                if (parseManifest(rawJson) != null) {
                    anyParsed = true
                }
                val found = checkManifest(
                    rawJson = rawJson,
                    currentVersion = currentVersion,
                    currentAndroidCode = currentAndroidCode,
                    isAndroid = isAndroid
                )
                if (found != null) return found
            } catch (e: Exception) {
                lastError = e
            }
        }
        if (!anyParsed && lastError != null) {
            throw lastError
        }
        return null
    }

    @JvmStatic
    fun downloadInstallerFile(
        primaryUrl: String,
        fallbackUrl: String?,
        destFile: File,
        expectedMinBytes: Long = 200_000L,
        onProgress: (Int) -> Unit = {}
    ): File {
        destFile.parentFile?.mkdirs()
        val urlsToTry = listOfNotNull(
            primaryUrl.trim().takeIf { it.isNotEmpty() }?.let(::normalizeDirectDownloadUrl),
            fallbackUrl?.trim()?.takeIf { it.isNotEmpty() }?.let(::normalizeDirectDownloadUrl)
        ).distinct()
        var lastError: Exception? = null
        for (url in urlsToTry) {
            try {
                return downloadSingleUrl(url, destFile, expectedMinBytes, onProgress)
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("No download URL configured")
    }

    private fun downloadSingleUrl(
        startUrl: String,
        destFile: File,
        expectedMinBytes: Long,
        onProgress: (Int) -> Unit
    ): File {
        val conn = openFollowingRedirects(startUrl)
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Download failed (HTTP $code)")
            }
            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.contains("text/html")) {
                throw IllegalStateException("Server returned a web page instead of the installer file")
            }
            val totalBytes = conn.contentLengthLong
            val partFile = File(destFile.parentFile, "${destFile.name}.part")
            if (partFile.exists()) partFile.delete()

            conn.inputStream.use { input ->
                FileOutputStream(partFile).use { output ->
                    val buf = ByteArray(32 * 1024)
                    var downloaded = 0L
                    var firstChunkChecked = false
                    var lastReportedPct = -1
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        if (read == 0) continue
                        if (!firstChunkChecked && read >= 4) {
                            firstChunkChecked = true
                            val head = String(buf, 0, minOf(read, 16), Charsets.ISO_8859_1).trimStart()
                            if (head.startsWith("<html", true) || head.startsWith("<!DOCTYPE", true)) {
                                throw IllegalStateException("Download returned an HTML page instead of binary")
                            }
                        }
                        output.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                onProgress(pct)
                            }
                        } else if (lastReportedPct != -1) {
                            lastReportedPct = -1
                            onProgress(-1)
                        }
                    }
                    output.flush()
                    if (downloaded < expectedMinBytes) {
                        partFile.delete()
                        throw IllegalStateException("Downloaded file looks incomplete ($downloaded bytes)")
                    }
                }
            }

            if (destFile.exists() && !destFile.delete()) {
                throw IllegalStateException("Could not replace previous installer file")
            }
            if (!partFile.renameTo(destFile)) {
                partFile.copyTo(destFile, overwrite = true)
                partFile.delete()
            }
            onProgress(100)
            return destFile
        } finally {
            conn.disconnect()
        }
    }

    private fun readTextWithRedirects(startUrl: String, acceptHeader: String? = null): String {
        val conn = openFollowingRedirects(startUrl, acceptHeader)
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Update check failed (HTTP $code)")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openFollowingRedirects(startUrl: String, acceptHeader: String? = null): HttpURLConnection {
        var current = normalizeDirectDownloadUrl(startUrl)
        repeat(6) {
            val conn = (java.net.URI.create(current).toURL().openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 20_000
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache, no-store, max-age=0")
                setRequestProperty("Pragma", "no-cache")
                if (!acceptHeader.isNullOrBlank()) {
                    setRequestProperty("Accept", acceptHeader)
                }
                setRequestProperty("User-Agent", "FinanceManager-Updater")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Empty redirect URL")
                current = normalizeDirectDownloadUrl(java.net.URI.create(current).resolve(loc).toString())
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while contacting update server")
    }
}
