package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmfiNavEngineTest {

    @Test
    fun `parseAmfiText parses scheme codes, navs and resolves by code or name`() {
        val sampleAmfi = """
            Scheme Code;ISIN Div Payout/ ISIN Growth;ISIN Div Reinvestment;Scheme Name;Net Asset Value;Date
            Open Ended Schemes(Equity Scheme - Small Cap Fund)
            125354;INF090I01239;-;Axis Small Cap Fund - Direct Plan - Growth;104.2500;07-Dec-2026
            118989;INF179K01Z89;-;HDFC Mid-Cap Opportunities Fund - Direct Plan - Growth Option;198.5000;07-Dec-2026
        """.trimIndent()

        val quotes = AmfiNavEngine.parseAmfiText(sampleAmfi)
        assertEquals(2, quotes.size)
        val axis = quotes["125354"]!!
        assertEquals(104.25, axis.nav, 0.0001)
        assertEquals("07-Dec-2026", axis.date)

        val nameIdx = AmfiNavEngine.buildNameIndex(quotes)
        val byName = AmfiNavEngine.findQuote(
            quotesByCode = quotes,
            nameIndex = nameIdx,
            schemeCode = "",
            schemeName = "HDFC Mid-Cap Opportunities Fund - Direct Plan"
        )
        assertNotNull(byName)
        assertEquals("118989", byName!!.schemeCode)
        assertEquals(198.50, byName.nav, 0.0001)
    }

    @Test
    fun `recomputeValuation snapshots previousValue and updates 1D change`() {
        val update = AmfiNavEngine.recomputeValuation(
            units = 100.0,
            oldNav = 95.0,
            newNav = 100.0,
            newNavDate = "07-Dec-2026",
            investedValue = 8000.0,
            existingPreviousValue = 0.0,
            resolvedSchemeCode = "125354"
        )
        assertEquals(9500.0, update.previousValue, 0.01)
        assertEquals(10000.0, update.currentValue, 0.01)
        assertEquals(2000.0, update.returns, 0.01)
        assertEquals(25.0, update.absReturn, 0.01)
        assertEquals(500.0, update.oneDayChange, 0.01)
        assertEquals(5.26, update.oneDayChangePercent, 0.01)
    }

    @Test
    fun `OptimisticActionParser parses account, loan, budget and mf fallbacks cleanly`() {
        val accObj = FinanceCoreJson.parseObjectOrNull("""{"oldName":"HDFC","account":{"name":"HDFC Bank","openingBalance":15000}}""")!!
        val acc = OptimisticActionParser.parseAccount(accObj)!!
        assertEquals("HDFC Bank", acc.name)
        assertEquals("HDFC", acc.oldName)
        assertEquals(15000.0, acc.balance, 0.01)

        val mfObj = FinanceCoreJson.parseObjectOrNull("""{"transaction":{"schemeName":"Axis Small Cap","schemeCode":"125354","units":-10,"nav":100}}""")!!
        val mf = OptimisticActionParser.parseMfTransaction(mfObj)!!
        assertEquals("125354", mf.schemeCode)
        assertEquals(-1000.0, mf.amount, 0.01)
        assertEquals(0.0, mf.actualInvested, 0.01)

        val badBudget = FinanceCoreJson.parseObjectOrNull("""{"year":2026,"monthNumber":13,"budget":5000}""")!!
        assertNull(OptimisticActionParser.parseBudget(badBudget))
        assertTrue(AmfiNavEngine.parseMfApiLatestJson("""{"meta":{"scheme_code":"125354","scheme_name":"Axis"},"data":[{"nav":"105.5","date":"07-12-2026"}]}""")!!.nav == 105.5)
    }
}
