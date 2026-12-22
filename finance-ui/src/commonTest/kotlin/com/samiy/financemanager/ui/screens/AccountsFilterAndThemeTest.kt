package com.samiy.financemanager.ui.screens

import androidx.compose.ui.graphics.Color
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.theme.FinMngrThemePreset
import com.samiy.financemanager.ui.theme.paletteForPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccountsFilterAndThemeTest {
    @Test
    fun nonZeroAccountLoanAndCardFilters_hideZeroBalancesUniformly() {
        val accounts = listOf(
            UiAccount("HDFC", 5200.0),
            UiAccount("SBI", 0.0),
            UiAccount("Overdraft", -150.0),
            UiAccount("TinyDust", 0.004)
        )
        val filteredAcc = filterAccounts(accounts, nonZeroOnly = true)
        assertEquals(listOf("HDFC", "Overdraft"), filteredAcc.map { it.name })
        assertEquals(listOf("HDFC"), filterAccounts(accounts, nonZeroOnly = true, query = "hdf").map { it.name })

        val loans = listOf(
            UiLoan("Home Loan", -300000.0, 8.5, isDebt = true),
            UiLoan("Settled Friend", 0.0, 0.0, isDebt = false),
            UiLoan("Receivable", 1200.0, 0.0, isDebt = false)
        )
        val filteredLn = filterLoans(loans, nonZeroOnly = true)
        assertEquals(listOf("Home Loan", "Receivable"), filteredLn.map { it.name })

        val cards = listOf(
            UiCreditCard(1, "Millennia", billedAmount = 0.0, unbilledAmount = 2400.0, dueDate = "05/01/2027", lastPaid = "", status = "Unbilled", daysRemaining = 15, isDueSoon = false, isOverdue = false),
            UiCreditCard(2, "Coral", billedAmount = 0.0, unbilledAmount = 0.0, dueDate = "05/01/2027", lastPaid = "05/12/2026", status = "Paid", daysRemaining = 15, isDueSoon = false, isOverdue = false),
            UiCreditCard(3, "Sapphire", billedAmount = 4100.0, unbilledAmount = 0.0, dueDate = "28/12/2026", lastPaid = "", status = "Billed", daysRemaining = 7, isDueSoon = true, isOverdue = false)
        )
        val filteredCc = filterCreditCards(cards, nonZeroOnly = true)
        assertEquals(listOf("Millennia", "Sapphire"), filteredCc.map { it.cardName })
        assertEquals(listOf("Sapphire"), filterCreditCards(cards, nonZeroOnly = true, query = "sapph").map { it.cardName })
        assertEquals(listOf("Millennia", "Sapphire"), filterCreditCards(cards, nonZeroOnly = true, query = "bill").map { it.cardName })
    }

    @Test
    fun themePresets_resolveByIdAndPolarityAndExposePalettes() {
        assertEquals(
            FinMngrThemePreset.MIDNIGHT_SAPPHIRE,
            FinMngrThemePreset.resolve("midnight_sapphire", darkTheme = true)
        )
        // Switching to light falls back to default light preset when a dark ID is passed.
        assertEquals(
            FinMngrThemePreset.MIST_LIGHT,
            FinMngrThemePreset.resolve("midnight_sapphire", darkTheme = false)
        )
        assertEquals(
            FinMngrThemePreset.WARM_LINEN,
            FinMngrThemePreset.resolve("warm_linen", darkTheme = false)
        )
        FinMngrThemePreset.entries.forEach { preset ->
            val pal = paletteForPreset(preset)
            assertEquals(preset.isDark, pal.isDark)
            assertTrue(preset.label.isNotBlank())
            assertFalse(preset.id.contains(" "))
            if (preset.isDark) {
                assertEquals(Color(0xFF0A0F14), pal.onColor(pal.mint))
            } else {
                assertEquals(Color.White, pal.onColor(pal.mint))
                assertEquals(Color.White, pal.onColor(pal.violet))
                assertEquals(Color.White, pal.onColor(pal.rose))
            }
        }
    }
}
