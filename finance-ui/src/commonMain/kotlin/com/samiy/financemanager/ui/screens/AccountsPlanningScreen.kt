package com.samiy.financemanager.ui.screens
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.samiy.financemanager.ui.components.AnimatedLinearProgressBar
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.EntityBadgeIcon
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.MetricKpiCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.components.tourAnchor
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.VectorSparkles
import com.samiy.financemanager.ui.theme.creditCardGradient
import com.samiy.financemanager.ui.theme.entitySwatchColors
import com.samiy.financemanager.ui.theme.playfulSeriesColors
import kotlin.math.abs

enum class PlanningSection(val title: String) {
    ALL("All"),
    BANKS("Banks"),
    LOANS("Loans"),
    CARDS("Cards"),
    SIPS("SIPs"),
    GOALS("Goals"),
    INSURANCE("Insurance")
}

internal fun isNonZeroAccount(acc: UiAccount): Boolean = abs(acc.currentBalance) > 0.01

internal fun isNonZeroLoan(loan: UiLoan): Boolean = abs(loan.outstanding) > 0.01

internal fun isNonZeroCard(card: UiCreditCard): Boolean =
    abs(card.billedAmount) > 0.01 || abs(card.unbilledAmount) > 0.01

internal fun filterAccounts(
    accounts: List<UiAccount>,
    nonZeroOnly: Boolean,
    query: String = ""
): List<UiAccount> {
    val q = query.trim().lowercase()
    return accounts.filter { acc ->
        (!nonZeroOnly || isNonZeroAccount(acc)) &&
            (q.isEmpty() || acc.name.lowercase().contains(q))
    }
}

internal fun filterLoans(
    loans: List<UiLoan>,
    nonZeroOnly: Boolean,
    query: String = ""
): List<UiLoan> {
    val q = query.trim().lowercase()
    return loans.filter { ln ->
        (!nonZeroOnly || isNonZeroLoan(ln)) &&
            (q.isEmpty() || ln.name.lowercase().contains(q))
    }
}

internal fun filterCreditCards(
    cards: List<UiCreditCard>,
    nonZeroOnly: Boolean,
    query: String = ""
): List<UiCreditCard> {
    val q = query.trim().lowercase()
    return cards.filter { c ->
        (!nonZeroOnly || isNonZeroCard(c)) &&
            (q.isEmpty() || c.cardName.lowercase().contains(q) || c.status.lowercase().contains(q))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountsPlanningScreen(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    bottomPadding: Dp = 24.dp,
    requestedSection: PlanningSection? = null,
    requestedScrollTarget: String? = null,
    requestedSectionTrigger: Int = 0,
    initialNonZeroOnly: Boolean = false,
    onNonZeroOnlyChanged: (Boolean) -> Unit = {},
    onOpenAccountTx: (UiAccount) -> Unit,
    onOpenLoanTx: (UiLoan) -> Unit = {},
    onOpenCardTx: (UiCreditCard) -> Unit = {},
    onAddTxForAccount: (UiAccount) -> Unit = {},
    onAddTxForLoan: (UiLoan) -> Unit = {},
    onAddTxForCard: (UiCreditCard) -> Unit = {},
    onAddCard: () -> Unit,
    onEditCard: (UiCreditCard) -> Unit,
    onMarkCardBilled: (UiCreditCard) -> Unit,
    onMarkCardPaid: (UiCreditCard) -> Unit,
    onPayCardBill: ((UiCreditCard) -> Unit)? = null,
    onAddSip: () -> Unit,
    onEditSip: (UiSip) -> Unit,
    onDeleteSip: (UiSip) -> Unit,
    onAdvanceSip: (UiSip) -> Unit,
    onToggleCurrentSip: (UiSip) -> Unit,
    onToggleNextSip: (UiSip) -> Unit,
    onAddGoal: () -> Unit,
    onEditGoal: (UiGoal) -> Unit,
    onDeleteGoal: (UiGoal) -> Unit,
    onInspectGoal: (UiGoal) -> Unit,
    onAddPolicy: () -> Unit,
    onEditPolicy: (UiInsurance, autoMarkPaid: Boolean) -> Unit,
    allowVitalTableManagement: Boolean = false,
    onAddAccount: () -> Unit = {},
    onEditAccount: (UiAccount) -> Unit = {},
    onDeleteAccount: (UiAccount) -> Unit = {},
    onAddLoan: () -> Unit = {},
    onEditLoan: (UiLoan) -> Unit = {},
    onDeleteLoan: (UiLoan) -> Unit = {},
    onOpenCategories: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    var section by rememberSaveable { mutableStateOf(requestedSection ?: PlanningSection.ALL) }
    var nonZeroOnly by rememberSaveable(initialNonZeroOnly) { mutableStateOf(initialNonZeroOnly) }
    val toggleNonZero: (Boolean) -> Unit = { next ->
        nonZeroOnly = next
        onNonZeroOnlyChanged(next)
    }
    var accountsQuery by rememberSaveable { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf(accountsQuery) }
    LaunchedEffect(accountsQuery) {
        if (accountsQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(90)
            debouncedQuery = accountsQuery
        }
    }
    val listState = rememberLazyListState()

    val filteredAccounts = remember(snapshot.accounts, nonZeroOnly, debouncedQuery) {
        filterAccounts(snapshot.accounts, nonZeroOnly, debouncedQuery)
    }
    val filteredLoans = remember(snapshot.loans, nonZeroOnly, debouncedQuery) {
        filterLoans(snapshot.loans, nonZeroOnly, debouncedQuery)
    }
    val filteredCards = remember(snapshot.creditCards, nonZeroOnly, debouncedQuery) {
        filterCreditCards(snapshot.creditCards, nonZeroOnly, debouncedQuery)
    }
    val filteredSips = remember(snapshot.sips, debouncedQuery) {
        val q = debouncedQuery.trim().lowercase()
        if (q.isEmpty()) snapshot.sips
        else snapshot.sips.filter {
            it.fundName.lowercase().contains(q) ||
                it.bankAccount.lowercase().contains(q) ||
                it.platform.lowercase().contains(q) ||
                it.role.lowercase().contains(q)
        }
    }
    val filteredGoals = remember(snapshot.goals, debouncedQuery) {
        val q = debouncedQuery.trim().lowercase()
        if (q.isEmpty()) snapshot.goals else snapshot.goals.filter { it.name.lowercase().contains(q) }
    }
    val filteredInsurance = remember(snapshot.insurance, debouncedQuery) {
        val q = debouncedQuery.trim().lowercase()
        if (q.isEmpty()) snapshot.insurance
        else snapshot.insurance.filter {
            it.policyNumber.lowercase().contains(q) || it.subCategory.lowercase().contains(q)
        }
    }

    val zeroAccountsHidden = snapshot.accounts.count { !isNonZeroAccount(it) }
    val zeroLoansHidden = snapshot.loans.count { !isNonZeroLoan(it) }
    val zeroCardsHidden = snapshot.creditCards.count { !isNonZeroCard(it) }
    val totalZeroItems = zeroAccountsHidden + zeroLoansHidden + zeroCardsHidden

    val accountKeys = remember(filteredAccounts) { stableUniqueKeys(filteredAccounts) { "acc_${it.name}" } }
    val loanKeys = remember(filteredLoans) { stableUniqueKeys(filteredLoans) { "loan_${it.name}" } }
    val cardKeys = remember(filteredCards) { stableUniqueKeys(filteredCards) { "cc_${it.cardName}_${it.id}" } }
    val sipKeys = remember(filteredSips) { stableUniqueKeys(filteredSips) { "sip_${it.fundName}" } }
    val goalKeys = remember(filteredGoals) { stableUniqueKeys(filteredGoals) { "goal_${it.name}" } }
    val policyKeys = remember(filteredInsurance) { stableUniqueKeys(filteredInsurance) { "pol_${it.policyNumber}_${it.subCategory}" } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 860.dp
        LaunchedEffect(requestedSectionTrigger, isWide) {
            if (requestedSectionTrigger > 0 && requestedSection != null) {
                section = requestedSection
                val target = requestedScrollTarget
                if (target != null) {
                    // Keep all rows visible so guided-tour highlight targets stay mounted.
                    nonZeroOnly = false
                    accountsQuery = ""
                    debouncedQuery = ""
                }
                val scrollIdx = when (target) {
                    "categories" -> 1
                    "banks", "cards", "sips", "goals" -> 2
                    "loans" -> if (requestedSection == PlanningSection.ALL) 4 else 2
                    "insurance" -> 3
                    else -> 0
                }
                listState.scrollToItem(scrollIdx.coerceAtLeast(0))
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = if (isWide) 24.dp else 16.dp,
                top = if (isWide) 20.dp else 16.dp,
                end = if (isWide) 24.dp else 16.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item("summary_kpis", contentType = "kpis") {
                val grossCc = snapshot.totalCardBilled + snapshot.totalCardUnbilled
                val bankKpi: @Composable (Modifier) -> Unit = { m ->
                    MetricKpiCard(
                        "Bank Balance",
                        FinMngrFormat.formatInr(snapshot.totalBankBalance, privacyMasked, 0),
                        "${snapshot.accounts.size} accounts",
                        p.mint,
                        CardTone.EMERALD,
                        m,
                        onClick = { section = PlanningSection.BANKS }
                    )
                }
                val loanKpi: @Composable (Modifier) -> Unit = { m ->
                    MetricKpiCard(
                        "Loans Debt",
                        FinMngrFormat.formatInr(snapshot.totalLoanDebt, privacyMasked, 0),
                        "${snapshot.loans.size} entries",
                        if (snapshot.totalLoanDebt > 0.01) p.rose else p.mint,
                        if (snapshot.totalLoanDebt > 0.01) CardTone.ROSE else CardTone.EMERALD,
                        m,
                        onClick = { section = PlanningSection.LOANS }
                    )
                }
                val ccKpi: @Composable (Modifier) -> Unit = { m ->
                    MetricKpiCard(
                        "Credit Card Due",
                        FinMngrFormat.formatInr(snapshot.creditCardDueAmount, privacyMasked, 0),
                        "Gross ${FinMngrFormat.formatCompactInr(grossCc, privacyMasked)} • Paid ${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)}",
                        p.amber,
                        CardTone.AMBER,
                        m,
                        onClick = { section = PlanningSection.CARDS }
                    )
                }
                val sipKpi: @Composable (Modifier) -> Unit = { m ->
                    MetricKpiCard(
                        "Monthly SIPs",
                        FinMngrFormat.formatInr(snapshot.totalSipMonthly, privacyMasked, 0),
                        "${snapshot.sips.size} active SIPs",
                        p.sky,
                        CardTone.SKY,
                        m,
                        onClick = { section = PlanningSection.SIPS }
                    )
                }
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        bankKpi(Modifier.weight(1f).fillMaxHeight())
                        loanKpi(Modifier.weight(1f).fillMaxHeight())
                        ccKpi(Modifier.weight(1f).fillMaxHeight())
                        sipKpi(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            bankKpi(Modifier.weight(1f).fillMaxHeight())
                            loanKpi(Modifier.weight(1f).fillMaxHeight())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ccKpi(Modifier.weight(1f).fillMaxHeight())
                            sipKpi(Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }

            item("section_chips", contentType = "chips") {
                val hasFilter = nonZeroOnly || debouncedQuery.isNotBlank()
                val subTotal = snapshot.categories.sumOf { it.subCategories.size }
                fun countLabel(filteredCount: Int, totalCount: Int): String =
                    if (hasFilter && filteredCount != totalCount) " ($filteredCount/$totalCount)" else " ($totalCount)"

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = p.bgCardSecondary,
                                modifier = Modifier.height(40.dp).weight(1f, fill = false)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlanningSection.entries.forEach { s ->
                                        val active = section == s
                                        val countTag = when (s) {
                                            PlanningSection.ALL -> ""
                                            PlanningSection.BANKS -> countLabel(filteredAccounts.size, snapshot.accounts.size)
                                            PlanningSection.LOANS -> countLabel(filteredLoans.size, snapshot.loans.size)
                                            PlanningSection.CARDS -> countLabel(filteredCards.size, snapshot.creditCards.size)
                                            PlanningSection.SIPS -> countLabel(filteredSips.size, snapshot.sips.size)
                                            PlanningSection.GOALS -> countLabel(filteredGoals.size, snapshot.goals.size)
                                            PlanningSection.INSURANCE -> countLabel(filteredInsurance.size, snapshot.insurance.size)
                                        }
                                        val animSegBg by animateColorAsState(
                                            targetValue = if (active) p.bgPill else Color.Transparent,
                                            animationSpec = tween(160),
                                            label = "seg_w_bg_${s.name}"
                                        )
                                        val animSegFg by animateColorAsState(
                                            targetValue = if (active) p.textPrimary else p.textSecondary,
                                            animationSpec = tween(160),
                                            label = "seg_w_fg_${s.name}"
                                        )
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(animSegBg)
                                                .clickable { section = s }
                                                .padding(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = "${s.title}$countTag",
                                                color = animSegFg,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FinMngrSearchField(
                                    query = accountsQuery,
                                    onQueryChange = { accountsQuery = it },
                                    placeholder = "Filter…",
                                    modifier = Modifier.width(200.dp)
                                )
                                PillChip(
                                    label = if (nonZeroOnly) "Non-Zero Only" else "Non-Zero",
                                    textColor = if (nonZeroOnly) p.accentCyan else p.textSecondary,
                                    containerColor = if (nonZeroOnly) p.accentBg else p.bgCardSecondary,
                                    dotColor = if (nonZeroOnly) p.accentCyan else null,
                                    minTouchHeight = 40.dp,
                                    onClick = { toggleNonZero(!nonZeroOnly) }
                                )
                                PillChip(
                                    label = "Categories · $subTotal",
                                    textColor = p.sky,
                                    containerColor = p.blueBg,
                                    minTouchHeight = 40.dp,
                                    modifier = Modifier.tourAnchor(TourTarget.ACCOUNTS_CATEGORIES),
                                    onClick = onOpenCategories
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = p.bgPill.copy(alpha = 0.72f),
                            border = BorderStroke(0.75.dp, p.border),
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlanningSection.entries.forEach { s ->
                                    val active = section == s
                                    val shortTitle = if (s == PlanningSection.INSURANCE) "Ins." else s.title
                                    val countTag = when (s) {
                                        PlanningSection.ALL -> ""
                                        PlanningSection.BANKS -> countLabel(filteredAccounts.size, snapshot.accounts.size)
                                        PlanningSection.LOANS -> countLabel(filteredLoans.size, snapshot.loans.size)
                                        PlanningSection.CARDS -> countLabel(filteredCards.size, snapshot.creditCards.size)
                                        PlanningSection.SIPS -> countLabel(filteredSips.size, snapshot.sips.size)
                                        PlanningSection.GOALS -> countLabel(filteredGoals.size, snapshot.goals.size)
                                        PlanningSection.INSURANCE -> countLabel(filteredInsurance.size, snapshot.insurance.size)
                                    }
                                    val animSegBg by animateColorAsState(
                                        targetValue = if (active) p.bgCard else Color.Transparent,
                                        animationSpec = tween(160),
                                        label = "seg_bg_${s.name}"
                                    )
                                    val animSegFg by animateColorAsState(
                                        targetValue = if (active) p.accentCyan else p.textSecondary,
                                        animationSpec = tween(160),
                                        label = "seg_fg_${s.name}"
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(animSegBg)
                                            .clickable { section = s }
                                            .padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = "$shortTitle$countTag",
                                            color = animSegFg,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FinMngrSearchField(
                                query = accountsQuery,
                                onQueryChange = { accountsQuery = it },
                                placeholder = "Filter banks, loans, cards…",
                                modifier = Modifier.weight(1f)
                            )
                                PillChip(
                                    label = if (nonZeroOnly) "Non-Zero Only" else "Non-Zero",
                                    textColor = if (nonZeroOnly) p.accentCyan else p.textSecondary,
                                    containerColor = if (nonZeroOnly) p.accentBg else p.bgCardSecondary,
                                    dotColor = if (nonZeroOnly) p.accentCyan else null,
                                    minTouchHeight = 40.dp,
                                    onClick = { toggleNonZero(!nonZeroOnly) }
                                )
                                PillChip(
                                    label = "Tags ($subTotal)",
                                    textColor = p.sky,
                                    containerColor = p.blueBg,
                                    minTouchHeight = 40.dp,
                                    modifier = Modifier.tourAnchor(TourTarget.ACCOUNTS_CATEGORIES),
                                    onClick = onOpenCategories
                                )
                        }
                    }
                    if (nonZeroOnly && totalZeroItems > 0) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PillChip(
                                label = "Hiding $zeroAccountsHidden banks, $zeroLoansHidden loans, $zeroCardsHidden cards with ₹0 • Show all ×",
                                textColor = p.amber,
                                containerColor = p.amberBg,
                                borderColor = p.amber.copy(alpha = 0.4f),
                                onClick = { toggleNonZero(false) }
                            )
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.BANKS) {
                item("banks_hdr", contentType = "hdr") {
                    SectionHeaderRow(
                        title = if ((nonZeroOnly || debouncedQuery.isNotBlank()) && filteredAccounts.size != snapshot.accounts.size) {
                            "Bank Accounts (${filteredAccounts.size}/${snapshot.accounts.size})"
                        } else {
                            "Bank Accounts (${filteredAccounts.size})"
                        },
                        trailingText = if (allowVitalTableManagement) null else FinMngrFormat.formatInr(snapshot.totalBankBalance, privacyMasked, 0),
                        actionLabel = if (allowVitalTableManagement) "+ Account" else null,
                        onAction = if (allowVitalTableManagement) onAddAccount else null,
                        modifier = if (!allowVitalTableManagement && filteredAccounts.isEmpty()) Modifier.tourAnchor(TourTarget.ACCOUNTS_BANKS) else Modifier,
                        actionModifier = if (allowVitalTableManagement) Modifier.tourAnchor(TourTarget.ACCOUNTS_BANKS) else Modifier
                    )
                }
                if (filteredAccounts.isEmpty() && snapshot.accounts.isNotEmpty()) {
                    item("banks_filtered_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = { toggleNonZero(false); accountsQuery = "" }) {
                            Text(
                                if (nonZeroOnly && debouncedQuery.isBlank()) {
                                    "All ${snapshot.accounts.size} bank accounts have ₹0 balance — tap to show all"
                                } else {
                                    "No matching bank accounts — tap to clear filters"
                                },
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else if (snapshot.accounts.isEmpty() && allowVitalTableManagement) {
                    item("banks_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = onAddAccount) {
                            Text("No bank accounts yet — tap to add an Account & opening balance", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                if (filteredAccounts.isNotEmpty()) {
                    val totalPositiveCash = snapshot.accounts.sumOf { it.currentBalance.coerceAtLeast(0.0) }.coerceAtLeast(0.01)
                    adaptiveSectionItems(filteredAccounts, accountKeys, "account", isWide) { acc, cardMod ->
                        val isFirstBank = acc == filteredAccounts.firstOrNull()
                        val bankAddTxMod = when {
                            isFirstBank && !allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_BANKS)
                            isFirstBank && allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_BANK_TX)
                            else -> Modifier
                        }
                        val shareFrac = (acc.currentBalance.coerceAtLeast(0.0) / totalPositiveCash).toFloat().coerceIn(0f, 1f)
                        val sharePct = (shareFrac * 100f).toInt()
                        val (bankC1, bankC2) = entitySwatchColors(acc.name, p)
                        val bankCardShape = RoundedCornerShape(22.dp)
                        Column(
                            modifier = cardMod
                                .fillMaxWidth()
                                .clip(bankCardShape)
                                .background(p.bgCard)
                                .border(BorderStroke(0.9.dp, bankC1.copy(alpha = if (p.isDark) 0.40f else 0.28f)), bankCardShape)
                                .clickable { onOpenAccountTx(acc) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(bankC1, bankC2)))
                            ) {
                                DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.85f, showWaves = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .border(0.8.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = com.samiy.financemanager.ui.theme.entityMonogram(acc.name),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            acc.name,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            when {
                                                abs(acc.currentBalance) < 0.01 -> "Zero balance"
                                                acc.currentBalance < 0.0 -> "Overdrawn"
                                                else -> "$sharePct% of your cash"
                                            },
                                            color = Color.White.copy(alpha = 0.80f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    TnumText(
                                        FinMngrFormat.formatInr(acc.currentBalance, privacyMasked),
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 15.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                AnimatedLinearProgressBar(
                                    progress = if (acc.currentBalance > 0.01) shareFrac else 0f,
                                    color = bankC1,
                                    trackColor = p.bgPill.copy(alpha = 0.72f),
                                    modifier = Modifier.fillMaxWidth().height(5.5.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val entryTextCol = if (p.isDark) Color.White else bankC1
                                        PillChip("+ Entry", entryTextCol, bankC1.copy(alpha = if (p.isDark) 0.30f else 0.14f), borderColor = bankC1.copy(alpha = if (p.isDark) 0.55f else 0.28f), modifier = bankAddTxMod, minTouchHeight = 30.dp) { onAddTxForAccount(acc) }
                                        if (allowVitalTableManagement) {
                                            PillChip("Edit", p.textSecondary, p.bgCardSecondary, minTouchHeight = 30.dp) { onEditAccount(acc) }
                                            PillChip("Delete", p.rose, p.redBg, minTouchHeight = 30.dp) { onDeleteAccount(acc) }
                                        }
                                    }
                                    Text(
                                        "History ›",
                                        color = p.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.LOANS) {
                item("loans_hdr", contentType = "hdr") {
                    SectionHeaderRow(
                        title = if ((nonZeroOnly || debouncedQuery.isNotBlank()) && filteredLoans.size != snapshot.loans.size) {
                            "Loans & Money Owed (${filteredLoans.size}/${snapshot.loans.size})"
                        } else {
                            "Loans & Money Owed (${filteredLoans.size})"
                        },
                        trailingText = if (allowVitalTableManagement) null else "Debt: ${FinMngrFormat.formatInr(snapshot.totalLoanDebt, privacyMasked, 0)}",
                        trailingColor = if (snapshot.totalLoanDebt > 0.01) p.rose else p.mint,
                        actionLabel = if (allowVitalTableManagement) "+ Loan" else null,
                        onAction = if (allowVitalTableManagement) onAddLoan else null,
                        modifier = if (!allowVitalTableManagement && filteredLoans.isEmpty()) Modifier.tourAnchor(TourTarget.ACCOUNTS_LOANS) else Modifier,
                        actionModifier = if (allowVitalTableManagement) Modifier.tourAnchor(TourTarget.ACCOUNTS_LOANS) else Modifier
                    )
                }
                if (filteredLoans.isEmpty() && snapshot.loans.isNotEmpty()) {
                    item("loans_filtered_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = { toggleNonZero(false); accountsQuery = "" }) {
                            Text(
                                if (nonZeroOnly && debouncedQuery.isBlank()) {
                                    "All ${snapshot.loans.size} loans have ₹0 balance — tap to show all"
                                } else {
                                    "No matching loans — tap to clear filters"
                                },
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else if (snapshot.loans.isEmpty() && allowVitalTableManagement) {
                    item("loans_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = onAddLoan) {
                            Text("No loans yet — tap to add a loan or person", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                if (filteredLoans.isNotEmpty()) {
                    adaptiveSectionItems(filteredLoans, loanKeys, "loan", isWide) { ln, cardMod ->
                        val badge = when {
                            ln.name.equals("CREDIT CARD", true) -> "Auto-tracks cards · Due ${FinMngrFormat.formatCompactInr(snapshot.creditCardDueAmount, privacyMasked)}"
                            ln.name.equals("PAYMENT", true) -> "Auto-tracks card payments (${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)})"
                            ln.isDebt -> "You owe"
                            ln.outstanding > 0 -> "Owed to you"
                            else -> "All settled"
                        }
                        val isFirstLoan = ln == filteredLoans.firstOrNull()
                        val loanAddTxMod = when {
                            isFirstLoan && !allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_LOANS)
                            isFirstLoan && allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_LOAN_TX)
                            else -> Modifier
                        }
                        val valColor = when {
                            abs(ln.outstanding) < 0.01 -> p.textMuted
                            ln.isDebt -> p.rose
                            else -> p.mint
                        }
                        val badgeOverride = when {
                            abs(ln.outstanding) < 0.01 -> Color(0xFF475569) to Color(0xFF1E293B)
                            ln.isDebt -> Color(0xFFE11D48) to Color(0xFF9F1239)
                            else -> Color(0xFF0D9488) to Color(0xFF065F46)
                        }
                        val loanCardShape = RoundedCornerShape(22.dp)
                        Column(
                            modifier = cardMod
                                .fillMaxWidth()
                                .clip(loanCardShape)
                                .background(p.bgCard)
                                .border(BorderStroke(0.9.dp, badgeOverride.first.copy(alpha = if (p.isDark) 0.42f else 0.28f)), loanCardShape)
                                .clickable { onOpenLoanTx(ln) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.linearGradient(listOf(badgeOverride.first, badgeOverride.second)))
                            ) {
                                DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.80f)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.20f))
                                            .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = com.samiy.financemanager.ui.theme.entityMonogram(ln.name),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ln.name,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            badge,
                                            color = Color.White.copy(alpha = 0.84f),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TnumText(
                                        FinMngrFormat.formatInr(ln.outstanding, privacyMasked),
                                        color = Color.White,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val entryTextCol = if (p.isDark) Color.White else badgeOverride.first
                                    PillChip("+ Entry", entryTextCol, badgeOverride.first.copy(alpha = if (p.isDark) 0.28f else 0.14f), borderColor = badgeOverride.first.copy(alpha = if (p.isDark) 0.50f else 0.28f), modifier = loanAddTxMod, minTouchHeight = 30.dp) { onAddTxForLoan(ln) }
                                    if (allowVitalTableManagement) {
                                        PillChip("Edit", p.textSecondary, p.bgCardSecondary, minTouchHeight = 30.dp) { onEditLoan(ln) }
                                        PillChip("Delete", p.rose, p.redBg, minTouchHeight = 30.dp) { onDeleteLoan(ln) }
                                    }
                                }
                                Text(
                                    "History ›",
                                    color = p.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.CARDS) {
                item("cards_hdr", contentType = "hdr") {
                    SectionHeaderRow(
                        title = if ((nonZeroOnly || debouncedQuery.isNotBlank()) && filteredCards.size != snapshot.creditCards.size) {
                            "Credit Cards (${filteredCards.size}/${snapshot.creditCards.size})"
                        } else {
                            "Credit Cards (${filteredCards.size})"
                        },
                        trailingText = "Due: ${FinMngrFormat.formatInr(snapshot.creditCardDueAmount, privacyMasked, 0)}",
                        trailingColor = if (snapshot.creditCardDueAmount > 0.01) p.amber else p.mint,
                        actionLabel = "+ Add Card",
                        onAction = onAddCard,
                        actionModifier = Modifier.tourAnchor(TourTarget.ACCOUNTS_CARDS)
                    )
                }
                if (filteredCards.isEmpty() && snapshot.creditCards.isNotEmpty()) {
                    item("cards_filtered_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = { toggleNonZero(false); accountsQuery = "" }) {
                            Text(
                                if (nonZeroOnly && debouncedQuery.isBlank()) {
                                    "All ${snapshot.creditCards.size} credit cards have ₹0 billed & unbilled — tap to show all"
                                } else {
                                    "No matching credit cards — tap to clear filters"
                                },
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else if (snapshot.creditCards.isEmpty()) {
                    item("cards_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = onAddCard) {
                            Text("No credit cards yet — tap to add a card & due date", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                adaptiveSectionItems(filteredCards, cardKeys, "card", isWide) { card, cardMod ->
                    val cardTotal = card.billedAmount + card.unbilledAmount
                    val statusTag = when {
                        card.isOverdue -> "Overdue" to Color(0xFFFFB2C4)
                        card.isDueSoon -> "Due Soon" to Color(0xFFFFE082)
                        card.isPaid -> "Paid" to Color(0xFF7BFFCF)
                        else -> card.status to Color(0xFFFFE082)
                    }
                    val (faceTop, faceBot) = creditCardGradient(card.cardName)
                    val cardShape = RoundedCornerShape(24.dp)
                    val metallicAccent = when {
                        card.isDueSoon || card.isOverdue -> p.rose
                        card.isPaid -> p.mint
                        else -> p.amber
                    }
                    Column(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(p.bgCard)
                            .border(
                                BorderStroke(
                                    0.95.dp,
                                    faceTop.copy(alpha = if (p.isDark) 0.45f else 0.30f)
                                ),
                                cardShape
                            )
                            .clickable { onOpenCardTx(card) }
                    ) {
                        // Full-width physical metallic Credit Card face!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(faceTop, faceBot)))
                        ) {
                            DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.95f, showWaves = true)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        CreditCardChipBadge(card.cardName, metallicAccent)
                                        Text(
                                            card.cardName,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    PillChip(
                                        label = statusTag.first,
                                        textColor = Color.White,
                                        containerColor = Color.White.copy(alpha = 0.22f),
                                        borderColor = Color.White.copy(alpha = 0.32f),
                                        dotColor = statusTag.second
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    val daysRem = card.daysRemaining
                                    val dueSuffix = if (!card.isPaid && daysRem != null && daysRem in -30..30) {
                                        if (daysRem < 0) " · ${-daysRem}d overdue" else " · in ${daysRem}d"
                                    } else ""
                                    Column {
                                        Text("DUE DATE", color = Color.White.copy(alpha = 0.65f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                                        Text(
                                            "${card.dueDate.ifBlank { "—" }}$dueSuffix",
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("TOTAL BALANCE", color = Color.White.copy(alpha = 0.65f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                                        TnumText(
                                            FinMngrFormat.formatInr(cardTotal, privacyMasked),
                                            Color.White,
                                            19.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        // Clean rounded tray underneath card face
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (cardTotal > 0.01) {
                                val billedFrac = (card.billedAmount / cardTotal).toFloat().coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(modifier = Modifier.size(7.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.rose))
                                            TnumText("Billed ${FinMngrFormat.formatCompactInr(card.billedAmount, privacyMasked)}", p.textPrimary, 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(modifier = Modifier.size(7.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.amber))
                                            TnumText("Unbilled ${FinMngrFormat.formatCompactInr(card.unbilledAmount, privacyMasked)}", p.textPrimary, 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(p.bgPill),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (billedFrac > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .weight(billedFrac)
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(Brush.horizontalGradient(listOf(p.rose, Color(0xFFFF9B54))))
                                            )
                                        }
                                        val unbFrac = (1f - billedFrac).coerceAtLeast(0f)
                                        if (unbFrac > 0.01f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .weight(unbFrac)
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(p.amber)
                                            )
                                        }
                                    }
                                }
                            }
                            val cardAddTxMod = if (card == filteredCards.firstOrNull()) Modifier.tourAnchor(TourTarget.ACCOUNTS_CARD_TX) else Modifier
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (card.billedAmount > 0.01 && onPayCardBill != null) {
                                    PillChip(
                                        label = "Pay Bill",
                                        textColor = Color.White,
                                        containerColor = faceTop,
                                        minTouchHeight = 30.dp
                                    ) { onPayCardBill(card) }
                                }
                                PillChip("+ Entry", p.accentCyan, p.accentBg, minTouchHeight = 30.dp, modifier = cardAddTxMod) { onAddTxForCard(card) }
                                if (card.unbilledAmount > 0) {
                                    PillChip("Mark Billed", p.amber, p.amberBg, minTouchHeight = 30.dp) { onMarkCardBilled(card) }
                                }
                                if (card.billedAmount > 0 || !card.isPaid) {
                                    PillChip("Mark Paid", p.mint, p.greenBg, minTouchHeight = 30.dp) { onMarkCardPaid(card) }
                                }
                                PillChip("Edit", p.textSecondary, p.bgCardSecondary, minTouchHeight = 30.dp) { onEditCard(card) }
                                PillChip("History", p.textSecondary, p.bgCardSecondary, minTouchHeight = 30.dp) { onOpenCardTx(card) }
                            }
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.SIPS) {
                item("sips_hdr", contentType = "hdr") {
                    SectionHeaderRow(
                        "Monthly SIPs (${filteredSips.size}) • ${FinMngrFormat.formatInr(snapshot.totalSipMonthly, privacyMasked, 0)}/mo",
                        actionLabel = "+ Add SIP",
                        onAction = onAddSip,
                        actionModifier = Modifier.tourAnchor(TourTarget.ACCOUNTS_SIPS)
                    )
                }
                if (filteredSips.isEmpty() && snapshot.sips.isNotEmpty()) {
                    item("sips_filtered_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = { accountsQuery = "" }) {
                            Text("No matching SIPs — tap to clear search", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                } else if (snapshot.sips.isEmpty()) {
                    item("sips_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = onAddSip) {
                            Text("No recurring SIPs tracked yet — tap to add a SIP plan", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                adaptiveSectionItems(filteredSips, sipKeys, "sip", isWide) { sip, cardMod ->
                    val curPaid = sip.currentStatus.equals("Paid", true)
                    val nextPaid = sip.nextStatus.equals("Paid", true)
                    val (sipTop, sipBot) = if (curPaid) Color(0xFF0D9488) to Color(0xFF065F46) else Color(0xFF4F46E5) to Color(0xFF6D28D9)
                    val sipShape = RoundedCornerShape(22.dp)
                    Column(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(sipShape)
                            .background(p.bgCard)
                            .border(BorderStroke(0.9.dp, sipTop.copy(alpha = if (p.isDark) 0.42f else 0.28f)), sipShape)
                            .clickable { onEditSip(sip) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.linearGradient(listOf(sipTop, sipBot)))
                        ) {
                            DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.80f)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.20f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(com.samiy.financemanager.ui.theme.entityMonogram(sip.fundName), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sip.fundName, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${sip.role} · ${sip.bankAccount} · ${sip.platform}", color = Color.White.copy(alpha = 0.80f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TnumText("${FinMngrFormat.formatInr(sip.currentSip, privacyMasked, 0)}/mo", Color.White, 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Clear 2-step monthly status timeline
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PillChip(
                                    label = "${if (curPaid) "✓" else "○"} ${sip.currentMonth.ifBlank { "Now" }}: ${sip.currentStatus}",
                                    textColor = if (curPaid) p.mint else p.amber,
                                    containerColor = if (curPaid) p.greenBg else p.amberBg,
                                    borderColor = (if (curPaid) p.mint else p.amber).copy(alpha = 0.45f),
                                    minTouchHeight = 30.dp,
                                    modifier = Modifier.weight(1f)
                                ) { onToggleCurrentSip(sip) }
                                Text("→", color = p.textMuted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                PillChip(
                                    label = "${if (nextPaid) "✓" else "○"} ${sip.nextMonth.ifBlank { "Next" }}: ${sip.nextStatus}",
                                    textColor = if (nextPaid) p.mint else p.textSecondary,
                                    containerColor = if (nextPaid) p.greenBg else p.bgPill,
                                    minTouchHeight = 30.dp,
                                    modifier = Modifier.weight(1f)
                                ) { onToggleNextSip(sip) }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PillChip("Advance Cycle ›", p.sky, p.blueBg, minTouchHeight = 30.dp) { onAdvanceSip(sip) }
                                PillChip("Edit", p.textSecondary, p.bgCardSecondary, minTouchHeight = 30.dp, modifier = Modifier.width(58.dp)) { onEditSip(sip) }
                                PillChip("Delete", p.rose, p.redBg, minTouchHeight = 30.dp, modifier = Modifier.width(68.dp)) { onDeleteSip(sip) }
                            }
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.GOALS) {
                item("goals_hdr", contentType = "hdr") {
                    SectionHeaderRow(
                        "Financial Goals (${filteredGoals.size})",
                        actionLabel = "+ Add Goal",
                        onAction = onAddGoal,
                        actionModifier = Modifier.tourAnchor(TourTarget.ACCOUNTS_GOALS)
                    )
                }
                if (filteredGoals.isEmpty() && snapshot.goals.isNotEmpty()) {
                    item("goals_filtered_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = { accountsQuery = "" }) {
                            Text("No matching goals — tap to clear search", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                } else if (snapshot.goals.isEmpty()) {
                    item("goals_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = onAddGoal) {
                            Text("No financial goals yet — tap to add a savings target", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                adaptiveSectionItems(filteredGoals, goalKeys, "goal", isWide) { goal, cardMod ->
                    val pct = if (goal.targetAmount > 0) ((goal.resolvedCurrent / goal.targetAmount) * 100.0).coerceIn(0.0, 999.0) else goal.achievedPercent
                    val series = playfulSeriesColors(p)
                    val goalIdx = filteredGoals.indexOf(goal).coerceAtLeast(0)
                    val goalColor = if (pct >= 100.0) p.mint else series[(goalIdx + 1) % series.size]
                    val goalShape = RoundedCornerShape(22.dp)
                    val milestoneText = when {
                        pct >= 100.0 -> "Goal achieved — nicely saved!"
                        pct >= 75.0 -> "Almost there — keep pushing!"
                        pct >= 50.0 -> "Over halfway funded!"
                        else -> "Off to a great start"
                    }
                    Box(
                        modifier = cardMod
                            .fillMaxWidth()
                            .clip(goalShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        goalColor.copy(alpha = if (p.isDark) 0.16f else 0.10f),
                                        p.bgCard
                                    )
                                )
                            )
                            .border(0.95.dp, goalColor.copy(alpha = if (p.isDark) 0.40f else 0.28f), goalShape)
                            .clickable { onInspectGoal(goal) }
                    ) {
                        if (pct >= 100.0) {
                            VectorSparkles(
                                color = p.mint.copy(alpha = 0.85f),
                                modifier = Modifier.align(Alignment.TopEnd).size(52.dp).padding(6.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                CompactProgressRing(
                                    progress = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                                    ringColor = goalColor,
                                    centerLabel = "${pct.toInt().coerceAtMost(999)}%",
                                    size = 62.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(goal.name, color = p.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        if (pct >= 100.0) {
                                            PillChip("Funded!", p.onColor(p.mint), p.mint)
                                        }
                                    }
                                    Text(goal.contributionSummary, color = p.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val remaining = (goal.targetAmount - goal.resolvedCurrent).coerceAtLeast(0.0)
                                    Text(
                                        if (remaining <= 0.01) milestoneText
                                        else "$milestoneText · ${FinMngrFormat.formatCompactInr(remaining, privacyMasked)} left",
                                        color = if (remaining <= 0.01) p.mint else goalColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            AnimatedLinearProgressBar(
                                progress = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                                color = goalColor,
                                trackColor = p.bgPill.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth().height(7.dp)
                            )
                            Spacer(Modifier.weight(1f))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                TnumText(
                                    "${FinMngrFormat.formatInr(goal.resolvedCurrent, privacyMasked, 0)} / ${FinMngrFormat.formatInr(goal.targetAmount, privacyMasked, 0)}",
                                    p.textPrimary,
                                    12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PillChip("Edit", p.sky, p.blueBg, minTouchHeight = 30.dp, modifier = Modifier.width(58.dp)) { onEditGoal(goal) }
                                    PillChip("Delete", p.rose, p.redBg, minTouchHeight = 30.dp, modifier = Modifier.width(68.dp)) { onDeleteGoal(goal) }
                                }
                            }
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.INSURANCE) {
                item("ins_shield") {
                    val pct = if (snapshot.totalAnnualInsurancePremiums > 0) {
                        (snapshot.insuranceFundedAmount / snapshot.totalAnnualInsurancePremiums) * 100.0
                    } else 0.0
                    val shieldColors = if (pct >= 100) listOf(Color(0xFF0D9488), Color(0xFF059669)) else listOf(Color(0xFF0284C7), Color(0xFF4F46E5))
                    val shieldShape = RoundedCornerShape(22.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shieldShape)
                            .background(Brush.horizontalGradient(shieldColors))
                    ) {
                        DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.85f)
                        if (pct >= 100) {
                            VectorSparkles(Color(0xFF96FFE0), Modifier.align(Alignment.CenterEnd).size(64.dp).padding(end = 10.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactProgressRing(
                                progress = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                                ringColor = Color.White,
                                centerLabel = "${pct.toInt().coerceAtMost(999)}%",
                                size = 58.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Annual Insurance Shield", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "Saved ${FinMngrFormat.formatInr(snapshot.insuranceFundedAmount, privacyMasked, 0)} of ${FinMngrFormat.formatInr(snapshot.totalAnnualInsurancePremiums, privacyMasked, 0)} / year",
                                    color = Color.White.copy(alpha = 0.84f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                item("ins_hdr") {
                    SectionHeaderRow(
                        "Insurance Policies (${filteredInsurance.size})",
                        actionLabel = "+ Add Policy",
                        onAction = onAddPolicy,
                        actionModifier = Modifier.tourAnchor(TourTarget.ACCOUNTS_INSURANCE)
                    )
                }
                if (filteredInsurance.isEmpty() && snapshot.insurance.isNotEmpty()) {
                    item("ins_filtered_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = { accountsQuery = "" }) {
                            Text("No matching policies — tap to clear search", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                } else if (snapshot.insurance.isEmpty()) {
                    item("ins_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = onAddPolicy) {
                            Text("No insurance policies tracked yet — tap to add a policy & due date", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                adaptiveSectionItems(filteredInsurance, policyKeys, "insurance", isWide) { pol, cardMod ->
                    val polAccent = if (pol.isMatured) p.mint else if (pol.isOverdue) p.rose else if (pol.isDueSoon) p.amber else p.sky
                    GlassCard(
                        modifier = cardMod,
                        tone = if (pol.isMatured) CardTone.EMERALD else if (pol.isOverdue) CardTone.ROSE else if (pol.isDueSoon) CardTone.AMBER else CardTone.SKY,
                        contentPadding = 15.dp,
                        onClick = { onEditPolicy(pol, false) }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(polAccent, p.violet))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(FinMngrIcons.Shield, null, tint = Color.White, modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${pol.subCategory.ifBlank { "Policy" }} • #${pol.policyNumber}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val polDays = pol.daysRemaining
                                    if (pol.isMatured) {
                                        PillChip("Matured", p.mint, p.greenBg)
                                    } else if (polDays != null && polDays in -30..45) {
                                        PillChip(
                                            if (polDays < 0) "${-polDays}d late" else "${polDays}d",
                                            if (polDays < 0) p.rose else p.amber,
                                            if (polDays < 0) p.redBg else p.amberBg
                                        )
                                    }
                                }
                                Text(
                                    if (pol.isMatured) "Stopped / Fully Paid"
                                    else "Due: ${pol.formattedDueDate.ifBlank { "—" }} • Last Paid: ${pol.formattedLastPaid.ifBlank { "N/A" }}",
                                    color = if (pol.isMatured) p.mint else p.textMuted,
                                    fontSize = 11.sp
                                )
                                if (pol.sumAssured > 0.01) {
                                    Spacer(Modifier.height(4.dp))
                                    PillChip(
                                        label = "Cover ${FinMngrFormat.formatCompactInr(pol.sumAssured, privacyMasked)}",
                                        textColor = polAccent,
                                        containerColor = polAccent.copy(alpha = if (p.isDark) 0.16f else 0.12f)
                                    )
                                }
                            }
                            TnumText(FinMngrFormat.formatInr(pol.premiumAmount, privacyMasked, 0), p.textPrimary, 14.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(0.6.dp).background(p.border))
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillChip("Edit", p.sky, p.blueBg, minTouchHeight = 30.dp, modifier = Modifier.width(58.dp)) { onEditPolicy(pol, false) }
                            if (!pol.isMatured) {
                                PillChip("Mark Paid +1 Yr", p.mint, p.greenBg, minTouchHeight = 30.dp) { onEditPolicy(pol, true) }
                            }
                        }
                    }
                }
            }

            item("acc_footer") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Text("FinMngr v${snapshot.appVersion}", color = p.textMuted, fontSize = 11.sp)
                }
            }
        }

        PlatformLazyListScrollbar(listState)
    }
}

@Composable
private fun CreditCardChipBadge(cardName: String, accent: Color) {
    val (cardTop, cardBot) = creditCardGradient(cardName)
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(31.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(cardTop, cardBot)))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle metallic gold chip rectangle
            drawRoundRect(
                color = Color(0xFFE0BA63).copy(alpha = 0.88f),
                topLeft = Offset(size.width * 0.14f, size.height * 0.34f),
                size = Size(size.width * 0.24f, size.height * 0.30f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Dual overlapping contactless brand circles
            val r = size.height * 0.16f
            val cy = size.height * 0.68f
            drawCircle(color = accent.copy(alpha = 0.85f), radius = r, center = Offset(size.width * 0.72f, cy))
            drawCircle(color = Color.White.copy(alpha = 0.45f), radius = r, center = Offset(size.width * 0.82f, cy))
        }
    }
}

@Composable
private fun CompactProgressRing(
    progress: Float,
    ringColor: Color,
    centerLabel: String,
    size: Dp
) {
    val p = FinMngrThemeTokens.palette
    val anim by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "compact_ring"
    )
    val isComplete = progress >= 0.999f
    val pulseAlpha = if (isComplete) {
        val inf = rememberInfiniteTransition(label = "goal_pulse")
        inf.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.42f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "goal_pulse_alpha"
        ).value
    } else 0f
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.5.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            if (pulseAlpha > 0f) {
                drawCircle(
                    color = ringColor.copy(alpha = pulseAlpha),
                    radius = (this.size.minDimension / 2f)
                )
            }
            drawArc(
                color = p.bgPill,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (anim > 0.005f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = anim * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        TnumText(centerLabel, color = ringColor, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    trailingText: String? = null,
    trailingColor: Color? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actionModifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth().height(34.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = p.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            modifier = Modifier.weight(1f)
        )
        if (trailingText != null) {
            TnumText(trailingText, trailingColor ?: p.mint, 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
        if (actionLabel != null && onAction != null) {
            PillChip(actionLabel, p.accentCyan, p.accentBg, modifier = actionModifier, minTouchHeight = 30.dp, onClick = onAction)
        }
    }
}

private fun <T> androidx.compose.foundation.lazy.LazyListScope.adaptiveSectionItems(
    items: List<T>,
    keys: List<String>,
    contentType: String,
    isWide: Boolean,
    itemContent: @Composable (item: T, cardModifier: Modifier) -> Unit
) {
    if (!isWide) {
        itemsIndexed(
            items = items,
            key = { idx, _ -> keys[idx] },
            contentType = { _, _ -> contentType }
        ) { _, item ->
            itemContent(item, Modifier.animateItem())
        }
        return
    }
                        if (items.size == 1) {
                            item("single_${keys.first()}", contentType = contentType) {
                                itemContent(items.first(), Modifier.animateItem())
                            }
                            return
                        }
                        val pairCount = (items.size + 1) / 2
    items(
        count = pairCount,
        key = { rowIdx ->
            val firstIdx = rowIdx * 2
            val secondIdx = firstIdx + 1
            if (secondIdx < keys.size) "${keys[firstIdx]}|${keys[secondIdx]}" else keys[firstIdx]
        },
        contentType = { contentType }
    ) { rowIdx ->
        val firstIdx = rowIdx * 2
        val secondIdx = firstIdx + 1
        if (secondIdx < items.size) {
            Row(
                modifier = Modifier.animateItem().fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemContent(items[firstIdx], Modifier.weight(1f).fillMaxHeight())
                itemContent(items[secondIdx], Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Row(
                modifier = Modifier.animateItem().fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemContent(items[firstIdx], Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
