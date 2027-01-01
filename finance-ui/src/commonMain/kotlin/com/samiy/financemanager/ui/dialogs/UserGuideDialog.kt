package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.PlatformLazyListScrollbar
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.theme.DecorativeCardOrbs
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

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
    val currentTopicIdx = visibleTopics.indexOf(selectedTopic).coerceAtLeast(0)
    val prevTopic = visibleTopics.getOrNull(currentTopicIdx - 1)
    val nextTopic = visibleTopics.getOrNull(currentTopicIdx + 1)

    val sections = remember(sheetSyncEnabled, holdingsEnabled, allowVitalTableManagement, driveSyncEnabled, authLabel, acc1, sipShort, card1) {
        mapOf(
            GuideTopic.START to listOf(
                GuideStepData(
                    title = "Welcome! How this app works",
                    badge = "BASICS",
                    summary = "Everything opens instantly from your device first and works even without internet.",
                    bullets = buildList {
                        add("• Home (Overview): Live balances, 14-day bill reminders, and recent spending.")
                        add("• Chat button (top bar): Fastest way to record spending or ask 'how much budget is left?'.")
                        add("• + button: Full-width built-in calculator & Target Bal ▾ form for fast manual entries.")
                        add("• Daily Strip (top bar): Always shows days left and your safe ₹/day limit.")
                        if (holdingsEnabled) {
                            add("• Holdings tab: Live Mutual Fund & Stock valuation, ROI, and 4-decimal trade math.")
                        }
                        add("• Three dots ⋮ (top right): 5 animated themes, privacy hide, secure PIN lock, Sync & Updates.")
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
                            "2. + Bank Account: Add each bank/wallet and current balance from Home setup or Accounts → Banks → + Account.",
                            "3. + Loan: Optional — track EMIs, money lent to friends, or credit pools under Accounts → Loans → + Loan.",
                            "4. Set Budget & Cycle Date: Tap Set Budget on Home (or Cycle) to pick your monthly spend limit and cycle start day (1st–28th).",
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
                            "• Edits made without internet wait safely in the orange pending badge in the top bar.",
                            "• Once online, queued updates upload automatically to keep every device matched.",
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
                    summary = "Use Chat or the + button — whichever feels quicker.",
                    bullets = listOf(
                        "1. Tap + and pick your type: Expense, Income, or Transfer (your choice is always kept).",
                        "2. Type your amount right away on the full-width built-in calculator — no need to switch keyboards.",
                        "3. Pick a quick Category pill (like Food or Travel) and which Bank or Card paid.",
                        "4. Tap Save — your balance updates immediately with subtle haptic feedback."
                    ),
                    tourTarget = TourTarget.ADD_BUTTON
                ),
                GuideStepData(
                    title = "Built-in Calculator & Target Bal ▾",
                    badge = "SMART MATH",
                    summary = "Skip jumping to another calculator app — do all your math right inside Finance Manager.",
                    bullets = listOf(
                        "• Full-width keypad: + − × ÷ ÷2, brackets ( ), and % shortcuts (e.g. 1000+18% = 1180, 1800/2 = 900) with live cursor editing.",
                        "• Precision you expect: Math & MF trades calculate up to 4 decimals; saved Ledger entries round cleanly to 2 decimals.",
                        "• Target Bal ▾: Know what balance your bank/loan shows right now? Type that target balance and keep your chosen Type — the app computes the exact Debit/Credit automatically (negative targets & Expense reversals allowed).",
                        "• More (Cycle / Transfer) ▾: Keeps the form clean by hiding Cycle override & Transfer Destination until you tap to expand it.",
                        "• Inline math works across Card, SIP, Goal, Policy, Account, Loan, Budget & MF dialogs too."
                    ),
                    tourTarget = TourTarget.ADD_BUTTON
                ),
                GuideStepData(
                    title = "Moving money to another bank or paying a card bill",
                    badge = "TRANSFERS",
                    summary = "Moving money between your own accounts should not reduce your monthly budget!",
                    bullets = listOf(
                        "1. Pick Transfer (the More section opens automatically).",
                        "2. Under Paid From, pick the bank sending money.",
                        "3. Under Transfer To, pick the receiving bank or credit card — both sides update together automatically."
                    ),
                    tourTarget = TourTarget.ADD_BUTTON,
                    targetTab = FinMngrTab.LEDGER
                ),
                GuideStepData(
                    title = "Ledger: Search, filter, swipe & undo",
                    badge = "PASSBOOK",
                    summary = "Every transaction lives inside Ledger — fast to scan and forgiving if you slip up.",
                    bullets = listOf(
                        "• Use the top search box or 1-tap All / Expense / Income / Transfer pills to filter instantly.",
                        "• Swipe right on any row to Repeat it for today, or swipe left to Delete (with haptic feel).",
                        "• Tap any row to view both sides of a transfer, Edit the amount/date, Repeat, or Delete.",
                        "• Deleted something by accident? Tap UNDO at the bottom right away, or export CSV from the top bar."
                    ),
                    tourTarget = TourTarget.LEDGER_TAB
                ),
                GuideStepData(
                    title = "Organize Categories & Sub-Categories",
                    badge = "CATEGORIES",
                    summary = "Customize your own Expense, Income, or Savings sub-categories anytime.",
                    bullets = listOf(
                        "• Open Categories from Overview, Cycle top bar, Accounts, Desktop left rail, or the ⋮ menu.",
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
                    summary = "After every message, helpful suggestion chips reappear right above the typing box — just tap one to run your next question or action in a single tap!",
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
                        "• Tap any category in Cycle (like Food or Shopping) or any past cycle row to view those exact payments in Ledger.",
                        if (allowVitalTableManagement) {
                            "• Tap Cycle Day or Set Budget in Cycle to customize your monthly limit (inline math supported) and the exact day of month your cycle begins."
                        } else {
                            "• Only Expenses count toward budget — Transfers between your own accounts never eat into your limit."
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
                        "• Tap + while on Holdings (or MF Trade on Home) to log a new buy/sell order with 4-decimal math expressions in NAV, Amount & Units."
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
                        "Create your bank accounts, wallets, and opening balances (math supported) separately from loans."
                    } else {
                        "Monitor live bank balances separately from loans and inspect account-level activity."
                    },
                    bullets = buildList {
                        if (allowVitalTableManagement) {
                            add("• Open Accounts → Banks and tap + Account to enter a bank name and starting balance (supports math like 12000+500).")
                            add("• Tap Edit to rename an account or adjust its balance, or Delete to remove an unused account.")
                            add("• Or create directly in Chat: \"add account Kotak balance 25000\" (or \"open banks\").")
                        }
                        add("• Toggle Non-Zero to persistently hide ₹0 accounts, loans & cards, or use search to filter instantly.")
                        add("• Tap any bank card (or Transactions) to view its entries, or + Add Tx to log pre-filled for that bank.")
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
                        "Track your loan debts, receivables, and credit card offset pools separately from banks."
                    },
                    bullets = buildList {
                        if (allowVitalTableManagement) {
                            add("• Open Accounts → Loans and tap + Loan / Ledger to add a Loan (Debt & interest %) or Receivable (math supported).")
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
                    summary = "Keep unbilled card swipe totals separate from billed monthly statements so due dates stay clear.",
                    bullets = listOf(
                        "• Tap + Add Card under Cards (or Chat: \"add credit card Axis Ace\") to add a card name and due date.",
                        "• Expenses paid via CREDIT CARD add to Unbilled spending until your statement cycle closes.",
                        "• Tap Bill Generated when your statement arrives, and Mark Paid +1m once paid to settle dues and advance next month's due date."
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
                        "• Tap + Add SIP under SIP Tracer (or Chat: \"add sip 5000 Nifty 50 via $acc1\") to add fund name, monthly amount, bank & platform.",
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
                        "• Tap + Add Goal under Financial Goals to set a target (supports math expressions) and optional current balance.",
                        "• Link percentages of specific Bank Accounts so goal progress updates automatically as balances grow.",
                        "• Tap Edit / Delete or any goal card to inspect contributions, or say \"add goal Vacation target 2L\" in Chat."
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
                        "• Tap + Add Policy under Insurance to save policy number, premium (math supported), category, maturity date, and next due date.",
                        "• The Annual Insurance Shield bar compares your funded Goal Corpus against total yearly premiums.",
                        "• After paying a renewal, tap Mark Paid +1 Yr to record the payment and roll next year's due date forward by 1 year."
                    ),
                    tourTarget = TourTarget.ACCOUNTS_INSURANCE,
                    targetTab = FinMngrTab.ACCOUNTS,
                    chatSamples = listOf("Insurance policies?")
                )
            ),
            GuideTopic.SAFETY to listOf(
                GuideStepData(
                    title = "Themes, privacy, secure PIN, sync & updates",
                    badge = "PRIVACY & SYNC",
                    summary = "Your Account pill (top right) and the ⋮ menu hold all look, safety, backup, and update controls.",
                    bullets = buildList {
                        add("• 6 Animated Themes & Text Style: Switch smoothly between Aurora Emerald, Midnight Sapphire, Berry Amethyst, Daylight Pop, Sunlit Paper & Coral Pop — plus Clean/Soft text style in ⋮ → Themes.")
                        add("• Hide Balances: Turns all ₹ amounts into dots so people near your screen can't read them.")
                        add("• Secure PIN & Haptics: Locks the app using hardened masked PIN entry (with optional fingerprint on Android) and subtle tactile feedback.")
                        if (sheetSyncEnabled) {
                            add("• Sync Sheet & Drive / LAN Peer Sync: Keep Phone and Windows PC updated over Drive or direct local Wi-Fi.")
                        } else if (driveSyncEnabled) {
                            add("• Google Drive Backup & LAN Peer Sync: Auto-backs up to your own Google Drive, plus direct Phone ↔ PC Wi-Fi sync.")
                        } else {
                            add("• Optional Backup & LAN Peer Sync: Right now data stays 100% local. Turn on Google Drive in your Account pill anytime, or sync directly Phone ↔ PC over Wi-Fi.")
                        }
                        add("• Upfront 1-Tap Updates: New releases pop up automatically on launch — or check anytime inside ⋮ to update in 1 tap.")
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

    AdaptiveDialogSheet(
        onDismissRequest = { if (!isMandatoryWelcome) onDismiss() },
        maxWidth = 700.dp,
        maxHeight = 780.dp,
        dismissOnBackPress = !isMandatoryWelcome,
        dismissOnClickOutside = !isMandatoryWelcome
    ) {
        Column(modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = tween(durationMillis = 180))) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF059669), Color(0xFF0284C7), Color(0xFF7C3AED)),
                            start = Offset.Zero,
                            end = Offset(1020f, 220f)
                        )
                    )
            ) {
                DecorativeCardOrbs(Modifier.matchParentSize(), alpha = 0.90f)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(FinMngrIcons.MenuBook, null, tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                        Column {
                            Text(
                                if (isMandatoryWelcome) "Welcome! How Your Account Works" else "How to Use Finance Manager",
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                if (isMandatoryWelcome) "Shown once for your account • Reopen anytime from Guide"
                                else "Plain-language guide • Tap 'Point to this' to highlight on screen",
                                color = Color.White.copy(alpha = 0.84f),
                                fontSize = 11.2.sp
                            )
                        }
                    }
                    if (!isMandatoryWelcome) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp).platformHandPointer()) {
                            Icon(FinMngrIcons.Close, "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

                    // Compact Point-on-screen Guided Tour Banner
                    GlassCard(tone = CardTone.EMERALD, contentPadding = 10.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    "Show me around (${tourSteps.size} stops • ~1 min)",
                                    color = p.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Highlights every real button, calculator & section on screen",
                                    color = p.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onStartInteractiveTour(0)
                                },
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(FinMngrIcons.PlayArrow, null, tint = p.onColor(p.accentCyan), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Start Tour", color = p.onColor(p.accentCyan), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        visibleTopics.forEach { topic ->
                            val active = topic == selectedTopic
                            PillChip(
                                label = topic.label,
                                textColor = if (active) p.onColor(p.accentCyan) else p.textSecondary,
                                containerColor = if (active) p.accentCyan else p.bgCardSecondary,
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
                            items(cards, key = { it.title }, contentType = { "guide_card" }) { card ->
                                GlassCard(tone = CardTone.NEUTRAL, contentPadding = 14.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(card.title, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        PillChip(label = card.badge, textColor = p.accentCyan, containerColor = p.accentBg, minTouchHeight = 24.dp)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(card.summary, color = p.textSecondary, fontSize = 12.sp, lineHeight = 16.5.sp)
                                    if (card.bullets.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            card.bullets.forEach { b ->
                                                Text(b, color = p.textPrimary, fontSize = 12.sp, lineHeight = 16.5.sp)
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
                                                    Icon(FinMngrIcons.Explore, null, tint = p.accentCyan, modifier = Modifier.size(15.dp))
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

                            // Smooth topic-to-topic footer navigation so users can read end-to-end without scrolling back up
                            item(key = "topic_nav_footer", contentType = "topic_footer") {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (prevTopic != null) {
                                        Button(
                                            onClick = { selectedTopic = prevTopic },
                                            shape = RoundedCornerShape(100.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = p.bgCardSecondary),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text("← ${prevTopic.label}", color = p.textSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                    } else {
                                        Spacer(Modifier.width(1.dp))
                                    }
                                    if (nextTopic != null) {
                                        Button(
                                            onClick = { selectedTopic = nextTopic },
                                            shape = RoundedCornerShape(100.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = p.accentBg),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text("Next: ${nextTopic.label} →", color = p.accentCyan, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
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
                                Icon(FinMngrIcons.Explore, null, tint = p.accentCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Start Tour (${tourSteps.size})", color = p.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onCompleteMandatoryGuide?.invoke() ?: onDismiss() },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Text("I Understand, Open App →", color = p.onColor(p.accentCyan), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
