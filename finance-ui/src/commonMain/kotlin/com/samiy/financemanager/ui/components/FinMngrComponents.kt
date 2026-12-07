package com.samiy.financemanager.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs
import kotlin.math.roundToLong

enum class CardTone {
    NEUTRAL,
    EMERALD,
    VIOLET,
    SKY,
    ROSE,
    AMBER
}

fun formatEditableNumber(v: Double): String {
    if (abs(v) < 0.0001) return ""
    val scaled = (v * 100.0).roundToLong()
    return if (scaled % 100L == 0L) (scaled / 100L).toString()
    else v.toString().trimEnd('0').trimEnd('.')
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.NEUTRAL,
    cornerRadius: Dp = 18.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val (bgBrush, borderStroke) = remember(tone, p) {
        val tintAlpha = if (p.isDark) 0.62f else 0.65f
        val borderAlpha = if (p.isDark) 0.30f else 0.26f
        val (brush, borderColor) = when (tone) {
            CardTone.NEUTRAL -> Brush.verticalGradient(
                listOf(p.bgCard, p.bgCardSecondary.copy(alpha = if (p.isDark) 0.45f else 0.58f))
            ) to p.borderLuminous
            CardTone.EMERALD -> Brush.linearGradient(
                listOf(p.greenBg.copy(alpha = tintAlpha), p.bgCard)
            ) to p.emerald.copy(alpha = borderAlpha)
            CardTone.VIOLET -> Brush.linearGradient(
                listOf(p.purpleBg.copy(alpha = tintAlpha), p.bgCard)
            ) to p.violet.copy(alpha = borderAlpha)
            CardTone.SKY -> Brush.linearGradient(
                listOf(p.blueBg.copy(alpha = tintAlpha), p.bgCard)
            ) to p.sky.copy(alpha = borderAlpha)
            CardTone.ROSE -> Brush.linearGradient(
                listOf(p.redBg.copy(alpha = tintAlpha), p.bgCard)
            ) to p.rose.copy(alpha = borderAlpha)
            CardTone.AMBER -> Brush.linearGradient(
                listOf(p.amberBg.copy(alpha = tintAlpha), p.bgCard)
            ) to p.amber.copy(alpha = borderAlpha)
        }
        brush to BorderStroke(1.dp, borderColor)
    }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick)
                else Modifier
            ),
        shape = shape,
        color = Color.Transparent,
        border = borderStroke,
        shadowElevation = if (p.isDark) 0.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .background(bgBrush)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun EntityBadgeIcon(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    size: Dp = 36.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.54f))
    }
}

@Composable
fun TnumText(
    text: String,
    color: Color = FinMngrThemeTokens.palette.textPrimary,
    fontSize: TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        style = FinMngrThemeTokens.tabularNumStyle,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun PillChip(
    label: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(RoundedCornerShape(100.dp)).clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(100.dp),
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MetricKpiCard(
    title: String,
    value: String,
    subtitle: String? = null,
    valueColor: Color = FinMngrThemeTokens.palette.textPrimary,
    tone: CardTone = CardTone.NEUTRAL,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    GlassCard(modifier = modifier, tone = tone, contentPadding = 14.dp, onClick = onClick) {
        Text(
            text = title,
            color = p.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        TnumText(
            text = value,
            color = valueColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = subtitle?.takeIf { it.isNotBlank() } ?: " ",
            color = p.textMuted,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FinMngrSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = p.textMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search", tint = p.textSecondary, modifier = Modifier.size(18.dp)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = p.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.accentCyan,
            unfocusedBorderColor = p.border,
            focusedContainerColor = p.bgCard,
            unfocusedContainerColor = p.bgCard,
            focusedTextColor = p.textPrimary,
            unfocusedTextColor = p.textPrimary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String? = null,
    onPrimaryClick: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    GlassCard(modifier = modifier, contentPadding = 22.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EntityBadgeIcon(icon = icon, tint = p.accentCyan, containerColor = p.greenBg, size = 44.dp)
            Spacer(Modifier.height(10.dp))
            Text(title, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = p.textSecondary, fontSize = 12.sp)
            if (primaryLabel != null && onPrimaryClick != null) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (secondaryLabel != null && onSecondaryClick != null) {
                        OutlinedButton(onClick = onSecondaryClick, shape = RoundedCornerShape(100.dp)) {
                            Text(secondaryLabel, color = p.textPrimary, fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = onPrimaryClick,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text(primaryLabel, color = if (p.isDark) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

data class PickerOption(
    val key: String,
    val label: String,
    val enabled: Boolean = true
)

@Composable
fun SearchablePickerField(
    label: String,
    selectedKey: String,
    options: List<PickerOption>,
    allowCustom: Boolean = false,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    var showPicker by remember { mutableStateOf(false) }
    val displayLabel = options.firstOrNull { it.key.equals(selectedKey, ignoreCase = true) }?.label
        ?: selectedKey.ifBlank { "Select $label" }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { showPicker = true },
        shape = RoundedCornerShape(12.dp),
        color = p.bgCardSecondary,
        border = BorderStroke(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = p.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                Text(
                    displayLabel,
                    color = if (selectedKey.isBlank()) p.textMuted else p.textPrimary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = p.textSecondary)
        }
    }

    if (showPicker) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search, options) {
            val q = search.trim().lowercase()
            if (q.isEmpty()) options else options.filter {
                it.label.lowercase().contains(q) || it.key.lowercase().contains(q)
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
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(0.92f).imePadding()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Select $label", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    FinMngrSearchField(
                        query = search,
                        onQueryChange = { search = it },
                        placeholder = if (allowCustom) "Search or type custom..." else "Search..."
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
                        itemsIndexed(filtered, key = { idx, opt -> "opt_${idx}_${opt.key}" }) { _, opt ->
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
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    opt.label.ifBlank { "(None)" },
                                    color = when {
                                        !opt.enabled -> p.textMuted
                                        isSelected -> p.mint
                                        else -> p.textPrimary
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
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
                    color = if (isDestructive || !p.isDark) Color.White else Color.Black,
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
    var showCalendar by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.5.sp) },
        placeholder = { Text(placeholder, color = p.textMuted, fontSize = 12.sp) },
        singleLine = true,
        enabled = enabled,
        trailingIcon = {
            IconButton(
                onClick = { if (enabled) showCalendar = true },
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Choose $label from calendar",
                    tint = if (enabled) p.accentCyan else p.textMuted
                )
            }
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.accentCyan,
            unfocusedBorderColor = p.border,
            focusedContainerColor = p.bgCardSecondary,
            unfocusedContainerColor = p.bgCardSecondary,
            focusedTextColor = p.textPrimary,
            unfocusedTextColor = p.textPrimary,
            focusedLabelColor = p.accentCyan,
            unfocusedLabelColor = p.textSecondary
        ),
        modifier = modifier.fillMaxWidth()
    )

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
            selectedYearContentColor = if (p.isDark) Color.Black else Color.White,
            selectedYearContainerColor = p.accentCyan,
            dayContentColor = p.textPrimary,
            selectedDayContentColor = if (p.isDark) Color.Black else Color.White,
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
