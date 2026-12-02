package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiTransaction
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs

@Composable
internal fun ObsidianTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    placeholder: String = ""
) {
    val p = FinMngrThemeTokens.palette
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.5.sp) },
        placeholder = if (placeholder.isNotEmpty()) { { Text(placeholder, color = p.textMuted, fontSize = 12.sp) } } else null,
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.accentCyan,
            unfocusedBorderColor = p.border,
            focusedContainerColor = p.bgCardSecondary,
            unfocusedContainerColor = p.bgCardSecondary,
            focusedTextColor = p.textPrimary,
            unfocusedTextColor = p.textPrimary,
            focusedLabelColor = p.accentCyan,
            unfocusedLabelColor = p.textSecondary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun TransactionFormDialog(
    snapshot: UiDatabaseSnapshot,
    existing: UiTransaction?,
    privacyMasked: Boolean,
    initialAccount: String = "",
    onSubmit: (TxDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    val today = FinanceCoreMath.todayIstString()
    val defaultCycle = FinanceCoreMath.cycleForDate(FinanceCoreMath.currentIstDate())

    var dateText by remember { mutableStateOf(existing?.formattedDate?.ifBlank { today } ?: today) }
    var txType by remember { mutableStateOf(existing?.type?.ifBlank { "Expense" } ?: "Expense") }
    var debitText by remember {
        mutableStateOf(
            when {
                existing == null -> ""
                existing.debitWithoutSign > 0 -> existing.debitWithoutSign.toString()
                existing.debit != 0.0 -> abs(existing.debit).toString()
                else -> ""
            }
        )
    }
    var creditText by remember {
        mutableStateOf(if (existing != null && existing.credit > 0) existing.credit.toString() else "")
    }
    var subCategory by remember { mutableStateOf(existing?.subCategory ?: snapshot.allSubCategories.firstOrNull().orEmpty()) }
    var account by remember { mutableStateOf(existing?.account ?: initialAccount) }
    var loan by remember { mutableStateOf(existing?.loans ?: "") }
    var taggedCard by remember { mutableStateOf(existing?.taggedCreditCard ?: "") }
    var offsetUnbilled by remember { mutableStateOf(existing?.isEffectingUnbilled ?: true) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var yearText by remember { mutableStateOf((existing?.year?.takeIf { it > 0 } ?: defaultCycle.first).toString()) }
    var monthText by remember { mutableStateOf((existing?.month?.takeIf { it > 0 } ?: defaultCycle.second).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val subCatOpts = remember(snapshot.allSubCategories) {
        snapshot.allSubCategories.map { PickerOption(it, it) }
    }
    val accOpts = remember(snapshot.accounts, privacyMasked) {
        listOf(PickerOption("", "(None)")) + snapshot.accounts.map {
            PickerOption(it.name, "${it.name} (${FinMngrFormat.formatInr(it.currentBalance, privacyMasked, 0)})")
        }
    }
    val loanOpts = remember(snapshot.loans, privacyMasked) {
        listOf(PickerOption("", "(None)")) + snapshot.loans.map {
            PickerOption(it.name, "${it.name} (${FinMngrFormat.formatInr(it.outstanding, privacyMasked, 0)})")
        }
    }
    val cardOpts = remember(snapshot.creditCards, privacyMasked) {
        listOf(PickerOption("", "(None)")) + snapshot.creditCards.map {
            PickerOption(it.cardName, "${it.cardName} (Billed: ${FinMngrFormat.formatCompactInr(it.billedAmount, privacyMasked)} / Unbilled: ${FinMngrFormat.formatCompactInr(it.unbilledAmount, privacyMasked)})")
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(if (isEdit) "Edit Transaction" else "Log Transaction", color = p.accentCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("6th-to-5th IST billing cycle • Optimistic instant save", color = p.textMuted, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Expense", "Income", "Do not Consider", "Transfer").forEach { t ->
                            val active = txType.equals(t, true)
                            PillChip(
                                label = if (t == "Do not Consider") "Transfer/DNC" else t,
                                textColor = if (active) p.accentCyan else p.textSecondary,
                                containerColor = if (active) p.greenBg else p.bgPill,
                                borderColor = if (active) p.accentCyan else p.border,
                                onClick = { txType = t }
                            )
                        }
                    }

                    ObsidianTextField("Date (dd/MM/yyyy)", dateText, {
                        dateText = it
                        FinanceCoreMath.parseFlexibleDate(it)?.let { parsed ->
                            val (cy, cm) = FinanceCoreMath.cycleForDate(parsed)
                            yearText = cy.toString()
                            monthText = cm.toString()
                        }
                    })

                    if (txType.equals("Expense", true) || txType.equals("Do not Consider", true) || txType.equals("Transfer", true)) {
                        ObsidianTextField("Debit Amount (₹)", debitText, { debitText = it }, placeholder = "e.g. 450")
                    }
                    if (txType.equals("Income", true) || txType.equals("Do not Consider", true) || txType.equals("Transfer", true)) {
                        ObsidianTextField("Credit Amount (₹)", creditText, { creditText = it }, placeholder = "e.g. 5000")
                    }

                    SearchablePickerField("Sub-Category", subCategory, subCatOpts, allowCustom = true, onSelected = { subCategory = it })
                    SearchablePickerField("Bank Account", account, accOpts, onSelected = { account = it })
                    SearchablePickerField("Loan / Credit Pool", loan, loanOpts, onSelected = { loan = it })
                    SearchablePickerField("Tagged Credit Card", taggedCard, cardOpts, onSelected = { taggedCard = it })

                    if (taggedCard.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = offsetUnbilled,
                                onCheckedChange = { offsetUnbilled = it },
                                colors = CheckboxDefaults.colors(checkedColor = p.accentCyan)
                            )
                            Text(
                                if (offsetUnbilled) "Impacts Card Unbilled Spend" else "Pays Down Billed Card Statement",
                                color = p.textPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    ObsidianTextField("Description / Notes", description, { description = it })

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ObsidianTextField("Cycle Year", yearText, { yearText = it }, modifier = Modifier.weight(1f))
                        ObsidianTextField("Cycle Month (1-12)", monthText, { monthText = it }, modifier = Modifier.weight(1f))
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg!!, color = p.rose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (dateText.isBlank()) {
                                errorMsg = "Date is required"
                                return@Button
                            }
                            val amounts = try {
                                FinanceCoreMath.resolveTransactionAmounts(txType, debitText, creditText)
                            } catch (ex: IllegalArgumentException) {
                                errorMsg = ex.message ?: "Invalid amount"
                                return@Button
                            }
                            val dVal = amounts.first
                            val cVal = amounts.second
                            val netVal = cVal - dVal
                            if (account.isBlank() && loan.isBlank()) {
                                errorMsg = "Select at least a Bank Account or Loan source"
                                return@Button
                            }
                            onSubmit(
                                TxDraft(
                                    existingId = existing?.id ?: 0L,
                                    existingSyncId = existing?.syncId.orEmpty(),
                                    date = dateText.trim(),
                                    type = txType,
                                    subCategory = subCategory.ifBlank { "General" },
                                    account = account,
                                    loans = loan,
                                    credit = cVal,
                                    debitWithoutSign = dVal,
                                    debit = if (dVal > 0) -dVal else 0.0,
                                    net = netVal,
                                    description = description.trim(),
                                    year = yearText.toIntOrNull() ?: defaultCycle.first,
                                    month = monthText.toIntOrNull() ?: defaultCycle.second,
                                    taggedCreditCard = taggedCard,
                                    isEffectingUnbilled = offsetUnbilled,
                                    ccOffsetTarget = if (offsetUnbilled) "unbilled" else "billed"
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentCyan)
                    ) {
                        Text(
                            if (isEdit) "Update" else "Save",
                            color = if (p.isDark) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionDetailsDialog(
    tx: UiTransaction,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val amt = tx.effectiveAmount
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transaction Details", color = p.accentCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                TnumText(
                    (if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked),
                    color = if (amt >= 0) p.mint else p.rose,
                    fontSize = 21.sp
                )
                DetailRow("Date", "${tx.formattedDate} • ${tx.cycleLabel}")
                DetailRow("Type", if (tx.isBalancingOut) "${tx.type} (Balancing Out)" else tx.type)
                DetailRow("Source", tx.displaySource)
                DetailRow("Running Balance", FinMngrFormat.formatInr(tx.remainder, privacyMasked))
                if (tx.taggedCreditCard.isNotBlank()) {
                    DetailRow("Card Impact", "${tx.taggedCreditCard} (${if (tx.isEffectingUnbilled) "Unbilled" else "Billed"})")
                }
                if (tx.description.isNotBlank()) DetailRow("Notes", tx.description)
                DetailRow("Sync", "#${tx.id} (${tx.syncState})")
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(100.dp)) {
                        Text("Close", color = p.textSecondary)
                    }
                    OutlinedButton(
                        onClick = { onDelete(); onDismiss() },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, p.rose),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete", color = p.rose, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onDismiss(); onEdit() },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.sky),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Edit", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DetailRow(label: String, value: String) {
    val p = FinMngrThemeTokens.palette
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = p.textMuted, fontSize = 12.sp)
        Text(value, color = p.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
