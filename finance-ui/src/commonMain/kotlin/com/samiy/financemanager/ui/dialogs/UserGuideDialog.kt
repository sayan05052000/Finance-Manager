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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.samiy.financemanager.ui.components.TourTarget
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.roundToInt

private enum class GuideTopic(val label: String) {
    START("Start Here"),
    EXPENSES("Add & Fix Expenses"),
    CHAT("Use Chat (Easiest)"),
    BUDGET("Monthly Budget"),
    ACCOUNTS("Banks, Cards & Bills"),
    SAFETY("Hide Money & Updates")
}

private data class GuideStepData(
    val title: String,
    val badge: String,
    val summary: String,
    val bullets: List<String> = emptyList(),
    val tourStepIndex: Int? = null,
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
    val badge: String
)

val FINMNGR_GUIDED_TOUR_STEPS = listOf(
    GuidedTourStep(
        target = TourTarget.CHAT_BUTTON,
        title = "Just type what you spent here",
        description = "Tap Chat at the top and type naturally, like texting a friend. It reads what you wrote and fills everything in for you.",
        exampleText = "Try typing: \"450 Swiggy HDFC\" or \"How much budget is left?\"",
        tab = FinMngrTab.OVERVIEW,
        icon = Icons.Rounded.AutoAwesome,
        badge = "1 OF 6 • SMART CHAT"
    ),
    GuidedTourStep(
        target = TourTarget.ADD_BUTTON,
        title = "Or add manually with +",
        description = "Prefer filling out boxes yourself? Tap this + button anytime to type an amount, pick a category, and choose which bank or card paid.",
        exampleText = "Tip: The amount box is already ready for typing as soon as you open it.",
        tab = FinMngrTab.OVERVIEW,
        icon = Icons.Rounded.Add,
        badge = "2 OF 6 • QUICK ADD"
    ),
    GuidedTourStep(
        target = TourTarget.CYCLE_TAB,
        title = "Know what is safe to spend today",
        description = "Open Cycle to see how much of your monthly budget is left and how much money is safe to spend each day until next month.",
        exampleText = "Tip: Tap any spending category here to see every payment inside it.",
        tab = FinMngrTab.CYCLE,
        icon = Icons.Rounded.Schedule,
        badge = "3 OF 6 • DAILY LIMIT"
    ),
    GuidedTourStep(
        target = TourTarget.LEDGER_TAB,
        title = "See & fix all past payments",
        description = "Ledger is your complete passbook of every expense and income. Tap any payment to fix an amount, repeat it for today, or delete a mistake.",
        exampleText = "Tip: Use the Expense / Income / Transfer pills at the top to filter fast.",
        tab = FinMngrTab.LEDGER,
        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
        badge = "4 OF 6 • PASSBOOK"
    ),
    GuidedTourStep(
        target = TourTarget.ACCOUNTS_TAB,
        title = "Banks, cards, savings & insurance",
        description = "Check your bank balances, mark credit card bills as paid, tick off monthly SIP investments, and track savings goals and insurance due dates.",
        exampleText = "Tip: Tap any bank or card to see only the payments made with it.",
        tab = FinMngrTab.ACCOUNTS,
        icon = Icons.Rounded.AccountBalance,
        badge = "5 OF 6 • ACCOUNTS"
    ),
    GuidedTourStep(
        target = TourTarget.MENU_BUTTON,
        title = "Hide balances, lock & app updates",
        description = "Tap these three dots anytime to hide ₹ numbers from people nearby, switch Light/Dark look, set a PIN lock, back up data, or update the app.",
        exampleText = "You can also reopen this step-by-step tour anytime from here.",
        tab = FinMngrTab.OVERVIEW,
        icon = Icons.Rounded.MoreVert,
        badge = "6 OF 6 • SETTINGS & HELP"
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserGuideDialog(
    sheetSyncEnabled: Boolean,
    holdingsEnabled: Boolean,
    allowVitalTableManagement: Boolean,
    sampleAccount: String,
    sampleCard: String,
    sampleSip: String,
    onStartInteractiveTour: (startStep: Int) -> Unit,
    onTryInChat: (String) -> Unit,
    onOpenTab: (FinMngrTab) -> Unit,
    onCheckForUpdate: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var selectedTopic by remember { mutableStateOf(GuideTopic.START) }
    val acc1 = sampleAccount.ifBlank { "HDFC" }
    val sipShort = sampleSip.split(Regex("\\s+")).take(2).joinToString(" ").ifBlank { "Nifty 50" }
    val card1 = sampleCard.ifBlank { "Amex" }

    val sections = remember(sheetSyncEnabled, holdingsEnabled, allowVitalTableManagement, acc1, sipShort, card1) {
        mapOf(
            GuideTopic.START to listOf(
                GuideStepData(
                    title = "Welcome! How this app works",
                    badge = "BASICS",
                    summary = "Everything stays on your device first so the app opens fast and works even without internet.",
                    bullets = listOf(
                        "• Home (Overview): Shows your total money, upcoming bills, and last few expenses.",
                        "• Chat button (top bar): Easiest way to record spending or ask 'how much budget is left?'.",
                        "• + button (bottom right): Classic form to enter a payment or income manually.",
                        "• Three dots ⋮ (top right): Hide ₹ amounts, PIN lock, Light/Dark colors, Backup & App Updates."
                    ),
                    tourStepIndex = 0
                ),
                if (allowVitalTableManagement) {
                    GuideStepData(
                        title = "First time here? Set up in 1 minute",
                        badge = "NEW ACCOUNT",
                        summary = "Before recording your first expense, add your bank account and spending categories.",
                        bullets = listOf(
                            "1. Tap Categories on the home screen to add things like Food, Bills, Shopping.",
                            "2. Tap + Bank Account to add your bank (for example, SBI or HDFC) and current balance.",
                            "3. Tap Set Budget to choose your monthly spending limit and salary cycle date (like the 1st or 6th)."
                        ),
                        targetTab = FinMngrTab.OVERVIEW
                    )
                } else {
                    GuideStepData(
                        title = "Where to find everything quickly",
                        badge = "TABS",
                        summary = "Use the bottom tabs (or left bar on PC) to switch views:",
                        bullets = listOf(
                            "• Overview: Big picture + upcoming card/insurance bills.",
                            "• Cycle: Monthly budget + safe daily spend limit.",
                            "• Ledger: Full list of every payment you ever saved.",
                            "• Accounts: Bank balances, credit cards, SIPs, goals & insurance."
                        ),
                        tourStepIndex = 2
                    )
                }
            ),
            GuideTopic.EXPENSES to listOf(
                GuideStepData(
                    title = "How to add an expense or income",
                    badge = "STEP BY STEP",
                    summary = "Use either Chat or the + button — whichever feels easier.",
                    bullets = listOf(
                        "1. Tap + (at the bottom corner) and type the amount right away.",
                        "2. Choose Expense (money spent), Income (salary/refund), or Transfer (moving money between your own banks).",
                        "3. Tap a quick Category pill (like Food or Travel) and pick which Bank or Card paid.",
                        "4. Tap Save — your bank balance updates right away."
                    ),
                    tourStepIndex = 1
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
                    targetTab = FinMngrTab.LEDGER
                ),
                GuideStepData(
                    title = "Made a mistake? Fix or repeat an entry",
                    badge = "PASSBOOK",
                    summary = "You can change or undo anything inside Ledger.",
                    bullets = listOf(
                        "• Tap any row in Ledger to see full details.",
                        "• Tap Edit to fix the amount or date, or Repeat to copy it for today.",
                        "• If you delete something by accident, tap UNDO at the bottom right away."
                    ),
                    tourStepIndex = 3
                )
            ),
            GuideTopic.CHAT to listOf(
                GuideStepData(
                    title = "Use Chat like texting a friend",
                    badge = "100% PRIVATE",
                    summary = "Chat works completely inside your phone/PC without sending anything to external AI companies.",
                    bullets = listOf(
                        "• Log an expense: \"450 swiggy $acc1\"",
                        "• Split a bill in half: \"split 1800/2 dinner $card1 yesterday\"",
                        "• Move money: \"transfer 5k from $acc1 to SBI\"",
                        "• Ask questions: \"How much budget left?\" or \"Top spending?\"",
                        "• Quick actions: \"mark $sipShort sip paid\", \"mark $card1 card paid\", \"set budget 50k\""
                    ),
                    tourStepIndex = 0,
                    chatSamples = listOf(
                        "450 swiggy $acc1",
                        "How much left in budget?",
                        "Top spending?",
                        "Mark $sipShort sip paid",
                        "Credit card due?"
                    )
                ),
                GuideStepData(
                    title = "Tap suggestions instead of typing",
                    badge = "HANDY TIP",
                    summary = "After every message, helpful suggestion chips stay right above the typing box — just tap one to run the next question or action!"
                )
            ),
            GuideTopic.BUDGET to listOf(
                GuideStepData(
                    title = "Know how much you can spend today",
                    badge = "BUDGET",
                    summary = "Your budget counts down automatically across your monthly cycle so you never run short before payday.",
                    bullets = listOf(
                        "• Open Cycle to see Spent vs Remaining and your Safe Daily Limit.",
                        "• Tap any category (like Food or Shopping) in Cycle to immediately view only those payments in Ledger.",
                        if (allowVitalTableManagement) {
                            "• Tap Edit Budget in Cycle to change your monthly limit or the day your cycle starts."
                        } else {
                            "• Only Expenses count toward budget — Transfers between your own accounts don't eat into your limit."
                        }
                    ),
                    tourStepIndex = 2
                )
            ),
            GuideTopic.ACCOUNTS to listOf(
                GuideStepData(
                    title = "Credit cards, SIPs, goals & insurance",
                    badge = "ACCOUNTS TAB",
                    summary = "Everything you pay monthly or save toward lives under Accounts.",
                    bullets = listOf(
                        "• Credit Cards: Shows current unbilled spending and your billed statement. Tap Mark Paid +1m once you pay your bill.",
                        "• SIPs: Tick Paid each month when your mutual fund SIP is debited, or tap Advance Cycle next month.",
                        "• Insurance: Tap Mark Paid +1 Yr after paying a policy premium to automatically set next year's reminder."
                    ),
                    tourStepIndex = 4
                )
            ),
            GuideTopic.SAFETY to listOf(
                GuideStepData(
                    title = "Hide balances, set a PIN & save backups",
                    badge = "PRIVACY & SAFETY",
                    summary = "Everything important is inside the ⋮ (three dots) menu at the top right.",
                    bullets = listOf(
                        "• Hide Balances: Turns all ₹ amounts into dots so people near your screen can't see them.",
                        "• Set Security PIN: Locks the app when closed (supports fingerprint on Android if enabled).",
                        "• Backup / Sync: Tap Sync or Drive & LAN Peer Sync inside ⋮ to keep your phone and Windows PC in sync.",
                        "• App Updates: Tap Check for Updates inside ⋮ (or the Update card on Home) to install new versions in 1 tap."
                    ),
                    tourStepIndex = 5
                )
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(0.94f)
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Text("How to Use Finance Manager", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Simple step-by-step guide • Tap 'Show me' to point on screen", color = p.textMuted, fontSize = 11.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp).platformHandPointer()) {
                        Icon(Icons.Rounded.Close, "Close", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                // Point-on-screen Guided Tour Banner
                GlassCard(tone = CardTone.EMERALD, contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Show me around step-by-step", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text("Highlights each real button on your screen with arrows", color = p.textSecondary, fontSize = 11.5.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onStartInteractiveTour(0)
                            },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = p.onAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Start Tour", color = p.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GuideTopic.entries) { topic ->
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

                val cards = sections[selectedTopic].orEmpty()
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 380.dp),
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
                            if (card.tourStepIndex != null || card.targetTab != null || (selectedTopic == GuideTopic.SAFETY && onCheckForUpdate != null)) {
                                Spacer(Modifier.height(10.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    card.tourStepIndex?.let { stepIdx ->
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
            }
        }
    }
}

private enum class ArrowDirection { UP, DOWN, LEFT, NONE }

@Composable
fun GuidedTourOverlay(
    stepIndex: Int,
    onStepChange: (Int) -> Unit,
    onOpenGuide: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val steps = FINMNGR_GUIDED_TOUR_STEPS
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
        val padPx = with(density) { 6.dp.toPx() }
        val gapPx = with(density) { 12.dp.toPx() }
        val edgeMarginPx = with(density) { 14.dp.toPx() }
        val cornerPx = with(density) { 14.dp.toPx() }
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
                when (arrowDir) {
                    ArrowDirection.UP -> {
                        val tipX = targetRect.center.x.coerceIn(cardLeftPx + arrowSizePx * 1.5f, cardLeftPx + measuredW - arrowSizePx * 1.5f)
                        val baseY = cardTopPx + 1f
                        path.moveTo(tipX, baseY - arrowSizePx)
                        path.lineTo(tipX - arrowSizePx, baseY)
                        path.lineTo(tipX + arrowSizePx, baseY)
                        path.close()
                    }
                    ArrowDirection.DOWN -> {
                        val tipX = targetRect.center.x.coerceIn(cardLeftPx + arrowSizePx * 1.5f, cardLeftPx + measuredW - arrowSizePx * 1.5f)
                        val baseY = cardTopPx + measuredH - 1f
                        path.moveTo(tipX, baseY + arrowSizePx)
                        path.lineTo(tipX - arrowSizePx, baseY)
                        path.lineTo(tipX + arrowSizePx, baseY)
                        path.close()
                    }
                    ArrowDirection.LEFT -> {
                        val tipY = targetRect.center.y.coerceIn(cardTopPx + arrowSizePx * 1.5f, cardTopPx + measuredH - arrowSizePx * 1.5f)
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
                        PillChip(label = step.badge, textColor = p.accentCyan, containerColor = p.accentBg)
                    }
                    IconButton(onClick = onFinish, modifier = Modifier.size(28.dp).platformHandPointer()) {
                        Icon(Icons.Rounded.Close, "Close Tour", tint = p.textMuted, modifier = Modifier.size(16.dp))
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
                            OutlinedButton(onClick = onFinish, shape = RoundedCornerShape(100.dp)) {
                                Text("Skip", color = p.textMuted, fontSize = 11.5.sp)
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
