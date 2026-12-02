package com.samiy.financemanager.ui.model

import com.samiy.financemanager.core.FinanceCoreMath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinMngrUiModelsTest {
    @Test
    fun inrFormattingUsesIndianGroupingAndPrivacyMask() {
        assertEquals("₹1,23,456.78", FinMngrFormat.formatInr(123456.78, privacyMasked = false, decimals = 2))
        assertEquals("-₹54,550", FinMngrFormat.formatInr(-54550.0, privacyMasked = false, decimals = 0))
        assertEquals(FinanceCoreMath.MASKED_CURRENCY, FinMngrFormat.formatInr(123456.78, privacyMasked = true))
        assertEquals("₹1.23Cr", FinMngrFormat.formatCompactInr(12300000.0, privacyMasked = false))
    }

    @Test
    fun transactionEffectiveAmountPrefersSignedNet() {
        val expense = UiTransaction(
            id = 1L,
            date = "2026-12-01",
            formattedDate = "01/12/2026",
            epochDay = 1L,
            credit = 0.0,
            debit = -450.0,
            net = -450.0,
            remainder = 1000.0,
            debitWithoutSign = 450.0,
            category = "Food",
            subCategory = "Food",
            type = "Expense",
            account = "HDFC",
            loans = "",
            year = 2026,
            month = 11,
            cycleYear = 2026,
            cycleMonth = 11,
            cycleLabel = "November 2026",
            description = "Dinner",
            taggedCreditCard = "",
            isEffectingUnbilled = false,
            ccOffsetTarget = "",
            syncState = "SYNCED"
        )
        assertTrue(expense.isExpense)
        assertFalse(expense.isBalancingOut)
        assertEquals(-450.0, expense.effectiveAmount, 0.001)
    }
}
