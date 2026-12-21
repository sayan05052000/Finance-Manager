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

private enum class GuideTopic(val label: String) {
    START("Start Here"),
    EXPENSES("Add & Fix Expenses"),
    CHAT("Use Chat (Easiest)"),
    BUDGET("Monthly Budget"),
    HOLDINGS("Stocks & MF"),
    ACCOUNTS("Banks, Cards & Bills"),
    SAFETY("Hide Money, Sync & Updates")
}

private data class GuideStepData(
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
                    "Tap Chat anytime and type like texting a friend. Create accounts, loans, categories, set your budget, or log daily expenses—100% locally on your device."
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
                    "Tap Cycle or Set Budget right here to choose your monthly limit and the exact day your cycle starts (1st–28th), or tap Categories to customize spending groups."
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
                    description = "Track your portfolio valuation, total ROI %, 1-day gain/loss, asset allocation chart, and full trade history—with 1-tap live NAV refresh.",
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
                    "Use the separate Banks section chip to manage only your banks — tap + Account to add a bank with a starting balance, Edit/Delete anytime, or inspect its ledger."
                } else {
                    "Use the separate Banks section chip to view your banks — tap + Add Tx directly on any Bank card to log a payment or income pre-filled for that bank."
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
                    "Use the separate Loans section chip to keep debts and receivables separate from Banks — tap + Loan / Ledger to add a Loan (Debt & interest %) or Receivable, Edit or Delete anytime."
                } else {
                    "Use the separate Loans section chip to view loans & card pools separately — tap + Add Tx right on a Loan card to record a borrowing, repayment, or credit settlement."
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
                description = "Tap + Add SIP to track monthly SIP amounts, linked bank & platform, toggle Paid / Not Paid each month, or tap Next Cycle ⏭ at month-end.",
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
                exampleText = "Tip: Tap 'Point to this on screen →' inside any Guide topic to jump right back to that control.",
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
                    sheetSyncEnabled -> "Open ⋮ anytime to hide ₹ balances nearby, set a PIN lock, switch Light/Dark look, manage Categories, run Sheet/Drive or LAN Peer Sync, update the app, or replay this Tour."
                    driveSyncEnabled -> "Open ⋮ anytime to hide ₹ balances nearby, set a PIN lock, switch Light/Dark look, manage Categories, sync Google Drive or LAN Peer Sync (Phone ↔ PC), or update the app."
                    else -> "Open ⋮ anytime to hide ₹ balances nearby, set a PIN lock, switch Light/Dark look, manage Categories, sync directly Phone ↔ PC over Wi-Fi, or check for app updates."
                },
                exampleText = "Everything is ready—enjoy using Finance Manager!",
                tab = FinMngrTab.OVERVIEW,
                icon = Icons.Rounded.MoreVert,
                badge = "SETTINGS & HELP"
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserGuideDialog(
    sheetSyncEnabled: Boolean,
    holdingsEnabled: Boolean,
    allowVitalTableManagement: Boolean,
    driveSyncEnabled: Boolean,
    authLabel: String,
    tourSteps: List<GuidedTourStep>,
    sampleAccount: String,
    sampleCard: String,
    sampleSip: String,
    isMandatoryWelcome: Boolean = false,
    onStartInteractiveTour: (startStep: Int) -> Unit,
    onTryInChat: (String) -> Unit,
    onOpenTab: (FinMngrTab) -> Unit,
    onCheckForUpdate: (() -> Unit)? = null,
    onCompleteMandatoryGuide: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var selectedTopic by remember { mutableStateOf(GuideTopic.START) }
    val acc1 = sampleAccount.ifBlank { "HDFC" }
    val sipShort = sampleSip.split(Regex("\\s+")).take(2).joinToString(" ").ifBlank { "Nifty 50" }
    val card1 = sampleCard.ifBlank { "Amex" }
    val visibleTopics = remember(holdingsEnabled) {
        GuideTopic.entries.filter { holdingsEnabled || it != GuideTopic.HOLDINGS }
    }

    val sections = remember(sheetSyncEnabled, holdingsEnabled, allowVitalTableManagement, driveSyncEnabled, authLabel, acc1, sipShort, card1) {
        mapOf(
            GuideTopic.START to listOf(
                GuideStepData(
                    title = "Welcome! How this app works",
                    badge = "BASICS",
                    summary = "Everything opens fast from your device first and works even without internet.",
                    bullets = buildList {
                        add("• Home (Overview): Shows your balances, upcoming bills, and latest spending.")
                        add("• Chat button (top bar): Fastest way to record spending or ask 'how much budget is left?'.")
                        add("• + button: Classic form to enter a payment, income, or transfer manually.")
                        add("• Daily Strip (top bar): Always shows days left and safe ₹/day limit.")
                        if (holdingsEnabled) {
                            add("• Holdings tab: Live Mutual Fund & Stock valuation, ROI, and trades.")
                        }
                        add("• Three dots ⋮ (top right): Privacy hide, PIN lock, Light/Dark look, Backup & Updates.")
                    },
                    tourTarget = TourTarget.OVERVIEW_TAB
                ),
                if (allowVitalTableManagement) {
                    GuideStepData(
                        title = "First time here? Complete 5-step setup",
                        badge = "NEW ACCOUNT",
                        summary = "For your account, you create and own every table right inside the app (no spreadsheet needed):",
                        bullets = listOf(
                            "1. Categories: Tap Categories on Home (or in ⋮ / Cycle / Accounts) to add spending groups like Food, Rent, Travel.",
                            "2. + Bank Account: Add each bank/wallet and current balance from Home setup or Accounts → + Account.",
                            "3. + Loan / Receivable: Optional—track home/car EMIs, money lent to friends, or credit pools under Accounts → + Loan / Ledger.",
                            "4. Set Budget & Cycle Date: Tap Set Budget on Home (or Cycle) to pick your monthly spend limit and cycle start date (like the 1st or 6th).",
                            "5. Cards, SIPs, Goals & Insurance: Add these anytime under Accounts using + Add Card, + Add SIP, + Add Goal, or + Add Policy."
                        ),
                        tourTarget = TourTarget.OVERVIEW_TAB,
                        targetTab = FinMngrTab.ACCOUNTS
                    )
                } else {
                    GuideStepData(
                        title = "Live Google Sheet & Offline Queue",
                        badge = "SHEET OWNER",
                        summary = "Your master Google Sheet & Drive stay automatically synced across Phone and PC.",
                        bullets = listOf(
                            "• Edits made without internet wait safely in the orange Q badge in the top bar.",
                            "• Once online, pending updates upload automatically to keep your balances matched.",
                            "• Pull down on Overview (or tap Sync Sheet & Drive inside ⋮) anytime to refresh."
                        ),
                        tourTarget = TourTarget.AUTH_BUTTON
                    )
                }
            ),
            GuideTopic.EXPENSES to listOf(
                GuideStepData(
                    title = "How to add an expense or income",
                    badge = "STEP BY STEP",
                    summary = "Use either Chat or the + button — whichever feels easier.",
                    bullets = listOf(
                        "1. Tap + and type the amount right away (box focuses automatically).",
                        "2. Choose Expense (money spent), Income (salary/refund), or Transfer (moving money between your own banks).",
                        "3. Tap a quick Category pill (like Food or Travel) and pick which Bank or Card paid.",
                        "4. Tap Save — your bank balance updates right away."
                    ),
                    tourTarget = TourTarget.ADD_BUTTON
                ),
                GuideStepData(
                    title = "Moving money to another bank or paying a card bill",
                    badge = "TRANSFERS",
                    summary = "Moving money between your own accounts should not reduce your monthly budget!",
                    bullets = listOf(
                        "1. Pick Transfer (instead of Expense).",
                        "2. Under Paid From, pick the bank sending money.",
                        "3. Under Transfer To, pick the receiving bank or credit card — both sides update together automatically."
                    ),
                    tourTarget = TourTarget.ADD_BUTTON,
                    targetTab = FinMngrTab.LEDGER
                ),
                GuideStepData(
                    title = "Made a mistake? Search, filter, fix or repeat",
                    badge = "PASSBOOK",
                    summary = "Every transaction lives inside Ledger.",
                    bullets = listOf(
                        "• Use the top search box or 1-tap All / Expense / Income / Transfer pills to filter instantly.",
                        "• Tap any row to Edit the amount/date, Repeat it for today, or Delete it.",
                        "• Deleted something by accident? Tap UNDO at the bottom right away, or export CSV from the top bar."
                    ),
                    tourTarget = TourTarget.LEDGER_TAB
                ),
                GuideStepData(
                    title = "Organize Categories & Sub-Categories",
                    badge = "CATEGORIES",
                    summary = "Customize your own Expense, Income, or Savings sub-categories anytime.",
                    bullets = listOf(
                        "• Open Categories from the Overview card, Cycle top bar, Accounts, Desktop left rail, or the ⋮ menu.",
                        "• Add new sub-categories (for example, Gym under Lifestyle) so reports and Quick Pills match your spending.",
                        "• Or type \"add category Lifestyle / Gym\" inside Chat."
                    ),
                    chatSamples = listOf("Add category Lifestyle / Gym"),
                    tourTarget = TourTarget.ACCOUNTS_CATEGORIES
                )
            ),
            GuideTopic.CHAT to listOf(
                GuideStepData(
                    title = "Use Chat like texting a friend",
                    badge = "100% PRIVATE",
                    summary = "Chat works completely inside your phone/PC without sending anything to external AI companies.",
                    bullets = buildList {
                        add("• Log an expense: \"450 swiggy $acc1\"")
                        add("• Split a bill in half: \"split 1800/2 dinner $card1 yesterday\"")
                        add("• Move money: \"transfer 5k from $acc1 to SBI\"")
                        add("• Ask questions: \"How much budget left?\" or \"Top spending?\"")
                        add("• Quick actions: \"mark $sipShort sip paid\", \"mark $card1 card paid\", \"add goal Vacation target 2L\"")
                        if (allowVitalTableManagement) {
                            add("• Add accounts & loans: \"add account Kotak balance 25000\", \"add loan Car Loan 300000 8.5%\"")
                            add("• Categories & budget: \"add category Lifestyle / Gym\", \"set budget 50k\"")
                        }
                    },
                    tourTarget = TourTarget.CHAT_BUTTON,
                    chatSamples = buildList {
                        add("450 swiggy $acc1")
                        add("How much left in budget?")
                        if (allowVitalTableManagement) {
                            add("Add account Kotak balance 25000")
                            add("Add loan Car Loan 300000 8.5%")
                            add("Add category Lifestyle / Gym")
                            add("Set budget 50k")
                        }
                        add("Add goal Vacation target 2L")
                        add("Mark $sipShort sip paid")
                        add("Credit card due?")
                    }
                ),
                GuideStepData(
                    title = "Tap suggestions instead of typing",
                    badge = "HANDY TIP",
                    summary = "After every message, helpful suggestion chips stay right above the typing box — just tap one to run the next question or action!",
                    tourTarget = TourTarget.CHAT_BUTTON
                )
            ),
            GuideTopic.BUDGET to listOf(
                GuideStepData(
                    title = "Know how much you can spend today",
                    badge = "BUDGET",
                    summary = "The top Daily Strip and Cycle screen count down across your monthly cycle so you never run short before payday.",
                    bullets = listOf(
                        "• Tap the top Daily Strip anytime to open Cycle & Budget.",
                        "• Tap any category in Cycle (like Food or Shopping) to view only those payments in Ledger.",
                        if (allowVitalTableManagement) {
                            "• Tap Cycle Day or Set Budget in Cycle to customize your monthly limit and the exact day of month your cycle begins."
                        } else {
                            "• Only Expenses count toward budget — Transfers between your own accounts don't eat into your limit."
                        }
                    ),
                    tourTarget = TourTarget.CYCLE_ACTIONS
                )
            ),
            GuideTopic.HOLDINGS to listOf(
                GuideStepData(
                    title = "Mutual Funds & Stock Portfolio",
                    badge = "INVESTMENTS",
                    summary = "Monitor overall portfolio valuation, ROI %, 1-day change, and individual fund holdings.",
                    bullets = listOf(
                        "• Tap Refresh NAV to fetch latest market prices.",
                        "• Tap any scheme card to see full buy/sell trade history.",
                        "• Tap + while on Holdings (or MF Trade on Home) to log a new MF buy/sell order."
                    ),
                    tourTarget = TourTarget.HOLDINGS_TAB,
                    targetTab = FinMngrTab.HOLDINGS
                )
            ),
            GuideTopic.ACCOUNTS to listOf(
                GuideStepData(
                    title = if (allowVitalTableManagement) "1. Bank Accounts (+ Account, Edit & History)" else "1. Bank Accounts",
                    badge = "BANKS",
                    summary = if (allowVitalTableManagement) {
                        "Create your bank accounts, wallets, and opening balances right inside the Accounts tab."
                    } else {
                        "Monitor live bank balances and inspect account-level activity inside Accounts."
                    },
                    bullets = buildList {
                        if (allowVitalTableManagement) {
                            add("• Open Accounts → Banks and tap + Account (or tap the empty box) to enter a bank name and starting balance.")
                            add("• Tap Edit to rename an account or adjust its balance, or Delete to remove an unused account.")
                            add("• Or create directly in Chat: \"add account Kotak balance 25000\" (or jump straight there with \"open banks\").")
                        }
                        add("• Tap Non-Zero in Accounts to hide ₹0 accounts, loans & cards, or use the search bar to filter instantly.")
                        add("• Tap any bank card (or its Transactions chip) to see only payments using that account, or tap + Add Tx to log pre-filled for that bank.")
                    },
                    tourTarget = TourTarget.ACCOUNTS_BANKS,
                    targetTab = FinMngrTab.ACCOUNTS,
                    chatSamples = if (allowVitalTableManagement) listOf("Add account Kotak balance 25000") else emptyList()
                ),
                GuideStepData(
                    title = if (allowVitalTableManagement) "2. Loans & Receivables (+ Loan / Ledger)" else "2. Loans & Receivables",
                    badge = "LOANS",
                    summary = if (allowVitalTableManagement) {
                        "Track borrowed loans (Debt), EMIs with interest %, money friends owe you (Receivable), or card pools."
                    } else {
                        "Track your loan debts, receivables, and credit card offset pools."
                    },
                    bullets = buildList {
                        if (allowVitalTableManagement) {
                            add("• Open Accounts → Loans (separate from Banks) and tap + Loan / Ledger to add a Loan (Debt with negative balance & optional interest %) or Receivable (positive balance).")
                            add("• Tap Edit or Delete on any loan card anytime, or add via Chat: \"add loan Car Loan 300000 8.5%\".")
                        }
                        add("• Tap Transactions on a loan to inspect payments, or + Add Tx to record a loan repayment or transfer.")
                    },
                    tourTarget = TourTarget.ACCOUNTS_LOANS,
                    targetTab = FinMngrTab.ACCOUNTS,
                    chatSamples = if (allowVitalTableManagement) listOf("Add loan Car Loan 300000 8.5%") else emptyList()
                ),
                GuideStepData(
                    title = "3. Credit Cards (+ Add Card, Billed & Pay)",
                    badge = "CARDS",
                    summary = "Keep unbilled card swipe totals separate from billed monthly statements so due dates are always clear.",
                    bullets = listOf(
                        "• Tap + Add Card under Cards (or use Chat: \"add credit card Axis Ace\") to add a card name and due date.",
                        "• Expenses paid via CREDIT CARD automatically add to Unbilled spending until your statement cycle closes.",
                        "• Tap Bill Generated when your statement arrives, and tap Mark Paid +1m once paid to settle dues and advance next month's due date."
                    ),
                    tourTarget = TourTarget.ACCOUNTS_CARDS,
                    targetTab = FinMngrTab.ACCOUNTS,
                    chatSamples = listOf("Credit card due?", "Mark $card1 card paid")
                ),
                GuideStepData(
                    title = "4. Monthly SIP Investments (+ Add SIP)",
                    badge = "SIPS",
                    summary = "Track recurring mutual fund SIP installments alongside linked bank accounts.",
                    bullets = listOf(
                        "• Tap + Add SIP under SIP Tracer (or type \"add sip 5000 Nifty 50 via $acc1\" in Chat) to add fund name, monthly amount, role, bank, and platform.",
                        "• Tap the Current or Next month status pill anytime to toggle between Paid and Not Paid.",
                        "• Tap Next Cycle ⏭ at month-end to roll upcoming SIP tracking into the next cycle."
                    ),
                    tourTarget = TourTarget.ACCOUNTS_SIPS,
                    targetTab = FinMngrTab.ACCOUNTS,
                    chatSamples = listOf("Show sips", "Add sip 5000 Nifty 50 via $acc1")
                ),
                GuideStepData(
                    title = "5. Savings Goals (+ Add Goal)",
                    badge = "GOALS",
                    summary = "Track Emergency Funds, vacations, or big purchases using fixed amounts or automatic % links to bank balances.",
                    bullets = listOf(
                        "• Tap + Add Goal under Financial Goals to set a target amount and optional current balance.",
                        "• Link percentages of specific Bank Accounts so goal progress updates automatically as balances grow.",
                        "• Tap Edit / Delete or tap any goal card to inspect linked contributions, or say \"add goal Vacation target 2L\" in Chat."
                    ),
                    tourTarget = TourTarget.ACCOUNTS_GOALS,
                    targetTab = FinMngrTab.ACCOUNTS,
                    chatSamples = listOf("Goals?", "Add goal Vacation target 2L")
                ),
                GuideStepData(
                    title = "6. Insurance Policies & Annual Shield",
                    badge = "INSURANCE",
                    summary = "Never miss an annual policy premium with automatic 14-day reminders on Home and your Annual Shield meter.",
                    bullets = listOf(
                        "• Tap + Add Policy under Insurance to save policy number, premium amount, category, maturity date, and next due date.",
                        "• The Annual Insurance Shield bar compares your funded Goal Corpus against total yearly premiums.",
                        "• After paying a renewal, tap Mark Paid +1 Yr to record the payment and push next year's due date forward by 1 year."
                    ),
                    tourTarget = TourTarget.ACCOUNTS_INSURANCE,
                    targetTab = FinMngrTab.ACCOUNTS,
                    chatSamples = listOf("Insurance policies?")
                )
            ),
            GuideTopic.SAFETY to listOf(
                GuideStepData(
                    title = "Hide balances, set a PIN, sync & update",
                    badge = "PRIVACY & SYNC",
                    summary = "Your Account pill (top right) and the ⋮ menu hold all privacy, backup, and update controls.",
                    bullets = buildList {
                        add("• Themes & Appearance: Pick from 5 curated Dark & Light presets (AMOLED Obsidian, Midnight Sapphire, Carbon Amethyst, Frosted Mist, Warm Paper) in ⋮ → Themes.")
                        add("• Hide Balances: Turns all ₹ amounts into dots so people near your screen can't see them.")
                        add("• Set Security PIN: Locks the app when closed (supports fingerprint on Android if enabled).")
                        if (sheetSyncEnabled) {
                            add("• Sync Sheet & Drive / LAN Peer Sync: Keep Phone and Windows PC updated over Drive or direct local Wi-Fi.")
                        } else if (driveSyncEnabled) {
                            add("• Google Drive Backup & LAN Peer Sync: Auto-backs up to your own Google Drive, plus direct Phone ↔ PC Wi-Fi sync.")
                        } else {
                            add("• Optional Backup & LAN Peer Sync: Right now data stays 100% local. Turn on Google Drive in your Account pill anytime, or sync directly Phone ↔ PC over Wi-Fi.")
                        }
                        add("• App Updates: Tap Check for Updates inside ⋮ (or the Update card on Home) to install new versions in 1 tap.")
                    },
                    tourTarget = TourTarget.MENU_BUTTON
                )
            )
        )
    }

    val cardsListState = rememberLazyListState()
    LaunchedEffect(selectedTopic) {
        cardsListState.scrollToItem(0)
    }

    Dialog(
        onDismissRequest = { if (!isMandatoryWelcome) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isMandatoryWelcome,
            dismissOnClickOutside = !isMandatoryWelcome
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxDialogH = (maxHeight * 0.92f).coerceAtMost(760.dp)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.bgCard,
                border = BorderStroke(1.dp, p.borderLuminous),
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(0.95f)
                    .heightIn(max = maxDialogH)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(p.purpleBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = p.violet, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text(
                                    if (isMandatoryWelcome) "Welcome! How Your Account Works" else "How to Use Finance Manager",
                                    color = p.textPrimary,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    if (isMandatoryWelcome) "Shown once for your account • Reopen anytime from the top Guide button"
                                    else "Interactive guide • Tap 'Point to this' to highlight on screen",
                                    color = p.textMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        if (!isMandatoryWelcome) {
                            IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp).platformHandPointer()) {
                                Icon(Icons.Rounded.Close, "Close", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Compact Point-on-screen Guided Tour Banner
                    GlassCard(tone = CardTone.EMERALD, contentPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text("Show me around step-by-step (${tourSteps.size} stops)", color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Highlights every real button & section on your screen", color = p.textSecondary, fontSize = 11.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onStartInteractiveTour(0)
                                },
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = p.onAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Start Tour", color = p.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visibleTopics.forEach { topic ->
                            val active = topic == selectedTopic
                            PillChip(
                                label = topic.label,
                                textColor = if (active) p.onAccent else p.textSecondary,
                                containerColor = if (active) p.accentCyan else p.bgPill,
                                borderColor = if (active) p.accentCyan else p.borderLuminous,
                                onClick = { selectedTopic = topic }
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.8.dp, color = p.border)

                    val cards = sections[selectedTopic].orEmpty()
                    Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                        LazyColumn(
                            state = cardsListState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(cards, key = { it.title }) { card ->
                                GlassCard(tone = CardTone.NEUTRAL, contentPadding = 14.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(card.title, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        PillChip(label = card.badge, textColor = p.accentCyan, containerColor = p.accentBg)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(card.summary, color = p.textSecondary, fontSize = 12.sp)
                                    if (card.bullets.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            card.bullets.forEach { b ->
                                                Text(b, color = p.textPrimary, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                    if (card.chatSamples.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text("Tap any example below to test in Chat:", color = p.mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(6.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            card.chatSamples.forEach { sample ->
                                                PillChip(
                                                    label = sample,
                                                    textColor = p.mint,
                                                    containerColor = p.greenBg,
                                                    borderColor = p.mint.copy(alpha = 0.45f),
                                                    onClick = {
                                                        onDismiss()
                                                        onTryInChat(sample)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    val resolvedTourIdx = card.tourTarget?.let { tgt ->
                                        tourSteps.indexOfFirst { it.target == tgt }.takeIf { it >= 0 }
                                    }
                                    if (resolvedTourIdx != null || card.targetTab != null || (selectedTopic == GuideTopic.SAFETY && onCheckForUpdate != null)) {
                                        Spacer(Modifier.height(10.dp))
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            resolvedTourIdx?.let { stepIdx ->
                                                OutlinedButton(
                                                    onClick = {
                                                        onDismiss()
                                                        onStartInteractiveTour(stepIdx)
                                                    },
                                                    shape = RoundedCornerShape(100.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Explore, null, tint = p.accentCyan, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("Point to this on screen →", color = p.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                            card.targetTab?.let { tab ->
                                                OutlinedButton(
                                                    onClick = {
                                                        onDismiss()
                                                        onOpenTab(tab)
                                                    },
                                                    shape = RoundedCornerShape(100.dp)
                                                ) {
                                                    Text("Open ${tab.label} →", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                            if (selectedTopic == GuideTopic.SAFETY && onCheckForUpdate != null) {
                                                OutlinedButton(
                                                    onClick = {
                                                        onDismiss()
                                                        onCheckForUpdate()
                                                    },
                                                    shape = RoundedCornerShape(100.dp)
                                                ) {
                                                    Text("Check for App Updates", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        PlatformLazyListScrollbar(cardsListState)
                    }
                    if (isMandatoryWelcome) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onStartInteractiveTour(0)
                                },
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Explore, null, tint = p.accentCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Start Tour (${tourSteps.size})", color = p.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onCompleteMandatoryGuide?.invoke() ?: onDismiss() },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Text("I Understand, Open App →", color = p.onAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class ArrowDirection { UP, DOWN, LEFT, NONE }

@Composable
fun GuidedTourOverlay(
    steps: List<GuidedTourStep>,
    stepIndex: Int,
    isMandatory: Boolean = false,
    onStepChange: (Int) -> Unit,
    onOpenGuide: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val p = FinMngrThemeTokens.palette
    val idx = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[idx]
    val registry = LocalTourAnchors.current
    val rawRect = registry?.bounds?.get(step.target)

    val density = LocalDensity.current
    val pulse by rememberInfiniteTransition(label = "tour_pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1100), repeatMode = RepeatMode.Reverse),
        label = "tour_ring"
    )

    var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .onGloballyPositioned { coords ->
                if (coords.isAttached) overlayOrigin = coords.positionInRoot()
            }
            // Swallow background taps cleanly so the user moves deliberately with Next / Skip
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 4.dp.toPx() }
        val gapPx = with(density) { 12.dp.toPx() }
        val edgeMarginPx = with(density) { 14.dp.toPx() }
        val cornerPx = with(density) { 11.dp.toPx() }
        val arrowSizePx = with(density) { 12.dp.toPx() }

        val targetRect: Rect? = rawRect?.let { r ->
            Rect(
                left = (r.left - overlayOrigin.x - padPx).coerceAtLeast(0f),
                top = (r.top - overlayOrigin.y - padPx).coerceAtLeast(0f),
                right = (r.right - overlayOrigin.x + padPx).coerceAtMost(widthPx),
                bottom = (r.bottom - overlayOrigin.y + padPx).coerceAtMost(heightPx)
            )
        }

        // Dimmed backdrop with transparent cutout + glowing halo ring over target
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = if (p.isDark) 0.78f else 0.62f))
            if (targetRect != null && targetRect.width > 4f && targetRect.height > 4f) {
                val tl = Offset(targetRect.left, targetRect.top)
                val sz = Size(targetRect.width, targetRect.height)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = tl,
                    size = sz,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
                val ringExpand = (4f * pulse)
                drawRoundRect(
                    color = p.accentCyan.copy(alpha = 0.85f),
                    topLeft = tl,
                    size = sz,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = with(density) { 2.5.dp.toPx() })
                )
                drawRoundRect(
                    color = p.accentCyan.copy(alpha = 0.28f + 0.25f * pulse),
                    topLeft = Offset(tl.x - ringExpand, tl.y - ringExpand),
                    size = Size(sz.width + ringExpand * 2f, sz.height + ringExpand * 2f),
                    cornerRadius = CornerRadius(cornerPx + ringExpand, cornerPx + ringExpand),
                    style = Stroke(width = with(density) { 2.dp.toPx() })
                )
            }
        }

        val maxCardW = (widthPx - edgeMarginPx * 2f).coerceAtMost(with(density) { 360.dp.toPx() })
        val measuredW = if (cardSize.width > 0) cardSize.width.toFloat() else maxCardW
        val measuredH = if (cardSize.height > 0) cardSize.height.toFloat() else with(density) { 210.dp.toPx() }

        val arrowDir: ArrowDirection
        val cardLeftPx: Float
        val cardTopPx: Float

        if (targetRect == null) {
            arrowDir = ArrowDirection.NONE
            cardLeftPx = ((widthPx - measuredW) / 2f).coerceAtLeast(edgeMarginPx)
            cardTopPx = ((heightPx - measuredH) / 2f).coerceAtLeast(edgeMarginPx)
        } else if (targetRect.right < widthPx * 0.24f && targetRect.center.y > heightPx * 0.14f && targetRect.center.y < heightPx * 0.86f) {
            // Left desktop rail item -> point left from card placed to the right
            arrowDir = ArrowDirection.LEFT
            cardLeftPx = (targetRect.right + gapPx).coerceIn(edgeMarginPx, (widthPx - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
            cardTopPx = (targetRect.center.y - measuredH / 2f).coerceIn(edgeMarginPx, (heightPx - measuredH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
        } else if (targetRect.center.y < heightPx * 0.45f) {
            // Top bar element -> card below, arrow pointing UP
            arrowDir = ArrowDirection.UP
            cardLeftPx = (targetRect.center.x - measuredW / 2f).coerceIn(edgeMarginPx, (widthPx - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
            cardTopPx = (targetRect.bottom + gapPx).coerceAtMost((heightPx - measuredH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
        } else {
            // Bottom nav / FAB -> card above, arrow pointing DOWN
            arrowDir = ArrowDirection.DOWN
            cardLeftPx = (targetRect.center.x - measuredW / 2f).coerceIn(edgeMarginPx, (widthPx - measuredW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
            cardTopPx = (targetRect.top - gapPx - measuredH).coerceAtLeast(edgeMarginPx)
        }

        // Draw directional triangular arrow connecting the coachmark card to the highlighted target
        if (targetRect != null && arrowDir != ArrowDirection.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path()
                val arrowMarginPx = with(density) { 24.dp.toPx() }
                when (arrowDir) {
                    ArrowDirection.UP -> {
                        val tipX = targetRect.center.x.coerceIn(cardLeftPx + arrowMarginPx, (cardLeftPx + measuredW - arrowMarginPx).coerceAtLeast(cardLeftPx + arrowMarginPx))
                        val baseY = cardTopPx + 1f
                        path.moveTo(tipX, baseY - arrowSizePx)
                        path.lineTo(tipX - arrowSizePx, baseY)
                        path.lineTo(tipX + arrowSizePx, baseY)
                        path.close()
                    }
                    ArrowDirection.DOWN -> {
                        val tipX = targetRect.center.x.coerceIn(cardLeftPx + arrowMarginPx, (cardLeftPx + measuredW - arrowMarginPx).coerceAtLeast(cardLeftPx + arrowMarginPx))
                        val baseY = cardTopPx + measuredH - 1f
                        path.moveTo(tipX, baseY + arrowSizePx)
                        path.lineTo(tipX - arrowSizePx, baseY)
                        path.lineTo(tipX + arrowSizePx, baseY)
                        path.close()
                    }
                    ArrowDirection.LEFT -> {
                        val tipY = targetRect.center.y.coerceIn(cardTopPx + arrowMarginPx, (cardTopPx + measuredH - arrowMarginPx).coerceAtLeast(cardTopPx + arrowMarginPx))
                        val baseX = cardLeftPx + 1f
                        path.moveTo(baseX - arrowSizePx, tipY)
                        path.lineTo(baseX, tipY - arrowSizePx)
                        path.lineTo(baseX, tipY + arrowSizePx)
                        path.close()
                    }
                    ArrowDirection.NONE -> Unit
                }
                drawPath(path = path, color = p.accentCyan)
            }
        }

        // Floating pointer bubble card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = p.bgCard,
            border = BorderStroke(1.3.dp, p.accentCyan),
            shadowElevation = 14.dp,
            modifier = Modifier
                .offset { IntOffset(cardLeftPx.roundToInt(), cardTopPx.roundToInt()) }
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .padding(end = 0.dp)
                .onSizeChanged { cardSize = it }
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(p.accentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(step.icon, null, tint = p.accentCyan, modifier = Modifier.size(16.dp))
                        }
                        PillChip(label = "${idx + 1} OF ${steps.size} • ${step.badge}", textColor = p.accentCyan, containerColor = p.accentBg)
                    }
                    if (!isMandatory) {
                        IconButton(onClick = onFinish, modifier = Modifier.size(28.dp).platformHandPointer()) {
                            Icon(Icons.Rounded.Close, "Close Tour", tint = p.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Tappable step dots so users can jump straight to any control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { dotIdx, _ ->
                        val isCurrent = dotIdx == idx
                        val isDone = dotIdx < idx
                        Box(
                            modifier = Modifier
                                .weight(if (isCurrent) 2.2f else 1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent -> p.accentCyan
                                        isDone -> p.mint.copy(alpha = 0.55f)
                                        else -> p.borderLuminous
                                    }
                                )
                                .platformHandPointer()
                                .clickable { onStepChange(dotIdx) }
                        )
                    }
                }

                Text(step.title, color = p.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                Text(step.description, color = p.textSecondary, fontSize = 12.5.sp)

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.bgCardSecondary,
                    border = BorderStroke(0.8.dp, p.borderLuminous)
                ) {
                    Text(
                        step.exampleText,
                        color = p.mint,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth().padding(9.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (idx > 0) {
                            OutlinedButton(onClick = { onStepChange(idx - 1) }, shape = RoundedCornerShape(100.dp)) {
                                Text("Back", color = p.textSecondary, fontSize = 11.5.sp)
                            }
                        } else {
                            OutlinedButton(onClick = { onFinish(); onOpenGuide() }, shape = RoundedCornerShape(100.dp)) {
                                Text("All Topics", color = p.violet, fontSize = 11.5.sp)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (idx < steps.lastIndex) {
                            if (!isMandatory) {
                                OutlinedButton(onClick = onFinish, shape = RoundedCornerShape(100.dp)) {
                                    Text("Skip", color = p.textMuted, fontSize = 11.5.sp)
                                }
                            }
                            Button(
                                onClick = { onStepChange(idx + 1) },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                            ) {
                                Text("Next →", color = p.onAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onFinish,
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                            ) {
                                Text("Got It!", color = p.onAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
