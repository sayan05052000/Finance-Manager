package com.samiy.financemanager;

import com.samiy.financemanager.data.OptimisticDatabaseMutator;
import com.samiy.financemanager.data.model.Account;
import com.samiy.financemanager.data.model.CreditCard;
import com.samiy.financemanager.data.model.FinanceDatabase;
import com.samiy.financemanager.data.model.Holding;
import com.samiy.financemanager.data.model.MutualFundTransaction;
import com.samiy.financemanager.data.model.Transaction;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class OptimisticDatabaseMutatorTest {

    @Test
    public void entityAndCreditCardDeltas_applyAndRevertCleanly() {
        FinanceDatabase db = new FinanceDatabase();
        Account pnb = new Account();
        pnb.name = "PNB";
        pnb.currentBalance = 10000.0;
        db.accounts.add(pnb);

        CreditCard cc = new CreditCard();
        cc.cardName = "Cred Card";
        cc.billedAmount = 3000.0;
        cc.unbilledAmount = 500.0;
        cc.status = "Unpaid";
        db.creditCards.add(cc);

        OptimisticDatabaseMutator.updateEntityBalance(db, "PNB", -250.0);
        assertEquals(9750.0, db.accounts.get(0).currentBalance, 0.01);

        Transaction spendTx = new Transaction();
        spendTx.debitWithoutSign = 400.0;
        spendTx.debit = -400.0;
        spendTx.ccOffsetTarget = "unbilled";
        spendTx.isEffectingUnbilled = true;
        OptimisticDatabaseMutator.applyCreditCardTransactionEffect(db, "Cred Card", spendTx);
        assertEquals(900.0, db.creditCards.get(0).unbilledAmount, 0.01);

        OptimisticDatabaseMutator.revertCreditCardTransactionEffect(db, "Cred Card", spendTx);
        assertEquals(500.0, db.creditCards.get(0).unbilledAmount, 0.01);
    }

    @Test
    public void mfHoldingEffect_delegatesToCoreAndReversesCleanly() {
        FinanceDatabase db = new FinanceDatabase();
        Holding h = new Holding();
        h.schemeName = "Bandhan Small Cap";
        h.savingsType = "Mutual Fund";
        h.units = 10.0;
        h.investedValue = 1000.0;
        h.nav = 110.0;
        h.currentValue = 1100.0;
        db.holdings.add(h);

        MutualFundTransaction tx = new MutualFundTransaction();
        tx.schemeName = "Bandhan Small Cap";
        tx.subCategory = "Mutual Fund";
        tx.units = 10.0;
        tx.nav = 110.0;
        tx.actualInvested = 1100.0;
        OptimisticDatabaseMutator.applyMfTxEffectToHoldings(db, tx, false);
        assertEquals(20.0, db.holdings.get(0).units, 0.001);
        assertEquals(2100.0, db.holdings.get(0).investedValue, 0.01);

        OptimisticDatabaseMutator.applyMfTxEffectToHoldings(db, tx, true);
        assertEquals(10.0, db.holdings.get(0).units, 0.001);
        assertEquals(1000.0, db.holdings.get(0).investedValue, 0.01);
    }
}
