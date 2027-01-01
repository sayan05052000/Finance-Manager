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
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import com.samiy.financemanager.ui.theme.resolveCycleMood

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverviewScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    isSyncing: Boolean,
    allowVitalTableManagement: Boolean = false,
    sheetSyncEnabled: Boolean = true,
    driveSyncEnabled: Boolean = false,
    bottomPadding: Dp = 24.dp,
    onNavigateTab: (FinMngrTab) -> Unit,
    onOpenAddTx: () -> Unit,
    onOpenAddMf: () -> Unit,
    onOpenSipTracer: () -> Unit,
    onOpenCards: () -> Unit = { onNavigateTab(FinMngrTab.ACCOUNTS) },
    onOpenBanks: () -> Unit = { onNavigateTab(FinMngrTab.ACCOUNTS) },
    onOpenLoans: () -> Unit = { onNavigateTab(FinMngrTab.ACCOUNTS) },
    onOpenCategories: () -> Unit = {},
    onOpenAddAccount: () -> Unit = {},
    onOpenAddLoan: () -> Unit = {},
    onEditBudget: () -> Unit = {},
    onOpenAccountSettings: () -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onStartTour: () -> Unit = {},
    availableUpdate: UiUpdateInfo? = null,
    updateProgress: Int? = null,
    updateStatusMessage: String? = null,
    updateError: String? = null,
    onInstallUpdate: (UiUpdateInfo) -> Unit = {},
    onDismissUpdate: (String) -> Unit = {},
    onOpenUpdateFallbackUrl: (String) -> Unit = {},
    onInspectTx: (UiTransaction) -> Unit = { onNavigateTab(FinMngrTab.LEDGER) },
    onQuickLogTemplate: ((UiTransaction) -> Unit)? = null,
    onPayCard: (UiCreditCard) -> Unit,
    onMarkPolicyPaid: (UiInsurance) -> Unit,
    onExportSummaryCsv: ((defaultFileName: String, headers: List<String>, rows: List<List<String>>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val cyc = snapshot.currentCycle
    val listState = rememberLazyListState()
    val recent = remember(snapshot.transactions) { snapshot.transactions.take(7) }
    val quickHabits = remember(snapshot.transactions) {
        snapshot.transactions
            .filter { !it.isBalancingOut && it.isExpense && it.subCategory.isNotBlank() && it.effectiveAmount < 0.0 }
            .groupBy { "${it.subCategory.trim().lowercase()}|${it.displaySource.trim().lowercase()}" }
            .values
            .filter { it.size >= 2 || snapshot.transactions.size <= 12 }
            .sortedByDescending { it.size * 1000L + it.first().epochDay }
            .take(4)
            .map { group -> group.first() }
    }
    val moneyStory = remember(snapshot.expenseTracker, snapshot.reminders, cyc.remainder, cyc.budget, privacyMasked) {
        val topCat = snapshot.expenseTracker.filter { it.currentMonthCost > 0.01 }.maxByOrNull { it.currentMonthCost }
        val dueSoon = snapshot.reminders
        when {
            dueSoon.isNotEmpty() -> {
                val sum = dueSoon.sumOf { it.amount }
                Triple(
                    "${dueSoon.size} ${if (dueSoon.size == 1) "bill" else "bills"} coming up (${FinMngrFormat.formatCompactInr(sum, privacyMasked)}) — review before due date.",
                    FinMngrIcons.EventAvailable,
                    FinMngrTab.ACCOUNTS
                )
            }
            topCat != null && topCat.previousMonthCost > 0.01 -> {
                val diff = topCat.currentMonthCost - topCat.previousMonthCost
                val msg = if (diff <= -1.0) {
                    "Top spend is ${topCat.subCategory} (${FinMngrFormat.formatCompactInr(topCat.currentMonthCost, privacyMasked)}) — ${FinMngrFormat.formatCompactInr(-diff, privacyMasked)} less than last cycle!"
                } else {
                    "Top spend is ${topCat.subCategory} (${FinMngrFormat.formatCompactInr(topCat.currentMonthCost, privacyMasked)}) — ${FinMngrFormat.formatCompactInr(diff, privacyMasked)} more than last cycle."
                }
                Triple(msg, FinMngrIcons.Lightbulb, FinMngrTab.CYCLE)
            }
            topCat != null -> Triple(
                "Top spend this cycle is ${topCat.subCategory} (${FinMngrFormat.formatCompactInr(topCat.currentMonthCost, privacyMasked)}).",
                FinMngrIcons.Lightbulb,
                FinMngrTab.CYCLE
            )
            cyc.budget > 0.0 && cyc.remainder >= 0.0 -> Triple(
                "All bills clear for 14 days and you're within budget — nicely managed!",
                FinMngrIcons.CheckCircle,
                FinMngrTab.CYCLE
            )
            else -> null
        }
    }
    val cycleIncome = remember(snapshot.transactions, cyc.cycleYear, cyc.cycleMonthNumber) {
        snapshot.transactions
            .filter {
                it.cycleYear == cyc.cycleYear &&
                    it.cycleMonth == cyc.cycleMonthNumber &&
                    it.type.equals("Income", true) &&
                    it.credit > 0.0
            }
            .sumOf { it.credit }
    }
    val isInitialLoading = isSyncing && snapshot.transactions.isEmpty() && snapshot.accounts.isEmpty() && snapshot.holdings.isEmpty()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        val isTwoCol = maxWidth >= 900.dp

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isTwoCol) 24.dp else 16.dp,
                top = if (isTwoCol) 20.dp else 16.dp,
                end = if (isTwoCol) 24.dp else 16.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(if (isTwoCol) 16.dp else 12.dp)
        ) {
            if (availableUpdate != null) {
                item("app_update", contentType = "update") {
                    val isDownloading = updateProgress != null
                    GlassCard(tone = CardTone.EMERALD, contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Update Ready — v${availableUpdate.latestVersion}",
                                color = p.mint,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f)
                            )
                            PillChip(
                                label = if (isDownloading) "Downloading" else "New",
                                textColor = p.onAccent,
                                containerColor = p.accentCyan
                            )
                        }
                        if (availableUpdate.releaseNotes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(availableUpdate.releaseNotes, color = p.textSecondary, fontSize = 12.sp)
                        }
                        if (isDownloading) {
                            Spacer(Modifier.height(8.dp))
                            val frac = if (updateProgress in 0..100) updateProgress / 100f else 0.35f
                            AnimatedLinearProgressBar(
                                progress = frac,
                                color = p.accentCyan,
                                trackColor = p.bgPill,
                                modifier = Modifier.fillMaxWidth().height(5.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                updateStatusMessage?.takeIf { it.isNotBlank() }
                                    ?: if (updateProgress in 0..100) "Downloading update… $updateProgress%" else "Downloading update…",
                                color = p.mint,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (!updateStatusMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(updateStatusMessage, color = p.mint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (!updateError.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(updateError, color = p.rose, fontSize = 11.5.sp)
                        }
                        if (availableUpdate.isWindows) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Note: If Windows asks 'Windows protected your PC', click More info → Run anyway.",
                                color = p.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                enabled = !isDownloading,
                                onClick = { onInstallUpdate(availableUpdate) },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                            ) {
                                Text(
                                    if (isDownloading) "Downloading…" else "Update Now",
                                    color = p.onAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (!updateError.isNullOrBlank() && availableUpdate.fallbackUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onOpenUpdateFallbackUrl(availableUpdate.fallbackUrl) },
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Text("Open Download Page", color = p.sky, fontSize = 12.sp)
                                }
                            }
                            if (!isDownloading) {
                                OutlinedButton(
                                    onClick = { onDismissUpdate(availableUpdate.latestVersion) },
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Text("Not Now", color = p.textMuted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            item("hero", contentType = "hero") {
                val heroShape = RoundedCornerShape(26.dp)
                val primaryGlow = p.accentCyan.copy(alpha = if (p.isDark) 0.28f else 0.18f)
                val secondaryGlow = p.violet.copy(alpha = if (p.isDark) 0.20f else 0.12f)
                val skyGlow = p.sky.copy(alpha = if (p.isDark) 0.14f else 0.09f)
                val heroRim = Brush.verticalGradient(
                    listOf(
                        p.accentCyan.copy(alpha = if (p.isDark) 0.42f else 0.28f),
                        p.border.copy(alpha = if (p.isDark) 0.45f else 0.8f)
                    )
                )
                val spendFrac = if (cyc.budget > 0) (cyc.totalSpend / cyc.budget).toFloat().coerceIn(0f, 1f) else 0f
                val totalCycleDays = remember(cyc.cycleStart, cyc.cycleEnd) {
                    val s = com.samiy.financemanager.core.FinanceCoreMath.parseFlexibleDate(cyc.cycleStart)
                    val e = com.samiy.financemanager.core.FinanceCoreMath.parseFlexibleDate(cyc.cycleEnd)
                    if (s != null && e != null && !e.isBefore(s)) {
                        (java.time.temporal.ChronoUnit.DAYS.between(s, e) + 1).toInt().coerceIn(28, 31)
                    } else 30
                }
                val elapsedFrac = ((totalCycleDays - cyc.daysLeft.coerceIn(0, totalCycleDays)).toFloat() / totalCycleDays.toFloat()).coerceIn(0f, 1f)
                val cycleMood = resolveCycleMood(
                    hasBudget = cyc.budget > 0.0,
                    isOverBudget = cyc.remainder < 0,
                    spendFrac = spendFrac,
                    elapsedFrac = elapsedFrac,
                    p = p
                )
                val grossCc = snapshot.totalCardBilled + snapshot.totalCardUnbilled
                val ccSub = if (grossCc > 0.0 || snapshot.creditCardPaymentBalance > 0.0) {
                    "Paid ${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)}"
                } else {
                    "${snapshot.creditCards.size} ${if (snapshot.creditCards.size == 1) "card" else "cards"}"
                }

                val wealthCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Column(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(p.bgCard)
                            .drawWithCache {
                                val topRight = Brush.radialGradient(
                                    colors = listOf(primaryGlow, Color.Transparent),
                                    center = Offset(size.width * 0.90f, size.height * 0.06f),
                                    radius = (size.width * 0.78f).coerceAtLeast(1f)
                                )
                                val botLeft = Brush.radialGradient(
                                    colors = listOf(secondaryGlow, Color.Transparent),
                                    center = Offset(size.width * 0.06f, size.height * 0.92f),
                                    radius = (size.width * 0.62f).coerceAtLeast(1f)
                                )
                                val midSky = Brush.radialGradient(
                                    colors = listOf(skyGlow, Color.Transparent),
                                    center = Offset(size.width * 0.52f, size.height * 0.25f),
                                    radius = (size.width * 0.55f).coerceAtLeast(1f)
                                )
                                onDrawBehind {
                                    drawRect(topRight)
                                    drawRect(botLeft)
                                    drawRect(midSky)
                                }
                            }
                            .border(BorderStroke(1.dp, heroRim), heroShape)
                            .padding(22.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            val greeting = remember {
                                val hour = java.time.LocalTime.now().hour
                                when {
                                    hour < 12 -> "Good morning"
                                    hour < 17 -> "Good afternoon"
                                    else -> "Good evening"
                                }
                            }
                            if (isTwoCol) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "$greeting · Net worth",
                                            color = p.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        AnimatedInrText(
                                            amount = snapshot.estimatedNetWorth,
                                            privacyMasked = privacyMasked,
                                            color = p.textPrimary,
                                            fontSize = 40.sp,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1.3).sp)
                                        )
                                    }
                                    if (cycleIncome > 0.01) {
                                        PillChip(
                                            label = "+${FinMngrFormat.formatCompactInr(cycleIncome, privacyMasked)} this cycle",
                                            textColor = p.mint,
                                            containerColor = p.greenBg,
                                            onClick = { onNavigateTab(FinMngrTab.LEDGER) }
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "$greeting · Net worth",
                                        color = p.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (cycleIncome > 0.01) {
                                        Spacer(Modifier.width(8.dp))
                                        PillChip(
                                            label = "+${FinMngrFormat.formatCompactInr(cycleIncome, privacyMasked)} in",
                                            textColor = p.mint,
                                            containerColor = p.greenBg,
                                            onClick = { onNavigateTab(FinMngrTab.LEDGER) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                AnimatedInrText(
                                    amount = snapshot.estimatedNetWorth,
                                    privacyMasked = privacyMasked,
                                    color = p.textPrimary,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.displaySmall.copy(letterSpacing = (-1.1).sp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${cyc.cycleName.ifBlank { cyc.cycleMonth }} · ${cyc.cycleStart} – ${cyc.cycleEnd}",
                                color = p.textMuted,
                                fontSize = 12.sp
                            )
                            if (!privacyMasked) {
                                Spacer(Modifier.height(14.dp))
                                CycleSpendSparkline(
                                    transactions = snapshot.transactions,
                                    currentCycle = cyc,
                                    lineColor = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                                    modifier = Modifier.fillMaxWidth().height(if (isTwoCol) 54.dp else 40.dp)
                                )
                            }
                            val totalAssets = (snapshot.totalBankBalance.coerceAtLeast(0.0)) +
                                (if (sheetSyncEnabled) snapshot.totalHoldingsCurrent.coerceAtLeast(0.0) else 0.0)
                            val totalLiab = snapshot.creditCardDueAmount.coerceAtLeast(0.0) + snapshot.totalLoanDebt.coerceAtLeast(0.0)
                            val grossTotal = totalAssets + totalLiab
                            if (grossTotal > 0.01) {
                                val assetFrac = (totalAssets / grossTotal).toFloat().coerceIn(0.04f, 0.96f)
                                Spacer(Modifier.height(12.dp))
                                val assetPct = ((totalAssets / grossTotal) * 100.0).toInt().coerceIn(0, 100)
                                val liabPct = 100 - assetPct
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TnumText(
                                        "Assets ${FinMngrFormat.formatCompactInr(totalAssets, privacyMasked)} ($assetPct%)",
                                        color = p.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    TnumText(
                                        "Owed ${FinMngrFormat.formatCompactInr(totalLiab, privacyMasked)} ($liabPct%)",
                                        color = if (totalLiab > 0.01) p.rose else p.textMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(7.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(p.bgPill),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(assetFrac)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(Brush.horizontalGradient(listOf(p.accentCyan, p.sky)))
                                    )
                                    if (totalLiab > 0.01) {
                                        val liabFrac = (1f - assetFrac).coerceAtLeast(0.05f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(liabFrac)
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(Brush.horizontalGradient(listOf(p.amber, p.rose)))
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(0.75.dp).background(p.border))
                        Spacer(Modifier.height(14.dp))
                        val tiles = buildList {
                            add(BentoTileSpec("Cash", FinMngrFormat.formatCompactInr(snapshot.totalBankBalance, privacyMasked), "${snapshot.accounts.size} ${if (snapshot.accounts.size == 1) "bank" else "banks"}", FinMngrIcons.AccountBalance, p.mint, p.greenBg, onOpenBanks))
                            if (sheetSyncEnabled) {
                                val todaySign = if (snapshot.totalHoldingsOneDayChange >= 0) "+" else ""
                                add(BentoTileSpec("Holdings", FinMngrFormat.formatCompactInr(snapshot.totalHoldingsCurrent, privacyMasked), "$todaySign${FinMngrFormat.formatCompactInr(snapshot.totalHoldingsOneDayChange, privacyMasked)} today", FinMngrIcons.ShowChart, p.violet, p.purpleBg) { onNavigateTab(FinMngrTab.HOLDINGS) })
                            }
                            add(BentoTileSpec("Card Due", FinMngrFormat.formatCompactInr(snapshot.creditCardDueAmount, privacyMasked), ccSub, FinMngrIcons.CreditCard, p.amber, p.amberBg, onOpenCards))
                            add(BentoTileSpec("Loans", FinMngrFormat.formatCompactInr(snapshot.totalLoanDebt, privacyMasked), "${snapshot.loans.size} ${if (snapshot.loans.size == 1) "entry" else "entries"}", FinMngrIcons.SwapHoriz, p.rose, p.redBg, onOpenLoans))
                        }
                        if (isTwoCol) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                tiles.forEach { t ->
                                    BentoWellTile(t, Modifier.weight(1f).fillMaxHeight())
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tiles.take(2).forEach { t ->
                                        BentoWellTile(t, Modifier.weight(1f).fillMaxHeight())
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tiles.drop(2).forEach { t ->
                                        BentoWellTile(t, Modifier.weight(1f).fillMaxHeight())
                                    }
                                }
                            }
                        }
                    }
                }

                val cycleGlow = cycleMood.color.copy(alpha = if (p.isDark) 0.22f else 0.14f)
                val cycleGlow2 = p.amber.copy(alpha = if (p.isDark) 0.09f else 0.06f)
                val cycleCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Column(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(p.bgCard)
                            .drawWithCache {
                                val glow = Brush.radialGradient(
                                    colors = listOf(cycleGlow, Color.Transparent),
                                    center = Offset(size.width * 0.88f, size.height * 0.12f),
                                    radius = (size.width * 0.82f).coerceAtLeast(1f)
                                )
                                val warmBottom = Brush.radialGradient(
                                    colors = listOf(cycleGlow2, Color.Transparent),
                                    center = Offset(size.width * 0.14f, size.height * 0.90f),
                                    radius = (size.width * 0.60f).coerceAtLeast(1f)
                                )
                                onDrawBehind {
                                    drawRect(glow)
                                    drawRect(warmBottom)
                                }
                            }
                            .border(
                                BorderStroke(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            cycleMood.color.copy(alpha = if (p.isDark) 0.46f else 0.34f),
                                            cycleMood.color.copy(alpha = if (p.isDark) 0.14f else 0.12f)
                                        )
                                    )
                                ),
                                heroShape
                            )
                            .clickable { onNavigateTab(FinMngrTab.CYCLE) }
                            .padding(22.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(cycleMood.icon, null, tint = cycleMood.color, modifier = Modifier.size(15.dp))
                                Text(
                                    "Cycle pulse",
                                    color = p.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            PillChip(
                                label = if (isSyncing) "Syncing…" else cycleMood.pillLabel,
                                textColor = cycleMood.color,
                                containerColor = cycleMood.bg,
                                dotColor = cycleMood.color
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CyclePaceGaugeRing(
                                spendFrac = spendFrac,
                                elapsedFrac = elapsedFrac,
                                isOverBudget = cyc.remainder < 0,
                                modifier = Modifier.size(if (isTwoCol) 104.dp else 78.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    if (cyc.remainder >= 0) "Left to spend" else "Over budget",
                                    color = p.textMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                AnimatedInrText(
                                    amount = kotlin.math.abs(cyc.remainder),
                                    privacyMasked = privacyMasked,
                                    color = p.textPrimary,
                                    fontSize = if (isTwoCol) 26.sp else 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    decimals = 0
                                )
                                Text(
                                    if (cyc.budget <= 0.0) "No budget set"
                                    else "Spent ${FinMngrFormat.formatCompactInr(cyc.totalSpend, privacyMasked)} of ${FinMngrFormat.formatCompactInr(cyc.budget, privacyMasked)}",
                                    color = p.textSecondary,
                                    fontSize = 11.5.sp
                                )
                                if (cyc.budget > 0.0) {
                                    val elapsedDay = (totalCycleDays - cyc.daysLeft).coerceIn(1, totalCycleDays)
                                    Spacer(Modifier.height(2.dp))
                                    AnimatedLinearProgressBar(
                                        progress = spendFrac,
                                        color = cycleMood.color,
                                        trackColor = p.bgPill,
                                        paceMarkerFrac = elapsedFrac,
                                        modifier = Modifier.fillMaxWidth().height(6.dp)
                                    )
                                    Text(
                                        "Day $elapsedDay of $totalCycleDays · ${(elapsedFrac * 100f).toInt()}% elapsed",
                                        color = p.textMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            if (cyc.canSpendPerDay >= 0) p.accentBg else p.redBg,
                                            if (cyc.canSpendPerDay >= 0) p.blueBg else p.amberBg
                                        )
                                    )
                                )
                                .border(
                                    0.75.dp,
                                    (if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose).copy(alpha = 0.28f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Safe to spend today", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                Text("${cyc.daysLeft} days left in cycle", color = p.textMuted, fontSize = 10.sp)
                            }
                            TnumText(
                                "${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 0)}/day",
                                color = if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isTwoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        wealthCard(Modifier.weight(1.55f).fillMaxHeight())
                        cycleCard(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        wealthCard(Modifier)
                        cycleCard(Modifier)
                    }
                }
            }

            item("quick_actions", contentType = "actions") {
                val subCount = snapshot.categories.sumOf { it.subCategories.size }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isWide) {
                        QuickShortcutChip(
                            label = "Add Entry",
                            icon = FinMngrIcons.Add,
                            accent = p.accentCyan,
                            bg = p.accentBg,
                            onClick = onOpenAddTx
                        )
                    }
                    if (sheetSyncEnabled) {
                        QuickShortcutChip(
                            label = "MF Trade",
                            icon = FinMngrIcons.ShowChart,
                            accent = p.sky,
                            bg = p.blueBg,
                            onClick = onOpenAddMf
                        )
                    }
                    QuickShortcutChip(
                        label = "SIPs · ${snapshot.sips.size}",
                        icon = FinMngrIcons.Repeat,
                        accent = p.amber,
                        bg = p.amberBg,
                        onClick = onOpenSipTracer
                    )
                    QuickShortcutChip(
                        label = "Categories · $subCount",
                        icon = FinMngrIcons.Category,
                        accent = p.violet,
                        bg = p.purpleBg,
                        onClick = onOpenCategories
                    )
                    QuickShortcutChip(
                        label = "Banks · ${snapshot.accounts.size}",
                        icon = FinMngrIcons.AccountBalance,
                        accent = p.mint,
                        bg = p.greenBg,
                        onClick = onOpenBanks
                    )
                    QuickShortcutChip(
                        label = "Cards · ${snapshot.creditCards.size}",
                        icon = FinMngrIcons.CreditCard,
                        accent = p.rose,
                        bg = p.redBg,
                        onClick = onOpenCards
                    )
                }
            }

            if (moneyStory != null) {
                item("money_story", contentType = "insight") {
                    val (storyText, storyIcon, storyTab) = moneyStory
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        if (p.isDark) p.blueBg.copy(alpha = 0.72f) else p.blueBg,
                                        if (p.isDark) p.purpleBg.copy(alpha = 0.52f) else p.purpleBg
                                    )
                                )
                            )
                            .border(0.75.dp, p.sky.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .clickable { onNavigateTab(storyTab) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(p.sky.copy(alpha = if (p.isDark) 0.20f else 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(storyIcon, contentDescription = null, tint = p.sky, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = storyText,
                            color = p.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        PillChip(
                            label = "Check ›",
                            textColor = p.sky,
                            containerColor = p.bgCard.copy(alpha = if (p.isDark) 0.7f else 0.9f),
                            borderColor = p.sky.copy(alpha = 0.25f)
                        )
                    }
                }
            }

            if (onQuickLogTemplate != null && quickHabits.isNotEmpty()) {
                item("quick_habits", contentType = "habits") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Quick log your usuals",
                            color = p.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickHabits.forEach { habit ->
                                val vis = resolveCategoryVisual(habit.subCategory, habit.type, habit.isBalancingOut, habit.effectiveAmount, p)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(p.bgCard)
                                        .border(0.75.dp, vis.tint.copy(alpha = 0.28f), RoundedCornerShape(100.dp))
                                        .clickable { onQuickLogTemplate(habit) }
                                        .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CategoryBadgeSquircle(visual = vis, size = 24.dp, cornerRadius = 8.dp)
                                    Text(
                                        habit.subCategory,
                                        color = p.textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    TnumText(
                                        FinMngrFormat.formatCompactInr(kotlin.math.abs(habit.effectiveAmount), privacyMasked),
                                        color = vis.tint,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (allowVitalTableManagement && (snapshot.categories.isEmpty() || snapshot.accounts.isEmpty() || cyc.budget <= 0.0)) {
                item("workspace_setup", contentType = "setup") {
                    val subCount = snapshot.categories.sumOf { it.subCategories.size }
                    GlassCard(tone = CardTone.SKY, contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Start From Scratch — Build Your Workspace",
                                color = p.sky,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            PillChip(
                                label = "~1 min Tour →",
                                textColor = p.accentCyan,
                                containerColor = p.accentBg,
                                borderColor = p.accentCyan.copy(alpha = 0.5f),
                                onClick = onStartTour
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (driveSyncEnabled) {
                                "Set up categories, bank accounts, loans, and cycle budget locally. Google Drive Backup & Wi-Fi Device Sync are active."
                            } else {
                                "Set up categories, bank accounts, loans, and cycle budget locally. Use Wi-Fi Device Sync anytime, or opt into Google Drive backup in Account settings."
                            },
                            color = p.textSecondary,
                            fontSize = 11.5.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PillChip(
                                label = "1. Categories ($subCount)",
                                textColor = p.accentCyan,
                                containerColor = p.greenBg,
                                onClick = onOpenCategories
                            )
                            PillChip(
                                label = "2. + Bank Account (${snapshot.accounts.size})",
                                textColor = p.mint,
                                containerColor = p.greenBg,
                                onClick = onOpenAddAccount
                            )
                            PillChip(
                                label = "3. + Loan (${snapshot.loans.size})",
                                textColor = p.sky,
                                containerColor = p.blueBg,
                                onClick = onOpenAddLoan
                            )
                            PillChip(
                                label = "4. Set Budget",
                                textColor = p.amber,
                                containerColor = p.amberBg,
                                onClick = onEditBudget
                            )
                            if (!sheetSyncEnabled) {
                                PillChip(
                                    label = if (driveSyncEnabled) "5. Drive Backup: ON" else "5. Drive Backup (Optional)",
                                    textColor = if (driveSyncEnabled) p.mint else p.textSecondary,
                                    containerColor = if (driveSyncEnabled) p.greenBg else p.bgPill,
                                    borderColor = if (driveSyncEnabled) p.mint else p.border,
                                    onClick = onOpenAccountSettings
                                )
                            }
                        }
                    }
                }
            }

            if (isTwoCol) {
                item("two_col_body", contentType = "two_col") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RemindersHeaderRow(snapshot.reminders.size)
                            if (snapshot.reminders.isEmpty()) {
                                AllClearBanner()
                            } else {
                                GroupedCardContainer(tone = CardTone.NEUTRAL) {
                                    snapshot.reminders.forEachIndexed { idx, rem ->
                                        ReminderRowItem(rem, privacyMasked, onPayCard, onMarkPolicyPaid)
                                        if (idx < snapshot.reminders.lastIndex) {
                                            GroupedRowDivider(startInset = 58.dp, endInset = 14.dp)
                                        }
                                    }
                                }
                            }
                            if (snapshot.accounts.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(34.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Top Accounts",
                                        color = p.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PillChip(
                                        label = "All (${snapshot.accounts.size}) →",
                                        textColor = p.textSecondary,
                                        containerColor = p.bgCardSecondary,
                                        minTouchHeight = 30.dp,
                                        onClick = onOpenBanks
                                    )
                                }
                                val topBanks = remember(snapshot.accounts) {
                                    snapshot.accounts.sortedByDescending { it.currentBalance }.take(3)
                                }
                                GroupedCardContainer {
                                    topBanks.forEachIndexed { idx, acc ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(onClick = onOpenBanks)
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            EntityMonogramBadge(acc.name, size = 32.dp, cornerRadius = 10.dp)
                                            Text(
                                                acc.name,
                                                color = p.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            TnumText(
                                                FinMngrFormat.formatInr(acc.currentBalance, privacyMasked, 0),
                                                color = p.textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (idx < topBanks.lastIndex) {
                                            GroupedRowDivider(startInset = 54.dp, endInset = 14.dp)
                                        }
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            RecentActivityHeaderRow(
                                onOpenLedger = { onNavigateTab(FinMngrTab.LEDGER) },
                                onExportCsv = onExportSummaryCsv?.let { exporter ->
                                    { exportSummaryCsv(snapshot, exporter) }
                                }
                            )
                            if (isInitialLoading) {
                                repeat(3) { ShimmerPlaceholderCard() }
                            } else if (recent.isEmpty()) {
                                EmptyStatePanel(
                                    icon = FinMngrIcons.SwapHoriz,
                                    title = "No Transactions Yet",
                                    subtitle = if (sheetSyncEnabled) {
                                        "Sync with Google Sheets or log your first transaction."
                                    } else {
                                        "Set up Categories, Bank Accounts & Budget above, then log your first transaction."
                                    },
                                    primaryLabel = "+ Log Transaction",
                                    onPrimaryClick = onOpenAddTx
                                )
                            } else {
                                GroupedCardContainer {
                                    recent.forEachIndexed { idx, tx ->
                                        RecentTxRow(tx, privacyMasked) { onInspectTx(tx) }
                                        if (idx < recent.lastIndex) {
                                            GroupedRowDivider(startInset = 58.dp, endInset = 14.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item("reminders_header", contentType = "hdr") {
                    RemindersHeaderRow(snapshot.reminders.size)
                }
                if (snapshot.reminders.isEmpty()) {
                    item("no_reminders", contentType = "empty") {
                        AllClearBanner()
                    }
                } else {
                    item("reminders_grouped", contentType = "reminder_group") {
                        GroupedCardContainer(tone = CardTone.AMBER) {
                            snapshot.reminders.forEachIndexed { idx, rem ->
                                ReminderRowItem(
                                    item = rem,
                                    privacyMasked = privacyMasked,
                                    onPayCard = onPayCard,
                                    onMarkPolicyPaid = onMarkPolicyPaid
                                )
                                if (idx < snapshot.reminders.lastIndex) {
                                    GroupedRowDivider(startInset = 58.dp, endInset = 14.dp)
                                }
                            }
                        }
                    }
                }

                item("recent_header", contentType = "hdr") {
                    RecentActivityHeaderRow(
                        onOpenLedger = { onNavigateTab(FinMngrTab.LEDGER) },
                        onExportCsv = onExportSummaryCsv?.let { exporter ->
                            { exportSummaryCsv(snapshot, exporter) }
                        }
                    )
                }
                if (isInitialLoading) {
                    items(3, key = { "shimmer_ov_$it" }, contentType = { "shimmer" }) {
                        ShimmerPlaceholderCard()
                    }
                } else if (recent.isEmpty()) {
                    item("no_recent", contentType = "empty") {
                        EmptyStatePanel(
                            icon = FinMngrIcons.SwapHoriz,
                            title = "No Transactions Yet",
                            subtitle = if (sheetSyncEnabled) {
                                "Sync with Google Sheets or log your first transaction."
                            } else {
                                "Set up Categories, Bank Accounts & Budget above, then log your first transaction."
                            },
                            primaryLabel = "+ Log Transaction",
                            onPrimaryClick = onOpenAddTx
                        )
                    }
                } else {
                    item("recent_grouped", contentType = "tx_group") {
                        GroupedCardContainer {
                            recent.forEachIndexed { idx, tx ->
                                RecentTxRow(tx, privacyMasked) { onInspectTx(tx) }
                                if (idx < recent.lastIndex) {
                                    GroupedRowDivider(startInset = 58.dp, endInset = 14.dp)
                                }
                            }
                        }
                    }
                }
            }

            item("footer", contentType = "footer") {
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("FinMngr v${snapshot.appVersion}", color = p.textMuted, fontSize = 11.sp)
                }
            }
        }

        PlatformLazyListScrollbar(listState)
    }
}

@Composable
private fun RemindersHeaderRow(count: Int) {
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
private fun AllClearBanner() {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(p.greenBg.copy(alpha = if (p.isDark) 0.55f else 0.90f))
            .border(0.8.dp, p.mint.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.mint.copy(alpha = if (p.isDark) 0.20f else 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(FinMngrIcons.CheckCircle, contentDescription = null, tint = p.mint, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("All clear for 14 days", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Text("No bills or premiums due soon", color = p.textSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun QuickShortcutChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    bg: Color,
    onClick: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(p.bgCard)
            .border(0.85.dp, accent.copy(alpha = if (p.isDark) 0.30f else 0.24f), RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .padding(start = 5.dp, end = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
        }
        Text(label, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun RecentActivityHeaderRow(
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

private fun exportSummaryCsv(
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
private fun RecentTxRow(tx: UiTransaction, privacyMasked: Boolean, onClick: () -> Unit) {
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

private data class BentoTileSpec(
    val label: String,
    val value: String,
    val sub: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color,
    val bg: Color,
    val onClick: () -> Unit
)

@Composable
private fun BentoWellTile(spec: BentoTileSpec, modifier: Modifier = Modifier) {
    val p = FinMngrThemeTokens.palette
    val tileShape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(spec.bg.copy(alpha = if (p.isDark) 0.42f else 0.72f))
            .border(0.75.dp, spec.accent.copy(alpha = if (p.isDark) 0.24f else 0.18f), tileShape)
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
                    .background(spec.accent.copy(alpha = if (p.isDark) 0.22f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(spec.icon, contentDescription = null, tint = spec.accent, modifier = Modifier.size(13.5.dp))
            }
            Text(
                text = spec.label,
                color = p.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(7.dp))
        TnumText(spec.value, color = p.textPrimary, fontSize = 17.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(1.dp))
        Text(
            text = spec.sub,
            color = p.textMuted,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class KpiSpec(
    val title: String,
    val value: String,
    val sub: String,
    val color: Color,
    val tone: CardTone,
    val onClick: () -> Unit
)

@Composable
private fun ReminderRowItem(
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
