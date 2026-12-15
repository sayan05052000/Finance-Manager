package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Explore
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.ui.components.CardTone
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens

private enum class GuideTopic(val label: String) {
    START("Quick Start"),
    TRANSACTIONS("Transactions"),
    CHAT("Offline Chat"),
    BUDGET("Cycle & Budget"),
    PLANNING("Cards, SIPs & Goals"),
    SYNC("Sync & Security")
}

private data class GuideStepData(
    val title: String,
    val badge: String,
    val summary: String,
    val bullets: List<String> = emptyList(),
    val targetTab: FinMngrTab? = null,
    val chatSamples: List<String> = emptyList()
)

data class GuidedTourStep(
    val title: String,
    val description: String,
    val tip: String,
    val tab: FinMngrTab,
    val icon: ImageVector,
    val badge: String
)

val FINMNGR_GUIDED_TOUR_STEPS = listOf(
    GuidedTourStep(
        title = "Your Financial Command Center",
        description = "Overview shows Net Worth, cash/card/loan pills, active cycle progress, upcoming 14-day due reminders, and recent entries in one place.",
        tip = "Tip: Top-bar Sync, Peer Sync, Privacy Mask, Categories, PIN Lock, Theme, and User Guide are neatly tucked inside the ⋮ triple-dot menu.",
        tab = FinMngrTab.OVERVIEW,
        icon = Icons.Rounded.Dashboard,
        badge = "STEP 1 • OVERVIEW"
    ),
    GuidedTourStep(
        title = "Instant 100% Offline Chat",
        description = "Tap the glowing Chat pill anytime on the top bar to log expenses, transfers, SIP updates, card bills, goals, or budgets using natural language.",
        tip = "Tip: Zero data leaves your device — suggestions stay visible after every reply so you can chain actions in 1 tap.",
        tab = FinMngrTab.OVERVIEW,
        icon = Icons.Rounded.AutoAwesome,
        badge = "STEP 2 • OFFLINE CHAT"
    ),
    GuidedTourStep(
        title = "Cycle Budget & Spend Drill-Down",
        description = "Track how much you can safely spend per day until cycle reset, inspect the spending trajectory chart, and compare sub-categories.",
        tip = "Tip: Tap any Sub-Category row or Historical Cycle card here to open Ledger pre-filtered to those exact transactions.",
        tab = FinMngrTab.CYCLE,
        icon = Icons.Rounded.Schedule,
        badge = "STEP 3 • CYCLE BUDGET"
    ),
    GuidedTourStep(
        title = "Fast Ledger Entry & Search",
        description = "Press + (or Ctrl+N) to log transactions with auto-focused amount input, quick category pills, and a unified Bank | Loan/Card source switch.",
        tip = "Tip: Open any transaction to Edit, Delete (with Undo), or Repeat with today's date.",
        tab = FinMngrTab.LEDGER,
        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
        badge = "STEP 4 • LEDGER"
    ),
    GuidedTourStep(
        title = "Accounts, Cards, SIPs & Goals",
        description = "Manage Bank Accounts & Loans, generate & pay Credit Card bills, advance SIP cycles, link Goals to assets, and renew Insurance policies.",
        tip = "Tip: Unbilled card spend moves cleanly into Billed due when you tap Bill Generated.",
        tab = FinMngrTab.ACCOUNTS,
        icon = Icons.Rounded.AccountBalance,
        badge = "STEP 5 • PLANNING"
    ),
    GuidedTourStep(
        title = "Local-First Queue & Multi-Device Sync",
        description = "Every edit updates the UI immediately. Any pending changes show an amber Q badge until synced to Sheets, Google Drive, or LAN Peer devices.",
        tip = "Tip: Peers automatically wait for an active Drive upload before merging so updates are never lost.",
        tab = FinMngrTab.OVERVIEW,
        icon = Icons.Rounded.Devices,
        badge = "STEP 6 • SYNC & SAFETY"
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
    onStartInteractiveTour: () -> Unit,
    onTryInChat: (String) -> Unit,
    onOpenTab: (FinMngrTab) -> Unit,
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
                    title = "Workspace Modes (Local, Drive, or Sheets)",
                    badge = "SETUP",
                    summary = if (sheetSyncEnabled) {
                        "Your account is connected to the live Google Sheet ledger and Holdings tracker, with offline queuing and Drive/LAN peer sync."
                    } else {
                        "Your workspace runs locally on this device by default. You own your Categories, Bank Accounts, Loans, and custom Cycle Start Day."
                    },
                    bullets = listOf(
                        "1. Open the ⋮ triple-dot menu on the top bar for Sync, Peer/Drive Sync, Privacy Mask, Categories, PIN Lock, Theme & User Guide.",
                        "2. Tap the Chat button directly on the top bar anytime for hands-free actions and balance questions.",
                        if (allowVitalTableManagement) {
                            "3. New local workspaces start with Categories, Accounts, Loans, and Cycle Budget pills right on Overview."
                        } else {
                            "3. Tap + (bottom-right) or Ctrl+N on Windows to log an expense, income, or transfer in seconds."
                        }
                    ),
                    targetTab = FinMngrTab.OVERVIEW
                ),
                GuideStepData(
                    title = "Navigation & Keyboard Shortcuts (Desktop)",
                    badge = "SHORTCUTS",
                    summary = "Move fast across tabs on mobile or Windows desktop.",
                    bullets = listOf(
                        "• Ctrl+N -> Log Transaction form (amount field auto-focused)",
                        "• Ctrl+F -> Jump to Ledger and focus search",
                        "• Ctrl+K -> Command Palette (jump, toggle, open guide)",
                        "• Ctrl+H -> Toggle Privacy Mask (hides all rupee figures)",
                        "• Ctrl+T -> Switch Aurora Obsidian Dark / Alabaster Light theme",
                        "• F5 -> Trigger sync immediately"
                    )
                )
            ),
            GuideTopic.TRANSACTIONS to listOf(
                GuideStepData(
                    title = "Logging Expenses, Income & Transfers",
                    badge = "LEDGER",
                    summary = "Every transaction picks a source (Bank Account or Loan/Card) and optional transfer destination.",
                    bullets = listOf(
                        "1. Tap + to open Log Transaction — the primary amount input auto-focuses immediately.",
                        "2. Choose Expense (counts toward cycle budget), Income (credits balance), or Transfer / DNC (Do Not Consider in budget).",
                        "3. Toggle Bank | Loan/Card under Paid From, pick quick Category chips, and choose Today / Yesterday / Calendar.",
                        "4. Tap + Add Destination / Transfer for bank-to-bank transfers or paying a credit card bill (paired automatically!)."
                    ),
                    targetTab = FinMngrTab.LEDGER
                ),
                GuideStepData(
                    title = "Editing, Repeating & Undoing Entries",
                    badge = "TIPS",
                    summary = "Paired transfers stay synchronized when edited or deleted.",
                    bullets = listOf(
                        "• Tap any row in Ledger to inspect both sides of a transfer together.",
                        "• Tap Repeat to duplicate an entry pre-filled with today's date.",
                        "• Deleting an entry gives an immediate UNDO banner at the bottom of the screen."
                    ),
                    targetTab = FinMngrTab.LEDGER
                )
            ),
            GuideTopic.CHAT to listOf(
                GuideStepData(
                    title = "Log Transactions & Run App Actions Offline",
                    badge = "100% LOCAL",
                    summary = "All parsing runs strictly on-device against your own accounts, categories, SIPs, cards, goals, and policies.",
                    bullets = listOf(
                        "• Log tx: \"450 swiggy $acc1\", \"split 1800/2 dinner on $card1 yesterday\", \"transfer 5k from $acc1 to SBI\"",
                        "• SIPs & Cards: \"mark $sipShort sip paid\", \"advance $sipShort sip\", \"mark $card1 card paid\", \"generate bill $card1\"",
                        "• Goals & Policies: \"add goal Japan Trip target 2L\", \"add 10k to goal Emergency Fund\", \"mark policy <no> paid\"",
                        "• Setup & Controls: \"add category Lifestyle / Gym\", \"set budget 50k\", \"sync\", \"toggle privacy\", \"open ledger\""
                    ),
                    chatSamples = listOf(
                        "450 swiggy $acc1",
                        "How much left in budget?",
                        "Top spending?",
                        "Mark $sipShort sip paid",
                        "Credit card due?"
                    )
                ),
                GuideStepData(
                    title = "Continuous Suggestions After Every Reply",
                    badge = "TIP",
                    summary = "After each bot response, relevant 1-tap follow-up suggestions appear right above the chat box so you can check budget, delete last tx, or run the next action immediately."
                )
            ),
            GuideTopic.BUDGET to listOf(
                GuideStepData(
                    title = "Billing Cycle, Daily Allowance & Drill-Down",
                    badge = "CYCLE",
                    summary = "Keep daily spending predictable within your monthly salary cycle.",
                    bullets = listOf(
                        "• Cycle defaults to 6th -> 5th (customizable 1–28 for non-master accounts in Cycle or Account setup).",
                        "• Daily limit divides remaining budget by days left in the active cycle.",
                        "• Tap any Sub-Category Tracker row or Historical Cycle card to open Ledger pre-filtered to those entries."
                    ),
                    targetTab = FinMngrTab.CYCLE
                )
            ),
            GuideTopic.PLANNING to listOf(
                GuideStepData(
                    title = "Credit Cards, SIPs, Goals & Insurance",
                    badge = "PLANNING",
                    summary = "Manage recurring wealth plans and liabilities cleanly from the Accounts tab.",
                    bullets = listOf(
                        "• Credit Cards: Track Unbilled spend vs Billed statement. Tap Bill Generated at statement date and Mark Paid +1m once paid.",
                        "• SIPs: Track current/next month amounts, bank account, and payment status; tap Advance Cycle when the month rolls over.",
                        "• Goals: Track manual balances or auto-compute from bank account & mutual-fund savings % allocations.",
                        "• Insurance: Use Mark Paid +1 Yr to record payment and advance the renewal date automatically."
                    ),
                    targetTab = FinMngrTab.ACCOUNTS
                )
            ),
            GuideTopic.SYNC to listOf(
                GuideStepData(
                    title = "Queue System, Drive Backup & PIN Lock",
                    badge = "SAFETY",
                    summary = "Instant offline responsiveness with safe conflict-aware sync.",
                    bullets = listOf(
                        "• Offline Queue: Edits apply optimistically in <5ms and queue safely (amber NQ badge on top bar) until synced.",
                        "• Drive & LAN Peer Sync: Open via ⋮ -> Drive & LAN Peer Sync to sync directly over Wi-Fi/LAN or Google Drive.",
                        "• Peer Wait Lock: When one device uploads to Drive, peer devices wait cleanly before reading/merging.",
                        "• Security PIN & Biometrics: Set a PIN in ⋮ -> Set Security PIN. On lock/sign-out, chat session memory clears automatically."
                    )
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
                            Text("Finance Manager Guide", color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Workflows, shortcuts & interactive tour", color = p.textMuted, fontSize = 11.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp).platformHandPointer()) {
                        Icon(Icons.Rounded.Close, "Close", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                // Launch Tour CTA Card
                GlassCard(tone = CardTone.EMERALD, contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Learn the app in 30 seconds", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text("Step through live screens with visual callouts", color = p.textSecondary, fontSize = 11.5.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onStartInteractiveTour()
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

                // Topic Tabs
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

                // Topic Cards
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
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    card.bullets.forEach { b ->
                                        Text(b, color = p.textPrimary, fontSize = 12.sp)
                                    }
                                }
                            }
                            if (card.chatSamples.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text("Try in Offline Chat (1 tap):", color = p.mint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                            card.targetTab?.let { tab ->
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenTab(tab)
                                    },
                                    shape = RoundedCornerShape(100.dp)
                                ) {
                                    Text("Open ${tab.label} →", color = p.accentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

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

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = if (p.isDark) 0.56f else 0.36f))
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.2.dp, p.accentCyan.copy(alpha = 0.72f)),
            shadowElevation = 14.dp,
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.accentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(step.icon, null, tint = p.accentCyan, modifier = Modifier.size(18.dp))
                        }
                        PillChip(label = step.badge, textColor = p.accentCyan, containerColor = p.accentBg)
                    }
                    IconButton(onClick = onFinish, modifier = Modifier.size(30.dp).platformHandPointer()) {
                        Icon(Icons.Rounded.Close, "Close Tour", tint = p.textMuted, modifier = Modifier.size(18.dp))
                    }
                }

                Text(step.title, color = p.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(step.description, color = p.textSecondary, fontSize = 12.5.sp)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.bgCardSecondary,
                    border = BorderStroke(0.8.dp, p.borderLuminous)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Explore, null, tint = p.mint, modifier = Modifier.size(16.dp))
                        Text(step.tip, color = p.mint, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                // Step dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (i == idx) 18.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (i == idx) p.accentCyan else p.borderLuminous)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (idx > 0) {
                            OutlinedButton(onClick = { onStepChange(idx - 1) }, shape = RoundedCornerShape(100.dp)) {
                                Text("Back", color = p.textSecondary, fontSize = 12.sp)
                            }
                        } else {
                            OutlinedButton(onClick = { onFinish(); onOpenGuide() }, shape = RoundedCornerShape(100.dp)) {
                                Text("Full Guide", color = p.violet, fontSize = 12.sp)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (idx < steps.lastIndex) {
                            OutlinedButton(onClick = onFinish, shape = RoundedCornerShape(100.dp)) {
                                Text("Skip", color = p.textMuted, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onStepChange(idx + 1) },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                            ) {
                                Text("Next →", color = p.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onFinish,
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                            ) {
                                Text("Done", color = p.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
