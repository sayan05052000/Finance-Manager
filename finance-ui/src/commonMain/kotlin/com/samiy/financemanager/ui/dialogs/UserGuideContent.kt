package com.samiy.financemanager.ui.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.screens.PlanningSection

internal enum class GuideTopic(val label: String) {
    START("Start Here"),
    EXPENSES("Expenses & Calculator"),
    CHAT("Use Chat (Easiest)"),
    BUDGET("Monthly Budget"),
    HOLDINGS("Stocks & MF"),
    ACCOUNTS("Banks, Cards & Bills"),
    SAFETY("Themes, PIN & Sync")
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
                    "Your Home tab brings together total balance, bank cash, upcoming bill reminders, and recent spending. When starting fresh, a quick setup checklist guides you step by step."
                } else {
                    "Your Home tab shows live net worth across cash, investments, cards, and loans, plus 14-day bill reminders and recent entries synced with your Google Sheet."
                },
                exampleText = if (allowVitalTableManagement) {
                    "Tip: Tap Cash, Cards, or Loans pills inside the top card to jump straight to them."
                } else {
                    "Tip: Pull down anytime on Overview to refresh changes from your Sheet & Drive."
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
                    "Tap Chat anytime and type like texting a friend. Create accounts, loans, categories, set your budget, or log daily expenses — 100% locally and privately on your device."
                } else {
                    "Tap Chat anytime and type like texting a friend. It runs 100% privately on your device with no external AI calls and fills everything in automatically."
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
                title = if (holdingsEnabled) "Quick +: Built-in calculator & Target Bal" else "Quick +: Calculator, Target Bal & Add",
                description = if (holdingsEnabled) {
                    "Tap + to log an Expense, Income, or Transfer using the full-width built-in calculator (+ − × ÷ ÷2, brackets & %). Use Target Bal ▾ to type the balance you want while keeping your chosen type, and More ▾ for Cycle or Transfer. On Holdings, + logs MF trades."
                } else {
                    "Tap + to log an Expense, Income, or Transfer with the full-width built-in calculator (+ − × ÷ ÷2, brackets & %). Use Target Bal ▾ to enter your desired end balance while keeping your chosen type, and expand More ▾ for Cycle or Transfer."
                },
                exampleText = "Try math right in the amount box: \"1000+18%\" or \"1800/2\" (4-decimal math, 2-decimal ledger save).",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.Add,
                badge = "QUICK ADD"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.CYCLE_STRIP,
                title = "Daily Spend Bar: Always visible",
                description = "This live strip stays pinned at the top so you always know how many days remain in this cycle and what is safe to spend each day.",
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
                    "Tap Cycle or Set Budget right here to pick your monthly limit (supports math like 45000+5000) and start day (1st–28th), or tap Categories to customize groups."
                } else {
                    "Track spent vs remaining budget, daily safe spend, category comparisons vs last cycle, and historical cycle charts."
                },
                exampleText = "Tip: Tap any category or past cycle card to inspect those exact payments in Ledger.",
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
                    description = "Track portfolio valuation, total ROI %, 1-day gain/loss, allocation chart, and full trade history — with 1-tap live NAV refresh and 4-decimal math inside trade inputs.",
                    exampleText = "Tip: Tap any scheme card to inspect its history or log a new buy/sell trade.",
                    tab = FinMngrTab.HOLDINGS,
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    badge = "INVESTMENTS"
                )
            )
        }
        add(
            GuidedTourStep(
                target = TourTarget.LEDGER_TAB,
                title = "Ledger: Passbook, search & swipe",
                description = "Search every payment, tap 1-tap All / Expense / Income / Transfer pills, or swipe any row right to Repeat for today and left to Delete (with tactile feedback & instant UNDO). Export CSV anytime.",
                exampleText = "Tip: Tap any row to view both sides of a transfer, Edit, Repeat, or Delete.",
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
                    "Keep banks separate from loans! Tap + Account to add a bank with a starting balance (math expressions allowed), Edit/Delete anytime, or turn on Non-Zero to hide ₹0 accounts."
                } else {
                    "Use the separate Banks tab to view balances — tap + Add Tx directly on any Bank card to log a payment or income pre-filled for that bank, or toggle Non-Zero to hide ₹0 cards."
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
                    exampleText = "Tip: Tap Transactions next to it to inspect only that bank's entries.",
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
                    "Keep debts and receivables separate from Banks — tap + Loan / Ledger to add a Loan (Debt & interest %) or Receivable with inline math, Edit or Delete anytime."
                } else {
                    "View loans & card pools separately from Banks — tap + Add Tx right on a Loan card to record a borrowing, repayment, or credit settlement."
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
                description = "Tap + Add Card to add a card with its due date. Card swipes stay under Unbilled until you tap Bill Generated, and Mark Paid +1m settles your statement.",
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
                description = "Tap + Add SIP to track monthly amounts, linked bank & platform, toggle Paid / Not Paid each month, or tap Next Cycle ⏭ at month-end.",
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
                description = "Tap + Add Goal to create targets like Emergency Fund or Vacation with manual amounts (math expressions supported) or automatic % links to bank accounts.",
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
                description = "Tap + Add Policy to save due dates & premiums. The Annual Shield shows funded %, Home alerts you 14 days ahead, and Mark Paid +1 Yr rolls next year's date automatically.",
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
                    sheetSyncEnabled -> "Signed in${userHandle?.let { " as $it" } ?: ""} with live Google Sheets + Drive sync. Offline edits wait safely in the top Q badge until your connection returns."
                    driveSyncEnabled -> "Signed in${userHandle?.let { " as $it" } ?: ""} with optional Google Drive backup enabled so your balances stay backed up privately on your own Google account."
                    else -> "Your data stays 100% locally on your device right now${userHandle?.let { " ($it)" } ?: ""}. Tap this pill anytime to switch Google accounts or enable optional Drive backup."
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
                description = "This purple Guide button stays visible right in the top bar on every screen. Tap it anytime to read topics, test Chat prompts, or replay this interactive tour.",
                exampleText = "Tip: Tap 'Point to this on screen →' inside any Guide card to jump right back to that control.",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                badge = "USER GUIDE"
            )
        )
        add(
            GuidedTourStep(
                target = TourTarget.MENU_BUTTON,
                title = "More Menu: 5 Themes, PIN, Sync & Updates",
                description = when {
                    sheetSyncEnabled -> "Open ⋮ to switch between 5 smooth Dark & Light themes, hide ₹ balances, set a secure PIN lock, manage Categories, run Sheet/Drive or LAN Peer Sync, and install 1-tap updates."
                    driveSyncEnabled -> "Open ⋮ to switch between 5 smooth Dark & Light themes, hide ₹ balances, set a secure PIN lock, manage Categories, sync Google Drive or LAN Peer Sync (Phone ↔ PC), and install updates."
                    else -> "Open ⋮ to switch between 5 smooth Dark & Light themes, hide ₹ balances, set a secure PIN lock, manage Categories, sync Phone ↔ PC over Wi-Fi, or check for 1-tap updates."
                },
                exampleText = "You're all set — tap Finish Tour to start tracking your money!",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.MoreVert,
                badge = "SETTINGS & HELP"
            )
        )
    }
}
