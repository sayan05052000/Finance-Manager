package com.samiy.financemanager

import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Loan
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
}
