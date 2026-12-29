package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCoreRollupTest {

    private data class Acc(override val accountName: String, override val accountBalance: Double) : CoreAccountLike
    private data class Ln(override val loanName: String, override val loanOutstanding: Double, override val loanIsDebt: Boolean) : CoreLoanLike
    private data class Card(override val cardBilledAmount: Double, override val cardUnbilledAmount: Double) : CoreCreditCardLike
    private data class Hold(
        override val holdingSchemeName: String,
        override val holdingSavingsType: String,
        override val holdingSavingsCategory: String,
        override val holdingUnits: Double,
        override val holdingInvestedValue: Double,
        override val holdingCurrentValue: Double,
        override val holdingOneDayChange: Double,
        override val holdingNavEpochDay: Long,
        override val holdingFormattedNavDate: String
    ) : CoreHoldingLike

    private data class Goal(
        override val goalName: String,
        override val goalTargetAmount: Double,
        override val goalCurrentAmount: Double,
        override val goalSavingAllocationPercent: Double,
        override val goalContributionJson: String
    ) : CoreGoalLike

    @Test
    fun `balances, loans, portfolio summary, and goal validation aggregate identically`() {
        val accounts = listOf(Acc("HDFC", 50000.0), Acc("SBI", 25000.0))
        val loans = listOf(
            Ln("CREDIT CARD", 12000.0, true),
            Ln("PAYMENT", 2500.0, false),
            Ln("Friend", 4000.0, false),
            Ln("Split", -1500.0, false)
        )
        val holdings = listOf(
            Hold("Nifty 50", "Mutual Fund", "Equity", 100.0, 10000.0, 12500.0, 250.0, 20261201L, "01/12/2026"),
            Hold("Liquid", "Emergency Mutual Fund", "Emergency", 50.0, 5000.0, 5200.0, 10.0, 20261130L, "30/11/2026")
        )

        assertEquals(75000.0, FinanceCoreRollup.totalBankBalance(accounts), 0.01)
        assertEquals(12000.0, FinanceCoreRollup.totalLoanDebt(loans), 0.01)
        assertEquals(6500.0, FinanceCoreRollup.totalReceivables(loans), 0.01)
        assertEquals(1500.0, FinanceCoreRollup.totalLedgers(loans), 0.01)
        assertEquals(9500.0, FinanceCoreRollup.creditCardDueAmount(loans), 0.01)
        val cards = listOf(Card(5000.0, 3500.0), Card(2000.0, 1500.0))
        // Gross = 12000, Payment Balance = 2500 -> Net CC Due = 9500
        assertEquals(9500.0, FinanceCoreRollup.creditCardDueAmount(cards, loans), 0.01)
        // Fully covered by payment balance -> 0 due
        val coveredCards = listOf(Card(1000.0, 1000.0))
        assertEquals(0.0, FinanceCoreRollup.creditCardDueAmount(coveredCards, loans), 0.01)
        assertEquals(2500.0, FinanceCoreRollup.creditCardPaymentBalance(listOf(Ln(" PAYMENT ", -2500.0, false))), 0.01)
        assertEquals(80700.0, FinanceCoreRollup.estimatedNetWorth(75000.0, 17700.0, 12000.0), 0.01)

        val rollup = FinanceCoreRollup.summarizePortfolio(holdings)
        assertEquals(15000.0, rollup.totalInvested, 0.01)
        assertEquals(17700.0, rollup.currentValuation, 0.01)
        assertEquals(2700.0, rollup.totalReturns, 0.01)
        assertEquals("01/12/2026", rollup.latestNavDate)
        assertEquals(2, rollup.savingsTypeBreakdown.size)

        val goal = Goal(
            "Emergency",
            200000.0,
            0.0,
            0.0,
            """{"accounts":{"HDFC":0.6},"mutual_funds":[{"value":"Emergency Mutual Fund","percentage":1.0}]}"""
        )
        assertEquals(35200.0, FinanceCoreRollup.calculateGoalBalance(goal, accounts, holdings), 0.01)

        val overAllocated = Goal("Bike", 100000.0, 0.0, 0.0, """{"accounts":{"HDFC":0.5}}""")
        assertNotNull(FinanceCoreRollup.validateGoalAllocations(overAllocated, listOf(goal)))

        val validGoal = Goal("Bike", 100000.0, 0.0, 0.0, """{"accounts":{"HDFC":0.4}}""")
        assertNull(FinanceCoreRollup.validateGoalAllocations(validGoal, listOf(goal)))
        assertTrue(FinanceCoreRollup.formatGoalContributionSummary(goal.goalContributionJson, 0.0).contains("HDFC: 60%"))

        val payload = SyncProtocol.buildBatchPushAndPullPayload(
            dirtyTxJsonList = emptyList(),
            tombstones = emptyList(),
            rawActionsJsonList = emptyList(),
            ifRevision = "rev_1",
            force = false,
            sinceYear = 2025
        )
        assertTrue(payload.contains("\"sinceYear\":2025"))
        assertEquals(-450.0, FinanceCoreMath.resolveEffectiveTransactionAmount(0.0, 0.0, 0.0, 450.0), 0.01)

        assertEquals("₹5,000", FinanceCoreMath.maskCurrency("₹5,000", false))
        assertEquals(FinanceCoreMath.MASKED_CURRENCY, FinanceCoreMath.maskCurrency("₹5,000", true))

        assertEquals(123456.78, FinanceCoreMath.parseSortableNumber("+₹1,23,456.78")!!, 0.001)
        assertEquals(-38503.72, FinanceCoreMath.parseSortableNumber("-₹38,503.72")!!, 0.001)
        assertEquals(28.3, FinanceCoreMath.parseSortableNumber("28.3%")!!, 0.001)
        assertNull(FinanceCoreMath.parseSortableNumber("₹ •••"))
        assertNull(FinanceCoreMath.parseSortableNumber("06/11/2026"))

        val novEpoch = FinanceCoreMath.parseSortableDateEpoch("06/11/2026")
        val decEpoch = FinanceCoreMath.parseSortableDateEpoch("01/12/2026")
        assertNotNull(novEpoch)
        assertNotNull(decEpoch)
        assertTrue(novEpoch!! < decEpoch!!)
        assertEquals(novEpoch, FinanceCoreMath.parseSortableDateEpoch("2026-11-06"))
        assertNull(FinanceCoreMath.parseSortableDateEpoch("not-a-date"))
    }

    private data class Tx(
        override val txId: Long,
        override val txAccount: String,
        override val txLoans: String,
        override val txRemainder: Double,
        override val txEffectiveAmount: Double,
        override val txEpochDay: Long
    ) : CoreTransactionLike

    @Test
    fun `unsynced PAYMENT transaction fallback recovers balance without inflating settled zero`() {
        val zeroLoans = listOf(Ln("PAYMENT", 0.0, false))
        val cards = listOf(Card(5000.0, 2000.0))

        // Unsynced/unprocessed transaction after prior anchor 1500
        val unsyncedTxs = listOf(
            Tx(10L, "", "PAYMENT", 1500.0, 1500.0, 20261201L),
            Tx(-1L, "", "PAYMENT", 0.0, 2500.0, 20261207L)
        )
        assertEquals(4000.0, FinanceCoreRollup.creditCardPaymentBalance(zeroLoans, 0.0, unsyncedTxs), 0.01)
        assertEquals(3000.0, FinanceCoreRollup.creditCardDueAmount(cards, zeroLoans, 0.0, unsyncedTxs), 0.01)

        // Genuinely settled back to 0 must remain 0
        val settledTxs = listOf(
            Tx(10L, "", "PAYMENT", 1500.0, 1500.0, 20261201L),
            Tx(11L, "", "PAYMENT", 0.0, -1500.0, 20261207L)
        )
        assertEquals(0.0, FinanceCoreRollup.creditCardPaymentBalance(zeroLoans, 0.0, settledTxs), 0.01)
        assertEquals(7000.0, FinanceCoreRollup.creditCardDueAmount(cards, zeroLoans, 0.0, settledTxs), 0.01)
    }

    @Test
    fun `parseGoalContributions handles lenient json, whitespace, percent strings, and defaults`() {
        val trailingAndSpaces = """
            {
              "accounts": {
                " PNB ": "50%",
                "HDFC SAVINGS": 1,
                "SBI": "0.25",
              },
              "mutual_funds": [
                {"column": "catgory", "value": "Emergency Mutual Fund"},
                {"column": "type", "value": "Savings", "percentage": "40%"},
              ],
            }
        """.trimIndent()
        val parsed = FinanceCoreRollup.parseGoalContributions(trailingAndSpaces)
        assertEquals(50.0, parsed.accounts["PNB"] ?: 0.0, 0.01)
        assertEquals(100.0, parsed.accounts["HDFC SAVINGS"] ?: 0.0, 0.01)
        assertEquals(25.0, parsed.accounts["SBI"] ?: 0.0, 0.01)
        assertEquals(2, parsed.mutualFunds.size)
        // Missing percentage defaults to 100% matching androidscript.gs
        assertEquals(100.0, parsed.mutualFunds[0].percent, 0.01)
        assertEquals(40.0, parsed.mutualFunds[1].percent, 0.01)

        val doubleEncoded = "\"{\\\"accounts\\\":{\\\"PURSE\\\":0.6}}\""
        val parsedDouble = FinanceCoreRollup.parseGoalContributions(doubleEncoded)
        assertEquals(60.0, parsedDouble.accounts["PURSE"] ?: 0.0, 0.01)

        val goal1 = Goal("Goal A", 100000.0, 0.0, 0.0, trailingAndSpaces)
        assertEquals(50.0, FinanceCoreRollup.getAccountAllocatedPercentage("PNB", listOf(goal1), null), 0.01)
        assertEquals(0.0, FinanceCoreRollup.getAccountAllocatedPercentage("PNB", listOf(goal1), " Goal A "), 0.01)
        assertEquals(100.0, FinanceCoreRollup.getMutualFundAllocatedPercentage("Emergency Mutual Fund", listOf(goal1), null), 0.01)
        assertEquals(40.0, FinanceCoreRollup.getMutualFundAllocatedPercentage("Savings", listOf(goal1), null), 0.01)
    }
}
