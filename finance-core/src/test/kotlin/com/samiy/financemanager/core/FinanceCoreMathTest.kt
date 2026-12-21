package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FinanceCoreMathTest {

    @Test
    fun cycleSixthToFifth_matchesRules() {
        assertTrue(FinanceCoreMath.isTransactionInCycle(0, 0, "04/01/2026", 2025, 12))
        assertFalse(FinanceCoreMath.isTransactionInCycle(0, 0, "04/01/2026", 2026, 1))
        assertTrue(FinanceCoreMath.isTransactionInCycle(0, 0, "06/01/2026", 2026, 1))
    }

    @Test
    fun calculateGoalBalance_computesAccountAndMfWeightedSum() {
        val json = """{"accounts":{"Slice":0.5},"mutual_funds":[{"column":"catgory","value":"Emergency","percentage":0.25}]}"""
        val total = FinanceCoreMath.calculateGoalBalance(
            json,
            mapOf("Slice" to 2000.0),
            mapOf("Emergency" to 12000.0),
            0.0
        )
        assertEquals(4000.0, total, 0.01)
    }

    @Test
    fun suggestSubCategory_matchesHistoryAndKeywords() {
        val options = listOf("Food", "Groceries", "Transit", "Utilities")
        val byHistory = FinanceCoreMath.suggestSubCategory(
            "Uber airport",
            options,
            mapOf("Uber office" to "Transit")
        )
        assertEquals("Transit", byHistory)

        val byKeyword = FinanceCoreMath.suggestSubCategory("Swiggy lunch", options)
        assertEquals("Food", byKeyword)

        assertNull(FinanceCoreMath.suggestSubCategory("x", options))
    }

    @Test
    fun syncProtocol_buildsValidBatchPayloadAndValidatesIds() {
        val sid = SyncProtocol.newSyncId()
        assertTrue(SyncProtocol.isValidSyncId(sid))
        assertFalse(SyncProtocol.isValidSyncId("Done"))
        assertFalse(SyncProtocol.isValidSyncId(""))

        val payload = SyncProtocol.buildBatchPushAndPullPayload(
            dirtyTxJsonList = listOf("""{"syncId":"$sid","type":"Expense","debitWithoutSign":150}"""),
            tombstones = listOf(SyncTombstone(entityType = "transaction", syncId = "deadbeef-1234")),
            rawActionsJsonList = listOf("""{"action":"updateSipStatus","fundName":"Axis"}"""),
            ifRevision = "12345",
            force = false
        )
        assertTrue(payload.contains("batchPushAndPull"))
        assertTrue(payload.contains(sid))
        assertTrue(payload.contains("deadbeef-1234"))
        assertTrue(payload.contains("updateSipStatus"))
    }

    @Test
    fun `formatters and pending queue description work consistently`() {
        assertEquals("₹12,500", FinanceCoreMath.formatInrCompact(12500.0))
        assertEquals("-₹450.50", FinanceCoreMath.formatInrCompact(-450.5))
        assertEquals("42.5u", FinanceCoreMath.formatUnitsCompact(42.50))
        assertTrue(FinanceCoreMath.formatBankAccountLabel("PNB", 5975.0).contains("PNB • ₹5,975"))
        assertTrue(FinanceCoreMath.formatCreditCardLabel("Cred", 2000.0, 500.0).contains("Billed: ₹2,000"))
        assertTrue(FinanceCoreMath.formatHoldingLabel("Nifty 50", 12.25, 3100.0, 253.0).contains("12.25u"))

        val state = PendingSyncState(
            dirtyTransactions = mutableListOf("""{"op":"add","type":"Expense","subCategory":"Food","debitWithoutSign":250,"date":"01/12/2026","account":"PNB"}"""),
            tombstones = mutableListOf(SyncTombstone(entityType = "transaction", id = 99L, subCategory = "Transit", date = "30/11/2026")),
            rawActions = mutableListOf("""{"action":"addGoal","goal":{"name":"Emergency"}}""")
        )
        val items = SyncProtocol.describePendingState(state)
        assertEquals(3, items.size)
        assertTrue(items[0].summary.contains("Food"))
        assertTrue(items[1].summary.contains("#99"))
        assertTrue(items[2].summary.contains("Emergency"))

        assertTrue(SyncProtocol.removeQueuedItem(state, "tx", 0))
        assertEquals(2, state.totalPendingCount())
        assertTrue(SyncProtocol.removeQueuedItem(state, "tombstone", 0))
        assertEquals(1, state.totalPendingCount())
    }

    @Test
    fun `mf holding delta, cycle daysLeft, and sinceYear merge behave deterministically`() {
        assertEquals(5, FinanceCoreMath.computeCycleDaysLeft(2026, 11, LocalDate.of(2026, 12, 1)))
        assertEquals(1, FinanceCoreMath.computeCycleDaysLeft(2026, 11, LocalDate.of(2026, 12, 5)))

        val buyDelta = FinanceCoreMath.computeMfHoldingDelta(
            prevUnits = 10.0,
            prevInvested = 5000.0,
            holdingNav = 520.0,
            holdingAvgNav = 500.0,
            holdingCurrentValue = 5200.0,
            deltaUnits = 10.0,
            txCost = 5200.0,
            txNav = 520.0,
            reverse = false
        )
        assertFalse(buyDelta.removeHolding)
        assertEquals(20.0, buyDelta.units, 0.001)
        assertEquals(10200.0, buyDelta.investedValue, 0.01)

        val fullRedeem = FinanceCoreMath.computeMfHoldingDelta(
            prevUnits = 20.0,
            prevInvested = 10200.0,
            holdingNav = 520.0,
            holdingAvgNav = 510.0,
            holdingCurrentValue = 10400.0,
            deltaUnits = -20.0,
            txCost = 10400.0,
            txNav = 520.0,
            reverse = false
        )
        assertTrue(fullRedeem.removeHolding)

        assertEquals(0, SyncProtocol.computeIncrementalSinceYear(true, true, 2026))
        assertEquals(0, SyncProtocol.computeIncrementalSinceYear(false, false, 2026))
        assertEquals(2025, SyncProtocol.computeIncrementalSinceYear(false, true, 2026))

        val older = listOf(2023 to "old23", 2024 to "old24", 2025 to "stale25")
        val fresh = listOf(2025 to "fresh25", 2026 to "fresh26")
        val merged = SyncProtocol.mergeSinceYearTransactions(older, fresh, 2025) { it.first }
        assertEquals(listOf("fresh25", "fresh26", "old23", "old24"), merged.map { it.second })

        assertEquals("Slice Credit Card", FinanceCoreMath.resolveTaggedCreditCard("CREDIT CARD", "  Slice Credit Card "))
        assertEquals("", FinanceCoreMath.resolveTaggedCreditCard("credit card", ""))
        assertEquals("", FinanceCoreMath.resolveTaggedCreditCard("Friend", "Slice Credit Card"))
        assertEquals("", FinanceCoreMath.resolveTaggedCreditCard("", "Slice Credit Card"))
    }

    @Test
    fun `custom cycleStartDay computes bounds, daysLeft, and dynamically re-buckets transactions`() {
        // Calendar month (1st to end of month) handles leap/non-leap Feb cleanly
        assertEquals(2026 to 12, FinanceCoreMath.cycleForDate(LocalDate.of(2026, 12, 1), 1))
        assertEquals(2026 to 12, FinanceCoreMath.cycleForDate(LocalDate.of(2026, 12, 31), 1))
        val (calStart, calEnd) = FinanceCoreMath.cycleBounds(2024, 2, 1)
        assertEquals(LocalDate.of(2024, 2, 1), calStart)
        assertEquals(LocalDate.of(2024, 2, 29), calEnd)
        assertEquals(31, FinanceCoreMath.computeCycleDaysLeft(2026, 12, LocalDate.of(2026, 12, 1), 1))
        assertEquals("1st-to-end of month", FinanceCoreMath.formatCycleWindowLabel(1))

        // Mid-month cycle (15th to 14th)
        assertEquals(2026 to 11, FinanceCoreMath.cycleForDate(LocalDate.of(2026, 12, 10), 15))
        assertEquals(2026 to 12, FinanceCoreMath.cycleForDate(LocalDate.of(2026, 12, 15), 15))
        val (midStart, midEnd) = FinanceCoreMath.cycleBounds(2026, 12, 15)
        assertEquals(LocalDate.of(2026, 12, 15), midStart)
        assertEquals(LocalDate.of(2027, 1, 14), midEnd)
        assertEquals("15th-to-14th", FinanceCoreMath.formatCycleWindowLabel(15))

        // Re-bucket existing transaction originally tagged under 6th-to-5th (2026/11) when switched to 1st
        assertTrue(FinanceCoreMath.isTransactionInCycle(2026, 11, "02/12/2026", 2026, 11, cycleStartDay = 6))
        assertFalse(FinanceCoreMath.isTransactionInCycle(2026, 11, "02/12/2026", 2026, 11, cycleStartDay = 1))
        assertTrue(FinanceCoreMath.isTransactionInCycle(2026, 11, "02/12/2026", 2026, 12, cycleStartDay = 1))
    }

    @Test
    fun `evaluateAmountExpression and resolveTransactionAmounts support inline math`() {
        assertEquals(570.0, FinanceCoreMath.evaluateAmountExpression("450 + 120")!!, 0.001)
        assertEquals(900.0, FinanceCoreMath.evaluateAmountExpression("1,800 / 2")!!, 0.001)
        assertEquals(200.0, FinanceCoreMath.evaluateAmountExpression("(400+200)/3")!!, 0.001)
        assertEquals(700.0, FinanceCoreMath.evaluateAmountExpression("250*3-50")!!, 0.001)
        assertEquals(1180.0, FinanceCoreMath.evaluateAmountExpression("1000+18%")!!, 0.001)
        assertEquals(800.0, FinanceCoreMath.evaluateAmountExpression("1000-20%")!!, 0.001)
        assertEquals(180.0, FinanceCoreMath.evaluateAmountExpression("(500+500)*18%")!!, 0.001)
        assertEquals(0.5, FinanceCoreMath.evaluateAmountExpression("50%")!!, 0.001)
        assertEquals(1000.0, FinanceCoreMath.evaluateAmountExpression("2(450+50)")!!, 0.001)
        // Calculator preserves up to 4 decimal places
        assertEquals(33.3333, FinanceCoreMath.evaluateAmountExpression("100/3")!!, 0.00001)
        assertEquals(0.1235, FinanceCoreMath.evaluateAmountExpression("0.12346")!!, 0.00001)
        assertNull(FinanceCoreMath.evaluateAmountExpression("100/0"))
        assertNull(FinanceCoreMath.evaluateAmountExpression("450+"))

        val (debit, credit) = FinanceCoreMath.resolveTransactionAmounts("Expense", "450+120", "")
        assertEquals(570.0, debit, 0.001)
        assertEquals(0.0, credit, 0.001)

        // Ledger amounts round to 2 decimals while preserving negative Expense allowance
        val (roundedDebit, _) = FinanceCoreMath.resolveTransactionAmounts("Expense", "100/3", "")
        assertEquals(33.33, roundedDebit, 0.001)
        val (negExpenseDebit, _) = FinanceCoreMath.resolveTransactionAmounts("Expense", "-50.256", "")
        assertEquals(-50.26, negExpenseDebit, 0.001)
        assertTrue(runCatching {
            FinanceCoreMath.resolveTransactionAmounts("Income", "", "-50")
        }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching {
            FinanceCoreMath.resolveTransactionAmounts("Do not Consider", "-10", "")
        }.exceptionOrNull() is IllegalArgumentException)

        // Target Balance preserves user-selected transaction type (`Expense`, `Income`, or `Do not Consider`)
        val (expDeductD, expDeductC) = FinanceCoreMath.resolveTargetBalanceForType("Expense", "500", 1250.75)
        assertEquals(750.75, expDeductD, 0.001)
        assertEquals(0.0, expDeductC, 0.001)

        // Expense permits negative debit when target > current (e.g., reversal/refund)
        val (expNegD, expNegC) = FinanceCoreMath.resolveTargetBalanceForType("Expense", "1500", 1250.0)
        assertEquals(-250.0, expNegD, 0.001)
        assertEquals(0.0, expNegC, 0.001)

        val (incAddD, incAddC) = FinanceCoreMath.resolveTargetBalanceForType("Income", "2000+10%", 1500.0)
        assertEquals(0.0, incAddD, 0.001)
        assertEquals(700.0, incAddC, 0.001)

        // Income allows negative target as long as delta is positive (net add)
        val (_, incNegTargetC) = FinanceCoreMath.resolveTargetBalanceForType("Income", "-100", -500.0)
        assertEquals(400.0, incNegTargetC, 0.001)

        // Income rejects target below current (negative credit disallowed)
        assertTrue(runCatching {
            FinanceCoreMath.resolveTargetBalanceForType("Income", "1000", 1500.0)
        }.exceptionOrNull() is IllegalArgumentException)

        // Transfer / DNC sets Debit when deducting and Credit when adding
        val (dncDeductD, dncDeductC) = FinanceCoreMath.resolveTargetBalanceForType("Do not Consider", "-500.556", -100.0)
        assertEquals(400.56, dncDeductD, 0.001)
        assertEquals(0.0, dncDeductC, 0.001)
        val (dncAddD, dncAddC) = FinanceCoreMath.resolveTargetBalanceForType("Do not Consider", "2000", 1500.0)
        assertEquals(0.0, dncAddD, 0.001)
        assertEquals(500.0, dncAddC, 0.001)

        assertTrue(runCatching {
            FinanceCoreMath.resolveTargetBalanceForType("Expense", "500.00", 500.0)
        }.exceptionOrNull() is IllegalArgumentException)

        // Exact integer paise arithmetic eliminates IEEE 754 drift
        val sum = Money.fromRupees(0.1) + Money.fromRupees(0.2)
        assertEquals(30L, sum.paise)
        assertEquals(0.3, sum.toRupees(), 0.0)
        assertEquals(123456L, Money.parseExpression("1000+234.56")?.paise)
    }
}
