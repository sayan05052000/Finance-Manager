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

    @Test
    fun `contextual balance options and searchable combo preserve clean keys`() {
        val db = DesktopDatabase(
            accounts = listOf(DesktopAccount("HDFC SAVINGS", 42500.0), DesktopAccount("PNB", -120.5)),
            loans = listOf(
                DesktopLoan("SLICE CREDIT", -8000.0, isDebt = true),
                DesktopLoan("CREDIT CARD", -10000.0, isDebt = true),
                DesktopLoan("PAYMENT", 2500.0, isDebt = false)
            ),
            creditCards = listOf(DesktopCreditCard(cardName = "Cred Card", billedAmount = 5000.0, unbilledAmount = 1250.0)),
            holdings = listOf(
                DesktopHolding("Bandhan Small Cap", units = 10.0, currentValue = 2000.0, savingsType = "Mutual Fund", nav = 200.0),
                DesktopHolding("Bandhan Small Cap", units = 5.0, currentValue = 1000.0, savingsType = "Emergency Mutual Fund", nav = 200.0)
            )
        )

        val accOpts = DesktopUiHelpers.buildAccountOptions(db, includeBlank = true)
        assertEquals("", accOpts.first().key)
        assertTrue(accOpts[1].label.contains("HDFC SAVINGS"))
        assertTrue(accOpts[1].label.contains("42,500"))
        assertTrue(accOpts[2].label.contains("-₹120.50"))

        val loanOpts = DesktopUiHelpers.buildLoanOptions(db)
        val ccOpt = loanOpts.first { it.key == "CREDIT CARD" }
        assertTrue(ccOpt.label.contains("Due: ₹7,500"))
        assertTrue(ccOpt.label.contains("Pay: ₹2,500"))

        val cardOpts = DesktopUiHelpers.buildCreditCardOptions(db, includeNone = true)
        assertEquals("", cardOpts[0].key)
        assertEquals("Cred Card", cardOpts[1].key)
        assertTrue(cardOpts[1].label.contains("Billed: ₹5,000"))
        assertTrue(cardOpts[1].label.contains("Unbilled: ₹1,250"))

        val holdOpts = DesktopUiHelpers.buildHoldingOptions(db)
        assertEquals(1, holdOpts.size)
        assertEquals("Bandhan Small Cap", holdOpts[0].key)
        assertTrue(holdOpts[0].label.contains("15u"))
        assertTrue(holdOpts[0].label.contains("3,000"))

        val filtered = DesktopUiHelpers.filterSelectOptions(accOpts, "hdfc")
        assertEquals(listOf("HDFC SAVINGS"), filtered.map { it.key })

        val combo = javax.swing.JComboBox<SelectOption>()
        DesktopUiHelpers.makeSearchable(combo, accOpts, initialKey = "PNB")
        assertEquals("PNB", DesktopUiHelpers.optionKey(combo))
        DesktopUiHelpers.selectOptionByKey(combo, "HDFC SAVINGS")
        assertEquals("HDFC SAVINGS", DesktopUiHelpers.optionKey(combo))
    }

    @Test
    fun `table sorter orders currency percentages and dates naturally instead of alphabetically`() {
        assertTrue(DesktopUiHelpers.compareTableCells("₹9,000", "₹10,000") < 0)
        assertTrue(DesktopUiHelpers.compareTableCells("-₹500", "+₹200") < 0)
        assertTrue(DesktopUiHelpers.compareTableCells("9.2%", "12.5%") < 0)
        assertTrue(DesktopUiHelpers.compareTableCells("06/11/2026", "01/12/2026") < 0)

        val model = DesktopUiHelpers.readOnlyModel("Item", "Amount", "Date")
        model.addRow(arrayOf("Small", "₹9,000", "01/12/2026"))
        model.addRow(arrayOf("Large", "₹10,000", "06/11/2026"))
        val table = DesktopUiHelpers.styledTable(model)
        val sorter = table.rowSorter as javax.swing.table.TableRowSorter<*>
        sorter.toggleSortOrder(1)
        assertEquals("₹9,000", table.getValueAt(0, 1))
        sorter.toggleSortOrder(1)
        assertEquals("₹10,000", table.getValueAt(0, 1))

        sorter.toggleSortOrder(2)
        assertEquals("06/11/2026", table.getValueAt(0, 2))
    }

    @Test
    fun `replaceTableRows batches updates and preserves active TableRowSorter sort order`() {
        val model = DesktopUiHelpers.readOnlyModel("Item", "Amount")
        model.addRow(arrayOf("Small", "₹1,000"))
        model.addRow(arrayOf("Large", "₹10,000"))
        val table = DesktopUiHelpers.styledTable(model)
        val sorter = table.rowSorter as javax.swing.table.TableRowSorter<*>
        // Sort descending on Amount
        sorter.toggleSortOrder(1)
        sorter.toggleSortOrder(1)
        assertEquals("₹10,000", table.getValueAt(0, 1))

        val nextRows = listOf<Array<Any?>>(
            arrayOf("Mid", "₹5,000"),
            arrayOf("Top", "₹25,000"),
            arrayOf("Low", "₹500")
        )
        DesktopUiHelpers.replaceTableRows(table, model, nextRows, autoFit = true)

        assertEquals(3, model.rowCount)
        assertEquals(1, sorter.sortKeys.size)
        assertEquals("₹25,000", table.getValueAt(0, 1))
        assertEquals("₹500", table.getValueAt(2, 1))
    }
}
