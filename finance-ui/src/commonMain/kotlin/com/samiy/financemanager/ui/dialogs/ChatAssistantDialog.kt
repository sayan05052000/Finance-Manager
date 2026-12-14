package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.OfflineChatContext
import com.samiy.financemanager.core.OfflineChatDraft
import com.samiy.financemanager.core.OfflineChatEngine
import com.samiy.financemanager.core.OfflineChatTxSummary
import com.samiy.financemanager.core.OfflineSourceOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.optionalFocusRequester
import com.samiy.financemanager.ui.components.platformHandPointer
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs

data class OfflineChatUiMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val draft: OfflineChatDraft? = null,
    val suggestedSources: List<OfflineSourceOption> = emptyList(),
    val isSaved: Boolean = false,
    val isDismissed: Boolean = false
)

@Stable
class OfflineChatSessionState {
    val messages = mutableStateListOf<OfflineChatUiMessage>()
    private var nextId by mutableLongStateOf(1L)

    fun nextMessageId(): Long {
        val current = nextId
        nextId += 1L
        return current
    }

    fun clear() {
        messages.clear()
    }
}

fun OfflineChatDraft.toTxDraft(): TxDraft = TxDraft(
    date = date,
    type = type,
    subCategory = subCategory.ifBlank { "General" },
    account = account,
    loans = loans,
    credit = credit,
    debitWithoutSign = debitWithoutSign,
    debit = debit,
    net = net,
    description = description,
    year = year,
    month = month,
    taggedCreditCard = FinanceCoreMath.resolveTaggedCreditCard(loans, taggedCreditCard),
    isEffectingUnbilled = isEffectingUnbilled,
    ccOffsetTarget = if (isEffectingUnbilled) "unbilled" else "billed",
    destinationAccount = destinationAccount,
    destinationLoans = destinationLoans,
    destinationTaggedCreditCard = FinanceCoreMath.resolveTaggedCreditCard(destinationLoans, destinationTaggedCreditCard),
    destinationIsEffectingUnbilled = destinationIsEffectingUnbilled
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatAssistantDialog(
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    session: OfflineChatSessionState,
    onSaveTransaction: (TxDraft) -> Unit,
    onEditDraftInForm: (TxDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val inputFocus = rememberAutoFocusRequester(key = "offline_chat_input")

    val chatContext = remember(snapshot, privacyMasked) {
        val historicalNotes = snapshot.transactions
            .filter { it.description.isNotBlank() && it.subCategory.isNotBlank() }
            .take(150)
            .associate { it.description to it.subCategory }
        val cycleYear = snapshot.currentCycle.cycleYear
        val cycleMonth = snapshot.currentCycle.cycleMonthNumber
        val currentCycleTxs = snapshot.transactions
            .filter {
                !it.isPairedDestination &&
                    (cycleYear <= 0 || cycleMonth <= 0 || (it.cycleYear == cycleYear && it.cycleMonth == cycleMonth))
            }
            .map { tx ->
                OfflineChatTxSummary(
                    formattedDate = tx.formattedDate,
                    cycleYear = tx.cycleYear,
                    cycleMonth = tx.cycleMonth,
                    type = tx.type,
                    subCategory = tx.subCategory,
                    description = tx.description,
                    effectiveAmount = tx.effectiveAmount,
                    account = tx.account,
                    loans = tx.loans,
                    taggedCreditCard = tx.taggedCreditCard
                )
            }
        OfflineChatContext(
            accountNames = snapshot.accounts.map { it.name },
            loanNames = snapshot.loans.map { it.name },
            creditCardNames = snapshot.creditCards.map { it.cardName },
            subCategories = snapshot.allSubCategories,
            historicalNotesToSubCat = historicalNotes,
            cycleStartDay = snapshot.currentCycle.cycleStartDay,
            privacyMasked = privacyMasked,
            estimatedNetWorth = snapshot.estimatedNetWorth,
            totalBankBalance = snapshot.totalBankBalance,
            creditCardDueAmount = snapshot.creditCardDueAmount,
            totalLoanDebt = snapshot.totalLoanDebt,
            cycleLabel = snapshot.currentCycle.cycleMonth,
            cycleBudget = snapshot.currentCycle.budget,
            cycleSpend = snapshot.currentCycle.totalSpend,
            cycleRemainder = snapshot.currentCycle.remainder,
            canSpendPerDay = snapshot.currentCycle.canSpendPerDay,
            daysLeft = snapshot.currentCycle.daysLeft,
            accountBalances = snapshot.accounts.associate { it.name to it.currentBalance },
            cardDues = snapshot.creditCards.associate { it.cardName to (it.billedAmount to it.unbilledAmount) },
            currentCycleTransactions = currentCycleTxs
        )
    }

    LaunchedEffect(session.messages.size) {
        if (session.messages.isNotEmpty()) {
            listState.animateScrollToItem(session.messages.lastIndex)
        }
    }

    fun sendText(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        session.messages.add(
            OfflineChatUiMessage(
                id = session.nextMessageId(),
                isUser = true,
                text = trimmed
            )
        )
        val reply = OfflineChatEngine.parseAndRespond(trimmed, chatContext)
        session.messages.add(
            OfflineChatUiMessage(
                id = session.nextMessageId(),
                isUser = false,
                text = reply.message,
                draft = reply.draft,
                suggestedSources = reply.suggestedSources
            )
        )
        input = ""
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
                .widthIn(max = 580.dp)
                .fillMaxWidth(0.94f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.accentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = p.accentCyan, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text("Private Chat Assistant", color = p.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = p.mint, modifier = Modifier.size(11.dp))
                                Text("100% Offline • Zero data leaves device", color = p.mint, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (session.messages.isNotEmpty()) {
                            IconButton(
                                onClick = { session.clear() },
                                modifier = Modifier.size(34.dp).platformHandPointer()
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat", tint = p.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp).platformHandPointer()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (session.messages.isEmpty()) {
                    val sampleAcc = snapshot.accounts.firstOrNull()?.name ?: "HDFC"
                    val secondAcc = snapshot.accounts.getOrNull(1)?.name ?: "SBI"
                    val starters = remember(sampleAcc, secondAcc) {
                        listOf(
                            "450 swiggy $sampleAcc",
                            "Transfer 5k from $sampleAcc to $secondAcc",
                            "How much left in budget?",
                            "Credit card due?"
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(p.bgCardSecondary)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Log expenses, income, transfers, or ask about balances privately.",
                            color = p.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "No external AI or servers are used — parsing happens locally against your accounts and categories.",
                            color = p.textMuted,
                            fontSize = 11.5.sp
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            starters.forEach { sample ->
                                PillChip(
                                    label = sample,
                                    textColor = p.accentCyan,
                                    containerColor = p.bgPill,
                                    borderColor = p.borderLuminous,
                                    onClick = { sendText(sample) }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(session.messages, key = { _, m -> m.id }) { idx, msg ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (msg.isUser) p.accentBg else p.bgCardSecondary,
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (msg.isUser) p.accentCyan.copy(alpha = 0.5f) else p.borderLuminous
                                    ),
                                    modifier = Modifier.widthIn(max = 460.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = msg.text,
                                            color = if (msg.isUser) p.accentCyan else p.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (msg.isUser) FontWeight.SemiBold else FontWeight.Normal
                                        )

                                        val draft = msg.draft
                                        if (draft != null && !msg.isDismissed) {
                                            ChatDraftPreviewCard(
                                                draft = draft,
                                                privacyMasked = privacyMasked,
                                                isSaved = msg.isSaved,
                                                suggestedSources = msg.suggestedSources,
                                                onPickSource = { opt ->
                                                    val updatedDraft = draft.copy(
                                                        account = opt.account,
                                                        loans = opt.loan,
                                                        taggedCreditCard = opt.taggedCard
                                                    )
                                                    val updatedMsg = if (updatedDraft.hasDestination) {
                                                        "Ready to log ${updatedDraft.type}: ${FinanceCoreMath.formatInrCompact(updatedDraft.amount)} from ${updatedDraft.sourceDisplay} → ${updatedDraft.destinationDisplay}."
                                                    } else {
                                                        "Ready to log ${updatedDraft.type}: ${FinanceCoreMath.formatInrCompact(updatedDraft.amount)} (${updatedDraft.subCategory}) via ${updatedDraft.sourceDisplay}."
                                                    }
                                                    session.messages[idx] = msg.copy(
                                                        text = updatedMsg,
                                                        draft = updatedDraft,
                                                        suggestedSources = emptyList()
                                                    )
                                                },
                                                onConfirmSave = {
                                                    onSaveTransaction(draft.toTxDraft())
                                                    session.messages[idx] = msg.copy(
                                                        isSaved = true,
                                                        suggestedSources = emptyList()
                                                    )
                                                },
                                                onEditInForm = {
                                                    onDismiss()
                                                    onEditDraftInForm(draft.toTxDraft())
                                                },
                                                onDismissDraft = {
                                                    session.messages[idx] = msg.copy(isDismissed = true)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                "e.g. \"320 coffee hdfc\" or \"budget left?\"",
                                color = p.textMuted,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendText(input) }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.accentCyan,
                            unfocusedBorderColor = p.borderLuminous,
                            focusedContainerColor = p.bgCardSecondary,
                            unfocusedContainerColor = p.bgCardSecondary,
                            focusedTextColor = p.textPrimary,
                            unfocusedTextColor = p.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .optionalFocusRequester(inputFocus)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                                    sendText(input)
                                    true
                                } else {
                                    false
                                }
                            }
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (input.isNotBlank()) p.accentCyan else p.bgPill,
                        border = BorderStroke(1.dp, if (input.isNotBlank()) p.accentCyan else p.borderLuminous),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .platformHandPointer()
                            .clickable(enabled = input.isNotBlank()) { sendText(input) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = if (input.isNotBlank()) p.onAccent else p.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatDraftPreviewCard(
    draft: OfflineChatDraft,
    privacyMasked: Boolean,
    isSaved: Boolean,
    suggestedSources: List<OfflineSourceOption>,
    onPickSource: (OfflineSourceOption) -> Unit,
    onConfirmSave: () -> Unit,
    onEditInForm: () -> Unit,
    onDismissDraft: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val typeColor = when (draft.type) {
        "Income" -> p.mint
        "Do not Consider" -> p.sky
        else -> p.rose
    }
    val typeBg = when (draft.type) {
        "Income" -> p.greenBg
        "Do not Consider" -> p.blueBg
        else -> p.redBg
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.bgCard,
        border = BorderStroke(1.dp, if (isSaved) p.mint.copy(alpha = 0.55f) else p.borderLuminous),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillChip(
                        label = if (draft.type == "Do not Consider") "Transfer / DNC" else draft.type,
                        textColor = typeColor,
                        containerColor = typeBg
                    )
                    PillChip(
                        label = draft.subCategory,
                        textColor = p.textPrimary,
                        containerColor = p.bgPill
                    )
                }
                TnumText(
                    text = FinMngrFormat.formatInr(abs(draft.amount), privacyMasked),
                    color = typeColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (draft.hasDestination) {
                        "From ${draft.sourceDisplay} → ${draft.destinationDisplay}"
                    } else {
                        "Source: ${draft.sourceDisplay}"
                    },
                    color = if (draft.hasSource) p.textPrimary else p.amber,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${draft.date} • Cycle ${draft.month}/${draft.year} • ${draft.description}",
                    color = p.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isSaved && suggestedSources.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    suggestedSources.forEach { opt ->
                        PillChip(
                            label = opt.label,
                            textColor = p.sky,
                            containerColor = p.blueBg,
                            borderColor = p.sky.copy(alpha = 0.4f),
                            onClick = { onPickSource(opt) }
                        )
                    }
                }
            }

            if (isSaved) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = p.mint, modifier = Modifier.size(16.dp))
                    Text("Saved to ledger", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        enabled = draft.hasSource,
                        onClick = onConfirmSave,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text("Save", color = p.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onEditInForm,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = p.sky, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit in Form", color = p.sky, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onDismissDraft,
                        shape = RoundedCornerShape(100.dp)
                    ) {
                        Text("Dismiss", color = p.textMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
