package com.samiy.financemanager.ui.dialogs

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.LocalTourAnchors
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.screens.PlanningSection
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.roundToInt


internal enum class GuideTopic(val label: String) {
    START("Start Here"),
    EXPENSES("Add & Fix Expenses"),
    CHAT("Use Chat (Easiest)"),
    BUDGET("Monthly Budget"),
    HOLDINGS("Stocks & MF"),
    ACCOUNTS("Banks, Cards & Bills"),
    SAFETY("Hide Money, Sync & Updates")
}

internal data class GuideStepData(
    val title: String,
    val badge: String,
    val summary: String,
    val bullets: List<String> = emptyList(),
    val tourTarget: TourTarget? = null,
    val targetTab: FinMngrTab? = null,
    val chatSamples: List<String> = emptyList()
)

data class GuidedTourStep(
    val target: TourTarget,
    val title: String,
    val description: String,
    val exampleText: String,
    val tab: FinMngrTab,
    val icon: ImageVector,
    val badge: String,
    val planningSection: PlanningSection? = null,
    val scrollTarget: String? = null
)

fun buildGuidedTourSteps(
    sheetSyncEnabled: Boolean,
    holdingsEnabled: Boolean,
    allowVitalTableManagement: Boolean,
    driveSyncEnabled: Boolean,
    authLabel: String,
    sampleAccount: String = "",
    sampleCard: String = "",
    sampleSip: String = "",
    hasLoans: Boolean = false
): List<GuidedTourStep> {
    val acc1 = sampleAccount.ifBlank { "HDFC" }
    val card1 = sampleCard.ifBlank { "Amex" }
    val hasAccounts = sampleAccount.isNotBlank()
    val hasCards = sampleCard.isNotBlank()
    val sipShort = sampleSip.split(Regex("\\s+")).take(2).joinToString(" ").ifBlank { "Nifty 50" }
    val userHandle = authLabel.substringBefore('@').trim().takeIf {
        it.isNotBlank() && !it.equals("Sign In", true) && !it.equals("Live Sheet", true)
    }

    return buildList {
        add(
            GuidedTourStep(
                target = TourTarget.OVERVIEW_TAB,
                title = "Home: Your money at a glance",
                description = if (allowVitalTableManagement) {
                    "Your Home tab shows your total balance, bank cash, upcoming bill reminders, and recent spending. When starting fresh, a quick setup checklist appears right here."
                } else {
                    "Your Home tab shows total net worth across cash, investments, cards, and loans, plus 14-day bill reminders and recent transactions synced from your Google Sheet."
                },
                exampleText = if (allowVitalTableManagement) {
                    "Tip: Tap Cash, Cards, or Loans pills inside the top card to jump straight to them."
                } else {
                    "Tip: Pull down anytime on Overview to sync fresh changes from your Sheet & Drive."
                },
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.Dashboard,
                badge = "HOME"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.CHAT_BUTTON,
                title = "Chat: Type naturally to add or ask",
                description = if (allowVitalTableManagement) {
                    "Tap Chat anytime and type like texting a friend. Create accounts, loans, categories, set your budget, or log daily expensesâ€”100% locally on your device."
                } else {
                    "Tap Chat anytime and type like you text a friend. It runs 100% on your device with full privacy and fills everything in automatically."
                },
                exampleText = if (allowVitalTableManagement) {
                    "Try: \"450 swiggy $acc1\", \"add account Kotak balance 25000\", or \"add loan Car Loan 300000 8.5%\""
                } else {
                    "Try: \"450 swiggy $acc1\", \"mark $sipShort sip paid\", or \"credit card due?\""
                },
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.AutoAwesome,
                badge = "SMART CHAT"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.ADD_BUTTON,
                title = if (holdingsEnabled) "Quick +: Add payments or MF trades" else "Quick +: Add any payment manually",
                description = if (holdingsEnabled) {
                    "Prefer filling boxes yourself? Tap + to log an Expense, Income, or Transfer. When you are viewing Holdings, this same + button opens MF / Stock Trade entry."
                } else {
                    "Prefer filling boxes yourself? Tap + anytime to log an Expense, Income, or Transfer between your own banks and cards."
                },
                exampleText = "Tip: The amount box is already focused so you can start typing numbers right away.",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.Add,
                badge = "QUICK ADD"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.CYCLE_STRIP,
                title = "Daily Spend Bar: Always visible",
                description = "This live strip stays pinned at the top so you always see how many days remain in this month's cycle and what is safe to spend each day.",
                exampleText = "Tap this bar anytime to jump straight to your full Cycle & Budget screen.",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.SwapHoriz,
                badge = "DAILY PACE"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.CYCLE_ACTIONS,
                title = if (allowVitalTableManagement) "Cycle: Budget, cycle date & categories" else "Cycle: Monthly budget & trends",
                description = if (allowVitalTableManagement) {
                    "Tap Cycle or Set Budget right here to choose your monthly limit and the exact day your cycle starts (1stâ€“28th), or tap Categories to customize spending groups."
                } else {
                    "Track spent vs remaining budget, daily safe spend, category comparison vs last cycle, and historical cycle charts."
                },
                exampleText = "Tip: Scroll down on Cycle and tap any category or past cycle row to filter those payments in Ledger.",
                tab = FinMngrTab.CYCLE,
                icon = Icons.Rounded.Schedule,
                badge = "BUDGET & CYCLE"
            )
        )
        if (holdingsEnabled) {
            add(
                GuidedTourStep(
                    target = TourTarget.HOLDINGS_TAB,
                    title = "Holdings: Mutual Funds & Stocks",
                    description = "Track your portfolio valuation, total ROI %, 1-day gain/loss, asset allocation chart, and full trade historyâ€”with 1-tap live NAV refresh.",
                    exampleText = "Tip: Tap any scheme card to inspect its trade history or log a new buy/sell trade.",
                    tab = FinMngrTab.HOLDINGS,
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    badge = "INVESTMENTS"
                )
            )
        }
        add(
            GuidedTourStep(
                target = TourTarget.LEDGER_TAB,
                title = "Ledger: Complete passbook & search",
                description = "Your searchable history of every payment. Use 1-tap All / Expense / Income / Transfer pills, filter by bank or cycle, export CSV, or tap any item to Edit, Repeat, or Delete.",
                exampleText = "Tip: Deleted something by mistake? Tap UNDO at the bottom right away.",
                tab = FinMngrTab.LEDGER,
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                badge = "PASSBOOK"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.ACCOUNTS_CATEGORIES,
                title = "Categories: Organize Income & Expense groups",
                description = if (allowVitalTableManagement) {
                    "Tap Manage Categories right here to add custom categories & sub-categories (like Food, Rent, Gym) so quick-pick chips and reports match your life."
                } else {
                    "Tap Manage Categories right here to add or organize transaction categories & sub-categories synced with your Google Sheet."
                },
                exampleText = "Tip: You can also type \"add category Lifestyle / Gym\" inside Chat.",
                tab = FinMngrTab.ACCOUNTS,
                icon = Icons.Rounded.Category,
                badge = "CATEGORIES",
                planningSection = PlanningSection.ALL,
                scrollTarget = "categories"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.ACCOUNTS_BANKS,
                title = if (allowVitalTableManagement) "Banks Tab: Add banks with + Account" else "Banks Tab: Log Tx directly",
                description = if (allowVitalTableManagement) {
                    "Use the separate Banks section chip to manage only your banks â€” tap + Account to add a bank with a starting balance, Edit/Delete anytime, or inspect its ledger."
                } else {
                    "Use the separate Banks section chip to view your banks â€” tap + Add Tx directly on any Bank card to log a payment or income pre-filled for that bank."
                },
                exampleText = if (allowVitalTableManagement) {
                    "Chat shortcut: \"add account Kotak balance 25000\" or \"open banks\""
                } else {
                    "Tip: Use Transfer inside + Add Tx to move money cleanly between two banks."
                },
                tab = FinMngrTab.ACCOUNTS,
                icon = Icons.Rounded.AccountBalance,
                badge = "BANKS",
                planningSection = PlanningSection.BANKS,
                scrollTarget = "banks"
            )
        )
        if (allowVitalTableManagement && hasAccounts) {
            add(
                GuidedTourStep(
                    target = TourTarget.ACCOUNTS_BANK_TX,
                    title = "Bank Quick Action: + Add Tx",
                    description = "Tap + Add Tx on any Bank card to immediately log a payment or deposit pre-filled with that exact bank.",
                    exampleText = "Try tapping Transactions next to it to inspect only that bank's entries.",
                    tab = FinMngrTab.ACCOUNTS,
                    icon = Icons.Rounded.Add,
                    badge = "BANK TX",
                    planningSection = PlanningSection.BANKS,
                    scrollTarget = "banks"
                )
            )
        }
        add(
            GuidedTourStep(
                target = TourTarget.ACCOUNTS_LOANS,
                title = if (allowVitalTableManagement) "Loans Tab: + Loan / Ledger" else "Loans Tab: Log Tx directly",
                description = if (allowVitalTableManagement) {
                    "Use the separate Loans section chip to keep debts and receivables separate from Banks â€” tap + Loan / Ledger to add a Loan (Debt & interest %) or Receivable, Edit or Delete anytime."
                } else {
                    "Use the separate Loans section chip to view loans & card pools separately â€” tap + Add Tx right on a Loan card to record a borrowing, repayment, or credit settlement."
                },
                exampleText = if (allowVitalTableManagement) {
                    "Chat shortcut: \"add loan Car Loan 300000 8.5%\" or \"open loans\""
                } else {
                    "Tip: CREDIT CARD and PAYMENT totals show your live card dues."
                },
                tab = FinMngrTab.ACCOUNTS,
                icon = Icons.Rounded.SwapHoriz,
                badge = "LOANS",
                planningSection = PlanningSection.LOANS,
                scrollTarget = "loans"
            )
        )
        if (allowVitalTableManagement && hasLoans) {
            add(
                GuidedTourStep(
                    target = TourTarget.ACCOUNTS_LOAN_TX,
                    title = "Loan Quick Action: + Add Tx",
                    description = "Tap + Add Tx on any Loan card to record a repayment, EMI, or borrowing pre-filled for that loan.",
                    exampleText = "Tap Transactions next to it to see every movement on that loan.",
                    tab = FinMngrTab.ACCOUNTS,
                    icon = Icons.Rounded.Add,
                    badge = "LOAN TX",
                    planningSection = PlanningSection.LOANS,
                    scrollTarget = "loans"
                )
            )
        }
        add(
            GuidedTourStep(
                target = TourTarget.ACCOUNTS_CARDS,
                title = "Credit Cards: + Add Card, Billed & Pay",
                description = "Tap + Add Card to add a card with its due date. Card expenses track under Unbilled until you tap Bill Generated, and Mark Paid +1m settles your statement.",
                exampleText = "Try in Chat: \"Credit card due?\" or \"Mark $card1 card paid\"",
                tab = FinMngrTab.ACCOUNTS,
                icon = Icons.Rounded.CreditCard,
                badge = "CREDIT CARDS",
                planningSection = PlanningSection.CARDS,
                scrollTarget = "cards"
            )
        )
        if (hasCards) {
            add(
                GuidedTourStep(
                    target = TourTarget.ACCOUNTS_CARD_TX,
                    title = "Card Quick Action: + Add Tx",
                    description = "Tap + Add Tx on any Credit Card to log a swipe or bill payment tagged specifically to that card.",
                    exampleText = "Tap Transactions, Bill Generated, or Mark Paid +1m on the same row.",
                    tab = FinMngrTab.ACCOUNTS,
                    icon = Icons.Rounded.Add,
                    badge = "CARD TX",
                    planningSection = PlanningSection.CARDS,
                    scrollTarget = "cards"
                )
            )
        }
        add(
            GuidedTourStep(
                target = TourTarget.ACCOUNTS_SIPS,
                title = "SIP Tracer: Monthly Mutual Fund SIPs",
                description = "Tap + Add SIP to track monthly SIP amounts, linked bank & platform, toggle Paid / Not Paid each month, or tap Next Cycle â­ at month-end.",
                exampleText = "Try in Chat: \"Add sip 5000 Nifty 50 via $acc1\" or \"Mark $sipShort sip paid\"",
                tab = FinMngrTab.ACCOUNTS,
                icon = Icons.Rounded.Repeat,
                badge = "SIPS",
                planningSection = PlanningSection.SIPS,
                scrollTarget = "sips"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.ACCOUNTS_GOALS,
                title = "Financial Goals: Save for big targets",
                description = "Tap + Add Goal to create targets like Emergency Fund or Vacation with manual amounts or automatic % links to your bank accounts.",
                exampleText = "Try in Chat: \"Add goal Vacation target 2L\"",
                tab = FinMngrTab.ACCOUNTS,
                icon = Icons.Rounded.Flag,
                badge = "GOALS",
                planningSection = PlanningSection.GOALS,
                scrollTarget = "goals"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.ACCOUNTS_INSURANCE,
                title = "Insurance Policies & Annual Shield",
                description = "Tap + Add Policy to save policy due dates & premiums. The Annual Shield shows funded %, Home alerts you 14 days ahead, and Mark Paid +1 Yr rolls next year's date automatically.",
                exampleText = "Try in Chat: \"Insurance policies?\"",
                tab = FinMngrTab.ACCOUNTS,
                icon = Icons.Rounded.Shield,
                badge = "INSURANCE",
                planningSection = PlanningSection.INSURANCE,
                scrollTarget = "insurance"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.AUTH_BUTTON,
                title = when {
                    sheetSyncEnabled -> "Your Account: Master Sheet Sync"
                    driveSyncEnabled -> "Your Account: Google Drive Backup ON"
                    else -> "Your Account: Profile & Optional Backup"
                },
                description = when {
                    sheetSyncEnabled -> "Signed in${userHandle?.let { " as $it" } ?: ""} with live Google Sheets + Drive sync. Even offline edits wait safely in the top Q badge until your connection returns."
                    driveSyncEnabled -> "Signed in${userHandle?.let { " as $it" } ?: ""} with optional Google Drive backup enabled so your balances stay backed up privately on your own Google account."
                    else -> "Your data stays 100% locally on your device right now${userHandle?.let { " ($it)" } ?: ""}. Tap this pill anytime to switch Google accounts or turn on optional Drive backup."
                },
                exampleText = "Tip: Switching accounts keeps each account's local data completely separate.",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.AccountCircle,
                badge = "ACCOUNT & SYNC"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.GUIDE_BUTTON,
                title = "Guide Button: Reopen help anytime",
                description = "This purple Guide button stays visible right in the top bar on every screen. Tap it anytime to read step-by-step instructions, test Chat prompts, or replay this Tour.",
                exampleText = "Tip: Tap 'Point to this on screen â†’' inside any Guide topic to jump right back to that control.",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                badge = "USER GUIDE"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.MENU_BUTTON,
                title = "More Menu: Privacy, PIN, Sync & Updates",
                description = when {
                    sheetSyncEnabled -> "Open â‹® anytime to hide â‚¹ balances nearby, set a PIN lock, switch Light/Dark look, manage Categories, run Sheet/Drive or LAN Peer Sync, update the app, or replay this Tour."
                    driveSyncEnabled -> "Open â‹® anytime to hide â‚¹ balances nearby, set a PIN lock, switch Light/Dark look, manage Categories, sync Google Drive or LAN Peer Sync (Phone â†” PC), or update the app."
                    else -> "Open â‹® anytime to hide â‚¹ balances nearby, set a PIN lock, switch Light/Dark look, manage Categories, sync directly Phone â†” PC over Wi-Fi, or check for app updates."
                },
                exampleText = "Everything is readyâ€”enjoy using Finance Manager!",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.MoreVert,
                badge = "SETTINGS & HELP"
            )
        )
    }
}
