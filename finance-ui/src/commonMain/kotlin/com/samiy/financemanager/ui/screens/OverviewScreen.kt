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
                val heroShape = RoundedCornerShape(18.dp)
                val primaryGlow = p.accentCyan.copy(alpha = if (p.isDark) 0.14f else 0.11f)
                val secondaryGlow = p.violet.copy(alpha = if (p.isDark) 0.10f else 0.08f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(Brush.verticalGradient(listOf(p.bgCardSecondary.copy(alpha = if (p.isDark) 0.72f else 0.90f), p.bgCard)))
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
                        .border(BorderStroke(0.8.dp, p.border), heroShape)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "ESTIMATED NET WORTH",
                                color = p.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = FinMngrFormat.formatInr(snapshot.estimatedNetWorth, privacyMasked),
                                color = p.textPrimary,
                                style = MaterialTheme.typography.displaySmall.merge(FinMngrThemeTokens.tabularNumStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        PillChip(
                            label = if (isSyncing) "Syncing…" else "${cyc.daysLeft}d left",
                            textColor = p.mint,
                            containerColor = p.greenBg,
                            borderColor = p.mint.copy(alpha = 0.4f),
                            onClick = { onNavigateTab(FinMngrTab.CYCLE) }
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${cyc.cycleName.ifBlank { cyc.cycleMonth }} • ${cyc.cycleStart} – ${cyc.cycleEnd}",
                        color = p.textMuted,
                        fontSize = 11.5.sp
                    )
                    if (!privacyMasked) {
                        Spacer(Modifier.height(8.dp))
                        CycleSpendSparkline(
                            transactions = snapshot.transactions,
                            currentCycle = cyc,
                            lineColor = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                            modifier = Modifier.fillMaxWidth().height(34.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillChip(
                            label = "Cash ${FinMngrFormat.formatCompactInr(snapshot.totalBankBalance, privacyMasked)}",
                            textColor = p.mint,
                            containerColor = p.greenBg,
                            onClick = onOpenBanks
                        )
                        if (snapshot.creditCardDueAmount > 0.01) {
                            PillChip(
                                label = "Cards ${FinMngrFormat.formatCompactInr(snapshot.creditCardDueAmount, privacyMasked)}",
                                textColor = p.amber,
                                containerColor = p.amberBg,
                                onClick = onOpenCards
                            )
                        }
                        if (snapshot.totalLoanDebt > 0.01) {
                            PillChip(
                                label = "Loans ${FinMngrFormat.formatCompactInr(snapshot.totalLoanDebt, privacyMasked)}",
                                textColor = p.rose,
                                containerColor = p.redBg,
                                onClick = onOpenLoans
                            )
                        }
                        if (cycleIncome > 0.01) {
                            PillChip(
                                label = "Cycle In +${FinMngrFormat.formatCompactInr(cycleIncome, privacyMasked)}",
                                textColor = p.sky,
                                containerColor = p.blueBg,
                                onClick = { onNavigateTab(FinMngrTab.LEDGER) }
                            )
                        }
                    }
                    if (cyc.budget > 0) {
                        val cycFrac = (cyc.totalSpend / cyc.budget).toFloat().coerceIn(0f, 1f)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TnumText(
                                "Spent: ${FinMngrFormat.formatInr(cyc.totalSpend, privacyMasked, 0)} / ${FinMngrFormat.formatInr(cyc.budget, privacyMasked, 0)}",
                                color = p.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            TnumText(
                                "Safe today: ${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked, 0)}/day",
                                color = if (cyc.canSpendPerDay >= 0) p.accentCyan else p.rose,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        AnimatedLinearProgressBar(
                            progress = cycFrac,
                            color = if (cyc.remainder >= 0) p.accentCyan else p.rose,
                            trackColor = p.bgPill,
                            modifier = Modifier.fillMaxWidth().height(5.dp)
                        )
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
                    Button(
                        onClick = onOpenAddTx,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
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
                    if (sheetSyncEnabled) {
                        OutlinedButton(
                            onClick = onOpenAddMf,
                            shape = RoundedCornerShape(100.dp),
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)
                        ) {
                            Icon(FinMngrIcons.ShowChart, null, tint = p.mint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("MF Trade", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSipTracer,
                        shape = RoundedCornerShape(100.dp),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)
                    ) {
                        Text("SIPs (${snapshot.sips.size})", color = p.amber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onOpenCategories,
                        shape = RoundedCornerShape(100.dp),
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)
                    ) {
                        Icon(FinMngrIcons.Category, null, tint = p.accentCyan, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Categories ($subCount)", color = p.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

            item("kpis", contentType = "kpis") {
                val grossCc = snapshot.totalCardBilled + snapshot.totalCardUnbilled
                val ccSub = if (grossCc > 0.0 || snapshot.creditCardPaymentBalance > 0.0) {
                    "Gross ${FinMngrFormat.formatCompactInr(grossCc, privacyMasked)} • Paid ${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)}"
                } else {
                    "Safe today: ${FinMngrFormat.formatInr(cyc.canSpendPerDay, privacyMasked)}/day"
                }
                val cards = buildList {
                    add(KpiSpec("Bank Balance", FinMngrFormat.formatInr(snapshot.totalBankBalance, privacyMasked), "${snapshot.accounts.size} accounts", p.mint, CardTone.NEUTRAL) { onOpenBanks() })
                    if (sheetSyncEnabled) {
                        add(KpiSpec("Holdings Value", FinMngrFormat.formatInr(snapshot.totalHoldingsCurrent, privacyMasked), "Today: ${FinMngrFormat.formatInr(snapshot.totalHoldingsOneDayChange, privacyMasked)}", p.sky, CardTone.NEUTRAL) { onNavigateTab(FinMngrTab.HOLDINGS) })
                    }
                    add(KpiSpec("Cycle Spent", FinMngrFormat.formatInr(cyc.totalSpend, privacyMasked), "Left: ${FinMngrFormat.formatInr(cyc.remainder, privacyMasked)}", if (cyc.remainder < 0) p.rose else p.textPrimary, if (cyc.remainder < 0) CardTone.ROSE else CardTone.NEUTRAL) { onNavigateTab(FinMngrTab.CYCLE) })
                    add(KpiSpec("Credit Card Due", FinMngrFormat.formatInr(snapshot.creditCardDueAmount, privacyMasked), ccSub, p.amber, CardTone.NEUTRAL) { onOpenCards() })
                }
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cards.forEach { spec ->
                            MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f).fillMaxHeight(), spec.onClick)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            cards.take(2).forEach { spec ->
                                MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f).fillMaxHeight(), spec.onClick)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            cards.drop(2).forEach { spec ->
                                MetricKpiCard(spec.title, spec.value, spec.sub, spec.color, spec.tone, Modifier.weight(1f).fillMaxHeight(), spec.onClick)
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
