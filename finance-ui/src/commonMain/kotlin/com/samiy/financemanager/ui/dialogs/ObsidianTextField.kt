package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.ObsidianFieldContainer
import com.samiy.financemanager.ui.components.optionalFocusRequester
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

@Composable
internal fun ObsidianTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    trailingIcon: (@Composable (() -> Unit))? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val fontFamily = FinMngrThemeTokens.fontFamily
    var isFocused by remember { mutableStateOf(false) }
    val textState = rememberTextFieldState(initialText = value)
    var lastEmitted by remember { mutableStateOf(value) }
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnImeAction by rememberUpdatedState(onImeAction)
    LaunchedEffect(value) {
        if (value != lastEmitted && textState.text.toString() != value) {
            lastEmitted = value
            textState.setTextAndPlaceCursorAtEnd(value)
        } else if (value == textState.text.toString()) {
            lastEmitted = value
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { current ->
            if (current != lastEmitted && current != latestValue) {
                lastEmitted = current
                latestOnValueChange(current)
            }
        }
    }

    ObsidianFieldContainer(
        label = label,
        focused = isFocused,
        enabled = enabled,
        trailing = trailingIcon,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            if (textState.text.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    placeholder,
                    color = p.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                state = textState,
                lineLimits = TextFieldLineLimits.SingleLine,
                enabled = enabled,
                textStyle = TextStyle(
                    color = if (enabled) p.textPrimary else p.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(p.accentCyan),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                onKeyboardAction = { latestOnImeAction?.invoke() },
                modifier = Modifier
                    .fillMaxWidth()
                    .optionalFocusRequester(focusRequester)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        onFocusChanged?.invoke(it.isFocused)
                    }
            )
        }
    }
}

@Composable
internal fun ObsidianTextField(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    trailingIcon: (@Composable (() -> Unit))? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val fontFamily = FinMngrThemeTokens.fontFamily
    var isFocused by remember { mutableStateOf(false) }
    val textState = rememberTextFieldState(initialText = value.text, initialSelection = value.selection)
    var lastEmitted by remember { mutableStateOf(value) }
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnImeAction by rememberUpdatedState(onImeAction)
    LaunchedEffect(value.text, value.selection) {
        val currentText = textState.text.toString()
        val targetSel = TextRange(
            value.selection.start.coerceIn(0, value.text.length),
            value.selection.end.coerceIn(0, value.text.length)
        )
        val normalized = TextFieldValue(text = value.text, selection = targetSel)
        if (normalized != lastEmitted && (currentText != value.text || textState.selection != targetSel)) {
            lastEmitted = normalized
            textState.edit {
                if (currentText != value.text) {
                    replace(0, length, value.text)
                }
                selection = targetSel
            }
        } else if (currentText == value.text && textState.selection == targetSel) {
            lastEmitted = normalized
        }
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() to textState.selection }.collect { (curText, curSel) ->
            val current = TextFieldValue(text = curText, selection = curSel)
            if (current != lastEmitted && (curText != latestValue.text || curSel != latestValue.selection)) {
                lastEmitted = current
                latestOnValueChange(current)
            }
        }
    }

    ObsidianFieldContainer(
        label = label,
        focused = isFocused,
        enabled = enabled,
        trailing = trailingIcon,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            if (textState.text.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    placeholder,
                    color = p.textMuted,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                state = textState,
                lineLimits = TextFieldLineLimits.SingleLine,
                enabled = enabled,
                textStyle = TextStyle(
                    color = if (enabled) p.textPrimary else p.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(p.accentCyan),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                onKeyboardAction = { latestOnImeAction?.invoke() },
                modifier = Modifier
                    .fillMaxWidth()
                    .optionalFocusRequester(focusRequester)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        onFocusChanged?.invoke(it.isFocused)
                    }
            )
        }
    }
}
