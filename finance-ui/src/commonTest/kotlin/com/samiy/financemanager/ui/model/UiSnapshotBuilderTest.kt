package com.samiy.financemanager.ui.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.samiy.financemanager.core.SyncProtocol

class UiSnapshotBuilderTest {

    @Test
    fun `paired transactions render as one source and destination entry`() {
        val source = makeTx(
            id = 1L,
            date = "07/12/2026",
            type = "Expense",
            subCategory = "Transfer",
            account = "Checking",
            cycleYear = 2026,
            cycleMonth = 12,
            cycleLabel = "December 2026",
            debit = -250.0,
            debitWithoutSign = 250.0,
            net = -250.0
        ).copy(syncId = "pair-id")
        val destination = makeTx(
            id = 2L,
            date = "07/12/2026",
            type = "Do not Consider",
            subCategory = "Transfer",
            account = "Savings",
            cycleYear = 2026,
            cycleMonth = 12,
            cycleLabel = "December 2026",
            credit = 250.0,
            net = 250.0
        ).copy(syncId = SyncProtocol.destinationSyncId(source.syncId))

        val combined = UiSnapshotBuilder.combinePairedTransactions(listOf(source, destination))

        assertEquals(1, combined.size)
        assertEquals("Checking", combined.single().account)
        assertEquals("Savings", combined.single().destinationAccount)
    }

    @Test
    fun `destination counterpart reverses amount and applies destination card settings`() {
        val draft = TxDraft(
            date = "07/12/2026",
            type = "Expense",
            subCategory = "Transfer",
            account = "Checking",
            loans = "",
            credit = 0.0,
            debitWithoutSign = 250.0,
            debit = -250.0,
            net = -250.0,
            description = "",
            year = 2026,
            month = 12,
            taggedCreditCard = "",
            isEffectingUnbilled = true,
            ccOffsetTarget = "unbilled",
            destinationLoans = "CREDIT CARD",
            destinationTaggedCreditCard = "Visa",
            destinationIsEffectingUnbilled = false
        )

        val counterpart = draft.destinationCounterpart("destination:pair-id")!!

        assertEquals("Do not Consider", counterpart.type)
        assertEquals("CREDIT CARD", counterpart.loans)
        assertEquals(250.0, counterpart.credit)
        assertEquals(0.0, counterpart.debitWithoutSign)
        assertEquals(250.0, counterpart.net)
        assertEquals("Visa", counterpart.taggedCreditCard)
        assertEquals("billed", counterpart.ccOffsetTarget)
    }

    private fun makeTx(
        id: Long,
        date: String,
        type: String,
        subCategory: String,
        account: String,
        cycleYear: Int,
        cycleMonth: Int,
        cycleLabel: String,
        credit: Double = 0.0,
        debit: Double = 0.0,
        debitWithoutSign: Double = 0.0,
        net: Double = credit + debit
    ) = UiTransaction(
        id = id,
        syncId = "",
        date = date,
        formattedDate = date,
        epochDay = 0L,
        credit = credit,
        debit = debit,
        net = net,
        remainder = 0.0,
        debitWithoutSign = debitWithoutSign,
        category = "",
        subCategory = subCategory,
        type = type,
        account = account,
        loans = "",
        year = cycleYear,
        month = cycleMonth,
        cycleYear = cycleYear,
        cycleMonth = cycleMonth,
        cycleLabel = cycleLabel,
        description = "",
        taggedCreditCard = "",
        isEffectingUnbilled = false,
        ccOffsetTarget = "",
        syncState = "CLEAN"
    )

    @Test
    fun `filterLedgerTransactions computes spend, credits, and search filters accurately`() {
        val txs = listOf(
            makeTx(
                id = 1L,
                date = "07/12/2026",
                type = "Expense",
                subCategory = "Groceries",
                account = "PNB",
                cycleYear = 2026,
                cycleMonth = 12,
                cycleLabel = "December 2026",
                debit = -500.0,
                debitWithoutSign = 500.0,
                net = -500.0
            ),
            makeTx(
                id = 2L,
                date = "08/12/2026",
                type = "Income",
                subCategory = "Salary",
                account = "PNB",
                cycleYear = 2026,
                cycleMonth = 12,
                cycleLabel = "December 2026",
                credit = 2000.0,
                net = 2000.0
            ),
            makeTx(
                id = 4L,
                date = "09/12/2026",
                type = "Do not Consider",
                subCategory = "Account Transfer",
                account = "SBI",
                cycleYear = 2026,
                cycleMonth = 12,
                cycleLabel = "December 2026",
                credit = 5000.0,
                net = 5000.0
            ),
            makeTx(
                id = 3L,
                date = "01/11/2026",
                type = "Expense",
                subCategory = "Snacks",
                account = "SBI",
                cycleYear = 2026,
                cycleMonth = 10,
                cycleLabel = "October 2026",
                debit = -300.0,
                debitWithoutSign = 300.0,
                net = -300.0
            )
        )

        val activeCycle = UiSnapshotBuilder.filterLedgerTransactions(
            transactions = txs,
            query = "",
            cycleFilter = "Active Cycle",
            typeFilter = "All Types",
            sourceFilter = "All Sources",
            subCatFilter = "All Categories",
            cycYear = 2026,
            cycMonth = 12
        )
        assertEquals(3, activeCycle.transactions.size)
        assertEquals(500.0, activeCycle.totalSpend, 0.01)
        // Do not Consider transfer must NOT inflate earned income credits
        assertEquals(2000.0, activeCycle.totalCredits, 0.01)

        val queryMatch = UiSnapshotBuilder.filterLedgerTransactions(
            transactions = txs,
            query = "snacks",
            cycleFilter = "All Cycles",
            typeFilter = "All Types",
            sourceFilter = "All Sources",
            subCatFilter = "All Categories",
            cycYear = 2026,
            cycMonth = 12
        )
        assertEquals(1, queryMatch.transactions.size)
        assertEquals(3L, queryMatch.transactions[0].id)
        assertEquals(300.0, queryMatch.totalSpend, 0.01)
    }

    @Test
    fun `injectPaymentBalanceLoan populates or appends PAYMENT loan cleanly`() {
        val existingZero = listOf(UiLoan("PAYMENT", 0.0, 0.0, false), UiLoan("CREDIT CARD", -4500.0, 0.0, true))
        val updated = UiSnapshotBuilder.injectPaymentBalanceLoan(existingZero, 1800.0)
        assertEquals(2, updated.size)
        assertEquals(1800.0, updated.first { it.name == "PAYMENT" }.outstanding, 0.01)

        val appended = UiSnapshotBuilder.injectPaymentBalanceLoan(listOf(UiLoan("CREDIT CARD", -2000.0, 0.0, true)), 500.0)
        assertEquals(2, appended.size)
        assertTrue(appended.any { it.name == "PAYMENT" && it.outstanding == 500.0 })
    }

    @Test
    fun `filterMfTransactions applies category subcategory scheme and trade type together`() {
        val transactions = listOf(
            UiMfTransaction(
                id = 1L,
                schemeName = "Alpha Fund",
                date = "01/12/2026",
                formattedDate = "01/12/2026",
                fundCategory = "Equity",
                fundSubCategory = "Small Cap",
                subCategory = "Emergency Mutual Fund",
                units = 10.0
            ),
            UiMfTransaction(
                id = 2L,
                schemeName = "Beta Fund",
                date = "02/12/2026",
                formattedDate = "02/12/2026",
                fundCategory = "Equity",
                fundSubCategory = "Large Cap",
                subCategory = "Credit Mutual Fund",
                units = 5.0
            ),
            UiMfTransaction(
                id = 3L,
                schemeName = "Beta Fund",
                date = "03/12/2026",
                formattedDate = "03/12/2026",
                fundCategory = "Debt",
                fundSubCategory = "Large Cap",
                subCategory = "Emergency Mutual Fund",
                units = -2.0
            )
        )

        assertEquals(
            listOf(2L),
            UiSnapshotBuilder.filterMfTransactions(
                transactions,
                categoryFilter = "equity",
                subCategoryFilter = "credit mutual fund",
                schemeFilter = "BETA FUND",
                typeFilter = "Buy"
            ).map { it.id }
        )
        assertEquals(
            listOf(3L),
            UiSnapshotBuilder.filterMfTransactions(
                transactions,
                categoryFilter = "Debt",
                subCategoryFilter = "Emergency Mutual Fund",
                schemeFilter = "Beta Fund",
                typeFilter = "Redeem"
            ).map { it.id }
        )
    }

    @Test
    fun `findMfHoldingForScheme prefers the same scheme and savings bucket`() {
        val holdings = listOf(
            UiHolding(schemeName = "Liquid Fund", savingsType = "Kuvera Surplus(Family)"),
            UiHolding(schemeName = "Liquid Fund", savingsType = "Emergency Mutual Fund")
        )

        assertEquals(
            "Emergency Mutual Fund",
            UiSnapshotBuilder.findMfHoldingForScheme(
                holdings,
                schemeName = "LIQUID FUND",
                preferredSubCategory = "emergency mutual fund"
            )?.savingsType
        )
    }
}
