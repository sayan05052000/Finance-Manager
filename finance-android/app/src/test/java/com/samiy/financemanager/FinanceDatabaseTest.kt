package com.samiy.financemanager

import com.samiy.financemanager.data.OptimisticDatabaseMutator
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Loan
import com.samiy.financemanager.data.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceDatabaseTest {

    @Test
    fun `creditCardDue subtracts payment balance from credit card loan`() {
        val db = FinanceDatabase().apply {
            loans.add(Loan().apply {
                name = "CREDIT CARD"
                isDebt = true
                outstanding = -15000.0
            })
            loans.add(Loan().apply {
                name = "PAYMENT"
                isDebt = false
                outstanding = 4200.0
            })
        }

        assertEquals(4200.0, db.creditCardPaymentBalance, 0.001)
        assertEquals(10800.0, db.creditCardDueAmount, 0.001)

        // When tracked cards exist, creditCardDueAmount = (unbilled + billed) - PAYMENT
        db.creditCards.add(CreditCard(1, "SBI CREDIT", 6000.0, 4200.0, "15/12/2026", "", "Unpaid"))
        assertEquals(6000.0, db.creditCardDueAmount, 0.001)
    }

    @Test
    fun `loanTotals separate debt receivables and ledgers`() {
        val db = FinanceDatabase().apply {
            loans.add(Loan().apply {
                name = "Home Loan"
                isDebt = true
                outstanding = -50000.0
            })
            loans.add(Loan().apply {
                name = "SBI CREDIT"
                isDebt = false
                outstanding = 3500.0
            })
            loans.add(Loan().apply {
                name = "FAMILY CREDIT"
                isDebt = false
                outstanding = -1200.0
            })
        }

        assertEquals(50000.0, db.totalLoanDebt, 0.001)
        assertEquals(3500.0, db.totalReceivables, 0.001)
        assertEquals(1200.0, db.totalLedgers, 0.001)
    }

    @Test
    fun `totalBankBalance sums all accounts`() {
        val db = FinanceDatabase().apply {
            accounts.add(Account().apply {
                name = "HDFC"
                currentBalance = 25000.50
            })
            accounts.add(Account().apply {
                name = "SBI"
                currentBalance = 14999.50
            })
        }

        assertEquals(40000.0, db.totalBankBalance, 0.001)
    }

    @Test
    fun `transfer to PAYMENT and unsynced transaction fallback update payment balance and cc due`() {
        val db = FinanceDatabase().apply {
            accounts.add(Account().apply {
                name = "HDFC"
                currentBalance = 30000.0
            })
            loans.add(Loan().apply {
                name = "PAYMENT"
                isDebt = false
                outstanding = 0.0
            })
            creditCards.add(CreditCard(1, "Slice", 4000.0, 6000.0, "15/12/2026", "", "Unpaid"))
            transactions.add(Transaction().apply {
                id = 200L
                date = "07/12/2026"
                loans = "PAYMENT"
                credit = 3500.0
                net = 3500.0
                remainder = 3500.0
            })
        }

        // Fallback recovers 3500 from PAYMENT transaction when Current Loan OutStanding reads 0
        assertEquals(3500.0, db.creditCardPaymentBalance, 0.001)
        assertEquals(6500.0, db.creditCardDueAmount, 0.001)

        // Optimistic double-entry transfer from HDFC (-2000) to PAYMENT (+2000)
        val transfer = Transaction().apply {
            account = "HDFC"
            loans = "PAYMENT"
            type = "Do not Consider"
            debitWithoutSign = 2000.0
            debit = -2000.0
            net = -2000.0
        }
        OptimisticDatabaseMutator.applyTransactionEntityBalances(db, transfer, -2000.0)
        assertEquals(28000.0, db.accounts[0].currentBalance, 0.001)
        assertEquals(2000.0, db.loans[0].outstanding, 0.001)
        assertEquals(2000.0, db.creditCardPaymentBalance, 0.001)
        assertEquals(8000.0, db.creditCardDueAmount, 0.001)
    }
}
