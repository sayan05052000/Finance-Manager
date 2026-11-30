package com.samiy.financemanager;

import com.samiy.financemanager.data.model.Account;
import com.samiy.financemanager.data.model.FinanceDatabase;
import com.samiy.financemanager.data.model.Loan;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FinanceDatabaseTest {

    @Test
    public void creditCardDue_subtractsPaymentBalanceFromCreditCardLoan() {
        FinanceDatabase db = new FinanceDatabase();

        Loan ccLoan = new Loan();
        ccLoan.name = "CREDIT CARD";
        ccLoan.isDebt = true;
        ccLoan.outstanding = -15000.0;

        Loan paymentLoan = new Loan();
        paymentLoan.name = "PAYMENT";
        paymentLoan.isDebt = false;
        paymentLoan.outstanding = 4200.0;

        db.loans.add(ccLoan);
        db.loans.add(paymentLoan);

        assertEquals(4200.0, db.getCreditCardPaymentBalance(), 0.001);
        assertEquals(10800.0, db.getCreditCardDueAmount(), 0.001);
    }

    @Test
    public void loanTotals_separateDebtReceivablesAndLedgers() {
        FinanceDatabase db = new FinanceDatabase();

        Loan debt = new Loan();
        debt.name = "Home Loan";
        debt.isDebt = true;
        debt.outstanding = -50000.0;

        Loan receivable = new Loan();
        receivable.name = "SBI CREDIT";
        receivable.isDebt = false;
        receivable.outstanding = 3500.0;

        Loan ledger = new Loan();
        ledger.name = "FAMILY CREDIT";
        ledger.isDebt = false;
        ledger.outstanding = -1200.0;

        db.loans.add(debt);
        db.loans.add(receivable);
        db.loans.add(ledger);

        assertEquals(50000.0, db.getTotalLoanDebt(), 0.001);
        assertEquals(3500.0, db.getTotalReceivables(), 0.001);
        assertEquals(1200.0, db.getTotalLedgers(), 0.001);
    }

    @Test
    public void totalBankBalance_sumsAllAccounts() {
        FinanceDatabase db = new FinanceDatabase();

        Account a1 = new Account();
        a1.name = "HDFC";
        a1.currentBalance = 25000.50;

        Account a2 = new Account();
        a2.name = "SBI";
        a2.currentBalance = 14999.50;

        db.accounts.add(a1);
        db.accounts.add(a2);

        assertEquals(40000.0, db.getTotalBankBalance(), 0.001);
    }
}
