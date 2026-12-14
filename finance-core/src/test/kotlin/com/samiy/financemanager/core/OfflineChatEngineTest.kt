package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OfflineChatEngineTest {

    private fun sampleContext(privacyMasked: Boolean = false): OfflineChatContext = OfflineChatContext(
        accountNames = listOf("HDFC", "SBI"),
        loanNames = listOf("CREDIT CARD", "PAYMENT", "Education"),
        creditCardNames = listOf("Amex", "HDFC Millennia"),
        subCategories = listOf("Food", "Transit", "Salary", "Groceries", "Utilities", "General"),
        historicalNotesToSubCat = mapOf("Swiggy" to "Food", "Uber" to "Transit"),
        cycleStartDay = 6,
        referenceDate = LocalDate.of(2026, 12, 14),
        privacyMasked = privacyMasked,
        estimatedNetWorth = 450000.0,
        totalBankBalance = 125000.0,
        creditCardDueAmount = 14200.0,
        totalLoanDebt = 25000.0,
        cycleLabel = "December 2026",
        cycleBudget = 40000.0,
        cycleSpend = 12000.0,
        cycleRemainder = 28000.0,
        canSpendPerDay = 1272.73,
        daysLeft = 22,
        accountBalances = mapOf("HDFC" to 85000.0, "SBI" to 40000.0),
        cardDues = mapOf("Amex" to (4200.0 to 10000.0)),
        currentCycleTransactions = listOf(
            OfflineChatTxSummary("10/12/2026", 2026, 12, "Expense", "Food", "Swiggy", 450.0, account = "HDFC"),
            OfflineChatTxSummary("11/12/2026", 2026, 12, "Expense", "Food", "Zomato", 750.0, loans = "CREDIT CARD", taggedCreditCard = "Amex")
        )
    )

    @Test
    fun parseExpense_shorthandSwiggyHdfc_infersCategoryAccountAndDate() {
        val reply = OfflineChatEngine.parseAndRespond("450 swiggy hdfc", sampleContext())
        assertEquals(OfflineChatIntentKind.TRANSACTION_DRAFT, reply.kind)
        val draft = reply.draft
        assertNotNull(draft)
        assertEquals("Expense", draft!!.type)
        assertEquals(450.0, draft.amount, 0.001)
        assertEquals(450.0, draft.debitWithoutSign, 0.001)
        assertEquals(-450.0, draft.debit, 0.001)
        assertEquals("HDFC", draft.account)
        assertEquals("Food", draft.subCategory)
        assertEquals("14/12/2026", draft.date)
        assertEquals(2026, draft.year)
        assertEquals(12, draft.month)
        assertTrue(draft.hasSource)
    }

    @Test
    fun parseSplitCardYesterday_calculatesHalfAmountAndCardTag() {
        val reply = OfflineChatEngine.parseAndRespond(
            "split 1800/2 dinner on amex yesterday",
            sampleContext()
        )
        val draft = reply.draft!!
        assertEquals("Expense", draft.type)
        assertEquals(900.0, draft.amount, 0.001)
        assertEquals("13/12/2026", draft.date)
        assertEquals("CREDIT CARD", draft.loans)
        assertEquals("Amex", draft.taggedCreditCard)
        assertEquals("", draft.account)
        assertTrue(draft.isEffectingUnbilled)
        assertEquals("Food", draft.subCategory)
    }

    @Test
    fun parseTransfer_fromHdfcToSbiWithKSuffix() {
        val reply = OfflineChatEngine.parseAndRespond("transfer 5k from hdfc to sbi", sampleContext())
        val draft = reply.draft!!
        assertEquals("Do not Consider", draft.type)
        assertEquals(5000.0, draft.amount, 0.001)
        assertEquals("HDFC", draft.account)
        assertEquals("SBI", draft.destinationAccount)
        assertTrue(draft.hasDestination)
    }

    @Test
    fun parseIncome_receivedSalary() {
        val reply = OfflineChatEngine.parseAndRespond("received 50000 salary in hdfc", sampleContext())
        val draft = reply.draft!!
        assertEquals("Income", draft.type)
        assertEquals(50000.0, draft.credit, 0.001)
        assertEquals(0.0, draft.debitWithoutSign, 0.001)
        assertEquals("HDFC", draft.account)
        assertEquals("Salary", draft.subCategory)
    }

    @Test
    fun parseOverlappingCardName_prefersLongerCardMatchWithoutFalseTransfer() {
        val reply = OfflineChatEngine.parseAndRespond("750 groceries HDFC Millennia", sampleContext())
        val draft = reply.draft!!
        assertEquals("Expense", draft.type)
        assertEquals("CREDIT CARD", draft.loans)
        assertEquals("HDFC Millennia", draft.taggedCreditCard)
        assertEquals("", draft.account)
        assertEquals("", draft.destinationAccount)
        assertEquals("Groceries", draft.subCategory)
    }

    @Test
    fun parseMissingSource_returnsDraftRequiringClarificationChips() {
        val reply = OfflineChatEngine.parseAndRespond("paid 600 uber", sampleContext())
        assertEquals(OfflineChatIntentKind.TRANSACTION_DRAFT, reply.kind)
        val draft = reply.draft!!
        assertFalse(draft.hasSource)
        assertEquals("Transit", draft.subCategory)
        assertTrue(reply.suggestedSources.isNotEmpty())
    }

    @Test
    fun offlineQueries_answerSpendAndRespectPrivacyMask() {
        val spendReply = OfflineChatEngine.parseAndRespond("How much spent on Food this cycle?", sampleContext())
        assertEquals(OfflineChatIntentKind.ANSWER, spendReply.kind)
        assertNull(spendReply.draft)
        assertTrue(spendReply.message.contains("1,200"))

        val maskedReply = OfflineChatEngine.parseAndRespond(
            "budget left?",
            sampleContext(privacyMasked = true)
        )
        assertEquals(OfflineChatIntentKind.ANSWER, maskedReply.kind)
        assertTrue(maskedReply.message.contains("₹••••"))
        assertFalse(maskedReply.message.contains("28,000"))
    }

    @Test
    fun missingAmount_returnsClarification() {
        val reply = OfflineChatEngine.parseAndRespond("bought coffee at starbucks", sampleContext())
        assertEquals(OfflineChatIntentKind.CLARIFICATION, reply.kind)
        assertNull(reply.draft)
    }
}
