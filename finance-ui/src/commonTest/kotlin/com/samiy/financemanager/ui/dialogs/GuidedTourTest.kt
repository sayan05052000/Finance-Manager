package com.samiy.financemanager.ui.dialogs

import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.screens.PlanningSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GuidedTourTest {
    @Test
    fun sheetOwnerGetsFullTourIncludingHoldingsCardTxAndExactAddTxSteps() {
        val steps = buildGuidedTourSteps(
            sheetSyncEnabled = true,
            holdingsEnabled = true,
            allowVitalTableManagement = false,
            driveSyncEnabled = true,
            authLabel = "samiyasti@gmail.com",
            sampleAccount = "Axis Bank",
            sampleCard = "HDFC Millennia",
            sampleSip = "Parag Parikh Flexi Cap",
            hasLoans = true
        )

        assertEquals(18, steps.size)
        assertTrue(steps.any { it.target == TourTarget.HOLDINGS_TAB })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_BANKS && it.description.contains("+ Add Tx") })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_LOANS && it.description.contains("+ Add Tx") })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_CARD_TX && it.description.contains("+ Add Tx") })
        assertFalse(steps.any { it.target == TourTarget.ACCOUNTS_BANK_TX })
        assertFalse(steps.any { it.target == TourTarget.ACCOUNTS_LOAN_TX })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_SIPS })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_GOALS })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_INSURANCE })

        val accountStep = steps.first { it.target == TourTarget.AUTH_BUTTON }
        assertTrue(accountStep.description.contains("samiyasti"))
        assertTrue(accountStep.description.contains("Google Sheets"))
        assertTrue(accountStep.description.contains("Q badge"))
    }

    @Test
    fun standaloneUserWithoutBanksOrLoansGetsSixteenBaseStops() {
        val steps = buildGuidedTourSteps(
            sheetSyncEnabled = false,
            holdingsEnabled = false,
            allowVitalTableManagement = true,
            driveSyncEnabled = true,
            authLabel = "alex@gmail.com"
        )

        assertEquals(16, steps.size)
        assertFalse(steps.any { it.target == TourTarget.HOLDINGS_TAB })
        assertFalse(steps.any { it.target == TourTarget.ACCOUNTS_BANK_TX })
        assertFalse(steps.any { it.target == TourTarget.ACCOUNTS_LOAN_TX })
        assertFalse(steps.any { it.target == TourTarget.ACCOUNTS_CARD_TX })

        val banksStep = steps.first { it.target == TourTarget.ACCOUNTS_BANKS }
        assertTrue(banksStep.description.contains("+ Account"))
        assertEquals(PlanningSection.ACCOUNTS, banksStep.planningSection)
        assertEquals("banks", banksStep.scrollTarget)

        val loansStep = steps.first { it.target == TourTarget.ACCOUNTS_LOANS }
        assertTrue(loansStep.description.contains("+ Loan"))
        assertEquals(PlanningSection.ACCOUNTS, loansStep.planningSection)
        assertEquals("loans", loansStep.scrollTarget)
    }

    @Test
    fun standaloneUserWithExistingBanksLoansAndCardsAlsoGetsExactAddTxStops() {
        val steps = buildGuidedTourSteps(
            sheetSyncEnabled = false,
            holdingsEnabled = false,
            allowVitalTableManagement = true,
            driveSyncEnabled = false,
            authLabel = "alex@gmail.com",
            sampleAccount = "Kotak",
            sampleCard = "ICICI Coral",
            hasLoans = true
        )

        assertEquals(19, steps.size)
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_BANK_TX && it.description.contains("+ Add Tx") })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_LOAN_TX && it.description.contains("+ Add Tx") })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_CARD_TX && it.description.contains("+ Add Tx") })
    }
}
