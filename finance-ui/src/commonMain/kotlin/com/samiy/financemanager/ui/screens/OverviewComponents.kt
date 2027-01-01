@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.samiy.financemanager.ui.screens
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.charts.CyclePaceGaugeRing
import com.samiy.financemanager.ui.charts.CycleSpendSparkline
import com.samiy.financemanager.ui.components.AnimatedInrText
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EmptyStatePanel
import com.samiy.financemanager.ui.components.EntityBadgeIcon
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.GroupedCardContainer
import com.samiy.financemanager.ui.components.GroupedRowDivider
import com.samiy.financemanager.ui.components.MetricKpiCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.SectionEyebrow
import com.samiy.financemanager.ui.components.ShimmerPlaceholderCard
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiReminderItem
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.model.UiUpdateInfo
import com.samiy.financemanager.ui.theme.CategoryBadgeSquircle
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.VectorSparkles
import com.samiy.financemanager.ui.theme.cycleMoodGradient
import com.samiy.financemanager.ui.theme.heroNetWorthGradient
import com.samiy.financemanager.ui.theme.playfulSeriesColors
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import com.samiy.financemanager.ui.theme.resolveCycleMood

@Composable
internal fun RemindersHeaderRow(count: Int) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Coming up · 14 days",
            color = p.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (count == 0) "All clear" else "$count due",
            color = if (count > 0) p.amber else p.mint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
internal fun AllClearBanner() {
    val p = FinMngrThemeTokens.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        if (p.isDark) Color(0xFF0E4438) else Color(0xFFD2F7E9),
                        if (p.isDark) Color(0xFF103B56) else Color(0xFFDAF0FF)
                    )
                )
            )
            .border(0.9.dp, p.mint.copy(alpha = 0.34f), RoundedCornerShape(18.dp))
    ) {
        VectorSparkles(
            color = if (p.isDark) Color(0xFF7BFFCF) else p.emerald,
            modifier = Modifier.align(Alignment.CenterEnd).size(56.dp).padding(end = 6.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(listOf(p.emerald, p.sky))),
                contentAlignment = Alignment.Center
            ) {
                Icon(FinMngrIcons.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("All clear for 14 days!", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("No bills or premiums due soon", color = p.textSecondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun QuickShortcutChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradStart: Color,
    gradEnd: Color,
    onClick: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(p.bgCard)
            .border(0.85.dp, gradStart.copy(alpha = if (p.isDark) 0.34f else 0.24f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
        }
        Text(label, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
internal fun RecentActivityHeaderRow(
    onOpenLedger: () -> Unit,
    onExportCsv: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Recent Activity",
            color = p.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onExportCsv != null) {
                PillChip(
                    label = "Export CSV",
                    textColor = p.textSecondary,
                    containerColor = p.bgCardSecondary,
                    minTouchHeight = 30.dp,
                    onClick = onExportCsv
                )
            }
            PillChip(
                "Open Ledger →",
                textColor = p.accentCyan,
                containerColor = p.accentBg,
                minTouchHeight = 30.dp,
                onClick = onOpenLedger
            )
        }
    }
}

internal fun exportSummaryCsv(
    snapshot: UiDatabaseSnapshot,
    exporter: (defaultFileName: String, headers: List<String>, rows: List<List<String>>) -> Unit
) {
    val cyc = snapshot.currentCycle
    val headers = listOf("Group", "Name", "Primary", "Secondary", "Status")
    val rows = buildList {
        add(listOf("Overview", "Estimated Net Worth", snapshot.estimatedNetWorth.toString(), snapshot.totalBankBalance.toString(), cyc.cycleName))
        add(listOf("Overview", "Cycle Spend vs Budget", cyc.totalSpend.toString(), cyc.budget.toString(), "${cyc.daysLeft}d left"))
        snapshot.accounts.forEach { acc ->
            add(listOf("Bank Account", acc.name, acc.currentBalance.toString(), "", ""))
        }
        snapshot.loans.forEach { ln ->
            add(listOf("Loan / Pool", ln.name, ln.outstanding.toString(), if (ln.isDebt) "Debt" else "Receivable", ""))
        }
        snapshot.creditCards.forEach { card ->
            add(listOf("Credit Card", card.cardName, (card.billedAmount + card.unbilledAmount).toString(), card.billedAmount.toString(), card.dueDate))
        }
        snapshot.holdings.forEach { h ->
            add(listOf("Holding", h.schemeName, h.currentValue.toString(), h.investedValue.toString(), h.schemeCode))
        }
    }
    exporter("finmngr-summary.csv", headers, rows)
}

@Composable
internal fun RecentTxRow(tx: UiTransaction, privacyMasked: Boolean, onClick: () -> Unit) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    val visual = resolveCategoryVisual(tx.subCategory, tx.type, tx.isBalancingOut, amt, p)
    val amtColor = when {
        tx.isBalancingOut -> p.sky
        amt > 0 -> p.mint
        else -> p.rose
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadgeSquircle(visual = visual, size = 36.dp, cornerRadius = 11.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                tx.subCategory.ifBlank { tx.type },
                color = p.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${tx.formattedDate} • ${tx.displaySource}" +
                    tx.displayDestination.takeIf { it.isNotBlank() }?.let { " → $it" }.orEmpty() +
                    if (tx.description.isNotBlank()) " • ${tx.description}" else "",
                color = p.textMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        TnumText(
            text = (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
            color = amtColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

internal data class BentoTileSpec(
    val label: String,
    val value: String,
    val sub: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color,
    val bg: Color,
    val onClick: () -> Unit
)

@Composable
internal fun BentoWellTile(
    spec: BentoTileSpec,
    modifier: Modifier = Modifier,
    onHeroGradient: Boolean = false
) {
    val p = FinMngrThemeTokens.palette
    val tileShape = RoundedCornerShape(16.dp)
    val bgColor = if (onHeroGradient) Color.White.copy(alpha = 0.14f) else spec.bg.copy(alpha = if (p.isDark) 0.42f else 0.72f)
    val borderColor = if (onHeroGradient) Color.White.copy(alpha = 0.20f) else spec.accent.copy(alpha = if (p.isDark) 0.24f else 0.18f)
    val iconBg = if (onHeroGradient) Color.White.copy(alpha = 0.20f) else spec.accent.copy(alpha = if (p.isDark) 0.22f else 0.16f)
    val labelCol = if (onHeroGradient) Color.White.copy(alpha = 0.85f) else p.textSecondary
    val valCol = if (onHeroGradient) Color.White else p.textPrimary
    val subCol = if (onHeroGradient) Color.White.copy(alpha = 0.70f) else p.textMuted
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(bgColor)
            .border(0.75.dp, borderColor, tileShape)
            .clickable(onClick = spec.onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(spec.icon, contentDescription = null, tint = spec.accent, modifier = Modifier.size(13.5.dp))
            }
            Text(
                text = spec.label,
                color = labelCol,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(7.dp))
        TnumText(spec.value, color = valCol, fontSize = 17.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(1.dp))
        Text(
            text = spec.sub,
            color = subCol,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal data class KpiSpec(
    val title: String,
    val value: String,
    val sub: String,
    val color: Color,
    val tone: CardTone,
    val onClick: () -> Unit
)

@Composable
internal fun ReminderRowItem(
    item: UiReminderItem,
    privacyMasked: Boolean,
    onPayCard: (UiCreditCard) -> Unit,
    onMarkPolicyPaid: (UiInsurance) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val icon = if (item.kind == "CARD") FinMngrIcons.CreditCard else FinMngrIcons.Shield
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EntityBadgeIcon(icon = icon, tint = p.amber, containerColor = p.amberBg, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, color = p.amber, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TnumText(
                text = FinMngrFormat.formatInr(item.amount, privacyMasked, 0),
                color = p.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.width(82.dp)
            )
            if (item.cardRef != null) {
                PillChip(
                    label = "Mark Paid",
                    textColor = p.accentCyan,
                    containerColor = p.accentBg,
                    minTouchHeight = 30.dp,
                    modifier = Modifier.width(96.dp)
                ) {
                    onPayCard(item.cardRef)
                }
            } else if (item.policyRef != null) {
                PillChip(
                    label = "Pay +1 Yr",
                    textColor = p.accentCyan,
                    containerColor = p.accentBg,
                    minTouchHeight = 30.dp,
                    modifier = Modifier.width(96.dp)
                ) {
                    onMarkPolicyPaid(item.policyRef)
                }
            }
        }
    }
}
