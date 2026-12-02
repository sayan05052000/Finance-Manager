package com.samiy.financemanager

import com.samiy.financemanager.data.model.Transaction
import java.util.Collections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionCycleTest {

    @Test
    fun `isInCycle respects sixth to fifth rule`() {
        val nov2 = Transaction().apply { date = "02/11/2026" }
        assertTrue(nov2.isInCycle(2026, 10))
        assertFalse(nov2.isInCycle(2026, 11))

        val nov5 = Transaction().apply { date = "05/11/2026" }
        assertTrue(nov5.isInCycle(2026, 10))
        assertFalse(nov5.isInCycle(2026, 11))

        val nov6 = Transaction().apply { date = "06/11/2026" }
        assertTrue(nov6.isInCycle(2026, 11))
        assertFalse(nov6.isInCycle(2026, 10))
    }

    @Test
    fun `isInCycle rolls January first five back to previous year December`() {
        val jan3 = Transaction().apply { date = "03/01/2026" }
        assertEquals(12, jan3.cycleMonth)
        assertEquals(2025, jan3.cycleYear)
        assertTrue(jan3.isInCycle(2025, 12))
        assertFalse(jan3.isInCycle(2026, 1))
    }

    @Test
    fun `dateDescComparator sorts newest date and id first`() {
        val oldTx = Transaction().apply {
            id = 10
            date = "15/10/2026"
        }
        val newTxLowId = Transaction().apply {
            id = 11
            date = "24/11/2026"
        }
        val newTxHighId = Transaction().apply {
            id = 15
            date = "24/11/2026"
        }

        val list = mutableListOf(oldTx, newTxLowId, newTxHighId)
        Collections.sort(list, Transaction.DATE_DESC_COMPARATOR)

        assertEquals(15L, list[0].id)
        assertEquals(11L, list[1].id)
        assertEquals(10L, list[2].id)
    }

    @Test
    fun `dateDescComparator places local unsynced first within same date`() {
        val synced = Transaction().apply {
            id = 2668
            date = "30/11/2026"
        }
        val localOld = Transaction().apply {
            id = -100L
            date = "30/11/2026"
            syncUpdatedAt = "2026-11-30T10:00:00Z"
        }
        val localNew = Transaction().apply {
            id = -200L
            date = "30/11/2026"
            syncUpdatedAt = "2026-11-30T10:01:00Z"
        }

        val list = mutableListOf(synced, localOld, localNew)
        Collections.sort(list, Transaction.DATE_DESC_COMPARATOR)

        assertEquals(-200L, list[0].id)
        assertEquals(-100L, list[1].id)
        assertEquals(2668L, list[2].id)
    }

    @Test
    fun `expenseContribution handles expense and balancing out`() {
        val normalExpense = Transaction().apply {
            type = "Expense"
            debit = -450.0
        }
        assertTrue(normalExpense.isExpense)
        assertFalse(normalExpense.isBalancingOut)
        assertEquals(450.0, normalExpense.expenseContribution, 0.001)

        val refund = Transaction().apply {
            type = "Expense"
            debit = 150.0
        }
        assertTrue(refund.isBalancingOut)
        assertEquals(-150.0, refund.expenseContribution, 0.001)

        val transfer = Transaction().apply {
            type = "Transfer"
            debit = -1000.0
        }
        assertFalse(transfer.isExpense)
        assertEquals(0.0, transfer.expenseContribution, 0.001)
    }
}
