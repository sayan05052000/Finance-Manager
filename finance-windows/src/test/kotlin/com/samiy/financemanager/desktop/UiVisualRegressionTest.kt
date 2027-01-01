package com.samiy.financemanager.desktop

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.samiy.financemanager.ui.FinMngrApp
import com.samiy.financemanager.ui.dialogs.CashflowCalendarDialog
import com.samiy.financemanager.ui.dialogs.WhatIfSimulatorDialog
import com.samiy.financemanager.ui.model.BudgetDraft
import com.samiy.financemanager.ui.model.CardDraft
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.FinMngrHostCallbacks
import com.samiy.financemanager.ui.model.FinMngrHostState
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.FinMngrUiActions
import com.samiy.financemanager.ui.model.MfTxDraft
import com.samiy.financemanager.ui.model.PolicyDraft
import com.samiy.financemanager.ui.model.SipDraft
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiBudget
import com.samiy.financemanager.ui.model.UiCategoryGroup
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiCycleSummary
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiExpenseTracker
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiHolding
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiMfTransaction
import com.samiy.financemanager.ui.model.UiSavingsBreakdown
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.CategoryIconController
import com.samiy.financemanager.ui.theme.FinMngrTheme
import com.samiy.financemanager.ui.theme.FinMngrUiPrefsController
import org.jetbrains.skia.EncodedImageFormat
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Permanent headless Compose visual regression suite rendered via Skiko ImageComposeScene.
 * Verifies every major screen, dialog, and light/dark theme renders non-blank pixels without crashes
 * and saves PNG artifacts to `finmngr.visualTestsDir` for CI inspection.
 */
class UiVisualRegressionTest {

    private val outDir: File by lazy {
        val path = System.getProperty("finmngr.visualTestsDir")
            ?.takeIf { it.isNotBlank() }
            ?: "build/visual-tests"
        File(path).apply { mkdirs() }
    }

    private fun sampleSnapshot(): UiDatabaseSnapshot = UiDatabaseSnapshot(
        currentCycle = UiCycleSummary(
            cycleName = "Dec 2026",
            cycleMonth = "December",
            cycleYear = 2026,
            cycleMonthNumber = 12,
            cycleStartDay = 6,
            cycleStart = "06/12/2026",
            cycleEnd = "05/01/2027",
            daysLeft = 10,
            budget = 40_000.0,
            totalSpend = 24_500.0,
            remainder = 15_500.0,
            canSpendPerDay = 1_550.0,
            interestThisCycle = 320.0,
            totalReceivables = 2_000.0
        ),
        totalBankBalance = 148_500.0,
        totalHoldingsCurrent = 198_000.0,
        totalHoldingsInvested = 160_000.0,
        totalHoldingsOneDayChange = 1_240.0,
        totalHoldingsOneDayPct = 0.63,
        totalHoldingsReturns = 38_000.0,
        totalHoldingsRoi = 23.75,
        estimatedNetWorth = 682_000.0,
        totalLoanDebt = 12_000.0,
        totalReceivables = 4_500.0,
        accounts = listOf(
            UiAccount("HDFC Savings", 98_500.0),
            UiAccount("SBI", 50_000.0)
        ),
        loans = listOf(
            UiLoan("CREDIT CARD", 12_000.0, interestRate = 0.0, isDebt = true)
        ),
        creditCards = listOf(
            UiCreditCard(1, "HDFC Regalia", 12_000.0, 4_200.0, "15/01/2027", status = "Unpaid", daysRemaining = 13, isDueSoon = true)
        ),
        holdings = listOf(
            UiHolding("Parag Parikh Flexi Cap", savingsType = "Equity", units = 210.5, investedValue = 160_000.0, currentValue = 198_000.0, returns = 38_000.0, absReturn = 23.75, oneDayChange = 1_240.0, oneDayChangePercent = 0.63)
        ),
        savingsBreakdown = listOf(
            UiSavingsBreakdown("Equity", 1, 198_000.0, 160_000.0, 1_240.0, 0.63)
        ),
        sips = listOf(
            UiSip("Parag Parikh Flexi Cap", "Core", 10_000.0, "Jan", "Not Paid", 10_000.0, "Feb", "Not Paid", "HDFC Savings", "Groww")
        ),
        goals = listOf(
            UiGoal(
                name = "Emergency Fund",
                targetAmount = 300_000.0,
                currentAmount = 185_000.0,
                resolvedCurrent = 185_000.0,
                achievedPercent = 61.67,
                savingAllocationPercent = 100.0,
                contributionJson = "{}",
                contributionSummary = "HDFC Savings: 100%"
            )
        ),
        insurance = listOf(
            UiInsurance(
                policyNumber = "LIC-9988",
                subCategory = "Term Life Plan",
                category = "Life",
                premiumAmount = 18_500.0,
                dueDate = "20/01/2027",
                formattedDueDate = "20/01/2027",
                daysRemaining = 18L,
                isLicOrTataAia = true,
                isDueSoon = false
            )
        ),
        categories = listOf(
            UiCategoryGroup("Living", listOf("Food", "Groceries", "Transit"))
        ),
        allSubCategories = listOf("Food", "Groceries", "Transit", "Salary"),
        transactions = listOf(
            UiTransaction(1L, "tx-1", "10/12/2026", "10/12/2026", 20261210L, 0.0, -750.0, -750.0, 98_500.0, 750.0, "Living", "Food", "Expense", "HDFC Savings", "", 2026, 12, 2026, 12, "December 2026", "Dinner", "", true, "", "CLEAN"),
            UiTransaction(2L, "tx-2", "09/12/2026", "09/12/2026", 20261209L, 4_500.0, 0.0, 4_500.0, 99_250.0, 0.0, "Income", "Cashback", "Income", "SBI", "", 2026, 12, 2026, 12, "December 2026", "Card reward", "", true, "", "CLEAN")
        ),
        expenseTracker = listOf(
            UiExpenseTracker("Living", "Food", 6_800.0, 5_400.0, -1_400.0, isSaving = true, isGood = true),
            UiExpenseTracker("Living", "Groceries", 4_100.0, 5_600.0, 1_500.0, isSaving = false, isGood = false)
        ),
        budget = listOf(
            UiBudget(2026, "November", 11, 38_000.0, 34_200.0, 3_800.0, 0.0, 12_000.0),
            UiBudget(2026, "December", 12, 40_000.0, 24_500.0, 15_500.0, 1_550.0, 10_000.0)
        ),
        appVersion = "26.0.0"
    )

    private val noopActions = object : FinMngrUiActions {
        override fun onSync(force: Boolean) {}
        override fun onToggleTheme() {}
        override fun onTogglePrivacy() {}
        override fun onOpenAccountDialog() {}
        override fun onSaveTransaction(draft: TxDraft) {}
        override fun onDeleteTransaction(tx: UiTransaction) {}
        override fun onSortTransactionsByDate() {}
        override fun onAddMfTransaction(draft: MfTxDraft) {}
        override fun onDeleteMfTransaction(tx: UiMfTransaction) {}
        override fun onAdvanceSipCycle(sip: UiSip) {}
        override fun onUpdateSipStatus(sip: UiSip, whichMonth: String, status: String) {}
        override fun onSaveSip(draft: SipDraft, isEdit: Boolean) {}
        override fun onDeleteSip(fundName: String) {}
        override fun onAddCreditCard(draft: CardDraft) {}
        override fun onUpdateCreditCard(draft: CardDraft) {}
        override fun onMarkCardBilled(card: UiCreditCard) {}
        override fun onMarkCardPaid(card: UiCreditCard) {}
        override fun onSaveGoal(draft: GoalDraft) {}
        override fun onDeleteGoal(goalName: String) {}
        override fun onAddPolicy(draft: PolicyDraft) {}
        override fun onUpdatePolicy(draft: PolicyDraft) {}
        override fun onDiscardQueueItem(category: String, index: Int) {}
        override fun onClearQueue() {}
        override fun onCopyText(text: String) {}
        override fun onHapticTick() {}
        override fun onHapticConfirm() {}
    }

    private fun renderAndVerify(
        name: String,
        width: Int,
        height: Int,
        content: @androidx.compose.runtime.Composable () -> Unit
    ) {
        val scene = ImageComposeScene(width = width, height = height, density = Density(1f), content = content)
        try {
            scene.render(nanoTime = 0L)
            val image = scene.render(nanoTime = 500_000_000L)
            val png = image.encodeToData(EncodedImageFormat.PNG)
            assertNotNull("$name PNG encode failed", png)
            val bytes = png!!.bytes
            assertTrue("$name PNG unexpectedly small (${bytes.size} B)", bytes.size > 4_000)

            // Assert image isn't a flat single-color screen by sampling a grid
            val bitmap = org.jetbrains.skia.Bitmap.makeFromImage(image)
            val colors = HashSet<Int>()
            for (y in 20 until height - 20 step 40) {
                for (x in 20 until width - 20 step 40) {
                    colors.add(bitmap.getColor(x, y))
                }
            }
            assertTrue("$name rendered too few distinct colors (${colors.size})", colors.size >= 8)
            File(outDir, "$name.png").writeBytes(bytes)
        } finally {
            scene.close()
        }
    }

    @Test
    fun renderCoreScreensAndDialogs_darkAndLightThemes() {
        val snap = sampleSnapshot()
        val scopedPrefs = FinMngrUiPrefsController(initialReducedMotion = true)
        val scopedIcons = CategoryIconController()

        listOf(
            Triple("overview_dark_desktop", 1280 to 800, Triple(true, "obsidian_emerald", FinMngrTab.OVERVIEW)),
            Triple("cycle_coral_mobile", 390 to 844, Triple(false, "coral_pop", FinMngrTab.CYCLE)),
            Triple("ledger_dark_mobile", 390 to 844, Triple(true, "obsidian_emerald", FinMngrTab.LEDGER)),
            Triple("holdings_dark_desktop", 1280 to 800, Triple(true, "midnight_sapphire", FinMngrTab.HOLDINGS)),
            Triple("accounts_light_desktop", 1280 to 800, Triple(false, "mist_light", FinMngrTab.ACCOUNTS))
        ).forEach { (name, dims, cfg) ->
            renderAndVerify(name, dims.first, dims.second) {
                FinMngrTheme(
                    darkTheme = cfg.first,
                    themePresetId = cfg.second,
                    uiPrefs = scopedPrefs,
                    categoryIcons = scopedIcons
                ) {
                    FinMngrApp(
                        hostState = FinMngrHostState(
                            snapshot = snap,
                            darkTheme = cfg.first,
                            themePresetId = cfg.second,
                            privacyMasked = false,
                            isSyncing = false,
                            activeTab = cfg.third
                        ),
                        callbacks = FinMngrHostCallbacks(onSelectTab = {}),
                        actions = noopActions
                    )
                }
            }
        }

        renderAndVerify("cashflow_calendar_desktop", 760, 760) {
            FinMngrTheme(darkTheme = true, themePresetId = "obsidian_emerald", uiPrefs = scopedPrefs, categoryIcons = scopedIcons) {
                CashflowCalendarDialog(snapshot = snap, privacyMasked = false, onQuickLogExpense = {}, onDismiss = {})
            }
        }
        renderAndVerify("whatif_simulator_light", 640, 700) {
            FinMngrTheme(darkTheme = false, themePresetId = "coral_pop", uiPrefs = scopedPrefs, categoryIcons = scopedIcons) {
                WhatIfSimulatorDialog(snapshot = snap, privacyMasked = false, initialTab = 0, onDismiss = {})
            }
        }
    }
}
