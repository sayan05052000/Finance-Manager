package com.samiy.financemanager.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

/**
 * Highlights all case-insensitive occurrences of [query] inside [text] for instant scanability
 * across Ledger rows, Accounts lists, and the Command Palette.
 */
fun highlightSearchMatch(
    text: String,
    query: String,
    highlightBg: Color,
    highlightText: Color
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val lowerText = text.lowercase()
        val lowerQuery = cleanQuery.lowercase()
        var startIdx = 0
        while (startIdx < lowerText.length) {
            val matchIdx = lowerText.indexOf(lowerQuery, startIdx)
            if (matchIdx < 0) break
            val endIdx = (matchIdx + lowerQuery.length).coerceAtMost(text.length)
            addStyle(
                SpanStyle(
                    background = highlightBg,
                    color = highlightText,
                    fontWeight = FontWeight.ExtraBold
                ),
                start = matchIdx,
                end = endIdx
            )
            startIdx = endIdx
        }
    }
}
