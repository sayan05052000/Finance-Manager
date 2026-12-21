package com.samiy.financemanager.ui.model

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.applyAmountMathToken
import com.samiy.financemanager.ui.components.applyAmountMathTokenWithCursor
import com.samiy.financemanager.ui.components.formatEditableNumber
import com.samiy.financemanager.ui.components.formatLedgerNumber
import com.samiy.financemanager.ui.components.stableUniqueKeys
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

    @Test
    fun lookupsResolveFundFoliosAndEntityTransactionsAccurately() {
        val snap = UiDatabaseSnapshot(
            holdings = listOf(
                UiHolding(schemeName = "Parag Parikh Flexi Cap", schemeId = "PPFC", schemeCode = "122639"),
                UiHolding(schemeName = "HDFC Mid Cap", schemeId = "HMC", schemeCode = "118989")
            ),
            mutualFundTransactions = listOf(
                UiMfTransaction(id = 1L, schemeName = "Parag Parikh Flexi Cap", schemeId = "PPFC", date = "01/12/2026", formattedDate = "01/12/2026", folioNumber = "901234/56"),
                UiMfTransaction(id = 2L, schemeName = "Parag Parikh Flexi Cap Direct", schemeId = "PPFC", date = "01/11/2026", formattedDate = "01/11/2026", folioNumber = "778899/11"),
                UiMfTransaction(id = 3L, schemeName = "Parag Parikh Flexi Cap", schemeId = "PPFC", date = "01/10/2026", formattedDate = "01/10/2026", folioNumber = "901234/56"),
                UiMfTransaction(id = 4L, schemeName = "HDFC Mid Cap", schemeId = "HMC", date = "01/10/2026", formattedDate = "01/10/2026", folioNumber = "445566/00")
            )
        )
        assertEquals(listOf("901234/56", "778899/11"), FinMngrLookups.foliosForFund(snap, "Parag Parikh Flexi Cap"))
        assertEquals(listOf("445566/00"), FinMngrLookups.foliosForFund(snap, "hdfc mid cap"))

        val accTx = UiTransaction(
            id = 10L, date = "01/12/2026", formattedDate = "01/12/2026", epochDay = 1L,
            credit = 0.0, debit = -500.0, net = -500.0, remainder = 1000.0, debitWithoutSign = 500.0,
            category = "Food", subCategory = "Food", type = "Expense",
            account = "HDFC", loans = "", year = 2026, month = 11, cycleYear = 2026, cycleMonth = 11,
            cycleLabel = "November 2026", description = "", taggedCreditCard = "", isEffectingUnbilled = false,
            ccOffsetTarget = "", syncState = "CLEAN"
        )
        val loanTx = accTx.copy(id = 11L, account = "", loans = "Friend Rahul")
        val cardTx = accTx.copy(id = 12L, account = "HDFC", taggedCreditCard = "Slice Credit Card")
        assertEquals(listOf(accTx, cardTx), FinMngrLookups.transactionsForEntity(listOf(accTx, loanTx, cardTx), "HDFC", isLoanEntity = false))
        assertEquals(listOf(loanTx), FinMngrLookups.transactionsForEntity(listOf(accTx, loanTx, cardTx), "friend rahul", isLoanEntity = true))
        assertEquals(listOf(cardTx), FinMngrLookups.transactionsForCreditCard(listOf(accTx, loanTx, cardTx), "Slice Credit Card"))

        val millis = FinMngrFormat.dateToPickerMillis("07/12/2026")
        assertEquals("07/12/2026", FinMngrFormat.pickerMillisToFormattedDate(millis))
        val leapMillis = FinMngrFormat.dateToPickerMillis("2024-02-29")
        assertEquals("29/02/2024", FinMngrFormat.pickerMillisToFormattedDate(leapMillis))
    }

    @Test
    fun stableUniqueKeysPreservesIdentityAndDisambiguatesDuplicates() {
        val keys = stableUniqueKeys(listOf("a", "b", "a", "c", "a")) { "k_$it" }
        assertEquals(listOf("k_a", "k_b", "k_a#2", "k_c", "k_a#3"), keys)
    }

    @Test
    fun amountMathTokenAppliesOperatorsSplitHalfAndEvaluatesCleanly() {
        assertEquals("500+", applyAmountMathToken("500", "+"))
        assertEquals("500*", applyAmountMathToken("500+", "*"))
        assertEquals("500/2", applyAmountMathToken("500", "/2"))
        assertEquals("250", applyAmountMathToken("500/2", "="))
        assertEquals("1180", applyAmountMathToken("1000+18%", "="))
        assertEquals("800", applyAmountMathToken("1000-20%", "="))
        assertEquals("(120+80)*2", applyAmountMathToken("(120+80)", "*2"))
        assertEquals("400", applyAmountMathToken("(120+80)*2", "="))
        assertEquals("50", applyAmountMathToken("500", "⌫"))
        assertEquals("", applyAmountMathToken("500", "C"))
        assertEquals("", applyAmountMathToken("", "/2"))
    }

    @Test
    fun amountMathTokenWithCursorInsertsAndMovesCursorInsideExpression() {
        val mid = TextFieldValue("500+120", TextRange(3))
        val inserted = applyAmountMathTokenWithCursor(mid, "0")
        assertEquals("5000+120", inserted.text)
        assertEquals(TextRange(4), inserted.selection)

        val deleted = applyAmountMathTokenWithCursor(inserted, "⌫")
        assertEquals("500+120", deleted.text)
        assertEquals(TextRange(3), deleted.selection)

        val evaluated = applyAmountMathTokenWithCursor(deleted, "=")
        assertEquals("620", evaluated.text)
        assertEquals(TextRange(3), evaluated.selection)
    }

    @Test
    fun formatEditableNumberKeepsFourDecimalsWhileLedgerUsesTwo() {
        assertEquals("33.3333", formatEditableNumber(100.0 / 3.0))
        assertEquals("0.0005", formatEditableNumber(0.0005))
        assertEquals("-50", formatEditableNumber(-50.0))
        assertEquals("-12.3456", formatEditableNumber(-12.34564))
        assertEquals("", formatEditableNumber(0.00001))

        assertEquals("33.33", formatLedgerNumber(100.0 / 3.0))
        assertEquals("33.34", formatLedgerNumber(33.336))
    }
}
