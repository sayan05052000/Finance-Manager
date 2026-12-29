package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.FinanceCoreMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopModelsTest {

    @Test
    fun estimatedNetWorth_matchesAndroidFormula() {
        val db = DesktopDatabase(
            accounts = listOf(DesktopAccount("HDFC", 6566.14)),
            holdings = listOf(DesktopHolding(schemeName = "Fund A", currentValue = 422854.94)),
            loans = listOf(
                DesktopLoan("CREDIT CARD", -19176.12, isDebt = true),
                DesktopLoan("PAYMENT", 19176.12, isDebt = false)
            )
        )
        assertEquals(0.0, db.creditCardDueAmount(), 0.01)
        assertEquals(410244.96, db.estimatedNetWorth(), 0.01)
    }

    @Test
    fun calculateGoalBalance_computesLinkedAccountsAndMfs() {
        val db = DesktopDatabase(
            accounts = listOf(DesktopAccount("Slice", 1000.0)),
            holdings = listOf(DesktopHolding(schemeName = "Liquid", savingsType = "Emergency", currentValue = 20000.0))
        )
        val goal = DesktopGoal(
            name = "Backup",
            targetAmount = 50000.0,
            contributionJson = """{"accounts":{"Slice":0.5},"mutual_funds":[{"column":"catgory","value":"Emergency","percentage":0.25}]}"""
        )
        assertEquals(5500.0, db.calculateGoalBalance(goal), 0.01)
    }

    @Test
    fun transactionCycle_respectsSixthToFifthRule() {
        val jan4 = DesktopTransaction(date = "04/01/2026")
        assertTrue(jan4.isInCycle(2025, 12))
        assertFalse(jan4.isInCycle(2026, 1))
    }

    @Test
    fun resolveTransactionAmounts_supportsDoNotConsiderDebitCreditOrBoth() {
        assertEquals(250.0 to 0.0, FinanceCoreMath.resolveTransactionAmounts("Expense", "250", ""))
        assertEquals(0.0 to 5000.0, FinanceCoreMath.resolveTransactionAmounts("Income", "", "5000"))
        assertEquals(1200.0 to 0.0, FinanceCoreMath.resolveTransactionAmounts("Do not Consider", "1200", ""))
        assertEquals(0.0 to 800.0, FinanceCoreMath.resolveTransactionAmounts("Do not Consider", "", "800"))
        assertEquals(1000.0 to 1000.0, FinanceCoreMath.resolveTransactionAmounts("Do not Consider", "1000", "1000"))
    }

    @Test
    fun pendingQueue_serializesAndParsesCleanly() {
        val repo = DesktopRepository()
        val items = listOf(
            DesktopPendingMutation(id = "m1", createdAt = 100L, payloadJson = """{"action":"addTransaction"}""")
        )
        val encoded = repo.serializeQueue(items)
        val decoded = repo.parseQueue(encoded)
        assertEquals(1, decoded.size)
        assertEquals("m1", decoded[0].id)
        assertTrue(decoded[0].payloadJson.contains("addTransaction"))
    }

    @Test
    fun mfHoldingDelta_addsAndReversesBuyRedeemAndExhaustionAccurately() {
        val repo = DesktopRepository()
        val initialDb = DesktopDatabase(
            holdings = listOf(
                DesktopHolding(
                    schemeName = "Liquid Fund",
                    savingsType = "Emergency Mutual Fund",
                    units = 10.0,
                    avgBuyingNav = 500.0,
                    investedValue = 5000.0,
                    nav = 520.0,
                    currentValue = 5200.0
                )
            )
        )
        val buyTx = DesktopMfTransaction(
            schemeName = "Liquid Fund",
            subCategory = "Emergency Mutual Fund",
            units = 20.0,
            nav = 500.0,
            amount = 10000.0,
            actualInvested = 10000.0
        )
        val afterBuy = repo.applyMfTxHoldingDelta(initialDb, buyTx, reverse = false)
        assertEquals(30.0, afterBuy.holdings[0].units, 0.001)
        assertEquals(15000.0, afterBuy.holdings[0].investedValue, 0.01)

        val afterRevBuy = repo.applyMfTxHoldingDelta(afterBuy, buyTx, reverse = true)
        assertEquals(10.0, afterRevBuy.holdings[0].units, 0.001)
        assertEquals(5000.0, afterRevBuy.holdings[0].investedValue, 0.01)

        val fullRedeem = DesktopMfTransaction(
            schemeName = "Liquid Fund",
            subCategory = "Emergency Mutual Fund",
            units = -10.0,
            nav = 520.0,
            amount = -5200.0
        )
        val afterRedeem = repo.applyMfTxHoldingDelta(afterRevBuy, fullRedeem, reverse = false)
        assertTrue(afterRedeem.holdings.isEmpty())

        val afterRevRedeem = repo.applyMfTxHoldingDelta(afterRedeem, fullRedeem, reverse = true)
        assertEquals(1, afterRevRedeem.holdings.size)
        assertEquals(10.0, afterRevRedeem.holdings[0].units, 0.001)
        assertEquals(5200.0, afterRevRedeem.holdings[0].investedValue, 0.01)
    }

    @Test
    fun mfHoldingDelta_reversesTheMatchingSavingsBucketForDuplicateSchemes() {
        val repo = DesktopRepository()
        val db = DesktopDatabase(
            holdings = listOf(
                DesktopHolding(
                    schemeName = "Liquid Fund",
                    savingsType = "Kuvera Surplus(Family)",
                    source = "Kuvera",
                    units = 20.0,
                    investedValue = 2000.0,
                    avgBuyingNav = 100.0,
                    nav = 100.0,
                    currentValue = 2000.0
                ),
                DesktopHolding(
                    schemeName = "Liquid Fund",
                    savingsType = "Emergency Mutual Fund",
                    source = "Kuvera",
                    units = 15.0,
                    investedValue = 1500.0,
                    avgBuyingNav = 100.0,
                    nav = 100.0,
                    currentValue = 1500.0
                ),
                DesktopHolding(
                    schemeName = "Liquid Fund",
                    savingsType = "Emergency Mutual Fund",
                    source = "Groww",
                    units = 12.0,
                    investedValue = 1200.0,
                    avgBuyingNav = 100.0,
                    nav = 100.0,
                    currentValue = 1200.0
                )
            )
        )
        val tx = DesktopMfTransaction(
            schemeName = "Liquid Fund",
            platform = "Groww",
            subCategory = "Emergency Mutual Fund",
            units = 5.0,
            nav = 100.0,
            actualInvested = 500.0
        )

        val result = repo.applyMfTxHoldingDelta(db, tx, reverse = true)

        assertEquals(20.0, result.holdings[0].units, 0.001)
        assertEquals(15.0, result.holdings[1].units, 0.001)
        assertEquals(7.0, result.holdings[2].units, 0.001)
    }

    @Test
    fun uiMapper_producesCompleteSnapshotForComposeUi() {
        val db = DesktopDatabase(
            accounts = listOf(DesktopAccount("HDFC", 50000.0)),
            holdings = listOf(DesktopHolding(schemeName = "Nifty 50", schemeId = "INF123", savingsType = "Mutual Fund", units = 10.0, investedValue = 1000.0, currentValue = 1250.0, oneDayChange = 25.0)),
            mutualFundTransactions = listOf(DesktopMfTransaction(id = 1L, schemeName = "Nifty 50", fundCategory = "Equity", fundSubCategory = "Index", date = FinanceCoreMath.todayIstString())),
            creditCards = listOf(DesktopCreditCard(cardName = "Millennia", billedAmount = 2000.0, unbilledAmount = 500.0, dueDate = FinanceCoreMath.todayIstString())),
            loans = listOf(DesktopLoan(name = "PAYMENT", outstanding = 600.0, isDebt = false)),
            transactions = listOf(DesktopTransaction(id = 2679L, date = FinanceCoreMath.todayIstString(), credit = 0.0, debit = -1000.0, net = -1000.0, remainder = 14250.5, debitWithoutSign = 1000.0, subCategory = "Account Transfer", type = "Do not Consider", account = "SBI CREDIT")),
            sips = listOf(DesktopSip(fundName = "Nifty 50", currentSip = 5000.0, currentMonth = "Nov 2026")),
            goals = listOf(DesktopGoal(name = "Emergency", targetAmount = 100000.0, currentAmount = 25000.0))
        )
        val snap = DesktopUiMapper.toSnapshot(db, emptyList(), version = 42L, appVersion = "5.2")
        assertEquals(51250.0, snap.estimatedNetWorth, 0.01)
        assertEquals(50000.0, snap.totalBankBalance, 0.01)
        assertEquals(1250.0, snap.totalHoldingsCurrent, 0.01)
        assertEquals("INF123", snap.holdings.first().schemeId)
        assertEquals("Index", snap.mutualFundTransactions.first().fundSubCategory)
        assertEquals(5000.0, snap.totalSipMonthly, 0.01)
        assertEquals(1900.0, snap.creditCardDueAmount, 0.01)
        assertEquals(600.0, snap.creditCardPaymentBalance, 0.01)
        assertEquals(14250.5, snap.transactions[0].remainder, 0.01)
        assertEquals("Feb 2026", DesktopUiMapper.nextMonthLabel("Jan 2026"))
        assertEquals(1, snap.reminders.size)
    }

    @Test
    fun uiMapper_usesCurrentAppVersionForVisibleUi() {
        val snapshot = DesktopUiMapper.toSnapshot(DesktopDatabase(), emptyList(), version = 1L)

        assertEquals("18.1.0", snapshot.appVersion)
    }

    @Test
    fun unsyncedPaymentFallback_andTransferDelta_updateLoanAndCcDue() {
        val db = DesktopDatabase(
            accounts = listOf(DesktopAccount("HDFC", 25000.0)),
            creditCards = listOf(DesktopCreditCard(cardName = "Cred", billedAmount = 2000.0, unbilledAmount = 8000.0)),
            loans = listOf(DesktopLoan("PAYMENT", 0.0, isDebt = false)),
            transactions = listOf(
                DesktopTransaction(
                    id = 500L,
                    date = "07/12/2026",
                    loans = "PAYMENT",
                    credit = 4500.0,
                    net = 4500.0,
                    remainder = 4500.0
                )
            )
        )
        val snap = DesktopUiMapper.toSnapshot(db, emptyList(), version = 1L, appVersion = "5.9")
        assertEquals(4500.0, snap.creditCardPaymentBalance, 0.01)
        assertEquals(5500.0, snap.creditCardDueAmount, 0.01)
        assertEquals(4500.0, snap.loans.first { it.name == "PAYMENT" }.outstanding, 0.01)
    }

    @Test
    fun accountScopedPin_isolatesByNormalizedEmailAndBlocksSignedOutAccess() {
        assertNull(DesktopSecurity.pinFileForAccount(null))
        assertNull(DesktopSecurity.pinFileForAccount("   "))
        assertNull(DesktopSecurity.readPinCredential(null))
        assertNull(DesktopSecurity.readPinCredential("   "))

        val aliceLower = DesktopSecurity.pinFileForAccount("alice@example.com")!!
        val aliceUpper = DesktopSecurity.pinFileForAccount("  ALICE@Example.COM ")!!
        val bob = DesktopSecurity.pinFileForAccount("bob@example.com")!!

        assertEquals(aliceLower.name, aliceUpper.name)
        assertNotEquals(aliceLower.name, bob.name)
        assertTrue(aliceLower.name.startsWith("pin_"))
        assertTrue(aliceLower.name.endsWith(".enc"))
    }

    @Test
    fun sanitizeContaminatedPreV68IfNeeded_clearsNonSheetLegacyDefaultsOnlyWhenEmpty() {
        val repo = DesktopRepository(gasUrl = "http://localhost", apiSecret = "")
        val legacyDb = DesktopDatabase(
            goals = listOf(DesktopGoal(name = "Health And Life Insurance", targetAmount = 60000.0)),
            insurance = listOf(DesktopInsurance(policyNumber = "438739536", premiumAmount = 12000.0))
        )

        // Sheet-authorized owner account is preserved untouched
        val ownerDb = repo.sanitizeContaminatedPreV68IfNeeded(legacyDb, "samiyasti@gmail.com")
        assertEquals(1, ownerDb.goals.size)
        assertEquals(1, ownerDb.insurance.size)

        // Non-Sheet user who already created real accounts is preserved untouched
        val realNonSheetDb = legacyDb.copy(accounts = listOf(DesktopAccount("HDFC", 5000.0)))
        val keptDb = repo.sanitizeContaminatedPreV68IfNeeded(realNonSheetDb, "realuser@example.com")
        assertEquals(1, keptDb.goals.size)
        assertEquals(1, keptDb.insurance.size)

        // Non-Sheet user with empty core workspace gets legacy hardcoded defaults stripped
        val tempEmail = "unit-test-sanitizer-v69@example.com"
        try {
            val cleaned = repo.sanitizeContaminatedPreV68IfNeeded(legacyDb, tempEmail)
            assertTrue(cleaned.goals.isEmpty())
            assertTrue(cleaned.insurance.isEmpty())
            assertTrue(DesktopSecurity.readWorkspaceResetAtMs(tempEmail) > 0L)
        } finally {
            DesktopSecurity.clearWorkspaceForAccount(tempEmail)
        }
    }

    @Test
    fun accountScopedMetadata_isolatesRevisionAndFlushedIdsByEmail() {
        val emailA = "scope-test-a@example.com"
        val emailB = "scope-test-b@example.com"
        try {
            DesktopSecurity.writeDbRevision("rev-A", emailA)
            DesktopSecurity.writeLastSheetSyncAtMs(1111L, emailA)
            DesktopSecurity.writeFlushedSyncIds(listOf("tx:a1"), emailA)

            assertEquals("rev-A", DesktopSecurity.readDbRevision(emailA))
            assertEquals(1111L, DesktopSecurity.readLastSheetSyncAtMs(emailA))
            assertEquals(listOf("tx:a1"), DesktopSecurity.readFlushedSyncIds(emailA))

            assertNull(DesktopSecurity.readDbRevision(emailB))
            assertEquals(0L, DesktopSecurity.readLastSheetSyncAtMs(emailB))
            assertTrue(DesktopSecurity.readFlushedSyncIds(emailB).isEmpty())
        } finally {
            DesktopSecurity.clearWorkspaceForAccount(emailA)
            DesktopSecurity.clearWorkspaceForAccount(emailB)
        }
    }

    @Test
    fun snapshot_withHoldingsDisabled_stripsHoldingsAndExcludesFromNetWorth() {
        val db = DesktopDatabase(
            accounts = listOf(DesktopAccount("HDFC", 20000.0)),
            holdings = listOf(DesktopHolding(schemeName = "Axis Small Cap", currentValue = 150000.0, investedValue = 100000.0, oneDayChange = 500.0)),
            mutualFundTransactions = listOf(DesktopMfTransaction(id = 1L, schemeName = "Axis Small Cap", units = 100.0, nav = 150.0))
        )
        val snapEnabled = DesktopUiMapper.toSnapshot(db, emptyList(), version = 1L, holdingsEnabled = true)
        assertEquals(1, snapEnabled.holdings.size)
        assertEquals(170000.0, snapEnabled.estimatedNetWorth, 0.01)

        val snapDisabled = DesktopUiMapper.toSnapshot(db, emptyList(), version = 1L, holdingsEnabled = false)
        assertTrue(snapDisabled.holdings.isEmpty())
        assertTrue(snapDisabled.mutualFundTransactions.isEmpty())
        assertTrue(snapDisabled.savingsBreakdown.isEmpty())
        assertEquals(0.0, snapDisabled.totalHoldingsCurrent, 0.01)
        assertEquals(0.0, snapDisabled.totalHoldingsInvested, 0.01)
        assertEquals(0.0, snapDisabled.totalHoldingsOneDayChange, 0.01)
        assertEquals(20000.0, snapDisabled.estimatedNetWorth, 0.01)
    }

    @Test
    fun customCycleStartDay_recalculatesBoundsAndRebucketsTransactions() {
        val today = FinanceCoreMath.currentIstDate()
        val (calYear, calMonth) = FinanceCoreMath.cycleForDate(today, cycleStartDay = 1)
        val (calStart, calEnd) = FinanceCoreMath.cycleBounds(calYear, calMonth, cycleStartDay = 1)
        val txDateOnThird = String.format("%02d/%02d/%04d", 3, calMonth, calYear)

        val db = DesktopDatabase(
            cycleStartDay = 1,
            budget = listOf(DesktopBudget(year = calYear, month = "Custom", monthNumber = calMonth, budget = 25000.0)),
            transactions = listOf(
                DesktopTransaction(
                    id = 1L,
                    date = txDateOnThird,
                    debit = -1200.0,
                    debitWithoutSign = 1200.0,
                    net = -1200.0,
                    type = "Expense",
                    subCategory = "Food",
                    year = calYear,
                    month = if (calMonth == 1) 12 else calMonth - 1
                )
            )
        )
        val snap = DesktopUiMapper.toSnapshot(db, emptyList(), version = 1L, holdingsEnabled = false)
        assertEquals(1, snap.currentCycle.cycleStartDay)
        assertEquals(FinanceCoreMath.formatDisplayDate(calStart.toString()), snap.currentCycle.cycleStart)
        assertEquals(FinanceCoreMath.formatDisplayDate(calEnd.toString()), snap.currentCycle.cycleEnd)
        assertEquals(1200.0, snap.currentCycle.totalSpend, 0.01)
        assertEquals(calYear, snap.transactions[0].cycleYear)
        assertEquals(calMonth, snap.transactions[0].cycleMonth)
    }

    @Test
    fun driveSyncOptIn_defaultsOffForOtherUsersAndPersistsPerAccount() {
        val otherEmail = "optional-drive-test@example.com"
        try {
            assertTrue(DesktopSecurity.isDriveSyncEnabled("samiyasti@gmail.com"))
            assertFalse(DesktopSecurity.isDriveSyncEnabled(otherEmail))

            DesktopSecurity.setDriveSyncEnabled(true, otherEmail)
            assertTrue(DesktopSecurity.isDriveSyncEnabled(otherEmail))

            DesktopSecurity.setDriveSyncEnabled(false, otherEmail)
            assertFalse(DesktopSecurity.isDriveSyncEnabled(otherEmail))
        } finally {
            DesktopSecurity.clearWorkspaceForAccount(otherEmail)
        }
    }
}
