package com.samiy.financemanager.ui.dialogs

import com.samiy.financemanager.ui.components.TourTarget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GuidedTourTest {
    @Test
    fun sheetOwnerGetsFullTenStepTourIncludingHoldingsAndQueueGuidance() {
        val steps = buildGuidedTourSteps(
            sheetSyncEnabled = true,
            holdingsEnabled = true,
            allowVitalTableManagement = false,
            driveSyncEnabled = true,
            authLabel = "samiyasti@gmail.com",
            sampleAccount = "Axis Bank",
            sampleCard = "HDFC Millennia",
            sampleSip = "Parag Parikh Flexi Cap"
        )

        assertEquals(TourTarget.entries.size, steps.size)
        assertEquals(TourTarget.entries.toSet(), steps.map { it.target }.toSet())
        assertTrue(steps.any { it.target == TourTarget.HOLDINGS_TAB })

        val accountStep = steps.first { it.target == TourTarget.AUTH_BUTTON }
        assertTrue(accountStep.description.contains("samiyasti"))
        assertTrue(accountStep.description.contains("Google Sheets"))
        assertTrue(accountStep.description.contains("Q badge"))

        val chatStep = steps.first { it.target == TourTarget.CHAT_BUTTON }
        assertTrue(chatStep.exampleText.contains("Axis Bank"))
        assertTrue(chatStep.exampleText.contains("Parag Parikh"))

        val accountsStep = steps.first { it.target == TourTarget.ACCOUNTS_TAB }
        assertTrue(accountsStep.description.contains("HDFC Millennia"))
    }

    @Test
    fun standaloneUserWithDriveGetsNineStepTourWithoutHoldingsAndWithCycleSetup() {
        val steps = buildGuidedTourSteps(
            sheetSyncEnabled = false,
            holdingsEnabled = false,
            allowVitalTableManagement = true,
            driveSyncEnabled = true,
            authLabel = "alex@gmail.com"
        )

        assertEquals(TourTarget.entries.size - 1, steps.size)
        assertFalse(steps.any { it.target == TourTarget.HOLDINGS_TAB })
        assertTrue(steps.any { it.target == TourTarget.OVERVIEW_TAB })
        assertTrue(steps.any { it.target == TourTarget.CYCLE_STRIP })
        assertTrue(steps.any { it.target == TourTarget.AUTH_BUTTON })

        val cycleStep = steps.first { it.target == TourTarget.CYCLE_TAB }
        assertTrue(cycleStep.description.contains("cycle start day"))

        val accountsStep = steps.first { it.target == TourTarget.ACCOUNTS_TAB }
        assertTrue(accountsStep.description.contains("+ Account"))

        val authStep = steps.first { it.target == TourTarget.AUTH_BUTTON }
        assertTrue(authStep.title.contains("Google Drive Backup ON"))
        assertTrue(authStep.description.contains("alex"))
    }

    @Test
    fun localOnlyUserGetsPrivateLocalSyncGuidanceWithoutHoldings() {
        val steps = buildGuidedTourSteps(
            sheetSyncEnabled = false,
            holdingsEnabled = false,
            allowVitalTableManagement = true,
            driveSyncEnabled = false,
            authLabel = "Local Only"
        )

        assertEquals(TourTarget.entries.size - 1, steps.size)
        assertFalse(steps.any { it.target == TourTarget.HOLDINGS_TAB })

        val authStep = steps.first { it.target == TourTarget.AUTH_BUTTON }
        assertTrue(authStep.description.contains("100% locally"))
        assertTrue(authStep.description.contains("optional Drive backup"))

        val menuStep = steps.first { it.target == TourTarget.MENU_BUTTON }
        assertTrue(menuStep.description.contains("Wi-Fi"))
        assertTrue(menuStep.exampleText.contains("purple Book"))
    }
}
