package com.samiy.financemanager.ui.screens
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import com.samiy.financemanager.ui.components.GroupedRowDivider
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.ShimmerPlaceholderCard
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.highlightSearchMatch
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiSnapshotBuilder
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.CategoryBadgeSquircle
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

@Composable
internal fun TransactionLedgerRow(
    tx: UiTransaction,
    privacyMasked: Boolean,
    highlighted: Boolean,
    compactActions: Boolean = false,
    selectionMode: Boolean = false,
    selectedForBatch: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    searchQuery: String = "",
    onToggleSelect: () -> Unit = {},
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    val visual = resolveCategoryVisual(tx.subCategory, tx.type, tx.isBalancingOut, amt, p)
    val amtColor = when {
        tx.isBalancingOut -> p.sky
        amt > 0 -> p.mint
        tx.isExpense -> p.rose
        else -> p.textSecondary
    }
    val rowBg = if (highlighted) p.bgCardSecondary else p.bgCard
    val rowHoverSource = remember { MutableInteractionSource() }
    val rowHovered by rowHoverSource.collectIsHoveredAsState()
    val actionsAlpha = if (highlighted || rowHovered) 1f else 0.36f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rowBg)
            .hoverable(rowHoverSource)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
            CategoryBadgeSquircle(visual = visual, size = 36.dp, cornerRadius = 11.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                val hlBg = p.accentCyan.copy(alpha = 0.24f)
                val titleStr = tx.subCategory.ifBlank { tx.type }
                val subStr = tx.displaySource +
                    tx.displayDestination.takeIf { it.isNotBlank() }?.let { " → $it" }.orEmpty() +
                    if (tx.description.isNotBlank()) " · ${tx.description}" else ""
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        highlightSearchMatch(titleStr, searchQuery, hlBg, p.accentCyan),
                        color = p.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.syncState == "DIRTY") {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = p.amberBg
                        ) {
                            Text(
                                text = "Pending",
                                color = p.amber,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    highlightSearchMatch(subStr, searchQuery, hlBg, p.accentCyan),
                    color = p.textMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TnumText(
                    text = (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                    color = amtColor,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = if (compactActions) null else androidx.compose.ui.text.style.TextAlign.End,
                    modifier = if (compactActions) Modifier else Modifier.width(104.dp)
                )
                if (!compactActions) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.alpha(actionsAlpha)
                    ) {
                        if (onDuplicate != null) {
                            IconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))) {
                                Icon(FinMngrIcons.Repeat, "Repeat", tint = p.textMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))) {
                            Icon(FinMngrIcons.Edit, "Edit", tint = p.textMuted, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))) {
                            Icon(FinMngrIcons.DeleteOutline, "Delete", tint = p.textMuted, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
        if (shape.bottomEnd != androidx.compose.foundation.shape.CornerSize(16.dp)) {
            GroupedRowDivider(startInset = 60.dp, endInset = 14.dp)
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
    val visual = resolveCategoryVisual(tx.subCategory, tx.type, tx.isBalancingOut, amt, p)
    val amtColor = when {
        tx.isBalancingOut -> p.sky
        amt > 0 -> p.mint
        tx.isExpense -> p.rose
        else -> p.textSecondary
    }
    GlassCard(tone = CardTone.NEUTRAL, contentPadding = 0.dp, cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
        val hdrBrush = androidx.compose.ui.graphics.Brush.linearGradient(
            listOf(visual.tint.copy(alpha = 0.92f), amtColor.copy(alpha = 0.78f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(hdrBrush)
        ) {
            DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.75f)
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(visual.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Transaction Receipt",
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            tx.subCategory.ifBlank { tx.type },
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PillChip(
                        label = if (tx.syncState == "DIRTY") "Pending" else "Synced",
                        textColor = Color.White,
                        containerColor = Color.White.copy(alpha = 0.22f),
                        borderColor = Color.White.copy(alpha = 0.30f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                TnumText(
                    (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (tx.displayDestination.isNotBlank()) p.blueBg.copy(alpha = if (p.isDark) 0.55f else 0.82f) else p.bgCardSecondary)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EntityMonogramBadge(name = tx.displaySource, size = 24.dp, cornerRadius = 7.dp)
            Text(tx.displaySource, color = p.textPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (tx.displayDestination.isNotBlank()) {
                Icon(FinMngrIcons.SwapHoriz, contentDescription = null, tint = p.sky, modifier = Modifier.size(15.dp))
                EntityMonogramBadge(name = tx.displayDestination, size = 24.dp, cornerRadius = 7.dp)
                Text(tx.displayDestination, color = p.sky, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(12.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
            drawLine(
                color = p.borderLuminous,
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        }
        Spacer(Modifier.height(8.dp))
        InspectorLine("Date", "${tx.formattedDate} (${tx.cycleLabel})")
        InspectorLine("Type", if (tx.isBalancingOut) "${tx.type} (Balance adjustment)" else tx.type)
        if (tx.displayDestination.isNotBlank()) {
            InspectorLine("Destination Type", "Transfer / Excluded from budget")
            InspectorLine("Destination Amount", FinMngrFormat.formatInr(-amt, privacyMasked))
        }
        InspectorLine("Balance after entry", FinMngrFormat.formatInr(tx.remainder, privacyMasked))
        if (tx.taggedCreditCard.isNotBlank()) {
            InspectorLine("Card Impact", "${tx.taggedCreditCard} (${if (tx.isEffectingUnbilled) "Unbilled" else "Billed"})")
        }
        if (tx.destinationTaggedCreditCard.isNotBlank()) {
            InspectorLine(
                "Destination Card Impact",
                "${tx.destinationTaggedCreditCard} (${if (tx.destinationIsEffectingUnbilled) "Unbilled" else "Billed"})"
            )
        }
        if (tx.description.isNotBlank()) {
            InspectorLine("Notes", tx.description)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(100.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                modifier = Modifier.weight(1f).height(40.dp)
            ) {
                Icon(FinMngrIcons.Edit, null, tint = p.onColor(p.accentCyan), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Edit", color = p.onColor(p.accentCyan), fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
            }
            if (onDuplicate != null) {
                Button(
                    onClick = onDuplicate,
                    shape = RoundedCornerShape(100.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.bgCardSecondary),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(FinMngrIcons.Repeat, null, tint = p.textPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Repeat", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, maxLines = 1)
                }
            }
            Button(
                onClick = onDelete,
                shape = RoundedCornerShape(100.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.redBg),
                modifier = Modifier.weight(1f).height(40.dp)
            ) {
                Icon(FinMngrIcons.DeleteOutline, null, tint = p.rose, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Delete", color = p.rose, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, maxLines = 1)
            }
        }
        }
    }
}

@Composable
private fun InspectorLine(label: String, value: String) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = p.textMuted, fontSize = 12.sp)
        Text(
            value,
            color = p.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
