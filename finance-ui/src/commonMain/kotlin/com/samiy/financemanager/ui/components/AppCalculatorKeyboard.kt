package com.samiy.financemanager.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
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
    val keyShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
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
            Surface(
                shape = keyShape,
                color = p.bgCardSecondary,
                border = BorderStroke(0.75.dp, p.border),
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(keyShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange(applyAmountMathTokenWithCursor(value, op))
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        color = p.textPrimary,
                        fontSize = if (label == "÷2") 12.sp else 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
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
        border = BorderStroke(0.75.dp, p.borderLuminous),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "$targetLabel Calc",
                        color = p.textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (evaluated != null) {
                        PillChip(
                            label = "Live: ${formatEditableNumber(evaluated)}",
                            textColor = p.accentCyan,
                            containerColor = p.accentBg,
                            borderColor = p.accentCyan.copy(alpha = 0.40f),
                            minTouchHeight = 26.dp,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onValueChange(applyAmountMathTokenWithCursor(value, "="))
                            }
                        )
                    }
                }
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
                        val isGroup = token == "(" || token == ")"
                        val isOp = token in listOf("+", "-", "*", "/", "/2", "%")
                        val isDestructive = token == "C" || token == "⌫"
                        val keyBg = when {
                            isDestructive -> p.redBg
                            isGroup -> p.purpleBg
                            isOp -> p.blueBg
                            else -> p.bgCardSecondary
                        }
                        val keyFg = when {
                            isDestructive -> p.rose
                            isGroup -> p.violet
                            isOp -> p.sky
                            else -> p.textPrimary
                        }
                        val keyBorder = when {
                            isDestructive -> p.rose.copy(alpha = 0.25f)
                            isGroup -> p.violet.copy(alpha = 0.28f)
                            isOp -> p.sky.copy(alpha = 0.28f)
                            else -> p.border.copy(alpha = 0.8f)
                        }
                        CalcKeyButton(
                            label = label,
                            bgColor = keyBg,
                            fgColor = keyFg,
                            borderColor = keyBorder,
                            height = keyHeight,
                            fontSize = if (label == "÷2" || label == "00") (keyFont.value - 2f).sp else keyFont,
                            shape = keyShape,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptic.performHapticFeedback(
                                    if (token == "C") HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                )
                                onValueChange(applyAmountMathTokenWithCursor(value, token))
                            }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalcKeyButton(
                    label = "0",
                    bgColor = p.bgCard,
                    fgColor = p.textPrimary,
                    borderColor = p.border,
                    height = keyHeight,
                    fontSize = keyFont,
                    shape = keyShape,
                    modifier = Modifier.weight(1.5f),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange(applyAmountMathTokenWithCursor(value, "0"))
                    }
                )
                CalcKeyButton(
                    label = ".",
                    bgColor = p.bgCard,
                    fgColor = p.textPrimary,
                    borderColor = p.border,
                    height = keyHeight,
                    fontSize = keyFont,
                    shape = keyShape,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange(applyAmountMathTokenWithCursor(value, "."))
                    }
                )
                CalcKeyButton(
                    label = if (evaluated != null) "= ₹${formatEditableNumber(evaluated)}" else "Done →",
                    bgColor = if (evaluated != null) p.accentCyan else p.accentBg,
                    fgColor = if (evaluated != null) p.onColor(p.accentCyan) else p.accentCyan,
                    borderColor = p.accentCyan.copy(alpha = if (evaluated != null) 0f else 0.35f),
                    height = keyHeight,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shape = keyShape,
                    modifier = Modifier.weight(2.5f),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (evaluated != null) {
                            onValueChange(applyAmountMathTokenWithCursor(value, "="))
                        } else {
                            onNextField()
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CalcKeyButton(
    label: String,
    bgColor: Color,
    fgColor: Color,
    borderColor: Color,
    height: Dp,
    fontSize: TextUnit,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Bold,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 620f),
        label = "calc_key_scale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(0.75.dp, borderColor), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Text(
            text = label,
            color = fgColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1
        )
    }
}
