package com.samiy.financemanager.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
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
                val bankListSize = if (target != null) snapshot.accounts.size else filteredAccounts.size
                val bankRowCount = when {
                    bankListSize == 0 && allowVitalTableManagement -> 1
                    isWide -> (bankListSize + 1) / 2
                    else -> bankListSize
                }
                val scrollIdx = when (target) {
                    "categories" -> 1
                    "banks", "cards", "sips", "goals" -> 3
                    "loans" -> if (requestedSection == PlanningSection.ALL) 4 + bankRowCount else 3
                    "insurance" -> 4
                    else -> 0
                }
                listState.scrollToItem(scrollIdx.coerceAtLeast(0))
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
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
                        if (snapshot.totalLoanDebt > 0.01) CardTone.ROSE else CardTone.NEUTRAL,
                        m,
                        onClick = { section = PlanningSection.LOANS }
                    )
                }
                val ccKpi: @Composable (Modifier) -> Unit = { m ->
                    MetricKpiCard(
                        "Credit Card Due",
                        FinMngrFormat.formatInr(snapshot.creditCardDueAmount, privacyMasked, 0),
                        "Unb+Bill: ${FinMngrFormat.formatCompactInr(grossCc, privacyMasked)} • Pay: ${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)}",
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

            item("cat_tables_card", contentType = "setup") {
                GlassCard(
                    tone = CardTone.SKY,
                    contentPadding = 12.dp,
                    onClick = onOpenCategories
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (allowVitalTableManagement) {
                                    "Categories & Vital Tables (${snapshot.categories.sumOf { it.subCategories.size }} subcategories)"
                                } else {
                                    "Category Tables (${snapshot.categories.sumOf { it.subCategories.size }} subcategories)"
                                },
                                color = p.sky,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (allowVitalTableManagement) {
                                    "Manage Category Tables, Accounts, Loans & Budget structure offline/Drive"
                                } else {
                                    "Add or remove transaction categories & sub-categories (syncs to Google Sheets)"
                                },
                                color = p.textMuted,
                                fontSize = 11.sp
                            )
                        }
                        PillChip(
                            label = "Manage Categories",
                            textColor = p.accentCyan,
                            containerColor = p.greenBg,
                            modifier = Modifier.tourAnchor(TourTarget.ACCOUNTS_CATEGORIES)
                        ) { onOpenCategories() }
                    }
                }
            }

            item("section_chips", contentType = "chips") {
                val hasFilter = nonZeroOnly || debouncedQuery.isNotBlank()
                fun countLabel(filteredCount: Int, totalCount: Int): String =
                    if (hasFilter && filteredCount != totalCount) " ($filteredCount/$totalCount)" else " ($totalCount)"

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            PillChip(
                                label = "${s.title}$countTag",
                                textColor = if (active) p.accentCyan else p.textSecondary,
                                containerColor = if (active) p.accentBg else p.bgPill,
                                borderColor = if (active) p.accentCyan else p.border,
                                onClick = { section = s }
                            )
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
                            containerColor = if (nonZeroOnly) p.accentBg else p.bgPill,
                            dotColor = if (nonZeroOnly) p.accentCyan else null,
                            borderColor = if (nonZeroOnly) p.accentCyan else p.border,
                            minTouchHeight = 40.dp,
                            onClick = { toggleNonZero(!nonZeroOnly) }
                        )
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
                adaptiveSectionItems(filteredAccounts, accountKeys, "account", isWide) { acc, cardMod ->
                    GlassCard(modifier = cardMod, contentPadding = 12.dp, onClick = { onOpenAccountTx(acc) }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            EntityBadgeIcon(Icons.Rounded.AccountBalance, p.mint, p.greenBg, 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text("Tap to inspect account ledger", color = p.textMuted, fontSize = 10.5.sp)
                            }
                            TnumText(FinMngrFormat.formatInr(acc.currentBalance, privacyMasked), p.mint, 14.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        val isFirstBank = acc == filteredAccounts.firstOrNull()
                        val bankAddTxMod = when {
                            isFirstBank && !allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_BANKS)
                            isFirstBank && allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_BANK_TX)
                            else -> Modifier
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillChip("Transactions", p.sky, p.blueBg) { onOpenAccountTx(acc) }
                            PillChip("+ Add Tx", p.accentCyan, p.greenBg, modifier = bankAddTxMod) { onAddTxForAccount(acc) }
                            if (allowVitalTableManagement) {
                                PillChip("Edit", p.sky, p.blueBg) { onEditAccount(acc) }
                                PillChip("Delete", p.rose, p.redBg) { onDeleteAccount(acc) }
                            }
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.LOANS) {
                item("loans_hdr", contentType = "hdr") {
                    SectionHeaderRow(
                        title = if ((nonZeroOnly || debouncedQuery.isNotBlank()) && filteredLoans.size != snapshot.loans.size) {
                            "Loans & Receivables (${filteredLoans.size}/${snapshot.loans.size})"
                        } else {
                            "Loans & Receivables (${filteredLoans.size})"
                        },
                        trailingText = if (allowVitalTableManagement) null else "Debt: ${FinMngrFormat.formatInr(snapshot.totalLoanDebt, privacyMasked, 0)}",
                        actionLabel = if (allowVitalTableManagement) "+ Loan / Ledger" else null,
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
                                    "All ${snapshot.loans.size} loans/receivables have ₹0 balance — tap to show all"
                                } else {
                                    "No matching loans or receivables — tap to clear filters"
                                },
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else if (snapshot.loans.isEmpty() && allowVitalTableManagement) {
                    item("loans_empty", contentType = "empty") {
                        GlassCard(contentPadding = 12.dp, onClick = onAddLoan) {
                            Text("No loans or credit pools yet — tap to add a Loan / Receivable", color = p.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                adaptiveSectionItems(filteredLoans, loanKeys, "loan", isWide) { ln, cardMod ->
                    val badge = when {
                        ln.name.equals("CREDIT CARD", true) -> "CC Due: ${FinMngrFormat.formatCompactInr(snapshot.creditCardDueAmount, privacyMasked)}"
                        ln.name.equals("PAYMENT", true) -> "Offsets CC Due (${FinMngrFormat.formatCompactInr(snapshot.creditCardPaymentBalance, privacyMasked)})"
                        ln.isDebt -> "Debt"
                        ln.outstanding > 0 -> "Receivable"
                        else -> "Ledger"
                    }
                    GlassCard(modifier = cardMod, contentPadding = 12.dp, onClick = { onOpenLoanTx(ln) }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ln.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text("$badge • Tap to inspect", color = if (ln.isDebt) p.rose else p.sky, fontSize = 11.sp)
                            }
                            TnumText(FinMngrFormat.formatInr(ln.outstanding, privacyMasked), if (ln.isDebt) p.rose else p.mint, 13.5.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        val isFirstLoan = ln == filteredLoans.firstOrNull()
                        val loanAddTxMod = when {
                            isFirstLoan && !allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_LOANS)
                            isFirstLoan && allowVitalTableManagement -> Modifier.tourAnchor(TourTarget.ACCOUNTS_LOAN_TX)
                            else -> Modifier
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillChip("Transactions", p.sky, p.blueBg) { onOpenLoanTx(ln) }
                            PillChip("+ Add Tx", p.accentCyan, p.greenBg, modifier = loanAddTxMod) { onAddTxForLoan(ln) }
                            if (allowVitalTableManagement) {
                                PillChip("Edit", p.sky, p.blueBg) { onEditLoan(ln) }
                                PillChip("Delete", p.rose, p.redBg) { onDeleteLoan(ln) }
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
                        card.isOverdue -> "Overdue" to p.rose
                        card.isDueSoon -> "Due Soon" to p.amber
                        card.isPaid -> "Paid" to p.mint
                        else -> card.status to p.amber
                    }
                    GlassCard(modifier = cardMod, tone = if (card.isDueSoon || card.isOverdue) CardTone.ROSE else CardTone.AMBER, contentPadding = 14.dp, onClick = { onOpenCardTx(card) }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            EntityBadgeIcon(Icons.Rounded.CreditCard, if (card.isPaid) p.mint else p.amber, if (card.isPaid) p.greenBg else p.amberBg, 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(card.cardName, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    PillChip(
                                        label = statusTag.first,
                                        textColor = statusTag.second,
                                        containerColor = statusTag.second.copy(alpha = 0.14f)
                                    )
                                }
                                Text(
                                    "Due: ${card.dueDate.ifBlank { "—" }} • Unbilled: ${FinMngrFormat.formatInr(card.unbilledAmount, privacyMasked, 0)}",
                                    color = p.textSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    "Billed: ${FinMngrFormat.formatInr(card.billedAmount, privacyMasked, 0)}",
                                    color = if (card.billedAmount > 0) p.rose else p.mint,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                TnumText(FinMngrFormat.formatInr(cardTotal, privacyMasked), if (cardTotal <= 0.01) p.mint else p.rose, 14.sp)
                                Text("Billed + Unbilled", color = p.textMuted, fontSize = 10.sp)
                            }
                        }
                        if (cardTotal > 0.01) {
                            val billedFrac = (card.billedAmount / cardTotal).toFloat().coerceIn(0f, 1f)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(p.bgPill)
                            ) {
                                if (billedFrac > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(billedFrac)
                                            .background(p.rose)
                                    )
                                }
                                val unbFrac = (1f - billedFrac).coerceAtLeast(0f)
                                if (unbFrac > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .weight(unbFrac)
                                            .background(p.amber)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        val cardAddTxMod = if (card == filteredCards.firstOrNull()) Modifier.tourAnchor(TourTarget.ACCOUNTS_CARD_TX) else Modifier
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillChip("Transactions", p.sky, p.blueBg) { onOpenCardTx(card) }
                            PillChip("+ Add Tx", p.accentCyan, p.greenBg, modifier = cardAddTxMod) { onAddTxForCard(card) }
                            PillChip("Edit", p.textSecondary, p.bgPill, borderColor = p.border) { onEditCard(card) }
                            if (card.billedAmount > 0.01 && onPayCardBill != null) {
                                PillChip(
                                    label = "Pay Bill",
                                    textColor = p.accentCyan,
                                    containerColor = p.accentBg,
                                    borderColor = p.accentCyan.copy(alpha = 0.45f)
                                ) { onPayCardBill(card) }
                            }
                            if (card.unbilledAmount > 0) {
                                PillChip("Bill Generated", p.amber, p.amberBg) { onMarkCardBilled(card) }
                            }
                            if (card.billedAmount > 0 || !card.isPaid) {
                                PillChip("Mark Paid +1m", p.mint, p.greenBg) { onMarkCardPaid(card) }
                            }
                        }
                    }
                }
            }

            if (section == PlanningSection.ALL || section == PlanningSection.SIPS) {
                item("sips_hdr", contentType = "hdr") {
                    SectionHeaderRow(
                        "SIP Tracer (${filteredSips.size}) • ${FinMngrFormat.formatInr(snapshot.totalSipMonthly, privacyMasked, 0)}/mo",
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
                    GlassCard(modifier = cardMod, tone = CardTone.SKY, contentPadding = 14.dp, onClick = { onEditSip(sip) }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            EntityBadgeIcon(Icons.Rounded.Repeat, p.sky, p.blueBg, 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sip.fundName, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${sip.role} • ${sip.bankAccount} • ${sip.platform}", color = p.textMuted, fontSize = 11.sp)
                            }
                            TnumText(FinMngrFormat.formatInr(sip.currentSip, privacyMasked, 0), p.accentCyan, 14.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PillChip(
                                "${sip.currentMonth.ifBlank { "Current" }}: ${sip.currentStatus}",
                                if (curPaid) p.mint else p.amber,
                                if (curPaid) p.greenBg else p.amberBg,
                                borderColor = if (curPaid) p.mint.copy(alpha = 0.4f) else p.amber.copy(alpha = 0.4f)
                            ) { onToggleCurrentSip(sip) }
                            PillChip(
                                "${sip.nextMonth.ifBlank { "Next" }}: ${sip.nextStatus}",
                                if (nextPaid) p.mint else p.textSecondary,
                                if (nextPaid) p.greenBg else p.bgPill
                            ) { onToggleNextSip(sip) }
                            PillChip("Next Cycle ⏭", p.sky, p.blueBg) { onAdvanceSip(sip) }
                            IconButton(onClick = { onEditSip(sip) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Edit, "Edit SIP", tint = p.sky, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteSip(sip) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete SIP", tint = p.rose, modifier = Modifier.size(18.dp))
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
                    GlassCard(modifier = cardMod, tone = CardTone.VIOLET, contentPadding = 14.dp, onClick = { onInspectGoal(goal) }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            EntityBadgeIcon(Icons.Rounded.Flag, p.violet, p.purpleBg, 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(goal.name, color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(goal.contributionSummary, color = p.textMuted, fontSize = 11.sp)
                            }
                            TnumText("${FinMngrFormat.formatDecimal(pct, 1)}%", if (pct >= 100.0) p.mint else p.violet, 13.5.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        AnimatedLinearProgressBar(
                            progress = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                            color = if (pct >= 100.0) p.mint else p.violet,
                            trackColor = p.bgPill,
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TnumText(
                                "${FinMngrFormat.formatInr(goal.resolvedCurrent, privacyMasked, 0)} / ${FinMngrFormat.formatInr(goal.targetAmount, privacyMasked, 0)}",
                                p.textSecondary,
                                11.5.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillChip("Edit", p.sky, p.blueBg) { onEditGoal(goal) }
                                PillChip("Delete", p.rose, p.redBg) { onDeleteGoal(goal) }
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
                    GlassCard(tone = CardTone.EMERALD, contentPadding = 14.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Annual Insurance Shield", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            TnumText("${FinMngrFormat.formatDecimal(pct, 1)}% Funded", if (pct >= 100) p.mint else p.amber, 12.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        AnimatedLinearProgressBar(
                            progress = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                            color = if (pct >= 100) p.mint else p.amber,
                            trackColor = p.bgPill,
                            modifier = Modifier.fillMaxWidth().height(7.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Goal Corpus: ${FinMngrFormat.formatInr(snapshot.insuranceFundedAmount, privacyMasked, 0)} / Premiums: ${FinMngrFormat.formatInr(snapshot.totalAnnualInsurancePremiums, privacyMasked, 0)}",
                            color = p.textSecondary,
                            fontSize = 11.sp
                        )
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
                    GlassCard(modifier = cardMod, contentPadding = 14.dp, onClick = { onEditPolicy(pol, false) }) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            EntityBadgeIcon(Icons.Rounded.Shield, p.sky, p.blueBg, 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${pol.subCategory.ifBlank { "Policy" }} • #${pol.policyNumber}", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (pol.isMatured) "Stopped / Fully Paid"
                                    else "Due: ${pol.formattedDueDate.ifBlank { "—" }} • Last Paid: ${pol.formattedLastPaid.ifBlank { "N/A" }}",
                                    color = if (pol.isMatured) p.mint else p.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                            TnumText(FinMngrFormat.formatInr(pol.premiumAmount, privacyMasked, 0), p.sky, 13.5.sp)
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillChip("Edit", p.sky, p.blueBg) { onEditPolicy(pol, false) }
                            if (!pol.isMatured) {
                                PillChip("Mark Paid +1 Yr", p.mint, p.greenBg) { onEditPolicy(pol, true) }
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
private fun SectionHeaderRow(
    title: String,
    trailingText: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actionModifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (trailingText != null) {
            TnumText(trailingText, p.mint, 12.5.sp)
        }
        if (actionLabel != null && onAction != null) {
            PillChip(actionLabel, p.accentCyan, p.greenBg, modifier = actionModifier, borderColor = p.accentCyan.copy(alpha = 0.45f), onClick = onAction)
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
            itemContent(item, Modifier)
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
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemContent(items[firstIdx], Modifier.weight(1f).fillMaxHeight())
            if (secondIdx < items.size) {
                itemContent(items[secondIdx], Modifier.weight(1f).fillMaxHeight())
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
