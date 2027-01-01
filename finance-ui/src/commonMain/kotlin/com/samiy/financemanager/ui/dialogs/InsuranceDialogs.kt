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
import com.samiy.financemanager.core.QueuedMutationItem
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.icons.FinMngrIcons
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
fun PolicyFormDialog(
    existing: UiInsurance?,
    autoMarkPaid: Boolean,
    onSubmit: (PolicyDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    val today = FinanceCoreMath.todayIstString()
    var policyNum by remember(existing) { mutableStateOf(existing?.policyNumber ?: "") }
    var subCat by remember(existing) { mutableStateOf(existing?.subCategory?.ifBlank { "LIC Policies" } ?: "LIC Policies") }
    var birthDate by remember(existing) { mutableStateOf(existing?.birthDate?.ifBlank { "05/05/2000" } ?: "05/05/2000") }
    var premium by remember(existing) { mutableStateOf(existing?.premiumAmount?.let { formatEditableNumber(it) } ?: "") }
    var sumAssured by remember(existing) { mutableStateOf(existing?.sumAssured?.let { formatEditableNumber(it) } ?: "0") }

    val origDue = existing?.formattedDueDate.orEmpty()
    val origLastPaid = existing?.formattedLastPaid.orEmpty()
    val shiftedDue = remember(origDue, existing?.formattedLastDate) {
        val base = FinanceCoreMath.parseFlexibleDate(origDue) ?: FinanceCoreMath.currentIstDate()
        val plus1 = base.plusYears(1)
        val mat = FinanceCoreMath.parseFlexibleDate(existing?.formattedLastDate.orEmpty())
        val capped = if (mat != null && plus1.isAfter(mat)) mat else plus1
        String.format(Locale.US, "%02d/%02d/%04d", capped.dayOfMonth, capped.monthValue, capped.year)
    }

    var markPaidChecked by remember(existing, autoMarkPaid) { mutableStateOf(isEdit && autoMarkPaid && existing.isMatured == false) }
    var dueDate by remember(existing, markPaidChecked) { mutableStateOf(if (markPaidChecked) shiftedDue else (origDue.ifBlank { today })) }
    var lastPaid by remember(existing, markPaidChecked) { mutableStateOf(if (markPaidChecked) today else (origLastPaid.ifBlank { today })) }
    var maturityDate by remember(existing) { mutableStateOf(existing?.formattedLastDate ?: "") }
    var remaining by remember(existing) { mutableStateOf(existing?.installmentsRemaining ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var errorMsg by remember(existing) { mutableStateOf<String?>(null) }
    val primaryFocus = rememberAutoFocusRequester(key = existing?.policyNumber ?: "new_policy")

    val providerOpts = remember {
        listOf("LIC Policies", "Tata AIA Policy", "Health Insurance", "Term Insurance", "Brother LIC Policies", "Sister LIC Policies")
            .map { PickerOption(it, it) }
    }

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 520.dp, maxHeight = 700.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.Shield,
                title = if (isEdit) "Update Policy #$policyNum" else "Add Insurance Policy",
                subtitle = "Annual premiums, maturity & 14-day reminders",
                gradientColors = listOf(Color(0xFF059669), Color(0xFF0D9488), Color(0xFF0284C7)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isEdit) {
                        ObsidianTextField("Policy Number", policyNum, { policyNum = it; errorMsg = null }, focusRequester = primaryFocus)
                        SearchablePickerField("Provider / Bucket", subCat, providerOpts, allowCustom = true, onSelected = { subCat = it })
                        ObsidianDateField("Birth Date (dd/MM/yyyy)", birthDate, { birthDate = it; errorMsg = null })
                        ObsidianTextField("Premium Amount (₹)", premium, { premium = it; errorMsg = null }, keyboardType = KeyboardType.Text)
                        AmountExpressionPreview(text = premium) { premium = it; errorMsg = null }
                        ObsidianTextField("Sum Assured (₹)", sumAssured, { sumAssured = it; errorMsg = null }, keyboardType = KeyboardType.Text)
                        AmountExpressionPreview(text = sumAssured) { sumAssured = it; errorMsg = null }
                    } else if (existing.isMatured == false) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = markPaidChecked,
                                onCheckedChange = { c ->
                                    markPaidChecked = c
                                    errorMsg = null
                                    if (c) {
                                        lastPaid = today
                                        dueDate = shiftedDue
                                    } else {
                                        lastPaid = origLastPaid
                                        dueDate = origDue
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = p.mint)
                            )
                            Text("Mark Paid Today & shift Due Date +1 Yr", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    ObsidianDateField("Last Paid (dd/MM/yyyy)", lastPaid, { lastPaid = it; errorMsg = null })
                    ObsidianDateField("Due Date (dd/MM/yyyy)", dueDate, { dueDate = it; errorMsg = null }, enabled = !markPaidChecked)
                    if (!isEdit) {
                        ObsidianDateField("Maturity Date (dd/MM/yyyy)", maturityDate, { maturityDate = it; errorMsg = null })
                        ObsidianTextField("Notes", notes, { notes = it })
                    } else {
                        ObsidianTextField("Installments Remaining", remaining, { remaining = it }, focusRequester = if (isEdit) primaryFocus else null)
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
                            if (policyNum.isBlank()) {
                                errorMsg = "Enter a policy number"
                                return@Button
                            }
                            if (dueDate.isNotBlank() && FinanceCoreMath.parseFlexibleDate(dueDate.trim()) == null) {
                                errorMsg = "Enter a valid due date (dd/MM/yyyy)"
                                return@Button
                            }
                            if (lastPaid.isNotBlank() && FinanceCoreMath.parseFlexibleDate(lastPaid.trim()) == null) {
                                errorMsg = "Enter a valid last paid date (dd/MM/yyyy)"
                                return@Button
                            }
                            val derivedCat = when {
                                subCat.contains("Brother", true) -> "Brother Savings"
                                subCat.contains("Sister", true) -> "Sister Savings"
                                subCat.contains("Insurance", true) -> "Insurance"
                                else -> "Savings"
                            }
                            onSubmit(
                                PolicyDraft(
                                    policyNumber = policyNum.trim(),
                                    birthDate = birthDate.trim(),
                                    subCategory = subCat,
                                    category = derivedCat,
                                    premiumAmount = FinanceCoreMath.evaluateAmountExpression(premium) ?: (existing?.premiumAmount ?: 0.0),
                                    sumAssured = FinanceCoreMath.evaluateAmountExpression(sumAssured) ?: (existing?.sumAssured ?: 0.0),
                                    dueDate = dueDate.trim(),
                                    lastPaid = lastPaid.trim(),
                                    lastDate = maturityDate.trim(),
                                    installmentsRemaining = remaining.trim(),
                                    notes = notes.trim()
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.mint)
                    ) {
                        Text(if (markPaidChecked) "Mark Paid +1 Yr" else if (isEdit) "Update Policy" else "Add Policy", color = p.onColor(p.mint), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

