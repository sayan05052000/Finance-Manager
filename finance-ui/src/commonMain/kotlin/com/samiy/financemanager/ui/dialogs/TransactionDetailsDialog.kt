package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.AdaptiveDialogSheet
import com.samiy.financemanager.ui.components.AmountExpressionPreview
import com.samiy.financemanager.ui.components.AmountKeyboardAccessoryBar
import com.samiy.financemanager.ui.components.AppCalculatorKeyboard
import com.samiy.financemanager.ui.components.ObsidianDateField
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.components.formatEditableNumber
import com.samiy.financemanager.ui.components.formatLedgerNumber
import com.samiy.financemanager.ui.components.hasMathOperator
import com.samiy.financemanager.ui.components.isMobileTouchPlatform
import com.samiy.financemanager.ui.components.optionalFocusRequester
import com.samiy.financemanager.ui.components.rememberAutoFocusRequester
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.CategoryBadgeSquircle
import com.samiy.financemanager.ui.theme.EntityMonogramBadge
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import com.samiy.financemanager.ui.theme.resolveCategoryVisual
import kotlinx.coroutines.awaitCancellation
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs


@Composable
internal fun TargetBalanceDeltaPreview(
    txType: String,
    targetText: String,
    sourceLabel: String,
    currentBalance: Double?,
    privacyMasked: Boolean,
    onPrefillCurrent: (Double) -> Unit
) {
    val p = FinMngrThemeTokens.palette
    if (currentBalance == null) {
        Text(
            "Select a Source Bank Account or Loan below — the app computes the Debit/Credit for your selected type.",
            color = p.amber,
            fontSize = 11.sp
        )
        return
    }
    val preview = remember(txType, targetText, currentBalance) {
        if (targetText.isBlank()) null
        else runCatching { FinanceCoreMath.resolveTargetBalanceForType(txType, targetText, currentBalance) }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PillChip(
            label = "${sourceLabel.ifBlank { "Current" }}: ${FinMngrFormat.formatInr(currentBalance, privacyMasked, 2)}",
            textColor = p.textSecondary,
            containerColor = p.bgPill,
            borderColor = p.border,
            onClick = { onPrefillCurrent(currentBalance) }
        )
        preview?.onSuccess { (dVal, cVal) ->
            when {
                txType.equals("Expense", true) && dVal < 0.0 -> {
                    PillChip(
                        label = "Refund / Reversal -₹${formatLedgerNumber(kotlin.math.abs(dVal))} (+Balance)",
                        textColor = p.mint,
                        containerColor = p.greenBg,
                        borderColor = p.mint.copy(alpha = 0.55f),
                        onClick = {}
                    )
                }
                dVal > 0.0 -> {
                    PillChip(
                        label = "Deduct ₹${formatLedgerNumber(dVal)}",
                        textColor = p.rose,
                        containerColor = p.redBg,
                        borderColor = p.rose.copy(alpha = 0.55f),
                        onClick = {}
                    )
                }
                else -> {
                    PillChip(
                        label = "Add ₹${formatLedgerNumber(cVal)}",
                        textColor = p.mint,
                        containerColor = p.greenBg,
                        borderColor = p.mint.copy(alpha = 0.55f),
                        onClick = {}
                    )
                }
            }
        }?.onFailure { err ->
            val msg = err.message.orEmpty()
            when {
                msg.contains("already matches", ignoreCase = true) -> {
                    PillChip(
                        label = "Already at target balance",
                        textColor = p.amber,
                        containerColor = p.amberBg,
                        borderColor = p.amber.copy(alpha = 0.45f),
                        onClick = {}
                    )
                }
                msg.contains("Income cannot be negative", ignoreCase = true) -> {
                    PillChip(
                        label = "Target is lower — use Expense or Transfer to deduct",
                        textColor = p.rose,
                        containerColor = p.redBg,
                        borderColor = p.rose.copy(alpha = 0.45f),
                        onClick = {}
                    )
                }
                msg.isNotBlank() -> {
                    PillChip(
                        label = msg,
                        textColor = p.rose,
                        containerColor = p.redBg,
                        borderColor = p.rose.copy(alpha = 0.45f),
                        onClick = {}
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailsDialog(
    tx: UiTransaction,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onDuplicate: (() -> Unit)? = null
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    val visual = resolveCategoryVisual(tx.subCategory, tx.type, tx.isBalancingOut, amt, p)
    val amtColor = when {
        tx.isBalancingOut -> p.sky
        amt > 0 -> p.mint
        else -> p.rose
    }
    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 480.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryBadgeSquircle(visual = visual, size = 44.dp, cornerRadius = 13.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Transaction Details", color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                PillChip(
                    label = if (tx.syncState == "DIRTY") "Pending" else "Synced",
                    textColor = if (tx.syncState == "DIRTY") p.amber else p.mint,
                    containerColor = if (tx.syncState == "DIRTY") p.amberBg else p.greenBg
                )
            }
            TnumText(
                (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                color = amtColor,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            val destination = when {
                tx.destinationLoans.isNotBlank() -> tx.destinationLoans
                tx.destinationAccount.isNotBlank() -> tx.destinationAccount
                else -> ""
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.bgCardSecondary)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EntityMonogramBadge(name = tx.displaySource, size = 26.dp, cornerRadius = 8.dp)
                Text(tx.displaySource, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                if (destination.isNotBlank()) {
                    Text("→", color = p.sky, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    EntityMonogramBadge(name = destination, size = 26.dp, cornerRadius = 8.dp)
                    Text(destination, color = p.sky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            DetailRow("Date", "${tx.formattedDate} • ${tx.cycleLabel}")
            DetailRow("Type", if (tx.isBalancingOut) "${tx.type} (Balance adjustment)" else tx.type)
            DetailRow("Source", tx.displaySource)
            if (destination.isNotBlank()) {
                DetailRow("Destination", destination)
                DetailRow("Destination Type", "Transfer / Excluded from budget")
                val destAmt = -tx.effectiveAmount
                DetailRow(
                    "Destination Amount",
                    (if (destAmt > 0) "+" else "") + FinMngrFormat.formatInr(destAmt, privacyMasked)
                )
            }
            DetailRow("Running Balance", FinMngrFormat.formatInr(tx.remainder, privacyMasked))
            if (tx.taggedCreditCard.isNotBlank()) {
                DetailRow("Card Impact", "${tx.taggedCreditCard} (${if (tx.isEffectingUnbilled) "Unbilled" else "Billed"})")
            }
            if (tx.destinationTaggedCreditCard.isNotBlank()) {
                DetailRow(
                    "Destination Card Impact",
                    "${tx.destinationTaggedCreditCard} (${if (tx.destinationIsEffectingUnbilled) "Unbilled" else "Billed"})"
                )
            }
            if (tx.description.isNotBlank()) DetailRow("Notes", tx.description)
            DetailRow("Sync Status", if (tx.syncState == "DIRTY") "Waiting to sync" else "Synced")
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val btnPad = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(100.dp),
                    contentPadding = btnPad,
                    modifier = Modifier.height(38.dp)
                ) {
                    Text("Close", color = p.textSecondary, fontSize = 12.5.sp, maxLines = 1)
                }
                if (onDuplicate != null) {
                    OutlinedButton(
                        onClick = { onDismiss(); onDuplicate() },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, p.accentCyan),
                        contentPadding = btnPad,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("Repeat", color = p.accentCyan, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { onDelete(); onDismiss() },
                    shape = RoundedCornerShape(100.dp),
                    border = BorderStroke(1.dp, p.rose),
                    contentPadding = btnPad,
                    modifier = Modifier.height(38.dp)
                ) {
                    Text("Delete", color = p.rose, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = { onDismiss(); onEdit() },
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.sky),
                    contentPadding = btnPad,
                    modifier = Modifier.height(38.dp)
                ) {
                    Text("Edit", color = p.onColor(p.sky), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun DetailRow(label: String, value: String) {
    val p = FinMngrThemeTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = p.textMuted, fontSize = 12.sp)
        Text(
            value,
            color = p.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
