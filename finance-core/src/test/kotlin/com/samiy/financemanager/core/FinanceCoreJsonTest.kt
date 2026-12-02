package com.samiy.financemanager.core

import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCoreJsonTest {

    @Serializable
    private data class SheetRowSample(
        val amount: SafeDouble = 0.0,
        val count: SafeInt = 0,
        val rowId: SafeLong = 0L,
        val active: SafeBool = false,
        val unbilled: SafeNullableBool = true,
        val label: SafeString = ""
    )

    @Test
    fun `lenient json tolerates comma strings empty cells numeric strings and string booleans`() {
        val raw = """
            {
              "amount": "1,25,400.75",
              "count": "",
              "rowId": "2668.0",
              "active": "true",
              "unbilled": "",
              "label": 98765,
              "unknownFutureColumn": "ignored"
            }
        """.trimIndent()

        val parsed = FinanceCoreJson.decodeOrNull<SheetRowSample>(raw)!!
        assertEquals(125400.75, parsed.amount, 0.001)
        assertEquals(0, parsed.count)
        assertEquals(2668L, parsed.rowId)
        assertTrue(parsed.active)
        assertNull(parsed.unbilled)
        assertEquals("98765", parsed.label)

        val encoded = FinanceCoreJson.encode(SheetRowSample(amount = 42.5, active = false))
        assertTrue(encoded.contains("42.5"))
        assertFalse(encoded.isBlank())
    }
}
