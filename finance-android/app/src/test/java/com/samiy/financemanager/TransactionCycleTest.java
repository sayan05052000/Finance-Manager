package com.samiy.financemanager;

import com.samiy.financemanager.data.model.Transaction;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TransactionCycleTest {

    @Test
    public void isInCycle_respectsSixthToFifthRule() {
        Transaction nov2 = new Transaction();
        nov2.date = "02/11/2026";
        assertTrue(nov2.isInCycle(2026, 10));
        assertFalse(nov2.isInCycle(2026, 11));

        Transaction nov5 = new Transaction();
        nov5.date = "05/11/2026";
        assertTrue(nov5.isInCycle(2026, 10));
        assertFalse(nov5.isInCycle(2026, 11));

        Transaction nov6 = new Transaction();
        nov6.date = "06/11/2026";
        assertTrue(nov6.isInCycle(2026, 11));
        assertFalse(nov6.isInCycle(2026, 10));
    }

    @Test
    public void isInCycle_rollsJanuaryFirstFiveBackToPreviousYearDecember() {
        Transaction jan3 = new Transaction();
        jan3.date = "03/01/2026";
        assertEquals(12, jan3.getCycleMonth());
        assertEquals(2025, jan3.getCycleYear());
        assertTrue(jan3.isInCycle(2025, 12));
        assertFalse(jan3.isInCycle(2026, 1));
    }

    @Test
    public void dateDescComparator_sortsNewestDateAndIdFirst() {
        Transaction oldTx = new Transaction();
        oldTx.id = 10;
        oldTx.date = "15/10/2026";

        Transaction newTxLowId = new Transaction();
        newTxLowId.id = 11;
        newTxLowId.date = "24/11/2026";

        Transaction newTxHighId = new Transaction();
        newTxHighId.id = 15;
        newTxHighId.date = "24/11/2026";

        List<Transaction> list = Arrays.asList(oldTx, newTxLowId, newTxHighId);
        Collections.sort(list, Transaction.DATE_DESC_COMPARATOR);

        assertEquals(15, list.get(0).id);
        assertEquals(11, list.get(1).id);
        assertEquals(10, list.get(2).id);
    }

    @Test
    public void dateDescComparator_placesLocalUnsyncedFirstWithinSameDate() {
        Transaction synced = new Transaction();
        synced.id = 2668;
        synced.date = "30/11/2026";

        Transaction localOld = new Transaction();
        localOld.id = -100L;
        localOld.date = "30/11/2026";
        localOld.syncUpdatedAt = "2026-11-30T10:00:00Z";

        Transaction localNew = new Transaction();
        localNew.id = -200L;
        localNew.date = "30/11/2026";
        localNew.syncUpdatedAt = "2026-11-30T10:01:00Z";

        List<Transaction> list = Arrays.asList(synced, localOld, localNew);
        Collections.sort(list, Transaction.DATE_DESC_COMPARATOR);

        assertEquals(-200L, list.get(0).id);
        assertEquals(-100L, list.get(1).id);
        assertEquals(2668L, list.get(2).id);
    }

    @Test
    public void expenseContribution_handlesExpenseAndBalancingOut() {
        Transaction normalExpense = new Transaction();
        normalExpense.type = "Expense";
        normalExpense.debit = -450.0;
        assertTrue(normalExpense.isExpense());
        assertFalse(normalExpense.isBalancingOut());
        assertEquals(450.0, normalExpense.getExpenseContribution(), 0.001);

        Transaction refund = new Transaction();
        refund.type = "Expense";
        refund.debit = 150.0;
        assertTrue(refund.isBalancingOut());
        assertEquals(-150.0, refund.getExpenseContribution(), 0.001);

        Transaction transfer = new Transaction();
        transfer.type = "Transfer";
        transfer.debit = -1000.0;
        assertFalse(transfer.isExpense());
        assertEquals(0.0, transfer.getExpenseContribution(), 0.001);
    }
}
