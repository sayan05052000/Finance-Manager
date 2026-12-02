package com.samiy.financemanager

import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.util.SearchablePickerHelper
import com.samiy.financemanager.util.SearchablePickerHelper.OptionItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchablePickerHelperTest {

    @Test
    fun `formatLabels include contextual balances and clean keys`() {
        val bank = SearchablePickerHelper.formatBankAccountLabel("PNB", 5975.53)
        assertTrue(bank.startsWith("PNB • ₹"))
        assertTrue(bank.contains("5,975.53"))

        val card = SearchablePickerHelper.formatCreditCardLabel("Cred Credit Card", 12000.0, 3450.50)
        assertTrue(card.contains("Cred Credit Card"))
        assertTrue(card.contains("Billed: ₹12,000"))
        assertTrue(card.contains("Unbilled: ₹3,450.50"))

        val holding = SearchablePickerHelper.formatHoldingLabel("Bandhan Small Cap", 63.55, 27057.0, 425.75)
        assertTrue(holding.contains("Bandhan Small Cap"))
        assertTrue(holding.contains("63.55u"))
        assertTrue(holding.contains("27,057"))

        val navFallback = SearchablePickerHelper.formatHoldingLabel("Liquid Fund", 0.0, 0.0, 425.75)
        assertTrue(navFallback.contains("NAV: ₹425.75"))
    }

    @Test
    fun `filterOptions matches substring case insensitive across key and label`() {
        val all = listOf(
            OptionItem("PNB", "PNB • ₹5,975.53"),
            OptionItem("HDFC SAVINGS", "HDFC SAVINGS • ₹42,100"),
            OptionItem("ICICI CREDIT CARD", "ICICI CREDIT CARD • Billed: ₹1,500 • Unbilled: ₹500")
        )

        assertEquals(3, SearchablePickerHelper.filterOptions(all, "").size)

        val savings = SearchablePickerHelper.filterOptions(all, "savin")
        assertEquals(1, savings.size)
        assertEquals("HDFC SAVINGS", savings[0].key)

        val billed = SearchablePickerHelper.filterOptions(all, "billed")
        assertEquals(1, billed.size)
        assertEquals("ICICI CREDIT CARD", billed[0].key)
    }

    @Test
    fun `buildBankAccountOptions attaches account balance and preserves key extraction`() {
        val pnb = Account().apply {
            name = "PNB"
            currentBalance = 5975.0
        }

        val opts = SearchablePickerHelper.buildBankAccountOptions(
            arrayOf("Slice", "Pnb"),
            listOf(pnb),
            ""
        )

        val pnbOpt = opts.firstOrNull { "Pnb".equals(it.key, ignoreCase = true) }
        assertTrue(pnbOpt != null)
        assertTrue(pnbOpt!!.label.contains("5,975"))
        assertEquals("Pnb", SearchablePickerHelper.extractKey(pnbOpt))
    }
}
