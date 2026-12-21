package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OfflineChatEngineTest {

    private fun sampleContext(
        privacyMasked: Boolean = false,
        holdingsEnabled: Boolean = true,
        allowVitalTableManagement: Boolean = true
    ): OfflineChatContext = OfflineChatContext(
        accountNames = listOf("HDFC", "SBI"),
        loanNames = listOf("CREDIT CARD", "PAYMENT", "Education"),
        creditCardNames = listOf("Amex", "HDFC Millennia"),
        subCategories = listOf("Food", "Transit", "Salary", "Groceries", "Utilities", "General"),
        categoryGroups = mapOf("Living" to listOf("Food", "Groceries"), "Commute" to listOf("Transit")),
        historicalNotesToSubCat = mapOf("Swiggy" to "Food", "Uber" to "Transit"),
        cycleStartDay = 6,
        referenceDate = LocalDate.of(2026, 12, 14),
        privacyMasked = privacyMasked,
        holdingsEnabled = holdingsEnabled,
        allowVitalTableManagement = allowVitalTableManagement,
        estimatedNetWorth = 450000.0,
        totalBankBalance = 125000.0,
        creditCardDueAmount = 14200.0,
        totalLoanDebt = 25000.0,
        totalHoldingsInvested = 200000.0,
        totalHoldingsCurrent = 245000.0,
        totalHoldingsReturns = 45000.0,
        totalHoldingsOneDayChange = 1200.0,
        totalSipMonthly = 15000.0,
        cycleLabel = "December 2026",
        cycleYear = 2026,
        cycleMonthNumber = 12,
        cycleBudget = 40000.0,
        cycleSpend = 12000.0,
        cycleRemainder = 28000.0,
        canSpendPerDay = 1272.73,
        daysLeft = 22,
        accountBalances = mapOf("HDFC" to 85000.0, "SBI" to 40000.0),
        loanBalances = mapOf("Education" to 25000.0),
        cardDues = mapOf("Amex" to (4200.0 to 10000.0), "HDFC Millennia" to (0.0 to 5000.0)),
        currentCycleTransactions = listOf(
            OfflineChatTxSummary("10/12/2026", 2026, 12, "Expense", "Food", "Swiggy", 450.0, account = "HDFC", id = 101L, syncId = "sync-101"),
            OfflineChatTxSummary("11/12/2026", 2026, 12, "Expense", "Food", "Zomato", 750.0, loans = "CREDIT CARD", taggedCreditCard = "Amex", id = 102L, syncId = "sync-102")
        ),
        recentTransactions = listOf(
            OfflineChatTxSummary("11/12/2026", 2026, 12, "Expense", "Food", "Zomato", 750.0, loans = "CREDIT CARD", taggedCreditCard = "Amex", id = 102L, syncId = "sync-102"),
            OfflineChatTxSummary("10/12/2026", 2026, 12, "Expense", "Food", "Swiggy", 450.0, account = "HDFC", id = 101L, syncId = "sync-101")
        ),
        expenseTracker = mapOf("Food" to 1200.0, "Transit" to 600.0),
        sips = listOf(
            OfflineChatSipSummary("Parag Parikh Flexi Cap", "Core", 10000.0, "December 2026", "Not Paid", 10000.0, "January 2027", "Not Paid", "HDFC", "Groww")
        ),
        goals = listOf(
            OfflineChatGoalSummary("Emergency Fund", 500000.0, 200000.0, 200000.0, 40.0)
        ),
        policies = listOf(
            OfflineChatPolicySummary("POL-123", "Term Plan", "Insurance", 15000.0, 10000000.0, "20/12/2026", "20/12/2026", daysRemaining = 6L)
        ),
        holdings = listOf(
            OfflineChatHoldingSummary("Parag Parikh Flexi Cap", "122639", "PPFC", 1500.0, 200000.0, 245000.0, 45000.0, 22.5, 1200.0)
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

    @Test
    fun commands_sipCardsGoalsPoliciesCategoriesBudgetAndMfWorkOffline() {
        val ctx = sampleContext()

        val delTx = OfflineChatEngine.parseAndRespond("delete swiggy transaction", ctx)
        assertEquals(OfflineChatIntentKind.ACTION_CONFIRM, delTx.kind)
        val delAct = delTx.action as OfflineChatAction.DeleteTransaction
        assertEquals(101L, delAct.txId)
        assertTrue(delAct.isDestructive)

        val sipPaid = OfflineChatEngine.parseAndRespond("mark parag parikh sip paid", ctx)
        val sipPaidAct = sipPaid.action as OfflineChatAction.UpdateSipStatus
        assertEquals("Parag Parikh Flexi Cap", sipPaidAct.fundName)
        assertEquals("Paid", sipPaidAct.status)

        val advSip = OfflineChatEngine.parseAndRespond("advance sip parag parikh", ctx)
        assertTrue(advSip.action is OfflineChatAction.AdvanceSipCycle)

        val addSip = OfflineChatEngine.parseAndRespond("add sip 5000 Nifty 50 via HDFC", ctx)
        val addSipAct = addSip.action as OfflineChatAction.AddSip
        assertEquals(5000.0, addSipAct.monthlyAmount, 0.001)
        assertEquals("HDFC", addSipAct.bankAccount)

        val cardPaid = OfflineChatEngine.parseAndRespond("mark amex card paid", ctx)
        assertEquals("Amex", (cardPaid.action as OfflineChatAction.MarkCardPaid).cardName)

        val billGen = OfflineChatEngine.parseAndRespond("generate bill HDFC Millennia", ctx)
        assertEquals("HDFC Millennia", (billGen.action as OfflineChatAction.MarkCardBilled).cardName)

        val addGoal = OfflineChatEngine.parseAndRespond("add 25k to goal Emergency Fund", ctx)
        val goalAct = addGoal.action as OfflineChatAction.SaveGoal
        assertEquals("Emergency Fund", goalAct.name)
        assertEquals(225000.0, goalAct.currentAmount, 0.001)

        val polPaid = OfflineChatEngine.parseAndRespond("mark policy POL-123 paid", ctx)
        val polAct = polPaid.action as OfflineChatAction.MarkPolicyPaid
        assertEquals("POL-123", polAct.policyNumber)
        assertEquals("20/12/2027", polAct.nextDueDate)

        val addCat = OfflineChatEngine.parseAndRespond("add category Lifestyle / Gym", ctx)
        val catAct = addCat.action as OfflineChatAction.AddCategory
        assertEquals("Lifestyle", catAct.categoryName)
        assertEquals("Gym", catAct.subCategory)

        val budgetSet = OfflineChatEngine.parseAndRespond("set budget 55k", ctx)
        assertEquals(55000.0, (budgetSet.action as OfflineChatAction.SaveCycleBudget).budget, 0.001)

        val cycleDay = OfflineChatEngine.parseAndRespond("set cycle date 1", ctx)
        assertEquals(1, (cycleDay.action as OfflineChatAction.SaveCycleBudget).cycleStartDay)

        val addAcc = OfflineChatEngine.parseAndRespond("add account Kotak balance 30k", ctx)
        val accAct = addAcc.action as OfflineChatAction.SaveAccount
        assertEquals("Kotak", accAct.name)
        assertEquals(30000.0, accAct.openingBalance, 0.001)

        val addMf = OfflineChatEngine.parseAndRespond("add mf 5000 Parag Parikh nav 100", ctx)
        val mfAct = addMf.action as OfflineChatAction.AddMfTrade
        assertEquals(50.0, mfAct.units, 0.001)

        val util = OfflineChatEngine.parseAndRespond("open ledger", ctx)
        assertEquals("TAB_LEDGER", (util.action as OfflineChatAction.AppUtility).command)

        val guide = OfflineChatEngine.parseAndRespond("open user guide", ctx)
        assertEquals("OPEN_GUIDE", (guide.action as OfflineChatAction.AppUtility).command)

        val tour = OfflineChatEngine.parseAndRespond("start tour", ctx)
        assertEquals("START_TOUR", (tour.action as OfflineChatAction.AppUtility).command)

        assertEquals("TAB_BANKS", (OfflineChatEngine.parseAndRespond("open banks", ctx).action as OfflineChatAction.AppUtility).command)
        assertEquals("TAB_LOANS", (OfflineChatEngine.parseAndRespond("open loans", ctx).action as OfflineChatAction.AppUtility).command)
        assertEquals("TAB_CARDS", (OfflineChatEngine.parseAndRespond("open cards", ctx).action as OfflineChatAction.AppUtility).command)
        assertEquals("TAB_ACCOUNTS", (OfflineChatEngine.parseAndRespond("open accounts", ctx).action as OfflineChatAction.AppUtility).command)
        assertEquals("OPEN_THEMES", (OfflineChatEngine.parseAndRespond("choose theme", ctx).action as OfflineChatAction.AppUtility).command)
    }

    @Test
    fun followUpSuggestions_alwaysProvideContextualNextSteps() {
        val ctx = sampleContext()
        val txReply = OfflineChatEngine.parseAndRespond("450 swiggy HDFC", ctx)
        val afterTx = OfflineChatEngine.followUpSuggestions(txReply, ctx)
        assertTrue(afterTx.size >= 5)
        assertTrue(afterTx.any { it.contains("budget", ignoreCase = true) })

        val sipReply = OfflineChatEngine.parseAndRespond("mark parag parikh sip paid", ctx)
        val afterSip = OfflineChatEngine.followUpSuggestions(sipReply, ctx)
        assertTrue(afterSip.any { it.contains("sip", ignoreCase = true) })
    }

    @Test
    fun expandedOfflineQueries_answerHoldingsSipsGoalsInsuranceAndTopSpending() {
        val ctx = sampleContext()
        val holdingsReply = OfflineChatEngine.parseAndRespond("holdings?", ctx).message
        assertTrue(holdingsReply.contains("Holdings Summary"))
        assertTrue(holdingsReply.contains(FinanceCoreMath.formatInrCompact(245000.0)))
        assertTrue(OfflineChatEngine.parseAndRespond("show sips", ctx).message.contains("Parag Parikh"))
        assertTrue(OfflineChatEngine.parseAndRespond("goals?", ctx).message.contains("Emergency Fund"))
        assertTrue(OfflineChatEngine.parseAndRespond("insurance policies?", ctx).message.contains("POL-123"))
        assertTrue(OfflineChatEngine.parseAndRespond("top spending?", ctx).message.contains("Food"))
        assertTrue(OfflineChatEngine.parseAndRespond("recent transactions?", ctx).message.contains("Zomato"))
    }
}
