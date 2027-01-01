package com.samiy.financemanager.ui.screens
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.charts.HoldingsAllocationCard
import com.samiy.financemanager.ui.charts.HoldingsGrowthChartCard
import com.samiy.financemanager.ui.components.AnimatedInrText
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EmptyStatePanel
import com.samiy.financemanager.ui.components.EntityBadgeIcon
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.MetricKpiCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.ShimmerPlaceholderCard
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiHolding
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.heroPortfolioGradient

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoldingsScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    isSyncing: Boolean = false,
    bottomPadding: Dp = 24.dp,
    onOpenAddMf: (preselectScheme: String?) -> Unit,
    onOpenMfHistory: (holdingFilter: UiHolding?) -> Unit,
    onRefreshNav: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    var selectedType by rememberSaveable { mutableStateOf<String?>(null) }
    var sortMode by rememberSaveable { mutableStateOf("VALUE") }
    var activeOnly by rememberSaveable { mutableStateOf(false) }
    var moveFilter by rememberSaveable { mutableStateOf("ALL") }
    var compactRows by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var debouncedSearch by remember { mutableStateOf(search) }
    LaunchedEffect(search) {
        if (search.isBlank()) {
            debouncedSearch = ""
        } else {
            delay(90)
            debouncedSearch = search
        }
    }
    val listState = rememberLazyListState()
    val isInitialLoading = isSyncing && snapshot.holdings.isEmpty()

    val filteredHoldings = remember(snapshot.holdings, selectedType, activeOnly, moveFilter, debouncedSearch, sortMode) {
        val q = debouncedSearch.trim().lowercase()
        val matching = snapshot.holdings.filter { h ->
            val typeOk = selectedType == null || h.savingsType.equals(selectedType, true)
            val nonZeroOk = !activeOnly || kotlin.math.abs(h.currentValue) > 0.01
            val moveOk = when (moveFilter) {
                "GAIN" -> h.oneDayChange > 0.01
                "LOSS" -> h.oneDayChange < -0.01
                else -> true
            }
            val qOk = q.isEmpty() ||
                h.schemeName.lowercase().contains(q) ||
                h.category.lowercase().contains(q) ||
                h.subCategory.lowercase().contains(q) ||
                h.savingsType.lowercase().contains(q)
            typeOk && nonZeroOk && moveOk && qOk
        }
        when (sortMode) {
            "VALUE" -> matching.sortedByDescending { it.currentValue }
            "RETURNS" -> matching.sortedByDescending { it.returns }
            "ROI" -> matching.sortedByDescending { if (it.investedValue > 0) (it.returns / it.investedValue) * 100.0 else it.absReturn }
            "ONE_DAY" -> matching.sortedByDescending { it.oneDayChange }
            else -> matching
        }
    }

    val displayedVal = remember(selectedType, snapshot.totalHoldingsCurrent, filteredHoldings) {
        if (selectedType == null) snapshot.totalHoldingsCurrent else filteredHoldings.sumOf { it.currentValue }
    }
    val displayedInv = remember(selectedType, snapshot.totalHoldingsInvested, filteredHoldings) {
        if (selectedType == null) snapshot.totalHoldingsInvested else filteredHoldings.sumOf { it.investedValue }
    }
    val displayedRet = displayedVal - displayedInv
    val displayedRoi = if (displayedInv > 0) (displayedRet / displayedInv) * 100.0 else 0.0
    val displayed1D = remember(selectedType, snapshot.totalHoldingsOneDayChange, filteredHoldings) {
        if (selectedType == null) snapshot.totalHoldingsOneDayChange else filteredHoldings.sumOf { it.oneDayChange }
    }
    val holdingKeys = remember(filteredHoldings) {
        stableUniqueKeys(filteredHoldings) { "h_${it.schemeName}_${it.savingsType}" }
    }
    val pairs = remember(filteredHoldings) { filteredHoldings.chunked(2) }
    val pairKeys = remember(pairs) {
        stableUniqueKeys(pairs) { "hp_${it.first().schemeName}_${it.first().savingsType}" }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoCol = maxWidth >= 860.dp

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isTwoCol) 24.dp else 16.dp,
                top = if (isTwoCol) 20.dp else 16.dp,
                end = if (isTwoCol) 24.dp else 16.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item("hero", contentType = "hero") {
                val heroShape = RoundedCornerShape(28.dp)
                val themePreset = FinMngrThemeTokens.preset
                val portColors = heroPortfolioGradient(themePreset)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(heroShape)
                        .background(Brush.linearGradient(portColors, start = Offset.Zero, end = Offset(1100f, 440f)))
                        .border(
                            BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f))
                                )
                            ),
                            heroShape
                        )
                ) {
                    DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.95f)
                    Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selectedType ?: "Total Portfolio Valuation",
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            AnimatedInrText(
                                amount = displayedVal,
                                privacyMasked = privacyMasked,
                                color = Color.White,
                                fontSize = if (isTwoCol) 36.sp else 30.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        PillChip(
                            label = "${if (displayedRet >= 0) "+" else ""}${FinMngrFormat.formatDecimal(displayedRoi, 2)}% ROI",
                            textColor = Color.White,
                            containerColor = (if (displayedRet >= 0) Color(0xFF10B981) else Color(0xFFE11D48)).copy(alpha = 0.38f),
                            borderColor = Color.White.copy(alpha = 0.34f),
                            dotColor = if (displayedRet >= 0) Color(0xFF7BFFCF) else Color(0xFFFFB2C4)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    val displayedCount = remember(selectedType, snapshot.holdings, filteredHoldings) {
                        if (selectedType == null) snapshot.holdings.size else filteredHoldings.size
                    }
                    val statFont = if (isTwoCol) 18.sp else 13.5.sp
                    val statHPad = if (isTwoCol) 12.dp else 9.dp
                    val prevVal = displayedVal - displayed1D
                    val dayPct = if (prevVal > 0.01) (displayed1D / prevVal) * 100.0 else 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(if (isTwoCol) 10.dp else 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                                .padding(horizontal = statHPad, vertical = 10.dp)
                        ) {
                            Text("Invested", color = Color.White.copy(alpha = 0.78f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            TnumText(FinMngrFormat.formatInr(displayedInv, privacyMasked, 0), Color.White, statFont, FontWeight.Bold, maxLines = 1)
                            Text("$displayedCount schemes", color = Color.White.copy(alpha = 0.68f), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                                .padding(horizontal = statHPad, vertical = 10.dp)
                        ) {
                            Text("Returns", color = Color.White.copy(alpha = 0.78f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            TnumText(
                                (if (displayedRet >= 0) "+" else "") + FinMngrFormat.formatInr(displayedRet, privacyMasked, 0),
                                if (displayedRet >= 0) Color(0xFF96FFE0) else Color(0xFFFFC0D0),
                                statFont,
                                FontWeight.Bold,
                                maxLines = 1
                            )
                            Text("All-time P&L", color = Color.White.copy(alpha = 0.68f), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                                .padding(horizontal = statHPad, vertical = 10.dp)
                        ) {
                            Text("Today", color = Color.White.copy(alpha = 0.78f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            TnumText(
                                (if (displayed1D >= 0) "+" else "") + FinMngrFormat.formatInr(displayed1D, privacyMasked, 0),
                                if (displayed1D >= 0) Color(0xFF96FFE0) else Color(0xFFFFC0D0),
                                statFont,
                                FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                "${if (dayPct >= 0) "+" else ""}${FinMngrFormat.formatDecimal(dayPct, 2)}%",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    }
                }
            }

            item("quick_actions", contentType = "actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onOpenAddMf(null) },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(FinMngrIcons.Add, null, tint = p.onColor(p.accentCyan), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Buy / Redeem", color = p.onColor(p.accentCyan), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Button(
                            onClick = { onOpenMfHistory(null) },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.bgCardSecondary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(FinMngrIcons.History, null, tint = p.sky, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (isTwoCol) "All MF Trades (${snapshot.mutualFundTransactions.size})"
                                else "Trades (${snapshot.mutualFundTransactions.size})",
                                color = p.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                        if (onRefreshNav != null && snapshot.holdings.isNotEmpty()) {
                            Button(
                                onClick = onRefreshNav,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.bgCardSecondary),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(FinMngrIcons.Refresh, null, tint = p.mint, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (isSyncing) "Updating NAV…" else "Refresh NAV", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            }
                        }
                    }
            }

            if (snapshot.savingsBreakdown.isNotEmpty()) {
                item("buckets", contentType = "chips") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillChip(
                            label = "All (${snapshot.holdings.size})",
                            textColor = if (selectedType == null) p.accentCyan else p.textSecondary,
                            containerColor = if (selectedType == null) p.accentBg else p.bgCardSecondary,
                            onClick = { selectedType = null }
                        )
                        snapshot.savingsBreakdown.forEach { b ->
                            val active = selectedType.equals(b.name, true)
                            PillChip(
                                label = "${b.name} (${b.holdingsCount})",
                                textColor = if (active) p.mint else p.textSecondary,
                                containerColor = if (active) p.greenBg else p.bgCardSecondary,
                                onClick = { selectedType = if (active) null else b.name }
                            )
                        }
                    }
                }
            }

            if (snapshot.savingsBreakdown.isNotEmpty()) {
                item("allocation_bar", contentType = "chart") {
                    HoldingsAllocationCard(
                        breakdown = snapshot.savingsBreakdown,
                        selectedSavingsType = selectedType,
                        privacyMasked = privacyMasked,
                        onSelectBucket = { selectedType = it }
                    )
                }
            }

            item("growth_chart", contentType = "chart") {
                HoldingsGrowthChartCard(
                    mfTransactions = snapshot.mutualFundTransactions,
                    holdings = snapshot.holdings,
                    selectedSavingsType = selectedType,
                    privacyMasked = privacyMasked
                )
            }

            item("search", contentType = "search") {
                if (isTwoCol) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FinMngrSearchField(
                            query = search,
                            onQueryChange = { search = it },
                            placeholder = "Search scheme or bucket...",
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "VALUE" to "Value ↓",
                                "RETURNS" to "Returns ↓",
                                "ROI" to "ROI % ↓",
                                "ONE_DAY" to "Today ↓",
                                "DEFAULT" to "Default"
                            ).forEach { (key, label) ->
                                val active = sortMode == key
                                PillChip(
                                    label = label,
                                    textColor = if (active) p.accentCyan else p.textSecondary,
                                    containerColor = if (active) p.accentBg else p.bgCardSecondary,
                                    minTouchHeight = 40.dp,
                                    onClick = { sortMode = key }
                                )
                            }
                        }
                        PillChip(
                            label = "Gainers",
                            textColor = if (moveFilter == "GAIN") p.onColor(p.mint) else p.mint,
                            containerColor = if (moveFilter == "GAIN") p.mint else p.greenBg,
                            minTouchHeight = 40.dp,
                            onClick = { moveFilter = if (moveFilter == "GAIN") "ALL" else "GAIN" }
                        )
                        PillChip(
                            label = "Losers",
                            textColor = if (moveFilter == "LOSS") p.onColor(p.rose) else p.rose,
                            containerColor = if (moveFilter == "LOSS") p.rose else p.redBg,
                            minTouchHeight = 40.dp,
                            onClick = { moveFilter = if (moveFilter == "LOSS") "ALL" else "LOSS" }
                        )
                        PillChip(
                            label = if (activeOnly) "Non-Zero Only" else "Non-Zero",
                            textColor = if (activeOnly) p.mint else p.textSecondary,
                            containerColor = if (activeOnly) p.greenBg else p.bgCardSecondary,
                            dotColor = if (activeOnly) p.mint else null,
                            minTouchHeight = 40.dp,
                            onClick = { activeOnly = !activeOnly }
                        )
                        PillChip(
                            label = if (compactRows) "Cards" else "Compact",
                            textColor = if (compactRows) p.accentCyan else p.textSecondary,
                            containerColor = if (compactRows) p.accentBg else p.bgCardSecondary,
                            minTouchHeight = 40.dp,
                            onClick = { compactRows = !compactRows }
                        )
                    }
                } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FinMngrSearchField(
                            query = search,
                            onQueryChange = { search = it },
                            placeholder = "Search scheme, category, or bucket...",
                            modifier = Modifier.weight(1f)
                        )
                        PillChip(
                            label = if (compactRows) "Cards" else "Compact",
                            textColor = if (compactRows) p.accentCyan else p.textSecondary,
                            containerColor = if (compactRows) p.accentBg else p.bgCardSecondary,
                            minTouchHeight = 40.dp,
                            onClick = { compactRows = !compactRows }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PillChip(
                            label = "Gainers",
                            textColor = if (moveFilter == "GAIN") p.onColor(p.mint) else p.mint,
                            containerColor = if (moveFilter == "GAIN") p.mint else p.greenBg,
                            onClick = { moveFilter = if (moveFilter == "GAIN") "ALL" else "GAIN" }
                        )
                        PillChip(
                            label = "Losers",
                            textColor = if (moveFilter == "LOSS") p.onColor(p.rose) else p.rose,
                            containerColor = if (moveFilter == "LOSS") p.rose else p.redBg,
                            onClick = { moveFilter = if (moveFilter == "LOSS") "ALL" else "LOSS" }
                        )
                        PillChip(
                            label = if (activeOnly) "Non-Zero Only" else "Non-Zero",
                            textColor = if (activeOnly) p.mint else p.textSecondary,
                            containerColor = if (activeOnly) p.greenBg else p.bgCardSecondary,
                            dotColor = if (activeOnly) p.mint else null,
                            onClick = { activeOnly = !activeOnly }
                        )
                        listOf(
                            "VALUE" to "Value ↓",
                            "RETURNS" to "Returns ↓",
                            "ROI" to "ROI % ↓",
                            "ONE_DAY" to "Today ↓",
                            "DEFAULT" to "Default"
                        ).forEach { (key, label) ->
                            val active = sortMode == key
                            PillChip(
                                label = label,
                                textColor = if (active) p.accentCyan else p.textSecondary,
                                containerColor = if (active) p.accentBg else p.bgCardSecondary,
                                onClick = { sortMode = key }
                            )
                        }
                    }
                }
                }
            }

            if (isInitialLoading) {
                items(3, key = { "shimmer_h_$it" }, contentType = { "shimmer" }) {
                    ShimmerPlaceholderCard(height = 86.dp)
                }
            } else if (filteredHoldings.isEmpty()) {
                item("empty", contentType = "empty") {
                    EmptyStatePanel(
                        icon = FinMngrIcons.ShowChart,
                        title = "No Matching Holdings",
                        subtitle = "Clear your filter or log a new mutual fund purchase.",
                        primaryLabel = "+ Buy / Redeem",
                        onPrimaryClick = { onOpenAddMf(null) },
                        secondaryLabel = if (selectedType != null || activeOnly || moveFilter != "ALL" || search.isNotEmpty()) "Reset" else null,
                        onSecondaryClick = {
                            selectedType = null
                            activeOnly = false
                            moveFilter = "ALL"
                            search = ""
                        }
                    )
                }
            } else if (compactRows) {
                itemsIndexed(filteredHoldings, key = { idx, _ -> "c_${holdingKeys[idx]}" }, contentType = { _, _ -> "holding_compact" }) { _, h ->
                    CompactHoldingRow(h, privacyMasked, Modifier.animateItem()) {
                        onOpenMfHistory(h)
                    }
                }
            } else if (isTwoCol) {
                itemsIndexed(pairs, key = { idx, _ -> pairKeys[idx] }, contentType = { _, _ -> "holding_pair" }) { _, pair ->
                    Row(
                        modifier = Modifier.animateItem().fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HoldingItemCard(pair[0], displayedVal, privacyMasked, Modifier.weight(1f).fillMaxHeight(), compact = false) { onOpenMfHistory(pair[0]) }
                        if (pair.size > 1) {
                            HoldingItemCard(pair[1], displayedVal, privacyMasked, Modifier.weight(1f).fillMaxHeight(), compact = false) { onOpenMfHistory(pair[1]) }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                itemsIndexed(filteredHoldings, key = { idx, _ -> holdingKeys[idx] }, contentType = { _, _ -> "holding" }) { _, h ->
                    HoldingItemCard(h, displayedVal, privacyMasked, Modifier.animateItem(), compact = true) {
                        onOpenMfHistory(h)
                    }
                }
            }

            item("footer", contentType = "footer") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("FinMngr v${snapshot.appVersion}", color = p.textMuted, fontSize = 11.sp)
                }
            }
        }

        PlatformLazyListScrollbar(listState)
    }
}

@Composable
private fun CompactHoldingRow(
    h: UiHolding,
    privacyMasked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val retColor = if (h.returns >= 0) p.mint else p.rose
    val retBg = if (h.returns >= 0) p.greenBg else p.redBg
    val oneDColor = if (h.oneDayChange >= 0) p.mint else p.rose
    val roiPct = if (h.investedValue > 0) (h.returns / h.investedValue) * 100.0 else h.absReturn
    GlassCard(modifier = modifier, cornerRadius = 14.dp, contentPadding = 10.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EntityMonogramBadge(name = h.schemeName, size = 30.dp, cornerRadius = 9.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    h.schemeName,
                    color = p.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${h.savingsType.ifBlank { h.category }} • Today ${if (h.oneDayChange >= 0) "+" else ""}${FinMngrFormat.formatCompactInr(h.oneDayChange, privacyMasked)}",
                    color = oneDColor,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TnumText(FinMngrFormat.formatCompactInr(h.currentValue, privacyMasked), p.textPrimary, 13.sp, FontWeight.ExtraBold)
            PillChip(
                label = "${if (roiPct >= 0) "+" else ""}${FinMngrFormat.formatDecimal(roiPct, 1)}%",
                textColor = retColor,
                containerColor = retBg,
                minTouchHeight = 22.dp
            )
        }
    }
}

@Composable
private fun HoldingItemCard(
    h: UiHolding,
    totalPortfolioVal: Double,
    privacyMasked: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val retColor = if (h.returns >= 0) p.mint else p.rose
    val retBg = if (h.returns >= 0) p.greenBg else p.redBg
    val oneDColor = if (h.oneDayChange >= 0) p.mint else p.rose
    val roiPct = if (h.investedValue > 0) (h.returns / h.investedValue) * 100.0 else h.absReturn
    val sharePct = if (totalPortfolioVal > 0) (h.currentValue / totalPortfolioVal) * 100.0 else 0.0
    val bucketAccent = remember(h.savingsType, p) {
        val bColors = listOf(p.accentCyan, p.sky, p.violet, p.amber, p.rose, p.mint)
        bColors[kotlin.math.abs(h.savingsType.trim().lowercase().hashCode()) % bColors.size]
    }
    val metaLine = remember(h.savingsType, h.subCategory, h.category) {
        listOf(h.savingsType, h.subCategory, h.category).filter { it.isNotBlank() }.distinct().joinToString(" • ")
    }
    GlassCard(
        modifier = modifier.drawBehind {
            val barW = 3.5.dp.toPx()
            val insetY = 14.dp.toPx()
            val barH = (size.height - insetY * 2f).coerceAtLeast(16.dp.toPx())
            drawRoundRect(
                color = bucketAccent.copy(alpha = if (p.isDark) 0.90f else 0.85f),
                topLeft = Offset(0.5.dp.toPx(), (size.height - barH) / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW, barW)
            )
        },
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            EntityMonogramBadge(name = h.schemeName, size = 38.dp, cornerRadius = 11.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    h.schemeName,
                    color = p.textPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    metaLine,
                    color = p.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TnumText(
                    FinMngrFormat.formatInr(h.currentValue, privacyMasked),
                    p.textPrimary,
                    14.sp,
                    FontWeight.ExtraBold,
                    maxLines = 1
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TnumText(
                        "${if (h.returns >= 0) "+" else ""}${if (compact) FinMngrFormat.formatCompactInr(h.returns, privacyMasked) else FinMngrFormat.formatInr(h.returns, privacyMasked, 0)}",
                        retColor,
                        11.sp,
                        FontWeight.Bold,
                        maxLines = 1
                    )
                    PillChip(
                        label = "${if (roiPct >= 0) "+" else ""}${FinMngrFormat.formatDecimal(roiPct, 1)}%",
                        textColor = retColor,
                        containerColor = retBg,
                        minTouchHeight = 22.dp
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${FinMngrFormat.formatDecimal(h.units, 3)} u @ ${FinMngrFormat.formatInr(h.nav, privacyMasked, 2)}" +
                    (if (sharePct > 0.1) " • ${FinMngrFormat.formatDecimal(sharePct, 1)}%" else ""),
                color = p.textSecondary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            TnumText(
                "Today ${if (h.oneDayChange >= 0) "+" else ""}${if (compact) FinMngrFormat.formatCompactInr(h.oneDayChange, privacyMasked) else FinMngrFormat.formatInr(h.oneDayChange, privacyMasked, 0)}" +
                    (if (h.oneDayChangePercent != 0.0) " (${if (h.oneDayChangePercent >= 0) "+" else ""}${FinMngrFormat.formatDecimal(h.oneDayChangePercent, 2)}%)" else ""),
                oneDColor,
                10.5.sp,
                FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(7.dp))
        AnimatedLinearProgressBar(
            progress = (sharePct / 100.0).toFloat().coerceIn(0.03f, 1f),
            color = if (h.returns >= 0) bucketAccent else p.rose,
            trackColor = p.bgPill.copy(alpha = 0.72f),
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp).height(4.5.dp)
        )
    }
}
