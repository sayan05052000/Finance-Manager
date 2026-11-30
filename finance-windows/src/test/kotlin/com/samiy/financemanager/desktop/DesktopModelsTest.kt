package com.samiy.financemanager.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals(250.0 to 0.0, DesktopForms.resolveTransactionAmounts("Expense", "250", ""))
        assertEquals(0.0 to 5000.0, DesktopForms.resolveTransactionAmounts("Income", "", "5000"))
        assertEquals(1200.0 to 0.0, DesktopForms.resolveTransactionAmounts("Do not Consider", "1200", ""))
        assertEquals(0.0 to 800.0, DesktopForms.resolveTransactionAmounts("Do not Consider", "", "800"))
        assertEquals(1000.0 to 1000.0, DesktopForms.resolveTransactionAmounts("Do not Consider", "1000", "1000"))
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

        // Reversing buy restores 10.0 units and 5000.0 invested
        val afterRevBuy = repo.applyMfTxHoldingDelta(afterBuy, buyTx, reverse = true)
        assertEquals(10.0, afterRevBuy.holdings[0].units, 0.001)
        assertEquals(5000.0, afterRevBuy.holdings[0].investedValue, 0.01)

        // Full redeem removes holding; reversing full redeem restores it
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
}
