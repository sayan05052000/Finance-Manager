package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.icons.FinMngrIcons
import com.samiy.financemanager.core.QueuedMutationItem
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.AmountExpressionPreview
import com.samiy.financemanager.ui.components.AuroraDialogHeader
import com.samiy.financemanager.ui.components.ObsidianDateField
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.formatEditableNumber
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.components.stableUniqueKeys
import com.samiy.financemanager.ui.model.CardDraft
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrLookups
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.PolicyDraft
import com.samiy.financemanager.ui.model.SipDraft
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiLoan
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemePreset
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.paletteForPreset
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.Locale

@Composable
fun CardFormDialog(
    existing: UiCreditCard?,
    onSubmit: (CardDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    var cardName by remember(existing) { mutableStateOf(existing?.cardName ?: "") }
    var billed by remember(existing) { mutableStateOf(existing?.billedAmount?.let { formatEditableNumber(it) } ?: "0") }
    var unbilled by remember(existing) { mutableStateOf(existing?.unbilledAmount?.let { formatEditableNumber(it) } ?: "0") }
    var dueDate by remember(existing) { mutableStateOf(existing?.dueDate?.ifBlank { FinanceCoreMath.todayIstString() } ?: FinanceCoreMath.todayIstString()) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "Unpaid") }
    var errorMsg by remember(existing) { mutableStateOf<String?>(null) }
    val primaryFocus = rememberAutoFocusRequester(key = existing?.cardName ?: "new_card")

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 480.dp, maxHeight = 620.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.CreditCard,
                title = if (isEdit) "Edit Credit Card" else "Add Credit Card",
                subtitle = if (isEdit) cardName else "Track billed statements & due dates",
                gradientColors = listOf(Color(0xFFD97706), Color(0xFFEA580C), Color(0xFFBE123C)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isEdit) {
                    Text(cardName, color = p.textSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                } else {
                    ObsidianTextField("Card Name", cardName, { cardName = it; errorMsg = null }, focusRequester = primaryFocus)
                }
                ObsidianTextField("Billed Amount (₹)", billed, { billed = it; errorMsg = null }, keyboardType = KeyboardType.Text, focusRequester = if (isEdit) primaryFocus else null)
                AmountExpressionPreview(text = billed) { billed = it; errorMsg = null }
                if (!isEdit) {
                    ObsidianTextField("Unbilled Amount (₹)", unbilled, { unbilled = it; errorMsg = null }, keyboardType = KeyboardType.Text)
                    AmountExpressionPreview(text = unbilled) { unbilled = it; errorMsg = null }
                }
                ObsidianDateField("Due Date (dd/MM/yyyy)", dueDate, { dueDate = it; errorMsg = null })
                if (!isEdit) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Unpaid", "Paid").forEach { s ->
                            PillChip(s, if (status == s) p.mint else p.textSecondary, if (status == s) p.greenBg else p.bgCardSecondary) { status = s }
                        }
                    }
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = p.rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (cardName.isBlank()) {
                                errorMsg = "Enter a card name"
                                return@Button
                            }
                            if (dueDate.isNotBlank() && FinanceCoreMath.parseFlexibleDate(dueDate.trim()) == null) {
                                errorMsg = "Enter a valid due date (dd/MM/yyyy)"
                                return@Button
                            }
                            onSubmit(
                                CardDraft(
                                    cardName = cardName.trim(),
                                    billedAmount = FinanceCoreMath.evaluateAmountExpression(billed) ?: 0.0,
                                    unbilledAmount = FinanceCoreMath.evaluateAmountExpression(unbilled) ?: 0.0,
                                    dueDate = dueDate.trim(),
                                    status = status
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.amber)
                    ) {
                        Text(if (isEdit) "Update Card" else "Add Card", color = p.onColor(p.amber), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


@Composable
fun CardTransactionsDialog(
    card: UiCreditCard,
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    onLogTx: (cardName: String) -> Unit,
    onInspectTx: (UiTransaction) -> Unit = {},
    onOpenInLedger: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val list = remember(snapshot.transactions, card) {
        FinMngrLookups.transactionsForCreditCard(snapshot.transactions, card.cardName)
    }
    val total = card.billedAmount + card.unbilledAmount
    EntityTransactionsDialog(
        title = card.cardName,
        balanceLabel = "Total: ${FinMngrFormat.formatInr(total, privacyMasked)} (Billed: ${FinMngrFormat.formatInr(card.billedAmount, privacyMasked, 0)} • Unbilled: ${FinMngrFormat.formatInr(card.unbilledAmount, privacyMasked, 0)})",
        accentColor = if (card.isDueSoon || card.isOverdue) p.rose else p.amber,
        list = list,
        privacyMasked = privacyMasked,
        onLogTx = { onLogTx(card.cardName) },
        onInspectTx = onInspectTx,
        onOpenInLedger = onOpenInLedger,
        onDismiss = onDismiss
    )
}

