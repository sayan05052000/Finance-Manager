package com.samiy.financemanager.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EmptyStatePanel
import com.samiy.financemanager.ui.components.EntityBadgeIcon
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.ShimmerPlaceholderCard
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiSnapshotBuilder
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

@Composable
internal fun TransactionLedgerRow(
    tx: UiTransaction,
    privacyMasked: Boolean,
    highlighted: Boolean,
    selectionMode: Boolean = false,
    selectedForBatch: Boolean = false,
    onToggleSelect: () -> Unit = {},
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    val (amtColor, badgeBg, icon) = when {
        tx.isBalancingOut -> Triple(p.sky, p.blueBg, Icons.Rounded.SwapHoriz)
        amt > 0 -> Triple(p.mint, p.greenBg, Icons.Rounded.ArrowDownward)
        tx.isExpense -> Triple(p.rose, p.redBg, Icons.Rounded.ArrowUpward)
        else -> Triple(p.textSecondary, p.bgPill, Icons.Rounded.SwapHoriz)
    }
    GlassCard(
        modifier = modifier,
        tone = if (highlighted) CardTone.SKY else CardTone.NEUTRAL,
        contentPadding = 12.dp,
        onClick = onClick
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) {
                Checkbox(
                    checked = selectedForBatch,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = p.accentCyan,
                        uncheckedColor = p.textMuted,
                        checkmarkColor = p.onAccent
                    )
                )
                Spacer(Modifier.width(4.dp))
            }
            EntityBadgeIcon(icon = icon, tint = amtColor, containerColor = badgeBg, size = 34.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        tx.subCategory.ifBlank { tx.type },
                        color = p.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.syncState == "DIRTY") {
                        PillChip("Pending", p.amber, p.amberBg)
                    }
                }
                Text(
                    "${tx.formattedDate} • ${tx.displaySource}" +
                        tx.displayDestination.takeIf { it.isNotBlank() }?.let { " → $it" }.orEmpty(),
                    color = p.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tx.description.isNotBlank()) {
                    Text(tx.description, color = p.textMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                TnumText(
                    text = (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                    color = amtColor,
                    fontSize = 13.5.sp
                )
                Row {
                    if (onDuplicate != null) {
                        IconButton(onClick = onDuplicate, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))) {
                            Icon(Icons.Rounded.Repeat, "Repeat", tint = p.accentCyan, modifier = Modifier.size(17.dp))
                        }
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))) {
                        Icon(Icons.Rounded.Edit, "Edit", tint = p.sky, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = p.rose, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun LedgerInspectorPane(
    tx: UiTransaction,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    GlassCard(tone = CardTone.VIOLET, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
        Text("Transaction Inspector", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        TnumText(
            (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
            color = if (amt >= 0) p.mint else p.rose,
            fontSize = 22.sp
        )
        Spacer(Modifier.height(14.dp))
        InspectorLine("Date", "${tx.formattedDate} (${tx.cycleLabel})")
        InspectorLine("Type", if (tx.isBalancingOut) "${tx.type} (Balancing Out)" else tx.type)
        InspectorLine("Source", tx.displaySource)
        if (tx.displayDestination.isNotBlank()) {
            InspectorLine("Destination", tx.displayDestination)
            InspectorLine("Destination Type", "Do not Consider")
            InspectorLine("Destination Amount", FinMngrFormat.formatInr(-amt, privacyMasked))
        }
        InspectorLine("Running Balance", FinMngrFormat.formatInr(tx.remainder, privacyMasked))
        if (tx.taggedCreditCard.isNotBlank()) {
            InspectorLine("Credit Card Offset", "${tx.taggedCreditCard} (${if (tx.isEffectingUnbilled) "Unbilled" else "Billed"})")
        }
        if (tx.destinationTaggedCreditCard.isNotBlank()) {
            InspectorLine(
                "Destination Card Offset",
                "${tx.destinationTaggedCreditCard} (${if (tx.destinationIsEffectingUnbilled) "Unbilled" else "Billed"})"
            )
        }
        if (tx.description.isNotBlank()) {
            InspectorLine("Notes", tx.description)
        }
        InspectorLine("Row / Sync", "#${tx.id} • ${tx.syncState}")
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.sky),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Edit, null, tint = p.onColor(p.sky))
                Spacer(Modifier.width(4.dp))
                Text("Edit", color = p.onColor(p.sky), fontWeight = FontWeight.Bold)
            }
            if (onDuplicate != null) {
                OutlinedButton(
                    onClick = onDuplicate,
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, p.accentCyan)
                ) {
                    Icon(Icons.Rounded.Repeat, null, tint = p.accentCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Repeat", color = p.accentCyan, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(100.dp),
                border = BorderStroke(1.dp, p.rose),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.DeleteOutline, null, tint = p.rose)
                Spacer(Modifier.width(4.dp))
                Text("Delete", color = p.rose, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InspectorLine(label: String, value: String) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = p.textMuted, fontSize = 12.sp)
        Text(value, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
    }
}
