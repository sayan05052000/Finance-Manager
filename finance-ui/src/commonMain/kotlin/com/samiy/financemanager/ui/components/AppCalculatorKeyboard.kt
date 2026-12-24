package com.samiy.financemanager.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

fun hasMathOperator(text: String): Boolean =
    text.any { it == '+' || it == '-' || it == '*' || it == '/' || it == '×' || it == '÷' || it == '−' || it == '(' || it == ')' || it == '%' }

fun applyAmountMathTokenWithCursor(value: TextFieldValue, token: String): TextFieldValue {
    val text = value.text
    val selStart = minOf(value.selection.start, value.selection.end).coerceIn(0, text.length)
    val selEnd = maxOf(value.selection.start, value.selection.end).coerceIn(0, text.length)

    if (token == "C") return TextFieldValue("", TextRange(0))
    if (token == "⌫") {
        return if (selStart != selEnd) {
            val next = text.removeRange(selStart, selEnd)
            TextFieldValue(next, TextRange(selStart))
        } else if (selStart > 0) {
            val next = text.removeRange(selStart - 1, selStart)
            TextFieldValue(next, TextRange(selStart - 1))
        } else {
            value
        }
    }
    if (token == "=") {
        val evaluated = FinanceCoreMath.evaluateAmountExpression(text) ?: return value
        val formatted = formatEditableNumber(evaluated)
        return TextFieldValue(formatted, TextRange(formatted.length))
    }
    if (token == "/2") {
        if (text.isBlank()) return value
        if (selStart == selEnd && selStart == text.length && text.last() in charArrayOf('+', '-', '*', '/')) {
            val next = text.dropLast(1) + "/2"
            return TextFieldValue(next, TextRange(next.length))
        }
        val next = text.substring(0, selStart) + "/2" + text.substring(selEnd)
        return TextFieldValue(next, TextRange(selStart + 2))
    }

    val binaryOps = charArrayOf('+', '*', '/', '%')
    if (token.length == 1 && token[0] in binaryOps) {
        if (selStart == 0 && selEnd == 0) return value
        if (selStart == selEnd && selStart > 0) {
            val prev = text[selStart - 1]
            if (token[0] != '%' && prev in charArrayOf('+', '-', '*', '/')) {
                val next = text.substring(0, selStart - 1) + token + text.substring(selEnd)
                return TextFieldValue(next, TextRange(selStart))
            }
        }
    }
    if (token == "-" && selStart == selEnd && selStart > 0 && text[selStart - 1] in charArrayOf('+', '-')) {
        val next = text.substring(0, selStart - 1) + "-" + text.substring(selEnd)
        return TextFieldValue(next, TextRange(selStart))
    }
    val next = text.substring(0, selStart) + token + text.substring(selEnd)
    return TextFieldValue(next, TextRange(selStart + token.length))
}

fun applyAmountMathToken(current: String, token: String): String =
    applyAmountMathTokenWithCursor(TextFieldValue(current, TextRange(current.length)), token).text

@Composable
fun AmountExpressionPreview(
    text: String,
    prefix: String = "₹",
    onApply: (String) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val haptic = LocalHapticFeedback.current
    val hasExprOp = remember(text) { hasMathOperator(text) }
    val evaluated = remember(text, hasExprOp) {
        if (!hasExprOp) null else FinanceCoreMath.evaluateAmountExpression(text)
    }
    if (evaluated == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        PillChip(
            label = "= $prefix${formatEditableNumber(evaluated)} • Tap to apply",
            textColor = p.accentCyan,
            containerColor = p.accentBg,
            borderColor = p.accentCyan.copy(alpha = 0.5f),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onApply(formatEditableNumber(evaluated))
            }
        )
    }
}

@Composable
fun AmountKeyboardAccessoryBar(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val haptic = LocalHapticFeedback.current
    val evaluated = remember(value.text) {
        if (hasMathOperator(value.text)) FinanceCoreMath.evaluateAmountExpression(value.text) else null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            "+" to "+",
            "−" to "-",
            "×" to "*",
            "÷" to "/",
            "%" to "%",
            "÷2" to "/2",
            "(" to "(",
            ")" to ")"
        ).forEach { (label, op) ->
            PillChip(
                label = label,
                textColor = p.textPrimary,
                containerColor = p.bgPill,
                borderColor = p.border,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(applyAmountMathTokenWithCursor(value, op))
                }
            )
        }
        if (evaluated != null) {
            PillChip(
                label = "= ${formatEditableNumber(evaluated)}",
                textColor = p.onAccent,
                containerColor = p.accentCyan,
                borderColor = p.accentCyan,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onValueChange(applyAmountMathTokenWithCursor(value, "="))
                }
            )
        }
    }
}

@Composable
fun AppCalculatorKeyboard(
    value: TextFieldValue,
    targetLabel: String,
    edgeToEdge: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onNextField: () -> Unit,
    nextLabel: String = "Notes →"
) {
    val p = FinMngrThemeTokens.palette
    val haptic = LocalHapticFeedback.current
    val evaluated = remember(value.text) {
        if (hasMathOperator(value.text)) FinanceCoreMath.evaluateAmountExpression(value.text) else null
    }
    val keyHeight = if (edgeToEdge) 48.dp else 42.dp
    val keyFont = if (edgeToEdge) 18.sp else 15.sp
    val keyShape = RoundedCornerShape(if (edgeToEdge) 12.dp else 10.dp)
    val surfaceShape = if (edgeToEdge) RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp) else RoundedCornerShape(16.dp)
    Surface(
        shape = surfaceShape,
        color = p.bgSidebar,
        border = BorderStroke(0.85.dp, p.borderLuminous.copy(alpha = 0.72f)),
        shadowElevation = if (edgeToEdge) 12.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (edgeToEdge) 10.dp else 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$targetLabel Calculator",
                    color = p.accentCyan,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                PillChip(
                    label = nextLabel,
                    textColor = p.textSecondary,
                    containerColor = p.bgPill,
                    borderColor = p.border,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNextField()
                    }
                )
            }
            val topRows = listOf(
                listOf("C" to "C", "(" to "(", ")" to ")", "%" to "%", "⌫" to "⌫"),
                listOf("7" to "7", "8" to "8", "9" to "9", "÷" to "/", "÷2" to "/2"),
                listOf("4" to "4", "5" to "5", "6" to "6", "×" to "*", "00" to "00"),
                listOf("1" to "1", "2" to "2", "3" to "3", "−" to "-", "+" to "+")
            )
            topRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { (label, token) ->
                        val isOp = token in listOf("+", "-", "*", "/", "/2", "(", ")", "%")
                        val isDestructive = token == "C" || token == "⌫"
                        val keyBg = when {
                            isDestructive -> p.redBg
                            isOp -> p.bgPill
                            else -> p.bgCard
                        }
                        val keyBorder = when {
                            isDestructive -> p.rose.copy(alpha = 0.28f)
                            isOp -> p.borderLuminous.copy(alpha = 0.55f)
                            else -> p.border.copy(alpha = 0.85f)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(keyHeight)
                                .clip(keyShape)
                                .background(keyBg)
                                .border(BorderStroke(0.7.dp, keyBorder), keyShape)
                                .clickable {
                                    haptic.performHapticFeedback(
                                        if (token == "C") HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                    )
                                    onValueChange(applyAmountMathTokenWithCursor(value, token))
                                }
                        ) {
                            Text(
                                text = label,
                                color = when {
                                    isDestructive -> p.rose
                                    isOp -> p.accentCyan
                                    else -> p.textPrimary
                                },
                                fontSize = if (label == "÷2" || label == "00") (keyFont.value - 2f).sp else keyFont,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(keyHeight)
                        .clip(keyShape)
                        .background(p.bgCard)
                        .border(BorderStroke(0.7.dp, p.border.copy(alpha = 0.85f)), keyShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onValueChange(applyAmountMathTokenWithCursor(value, "0"))
                        }
                ) {
                    Text("0", color = p.textPrimary, fontSize = keyFont, fontWeight = FontWeight.Bold)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(keyHeight)
                        .clip(keyShape)
                        .background(p.bgCard)
                        .border(BorderStroke(0.7.dp, p.border.copy(alpha = 0.85f)), keyShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onValueChange(applyAmountMathTokenWithCursor(value, "."))
                        }
                ) {
                    Text(".", color = p.textPrimary, fontSize = keyFont, fontWeight = FontWeight.Bold)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(2.5f)
                        .height(keyHeight)
                        .clip(keyShape)
                        .background(if (evaluated != null) p.accentCyan else p.accentBg)
                        .border(BorderStroke(0.8.dp, p.accentCyan.copy(alpha = if (evaluated != null) 0f else 0.35f)), keyShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (evaluated != null) {
                                onValueChange(applyAmountMathTokenWithCursor(value, "="))
                            } else {
                                onNextField()
                            }
                        }
                ) {
                    Text(
                        text = if (evaluated != null) "= ₹${formatEditableNumber(evaluated)}" else "Done →",
                        color = if (evaluated != null) p.onColor(p.accentCyan) else p.accentCyan,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
