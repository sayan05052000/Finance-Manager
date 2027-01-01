package com.samiy.financemanager.ui.components
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.LocalFinMngrReducedMotion
import kotlin.math.abs
import kotlin.math.roundToLong

data class PickerOption(
    val key: String,
    val label: String,
    val enabled: Boolean = true
)

/** Shared 52.dp inline-label field shell so text inputs, date fields, and pickers align identically. */
@Composable
fun ObsidianFieldContainer(
    label: String,
    focused: Boolean = false,
    enabled: Boolean = true,
    trailing: (@Composable (() -> Unit))? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val shape = RoundedCornerShape(12.dp)
    val borderColor = when {
        focused && enabled -> p.accentCyan.copy(alpha = 0.78f)
        else -> p.border
    }
    val borderWidth = if (focused && enabled) 1.25.dp else 0.75.dp
    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    } else {
        Modifier.clip(shape)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(clickMod),
        shape = shape,
        color = if (enabled) p.bgCardSecondary else p.bgCardSecondary.copy(alpha = 0.65f),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (trailing != null) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    color = when {
                        focused && enabled -> p.accentCyan
                        else -> p.textMuted
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                content()
            }
            if (trailing != null) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    trailing()
                }
            }
        }
    }
}

@Composable
fun SearchablePickerField(
    label: String,
    selectedKey: String,
    options: List<PickerOption>,
    allowCustom: Boolean = false,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selectedLeadingIcon: (@Composable (() -> Unit))? = null,
    optionLeadingIcon: (@Composable ((PickerOption) -> Unit))? = null
) {
    val p = FinMngrThemeTokens.palette
    var showPicker by remember { mutableStateOf(false) }
    val displayLabel = options.firstOrNull { it.key.equals(selectedKey, ignoreCase = true) }?.label
        ?: selectedKey.ifBlank { "Select $label" }

    ObsidianFieldContainer(
        label = label,
        focused = showPicker,
        enabled = enabled,
        onClick = { showPicker = true },
        modifier = modifier,
        trailing = if (enabled) {
            {
                Icon(
                    FinMngrIcons.ArrowDropDown,
                    contentDescription = null,
                    tint = p.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else null
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedLeadingIcon != null && selectedKey.isNotBlank()) {
                selectedLeadingIcon()
            }
            Text(
                displayLabel,
                color = if (selectedKey.isBlank()) p.textMuted else p.textPrimary,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (enabled && showPicker) {
        var search by remember { mutableStateOf("") }
        val searchFocus = rememberAutoFocusRequester(key = label)
        val filtered = remember(search, options) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) options else options.filter {
                it.label.lowercase().contains(q) || it.key.lowercase().contains(q)
            }
        }
        val filteredKeys = remember(filtered) {
            stableUniqueKeys(filtered) { "opt_${it.key}" }
        }
        val selectTopMatch = {
            val firstEnabled = filtered.firstOrNull { it.enabled }?.key
            val customTrim = search.trim()
            val picked = firstEnabled ?: if (allowCustom && customTrim.isNotEmpty()) customTrim else null
            if (picked != null) {
                onSelected(picked)
                showPicker = false
            }
        }
        Dialog(
            onDismissRequest = { showPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.bgCard,
                border = BorderStroke(1.dp, p.borderLuminous),
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(0.92f)
                    .navigationBarsPadding()
                    .imePadding()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                            selectTopMatch()
                            true
                        } else {
                            false
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Select $label", color = p.textPrimary, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    FinMngrSearchField(
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = if (allowCustom) "Search or type custom..." else "Search...",
                        focusRequester = searchFocus,
                        imeAction = ImeAction.Done,
                        onImeAction = { selectTopMatch() }
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        if (allowCustom && search.isNotBlank() && options.none { it.key.equals(search.trim(), true) }) {
                            val customVal = search.trim()
                            item("custom_$customVal") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelected(customVal)
                                            showPicker = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text("Use \"$customVal\"", color = p.accentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        itemsIndexed(filtered, key = { idx, _ -> filteredKeys[idx] }) { _, opt ->
                            val isSelected = opt.key.equals(selectedKey, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) p.greenBg else Color.Transparent)
                                        .clickable(enabled = opt.enabled) {
                                            onSelected(opt.key)
                                            showPicker = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (optionLeadingIcon != null) {
                                        optionLeadingIcon(opt)
                                    }
                                    Text(
                                        opt.label.ifBlank { "(None)" },
                                        color = when {
                                            !opt.enabled -> p.textMuted
                                            isSelected -> p.mint
                                            else -> p.textPrimary
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showPicker = false }) {
                            Text("Close", color = p.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.bgCard,
        title = { Text(title, color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = { Text(message, color = p.textSecondary, fontSize = 13.sp) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) p.rose else p.accentCyan
                )
            ) {
                Text(
                    confirmLabel,
                    color = if (isDestructive) p.onColor(p.rose) else p.onColor(p.accentCyan),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = p.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObsidianDateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = "dd/MM/yyyy"
) {
    val p = FinMngrThemeTokens.palette
    val fontFamily = FinMngrThemeTokens.fontFamily
    var showCalendar by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val textState = rememberTextFieldState(initialText = value)
    var lastEmitted by remember { mutableStateOf(value) }
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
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
        focused = isFocused || showCalendar,
        enabled = enabled,
        modifier = modifier,
        trailing = {
            IconButton(
                onClick = { if (enabled) showCalendar = true },
                enabled = enabled,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = FinMngrIcons.CalendarMonth,
                    contentDescription = "Choose $label from calendar",
                    tint = if (enabled) p.accentCyan else p.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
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
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
    }

    if (showCalendar) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = FinMngrFormat.dateToPickerMillis(value)
        )
        val pickerColors = DatePickerDefaults.colors(
            containerColor = p.bgCard,
            titleContentColor = p.textSecondary,
            headlineContentColor = p.textPrimary,
            weekdayContentColor = p.textMuted,
            subheadContentColor = p.textSecondary,
            navigationContentColor = p.textPrimary,
            yearContentColor = p.textSecondary,
            currentYearContentColor = p.accentCyan,
            selectedYearContentColor = p.onAccent,
            selectedYearContainerColor = p.accentCyan,
            dayContentColor = p.textPrimary,
            selectedDayContentColor = p.onAccent,
            selectedDayContainerColor = p.accentCyan,
            todayContentColor = p.accentCyan,
            todayDateBorderColor = p.accentCyan
        )
        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            colors = pickerColors,
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onValueChange(FinMngrFormat.pickerMillisToFormattedDate(millis))
                        }
                        showCalendar = false
                    }
                ) {
                    Text("Select", color = p.accentCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendar = false }) {
                    Text("Cancel", color = p.textSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState, colors = pickerColors)
        }
    }
}

/** Friendly Title Case section heading used to separate dashboard sections cleanly. */
@Composable
fun SectionEyebrow(
    label: String,
    trailingText: String? = null,
    trailingColor: Color = FinMngrThemeTokens.palette.textMuted,
    dotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                color = p.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                color = trailingColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/** Single continuous rounded surface for Apple Wallet / Monarch style grouped inset rows. */
@Composable
fun GroupedCardContainer(
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.NEUTRAL,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassCard(
        modifier = modifier,
        tone = tone,
        cornerRadius = 20.dp,
        contentPadding = 0.dp,
        content = content
    )
}

/** Whisper-thin inset hairline divider separating rows inside a [GroupedCardContainer]. */
@Composable
fun GroupedRowDivider(startInset: Dp = 56.dp, endInset: Dp = 14.dp) {
    val p = FinMngrThemeTokens.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset)
            .height(0.6.dp)
            .background(p.border)
    )
}
