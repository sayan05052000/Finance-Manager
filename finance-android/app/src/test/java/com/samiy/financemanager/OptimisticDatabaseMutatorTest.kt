package com.samiy.financemanager

import com.samiy.financemanager.data.OptimisticDatabaseMutator
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.data.model.Transaction
import org.junit.Assert.assertEquals
import org.junit.Test

class OptimisticDatabaseMutatorTest {

    @Test
    fun `entityAndCreditCardDeltas apply and revert cleanly`() {
        val db = FinanceDatabase().apply {
            accounts.add(Account().apply {
                name = "PNB"
                currentBalance = 10000.0
            })
            creditCards.add(CreditCard().apply {
                cardName = "Cred Card"
                billedAmount = 3000.0
                unbilledAmount = 500.0
                status = "Unpaid"
            })
        }

        OptimisticDatabaseMutator.updateEntityBalance(db, "PNB", -250.0)
        assertEquals(9750.0, db.accounts[0].currentBalance, 0.01)

        val spendTx = Transaction().apply {
            debitWithoutSign = 400.0
            debit = -400.0
            ccOffsetTarget = "unbilled"
            isEffectingUnbilled = true
        }
        OptimisticDatabaseMutator.applyCreditCardTransactionEffect(db, "Cred Card", spendTx)
        assertEquals(900.0, db.creditCards[0].unbilledAmount, 0.01)

        OptimisticDatabaseMutator.revertCreditCardTransactionEffect(db, "Cred Card", spendTx)
        assertEquals(500.0, db.creditCards[0].unbilledAmount, 0.01)
    }

    @Test
    fun `mfHoldingEffect delegates to core and reverses cleanly`() {
        val db = FinanceDatabase().apply {
            holdings.add(Holding().apply {
                schemeName = "Bandhan Small Cap"
                savingsType = "Mutual Fund"
                units = 10.0
                investedValue = 1000.0
                nav = 110.0
                currentValue = 1100.0
            })
        }

        val tx = MutualFundTransaction().apply {
            schemeName = "Bandhan Small Cap"
            subCategory = "Mutual Fund"
            units = 10.0
            nav = 110.0
            actualInvested = 1100.0
        }
        OptimisticDatabaseMutator.applyMfTxEffectToHoldings(db, tx, false)
        assertEquals(20.0, db.holdings[0].units, 0.001)
        assertEquals(2100.0, db.holdings[0].investedValue, 0.01)

        OptimisticDatabaseMutator.applyMfTxEffectToHoldings(db, tx, true)
        assertEquals(10.0, db.holdings[0].units, 0.001)
        assertEquals(1000.0, db.holdings[0].investedValue, 0.01)
    }

    @Test
    fun `reversing a trade updates the matching bucket when scheme has multiple holdings`() {
        val db = FinanceDatabase().apply {
            holdings.add(Holding().apply {
                schemeName = "Liquid Fund"
                schemeCode = "12345"
                savingsType = "Kuvera Surplus(Family)"
                source = "Kuvera"
                units = 20.0
                investedValue = 2000.0
                nav = 100.0
                currentValue = 2000.0
            })
            holdings.add(Holding().apply {
                schemeName = "Liquid Fund"
                schemeCode = "12345"
                savingsType = "Emergency Mutual Fund"
                source = "Groww"
                units = 15.0
                investedValue = 1500.0
                nav = 100.0
                currentValue = 1500.0
            })
        }
        val tx = MutualFundTransaction().apply {
            schemeName = "Liquid Fund"
            schemeCode = "12345"
            subCategory = "Emergency Mutual Fund"
            platform = "Groww"
            units = 5.0
            nav = 100.0
            actualInvested = 500.0
        }

        OptimisticDatabaseMutator.applyMfTxEffectToHoldings(db, tx, reverse = true)

        assertEquals(20.0, db.holdings[0].units, 0.001)
        assertEquals(10.0, db.holdings[1].units, 0.001)
    }
}
