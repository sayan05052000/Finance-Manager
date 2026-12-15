package com.samiy.financemanager.ui.dialogs

import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.screens.PlanningSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GuidedTourTest {
    @Test
    fun sheetOwnerGetsFullSeventeenStepTourIncludingHoldingsAndAllAccountSections() {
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

        assertEquals(17, steps.size)
        assertTrue(steps.any { it.target == TourTarget.HOLDINGS_TAB })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_BANKS })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_LOANS })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_CARDS })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_SIPS })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_GOALS })
        assertTrue(steps.any { it.target == TourTarget.ACCOUNTS_INSURANCE })

        val accountStep = steps.first { it.target == TourTarget.AUTH_BUTTON }
        assertTrue(accountStep.description.contains("samiyasti"))
        assertTrue(accountStep.description.contains("Google Sheets"))
        assertTrue(accountStep.description.contains("Q badge"))

        val chatStep = steps.first { it.target == TourTarget.CHAT_BUTTON }
        assertTrue(chatStep.exampleText.contains("Axis Bank"))
        assertTrue(chatStep.exampleText.contains("Parag Parikh"))

        val cardsStep = steps.first { it.target == TourTarget.ACCOUNTS_CARDS }
        assertTrue(cardsStep.exampleText.contains("HDFC Millennia"))
    }

    @Test
    fun standaloneUserWithDriveGetsSixteenStepTourCoveringBanksLoansCardsSipsGoalsAndInsurance() {
        val steps = buildGuidedTourSteps(
            sheetSyncEnabled = false,
            holdingsEnabled = false,
            allowVitalTableManagement = true,
            driveSyncEnabled = true,
            authLabel = "alex@gmail.com"
        )

        assertEquals(16, steps.size)
        assertFalse(steps.any { it.target == TourTarget.HOLDINGS_TAB })
        assertTrue(steps.any { it.target == TourTarget.OVERVIEW_TAB })
        assertTrue(steps.any { it.target == TourTarget.CYCLE_STRIP })
        assertTrue(steps.any { it.target == TourTarget.GUIDE_BUTTON })

        val cycleStep = steps.first { it.target == TourTarget.CYCLE_ACTIONS }
        assertTrue(cycleStep.description.contains("cycle starts"))

        val banksStep = steps.first { it.target == TourTarget.ACCOUNTS_BANKS }
        assertTrue(banksStep.description.contains("+ Account"))
        assertEquals(PlanningSection.ACCOUNTS, banksStep.planningSection)
        assertEquals("banks", banksStep.scrollTarget)

        val loansStep = steps.first { it.target == TourTarget.ACCOUNTS_LOANS }
        assertTrue(loansStep.description.contains("+ Loan"))
        assertEquals(PlanningSection.ACCOUNTS, loansStep.planningSection)
        assertEquals("loans", loansStep.scrollTarget)

        val cardsStep = steps.first { it.target == TourTarget.ACCOUNTS_CARDS }
        assertTrue(cardsStep.description.contains("+ Add Card"))
        assertEquals(PlanningSection.CARDS, cardsStep.planningSection)

        val sipsStep = steps.first { it.target == TourTarget.ACCOUNTS_SIPS }
        assertTrue(sipsStep.description.contains("+ Add SIP"))
        assertEquals(PlanningSection.SIPS, sipsStep.planningSection)

        val goalsStep = steps.first { it.target == TourTarget.ACCOUNTS_GOALS }
        assertTrue(goalsStep.description.contains("+ Add Goal"))
        assertEquals(PlanningSection.GOALS, goalsStep.planningSection)

        val insStep = steps.first { it.target == TourTarget.ACCOUNTS_INSURANCE }
        assertTrue(insStep.description.contains("+ Add Policy"))
        assertEquals(PlanningSection.INSURANCE, insStep.planningSection)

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

        assertEquals(16, steps.size)
        assertFalse(steps.any { it.target == TourTarget.HOLDINGS_TAB })

        val authStep = steps.first { it.target == TourTarget.AUTH_BUTTON }
        assertTrue(authStep.description.contains("100% locally"))
        assertTrue(authStep.description.contains("optional Drive backup"))

        val menuStep = steps.first { it.target == TourTarget.MENU_BUTTON }
        assertTrue(menuStep.description.contains("Wi-Fi"))
    }
}
