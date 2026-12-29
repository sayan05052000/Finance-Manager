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
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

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
    onPayCard: (UiCreditCard) -> Unit,
    onMarkPolicyPaid: (UiInsurance) -> Unit,
    onExportSummaryCsv: ((defaultFileName: String, headers: List<String>, rows: List<List<String>>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val cyc = snapshot.currentCycle
    val listState = rememberLazyListState()
    val recent = remember(snapshot.transactions) { snapshot.transactions.take(7) }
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
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                val heroShape = RoundedCornerShape(20.dp)
                val primaryGlow = p.accentCyan.copy(alpha = if (p.isDark) 0.16f else 0.12f)
                val secondaryGlow = p.violet.copy(alpha = if (p.isDark) 0.11f else 0.08f)
                val spendFrac = if (cyc.budget > 0) (cyc.totalSpend / cyc.budget).toFloat().coerceIn(0f, 1f) else 0f
                val elapsedFrac = ((30 - cyc.daysLeft.coerceIn(0, 30)) / 30f).coerceIn(0f, 1f)
                val grossCc = snapshot.totalCardBilled + snapshot.totalCardUnbilled
                val ccSub = if (grossCc > 0.0 || snapshot.creditCardPaymentBalance > 0.0) {
                    "Paid ${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)}"
                } else {
                    "${snapshot.creditCards.size} cards"
                }

                val wealthCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Column(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(Brush.verticalGradient(listOf(p.bgCardSecondary.copy(alpha = if (p.isDark) 0.78f else 0.94f), p.bgCard)))
                            .drawWithCache {
                                val topRight = Brush.radialGradient(
                                    colors = listOf(primaryGlow, Color.Transparent),
                                    center = Offset(size.width * 0.88f, size.height * 0.12f),
                                    radius = (size.width * 0.72f).coerceAtLeast(1f)
                                )
                                val botLeft = Brush.radialGradient(
                                    colors = listOf(secondaryGlow, Color.Transparent),
                                    center = Offset(size.width * 0.10f, size.height * 0.95f),
                                    radius = (size.width * 0.56f).coerceAtLeast(1f)
                                )
                                onDrawBehind {
                                    drawRect(topRight)
                                    drawRect(botLeft)
                                }
                            }
                            .border(
                                BorderStroke(
                                    0.9.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            p.borderLuminous.copy(alpha = if (p.isDark) 0.82f else 0.72f),
                                            p.border.copy(alpha = 0.65f)
                                        )
                                    )
                                ),
                                heroShape
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val greeting = remember {
                                        val hour = java.time.LocalTime.now().hour
                                        when {
                                            hour < 12 -> "GOOD MORNING"
                                            hour < 17 -> "GOOD AFTERNOON"
                                            else -> "GOOD EVENING"
                                        }
                                    }
                                    Text(
                                        "$greeting • NET WORTH",
                                        color = p.textMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.9.sp
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = FinMngrFormat.formatInr(snapshot.estimatedNetWorth, privacyMasked),
                                        color = p.textPrimary,
                                        style = MaterialTheme.typography.displaySmall.merge(FinMngrThemeTokens.tabularNumStyle).copy(
                                            fontSize = if (isTwoCol) 34.sp else 30.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (cycleIncome > 0.01) {
                                    PillChip(
                                        label = "+${FinMngrFormat.formatCompactInr(cycleIncome, privacyMasked)} In",
                                        textColor = p.sky,
                                        containerColor = p.blueBg,
                                        borderColor = p.sky.copy(alpha = 0.35f),
                                        onClick = { onNavigateTab(FinMngrTab.LEDGER) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "${cyc.cycleName.ifBlank { cyc.cycleMonth }} • ${cyc.cycleStart} – ${cyc.cycleEnd}",
                                color = p.textMuted,
                                fontSize = 11.5.sp
                            )
                            if (!privacyMasked) {
                                Spacer(Modifier.height(10.dp))
                                CycleSpendSparkline(
                                    transactions = snapshot.transactions,
                                    currentCycle = cyc,
                                    lineColor = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                                    modifier = Modifier.fillMaxWidth().height(if (isTwoCol) 40.dp else 32.dp)
                                )
                            }
                            val totalAssets = (snapshot.totalBankBalance.coerceAtLeast(0.0)) +
                                (if (sheetSyncEnabled) snapshot.totalHoldingsCurrent.coerceAtLeast(0.0) else 0.0)
                            val totalLiab = snapshot.creditCardDueAmount.coerceAtLeast(0.0) + snapshot.totalLoanDebt.coerceAtLeast(0.0)
                            val grossTotal = totalAssets + totalLiab
                            if (grossTotal > 0.01) {
                                val assetFrac = (totalAssets / grossTotal).toFloat().coerceIn(0.04f, 0.96f)
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TnumText(
                                        "Assets ${FinMngrFormat.formatCompactInr(totalAssets, privacyMasked)}",
                                        color = p.mint,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    TnumText(
                                        "Liabilities ${FinMngrFormat.formatCompactInr(totalLiab, privacyMasked)}",
                                        color = if (totalLiab > 0.01) p.rose else p.textMuted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.5.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(p.bgPill)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(assetFrac)
                                            .background(Brush.horizontalGradient(listOf(p.mint, p.sky)))
                                    )
                                    if (totalLiab > 0.01) {
                                        val liabFrac = (1f - assetFrac).coerceAtLeast(0.04f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .weight(liabFrac)
                                                .background(Brush.horizontalGradient(listOf(p.amber, p.rose)))
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        val tiles = buildList {
                            add(BentoTileSpec("Cash", FinMngrFormat.formatCompactInr(snapshot.totalBankBalance, privacyMasked), "${snapshot.accounts.size} banks", p.mint, p.greenBg, onOpenBanks))
                            if (sheetSyncEnabled) {
                                val todaySign = if (snapshot.totalHoldingsOneDayChange >= 0) "+" else ""
                                add(BentoTileSpec("Holdings", FinMngrFormat.formatCompactInr(snapshot.totalHoldingsCurrent, privacyMasked), "$todaySign${FinMngrFormat.formatCompactInr(snapshot.totalHoldingsOneDayChange, privacyMasked)} today", p.sky, p.blueBg) { onNavigateTab(FinMngrTab.HOLDINGS) })
                            }
                            add(BentoTileSpec("Card Due", FinMngrFormat.formatCompactInr(snapshot.creditCardDueAmount, privacyMasked), ccSub, p.amber, p.amberBg, onOpenCards))
                            add(BentoTileSpec("Loans", FinMngrFormat.formatCompactInr(snapshot.totalLoanDebt, privacyMasked), "${snapshot.loans.size} entries", p.rose, p.redBg, onOpenLoans))
                        }
                        if (isTwoCol) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tiles.forEach { t ->
                                    BentoWellTile(t, Modifier.weight(1f))
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    tiles.take(2).forEach { t -> BentoWellTile(t, Modifier.weight(1f)) }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    tiles.drop(2).forEach { t -> BentoWellTile(t, Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                val cycleGlow = (if (cyc.remainder < 0) p.rose else p.accentCyan).copy(alpha = if (p.isDark) 0.14f else 0.10f)
                val cycleCard: @Composable (Modifier) -> Unit = { cardMod ->
                    Column(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(heroShape)
                            .background(Brush.verticalGradient(listOf(p.bgCardSecondary.copy(alpha = if (p.isDark) 0.78f else 0.94f), p.bgCard)))
                            .drawWithCache {
                                val glow = Brush.radialGradient(
                                    colors = listOf(cycleGlow, Color.Transparent),
                                    center = Offset(size.width * 0.85f, size.height * 0.18f),
                                    radius = (size.width * 0.75f).coerceAtLeast(1f)
                                )
                                onDrawBehind { drawRect(glow) }
                            }
                            .border(
                                BorderStroke(
                                    0.9.dp,
                                    if (cyc.remainder < 0) p.rose.copy(alpha = 0.45f) else p.borderLuminous.copy(alpha = if (p.isDark) 0.75f else 0.70f)
                                ),
                                heroShape
                            )
                            .clickable { onNavigateTab(FinMngrTab.CYCLE) }
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "CYCLE PULSE",
                                color = p.textMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            )
                            PillChip(
                                label = if (isSyncing) "Syncing…" else "${cyc.daysLeft}d left",
                                textColor = if (cyc.remainder < 0) p.rose else p.mint,
                                containerColor = if (cyc.remainder < 0) p.redBg else p.greenBg,
                                borderColor = (if (cyc.remainder < 0) p.rose else p.mint).copy(alpha = 0.35f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CyclePaceGaugeRing(
                                spendFrac = spendFrac,
                                elapsedFrac = elapsedFrac,
                                isOverBudget = cyc.remainder < 0,
                                modifier = Modifier.size(if (isTwoCol) 84.dp else 68.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    if (cyc.remainder >= 0) "Left to spend" else "Over budget",
                                    color = p.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                TnumText(
                                    FinMngrFormat.formatInr(kotlin.math.abs(cyc.remainder), privacyMasked, 0),
                                    color = if (cyc.remainder >= 0) p.mint else p.rose,
                                    fontSize = if (isTwoCol) 23.sp else 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    "Spent ${FinMngrFormat.formatCompactInr(cyc.totalSpend, privacyMasked)} of ${FinMngrFormat.formatCompactInr(cyc.budget, privacyMasked)}",
                                    color = p.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AnimatedLinearProgressBar(
                            progress = spendFrac,
                            color = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                            trackColor = p.bgPill,
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (cyc.canSpendPerDay >= 0) p.accentBg.copy(alpha = 0.72f) else p.redBg.copy(alpha = 0.72f))
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Safe today", color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            TnumText(
                                "${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 0)}/day",
                                color = if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose,
                                fontSize = 12.sp,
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
                    if (isWide) {
                        Button(
                            onClick = onOpenAddTx,
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
                        ) {
                            Icon(FinMngrIcons.Add, null, tint = p.onColor(p.accentCyan), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Add Entry",
                                color = p.onColor(p.accentCyan),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (sheetSyncEnabled) {
                        OutlinedButton(
                            onClick = onOpenAddMf,
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(0.8.dp, p.sky.copy(alpha = 0.4f)),
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        ) {
                            Icon(FinMngrIcons.ShowChart, null, tint = p.sky, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("MF Trade", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSipTracer,
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(0.8.dp, p.amber.copy(alpha = 0.4f)),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Icon(FinMngrIcons.Repeat, null, tint = p.amber, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("SIPs (${snapshot.sips.size})", color = p.amber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onOpenCategories,
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(0.8.dp, p.violet.copy(alpha = 0.4f)),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Icon(FinMngrIcons.Category, null, tint = p.violet, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Categories ($subCount)", color = p.violet, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                EmptyStatePanel(
                                    icon = FinMngrIcons.EventAvailable,
                                    title = "All Clear for the Next 14 Days",
                                    subtitle = "No unpaid card bills or urgent policy premiums."
                                )
                            } else {
                                GroupedCardContainer(tone = CardTone.AMBER) {
                                    snapshot.reminders.forEachIndexed { idx, rem ->
                                        ReminderRowItem(rem, privacyMasked, onPayCard, onMarkPolicyPaid)
                                        if (idx < snapshot.reminders.lastIndex) {
                                            GroupedRowDivider(startInset = 58.dp, endInset = 14.dp)
                                        }
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        EmptyStatePanel(
                            icon = FinMngrIcons.EventAvailable,
                            title = "All Clear for the Next 14 Days",
                            subtitle = "No unpaid credit card bills or urgent policy premiums due soon."
                        )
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
    SectionEyebrow(
        label = "Upcoming Due (Next 14d)",
        trailingText = "$count due",
        trailingColor = if (count > 0) p.amber else p.mint
    )
}

@Composable
private fun RecentActivityHeaderRow(
    onOpenLedger: () -> Unit,
    onExportCsv: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "RECENT ACTIVITY",
            color = p.textMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.85.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onExportCsv != null) {
                PillChip(
                    label = "Export CSV",
                    textColor = p.textSecondary,
                    containerColor = p.bgPill,
                    onClick = onExportCsv
                )
            }
            PillChip("Open Ledger →", textColor = p.accentCyan, containerColor = p.accentBg, onClick = onOpenLedger)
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
    val (amtColor, badgeBg, icon) = when {
        tx.isBalancingOut -> Triple(p.sky, p.blueBg, FinMngrIcons.SwapHoriz)
        amt > 0 -> Triple(p.mint, p.greenBg, FinMngrIcons.ArrowDownward)
        else -> Triple(p.rose, p.redBg, FinMngrIcons.ArrowUpward)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EntityBadgeIcon(icon = icon, tint = amtColor, containerColor = badgeBg, size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                tx.subCategory.ifBlank { tx.type },
                color = p.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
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
            fontSize = 13.5.sp
        )
    }
}

private data class BentoTileSpec(
    val label: String,
    val value: String,
    val sub: String,
    val accent: Color,
    val bg: Color,
    val onClick: () -> Unit
)

@Composable
private fun BentoWellTile(spec: BentoTileSpec, modifier: Modifier = Modifier) {
    val p = FinMngrThemeTokens.palette
    val tileShape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(spec.bg.copy(alpha = if (p.isDark) 0.45f else 0.72f))
            .border(BorderStroke(0.65.dp, spec.accent.copy(alpha = 0.25f)), tileShape)
            .clickable(onClick = spec.onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(spec.accent)
            )
            Text(
                text = spec.label.uppercase(),
                color = p.textMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.65.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(4.dp))
        TnumText(spec.value, color = spec.accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(1.dp))
        Text(
            text = spec.sub,
            color = p.textSecondary,
            fontSize = 9.5.sp,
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
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EntityBadgeIcon(icon = icon, tint = p.amber, containerColor = p.amberBg, size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, color = p.amber, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            TnumText(FinMngrFormat.formatInr(item.amount, privacyMasked), color = p.textPrimary, fontSize = 13.5.sp)
            Spacer(Modifier.height(4.dp))
            if (item.cardRef != null) {
                PillChip("Mark Paid", textColor = p.mint, containerColor = p.greenBg) {
                    onPayCard(item.cardRef)
                }
            } else if (item.policyRef != null) {
                PillChip("Pay +1 Yr", textColor = p.mint, containerColor = p.greenBg) {
                    onMarkPolicyPaid(item.policyRef)
                }
            }
        }
    }
}
