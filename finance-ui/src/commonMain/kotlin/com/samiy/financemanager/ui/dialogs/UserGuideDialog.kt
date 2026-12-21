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
                        add("â€¢ Home (Overview): Shows your balances, upcoming bills, and latest spending.")
                        add("â€¢ Chat button (top bar): Fastest way to record spending or ask 'how much budget is left?'.")
                        add("â€¢ + button: Classic form to enter a payment, income, or transfer manually.")
                        add("â€¢ Daily Strip (top bar): Always shows days left and safe â‚¹/day limit.")
                        if (holdingsEnabled) {
                            add("â€¢ Holdings tab: Live Mutual Fund & Stock valuation, ROI, and trades.")
                        }
                        add("â€¢ Three dots â‹® (top right): Privacy hide, PIN lock, Light/Dark look, Backup & Updates.")
                    },
                    tourTarget = TourTarget.OVERVIEW_TAB
                ),
                if (allowVitalTableManagement) {
                    GuideStepData(
                        title = "First time here? Complete 5-step setup",
                        badge = "NEW ACCOUNT",
                        summary = "For your account, you create and own every table right inside the app (no spreadsheet needed):",
                        bullets = listOf(
                            "1. Categories: Tap Categories on Home (or in â‹® / Cycle / Accounts) to add spending groups like Food, Rent, Travel.",
                            "2. + Bank Account: Add each bank/wallet and current balance from Home setup or Accounts â†’ + Account.",
                            "3. + Loan / Receivable: Optionalâ€”track home/car EMIs, money lent to friends, or credit pools under Accounts â†’ + Loan / Ledger.",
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
                            "â€¢ Edits made without internet wait safely in the orange Q badge in the top bar.",
                            "â€¢ Once online, pending updates upload automatically to keep your balances matched.",
                            "â€¢ Pull down on Overview (or tap Sync Sheet & Drive inside â‹®) anytime to refresh."
                        ),
                        tourTarget = TourTarget.AUTH_BUTTON
                    )
                }
            ),
            GuideTopic.EXPENSES to listOf(
                GuideStepData(
                    title = "How to add an expense or income",
                    badge = "STEP BY STEP",
                    summary = "Use either Chat or the + button â€” whichever feels easier.",
                    bullets = listOf(
                        "1. Tap + and type the amount right away (box focuses automatically).",
                        "2. Choose Expense (money spent), Income (salary/refund), or Transfer (moving money between your own banks).",
                        "3. Tap a quick Category pill (like Food or Travel) and pick which Bank or Card paid.",
                        "4. Tap Save â€” your bank balance updates right away."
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
                        "3. Under Transfer To, pick the receiving bank or credit card â€” both sides update together automatically."
                    ),
                    tourTarget = TourTarget.ADD_BUTTON,
                    targetTab = FinMngrTab.LEDGER
                ),
                GuideStepData(
                    title = "Made a mistake? Search, filter, fix or repeat",
                    badge = "PASSBOOK",
                    summary = "Every transaction lives inside Ledger.",
                    bullets = listOf(
                        "â€¢ Use the top search box or 1-tap All / Expense / Income / Transfer pills to filter instantly.",
                        "â€¢ Tap any row to Edit the amount/date, Repeat it for today, or Delete it.",
                        "â€¢ Deleted something by accident? Tap UNDO at the bottom right away, or export CSV from the top bar."
                    ),
                    tourTarget = TourTarget.LEDGER_TAB
                ),
                GuideStepData(
                    title = "Organize Categories & Sub-Categories",
                    badge = "CATEGORIES",
                    summary = "Customize your own Expense, Income, or Savings sub-categories anytime.",
                    bullets = listOf(
                        "â€¢ Open Categories from the Overview card, Cycle top bar, Accounts, Desktop left rail, or the â‹® menu.",
                        "â€¢ Add new sub-categories (for example, Gym under Lifestyle) so reports and Quick Pills match your spending.",
                        "â€¢ Or type \"add category Lifestyle / Gym\" inside Chat."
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
                        add("â€¢ Log an expense: \"450 swiggy $acc1\"")
                        add("â€¢ Split a bill in half: \"split 1800/2 dinner $card1 yesterday\"")
                        add("â€¢ Move money: \"transfer 5k from $acc1 to SBI\"")
                        add("â€¢ Ask questions: \"How much budget left?\" or \"Top spending?\"")
                        add("â€¢ Quick actions: \"mark $sipShort sip paid\", \"mark $card1 card paid\", \"add goal Vacation target 2L\"")
                        if (allowVitalTableManagement) {
                            add("â€¢ Add accounts & loans: \"add account Kotak balance 25000\", \"add loan Car Loan 300000 8.5%\"")
                            add("â€¢ Categories & budget: \"add category Lifestyle / Gym\", \"set budget 50k\"")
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
                    summary = "After every message, helpful suggestion chips stay right above the typing box â€” just tap one to run the next question or action!",
                    tourTarget = TourTarget.CHAT_BUTTON
                )
            ),
            GuideTopic.BUDGET to listOf(
                GuideStepData(
                    title = "Know how much you can spend today",
                    badge = "BUDGET",
                    summary = "The top Daily Strip and Cycle screen count down across your monthly cycle so you never run short before payday.",
                    bullets = listOf(
                        "â€¢ Tap the top Daily Strip anytime to open Cycle & Budget.",
                        "â€¢ Tap any category in Cycle (like Food or Shopping) to view only those payments in Ledger.",
                        if (allowVitalTableManagement) {
                            "â€¢ Tap Cycle Day or Set Budget in Cycle to customize your monthly limit and the exact day of month your cycle begins."
                        } else {
                            "â€¢ Only Expenses count toward budget â€” Transfers between your own accounts don't eat into your limit."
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
                        "â€¢ Tap Refresh NAV to fetch latest market prices.",
                        "â€¢ Tap any scheme card to see full buy/sell trade history.",
                        "â€¢ Tap + while on Holdings (or MF Trade on Home) to log a new MF buy/sell order."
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
                            add("â€¢ Open Accounts â†’ Banks and tap + Account (or tap the empty box) to enter a bank name and starting balance.")
                            add("â€¢ Tap Edit to rename an account or adjust its balance, or Delete to remove an unused account.")
                            add("â€¢ Or create directly in Chat: \"add account Kotak balance 25000\" (or jump straight there with \"open banks\").")
                        }
                        add("â€¢ Tap Non-Zero in Accounts to hide â‚¹0 accounts, loans & cards, or use the search bar to filter instantly.")
                        add("â€¢ Tap any bank card (or its Transactions chip) to see only payments using that account, or tap + Add Tx to log pre-filled for that bank.")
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
                            add("â€¢ Open Accounts â†’ Loans (separate from Banks) and tap + Loan / Ledger to add a Loan (Debt with negative balance & optional interest %) or Receivable (positive balance).")
                            add("â€¢ Tap Edit or Delete on any loan card anytime, or add via Chat: \"add loan Car Loan 300000 8.5%\".")
                        }
                        add("â€¢ Tap Transactions on a loan to inspect payments, or + Add Tx to record a loan repayment or transfer.")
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
                        "â€¢ Tap + Add Card under Cards (or use Chat: \"add credit card Axis Ace\") to add a card name and due date.",
                        "â€¢ Expenses paid via CREDIT CARD automatically add to Unbilled spending until your statement cycle closes.",
                        "â€¢ Tap Bill Generated when your statement arrives, and tap Mark Paid +1m once paid to settle dues and advance next month's due date."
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
                        "â€¢ Tap + Add SIP under SIP Tracer (or type \"add sip 5000 Nifty 50 via $acc1\" in Chat) to add fund name, monthly amount, role, bank, and platform.",
                        "â€¢ Tap the Current or Next month status pill anytime to toggle between Paid and Not Paid.",
                        "â€¢ Tap Next Cycle â­ at month-end to roll upcoming SIP tracking into the next cycle."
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
                        "â€¢ Tap + Add Goal under Financial Goals to set a target amount and optional current balance.",
                        "â€¢ Link percentages of specific Bank Accounts so goal progress updates automatically as balances grow.",
                        "â€¢ Tap Edit / Delete or tap any goal card to inspect linked contributions, or say \"add goal Vacation target 2L\" in Chat."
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
                        "â€¢ Tap + Add Policy under Insurance to save policy number, premium amount, category, maturity date, and next due date.",
                        "â€¢ The Annual Insurance Shield bar compares your funded Goal Corpus against total yearly premiums.",
                        "â€¢ After paying a renewal, tap Mark Paid +1 Yr to record the payment and push next year's due date forward by 1 year."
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
                    summary = "Your Account pill (top right) and the â‹® menu hold all privacy, backup, and update controls.",
                    bullets = buildList {
                        add("â€¢ Themes & Appearance: Pick from 5 curated Dark & Light presets (AMOLED Obsidian, Midnight Sapphire, Carbon Amethyst, Frosted Mist, Warm Paper) in â‹® â†’ Themes.")
                        add("â€¢ Hide Balances: Turns all â‚¹ amounts into dots so people near your screen can't see them.")
                        add("â€¢ Set Security PIN: Locks the app when closed (supports fingerprint on Android if enabled).")
                        if (sheetSyncEnabled) {
                            add("â€¢ Sync Sheet & Drive / LAN Peer Sync: Keep Phone and Windows PC updated over Drive or direct local Wi-Fi.")
                        } else if (driveSyncEnabled) {
                            add("â€¢ Google Drive Backup & LAN Peer Sync: Auto-backs up to your own Google Drive, plus direct Phone â†” PC Wi-Fi sync.")
                        } else {
                            add("â€¢ Optional Backup & LAN Peer Sync: Right now data stays 100% local. Turn on Google Drive in your Account pill anytime, or sync directly Phone â†” PC over Wi-Fi.")
                        }
                        add("â€¢ App Updates: Tap Check for Updates inside â‹® (or the Update card on Home) to install new versions in 1 tap.")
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
                                    if (isMandatoryWelcome) "Shown once for your account â€¢ Reopen anytime from the top Guide button"
                                    else "Interactive guide â€¢ Tap 'Point to this' to highlight on screen",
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
                                                    Text("Point to this on screen â†’", color = p.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                                    Text("Open ${tab.label} â†’", color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                Text("I Understand, Open App â†’", color = p.onAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

