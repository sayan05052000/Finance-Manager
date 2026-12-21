package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.PinCredential
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopSecurityAndUpdaterTest {

    @Test
    fun encryptedCache_isIsolatedPerAccountAndClearedSafely() {
        val emailA = "unit-iso-a@example.com"
        val emailB = "unit-iso-b@example.com"
        try {
            DesktopSecurity.writeEncryptedCache("""{"accounts":[{"name":"Bank A"}]}""", emailA)
            DesktopSecurity.writeEncryptedCache("""{"accounts":[{"name":"Bank B"}]}""", emailB)

            val readA = DesktopSecurity.readEncryptedCache(emailA)
            val readB = DesktopSecurity.readEncryptedCache(emailB)
            assertNotNull(readA)
            assertNotNull(readB)
            assertTrue(readA!!.contains("Bank A"))
            assertFalse(readA.contains("Bank B"))
            assertTrue(readB!!.contains("Bank B"))
            assertFalse(readB.contains("Bank A"))

            DesktopSecurity.clearWorkspaceForAccount(emailA)
            assertNull(DesktopSecurity.readEncryptedCache(emailA))
            assertTrue(DesktopSecurity.readEncryptedCache(emailB)!!.contains("Bank B"))
        } finally {
            DesktopSecurity.clearWorkspaceForAccount(emailA)
            DesktopSecurity.clearWorkspaceForAccount(emailB)
        }
    }

    @Test
    fun pinCredentialAndGuideFlags_persistPerAccount() {
        val email = "unit-pin-${System.nanoTime()}@example.com"
        try {
            assertNull(DesktopSecurity.readPinCredential(email))
            assertFalse(DesktopSecurity.hasSeenUserGuide(email))

            val cred = PinCredential(
                hashBase64 = "aGFzaA==",
                saltBase64 = "c2FsdA==",
                updatedAtMs = 1_700_000_000_000L
            )
            DesktopSecurity.writePinCredential(email, cred)
            val restored = DesktopSecurity.readPinCredential(email)
            assertEquals(cred, restored)

            DesktopSecurity.markUserGuideSeen(email)
            assertTrue(DesktopSecurity.hasSeenUserGuide(email))
        } finally {
            DesktopSecurity.writePinCredential(email, null)
            DesktopSecurity.clearWorkspaceForAccount(email)
        }
    }

    @Test
    fun encryptedQueue_roundTripsAndClearsWithoutAffectingOtherAccounts() {
        val emailA = "unit-q-a@example.com"
        val emailB = "unit-q-b@example.com"
        try {
            DesktopSecurity.writePendingMutations("""[{"id":"q1","createdAt":10,"payloadJson":"{}"}]""", emailA)
            DesktopSecurity.writePendingMutations("""[{"id":"q2","createdAt":20,"payloadJson":"{}"}]""", emailB)

            assertTrue(DesktopSecurity.readPendingMutations(emailA)!!.contains("q1"))
            assertTrue(DesktopSecurity.readPendingMutations(emailB)!!.contains("q2"))

            DesktopSecurity.writePendingMutations("", emailA)
            val afterClear = DesktopSecurity.readPendingMutations(emailA)
            assertTrue(afterClear.isNullOrBlank())
            assertTrue(DesktopSecurity.readPendingMutations(emailB)!!.contains("q2"))
        } finally {
            DesktopSecurity.clearWorkspaceForAccount(emailA)
            DesktopSecurity.clearWorkspaceForAccount(emailB)
        }
    }

    @Test
    fun desktopAppUpdater_downloadRejectsInvalidUrlGracefully() {
        val badUpdate = com.samiy.financemanager.ui.model.UiUpdateInfo(
            latestVersion = "99.99.99",
            releaseNotes = "test",
            downloadUrl = "http://127.0.0.1:1/nonexistent.exe",
            fallbackUrl = "",
            isWindows = true
        )
        val res = DesktopAppUpdater.downloadInstaller(badUpdate) {}
        assertTrue(res.isFailure)
    }
}
