package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun compareVersions_handlesMultiDigitAndPrefixCleanly() {
        assertTrue(AppUpdateChecker.compareVersions("7.23", "7.22") > 0)
        assertTrue(AppUpdateChecker.compareVersions("7.10", "7.9") > 0)
        assertTrue(AppUpdateChecker.compareVersions("8.0", "7.99") > 0)
        assertEquals(0, AppUpdateChecker.compareVersions("v7.22", "7.22"))
        assertTrue(AppUpdateChecker.compareVersions("7.21", "7.22") < 0)
    }

    @Test
    fun checkManifest_returnsUpdateOnlyWhenNewerForPlatform() {
        val json = """
            {
              "latestVersion": "7.23",
              "androidVersionCode": 74,
              "releaseNotes": "1-tap updater + improved tour",
              "androidUrl": "https://example.com/FinanceManager.apk",
              "windowsUrl": "https://example.com/FinanceManager.exe"
            }
        """.trimIndent()

        val androidUpd = AppUpdateChecker.checkManifest(json, "7.22", 73, isAndroid = true)
        assertNotNull(androidUpd)
        assertEquals("7.23", androidUpd!!.latestVersion)
        assertEquals("https://example.com/FinanceManager.apk", androidUpd.downloadUrl)

        val winUpd = AppUpdateChecker.checkManifest(json, "7.22", 0, isAndroid = false)
        assertNotNull(winUpd)
        assertEquals("https://example.com/FinanceManager.exe", winUpd!!.downloadUrl)

        assertNull(AppUpdateChecker.checkManifest(json, "7.23", 74, isAndroid = true))
        assertNull(AppUpdateChecker.checkManifest(json, "7.24", 75, isAndroid = true))
        assertNull(AppUpdateChecker.checkManifest(json, "7.23", 0, isAndroid = false))
    }

    @Test
    fun checkManifest_triggersWhenOnlyAndroidVersionCodeIncreased() {
        val json = """{"latestVersion":"7.22","androidVersionCode":74,"androidUrl":"https://example.com/a.apk"}"""
        val upd = AppUpdateChecker.checkManifest(json, "7.22", 73, isAndroid = true)
        assertNotNull(upd)
    }

    @Test
    fun normalizeDirectDownloadUrl_rewritesGoogleDriveInterstitialLinks() {
        assertEquals(
            "https://drive.usercontent.google.com/download?id=ABC_123&export=download&confirm=t",
            AppUpdateChecker.normalizeDirectDownloadUrl("https://drive.google.com/uc?export=download&id=ABC_123")
        )
        assertEquals(
            "https://drive.usercontent.google.com/download?id=ABC_123&export=download&confirm=t",
            AppUpdateChecker.normalizeDirectDownloadUrl("https://drive.usercontent.google.com/download?id=ABC_123&export=download")
        )
        assertEquals(
            "https://example.com/FinanceManager.apk",
            AppUpdateChecker.normalizeDirectDownloadUrl("https://example.com/FinanceManager.apk")
        )
    }
}
