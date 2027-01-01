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
fun SipFormDialog(
    snapshot: UiDatabaseSnapshot,
    existing: UiSip?,
    onSubmit: (SipDraft, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    var fundName by remember(existing) { mutableStateOf(existing?.fundName ?: snapshot.holdings.firstOrNull()?.schemeName.orEmpty()) }
    var role by remember(existing) { mutableStateOf(existing?.role?.ifBlank { "Core" } ?: "Core") }
    var currentSip by remember(existing) { mutableStateOf(existing?.currentSip?.let { formatEditableNumber(it) } ?: "") }
    var currentStatus by remember(existing) { mutableStateOf(existing?.currentStatus?.ifBlank { "Not Paid" } ?: "Not Paid") }
    var nextSip by remember(existing) { mutableStateOf(existing?.nextSip?.let { formatEditableNumber(it) } ?: "") }
    var nextStatus by remember(existing) { mutableStateOf(existing?.nextStatus?.ifBlank { "Not Paid" } ?: "Not Paid") }
    var bankAccount by remember(existing) { mutableStateOf(existing?.bankAccount ?: snapshot.accounts.firstOrNull()?.name.orEmpty()) }
    var platform by remember(existing) { mutableStateOf(existing?.platform?.ifBlank { "Groww" } ?: "Groww") }
    var errorMsg by remember(existing) { mutableStateOf<String?>(null) }
    val sipAmountFocus = rememberAutoFocusRequester(key = existing?.fundName ?: "new_sip")

    val fundOpts = remember(snapshot.holdings) { snapshot.holdings.map { PickerOption(it.schemeName, it.schemeName) }.distinctBy { it.key } }
    val accOpts = remember(snapshot.accounts) { snapshot.accounts.map { PickerOption(it.name, it.name) } }
    val roleOpts = remember { listOf("Core", "Satellite", "ELSS", "Emergency", "Family").map { PickerOption(it, it) } }
    val platOpts = remember { listOf("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other").map { PickerOption(it, it) } }
    val statusOpts = remember { listOf("Paid", "Not Paid").map { PickerOption(it, it) } }

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 520.dp, maxHeight = 680.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.TrendingUp,
                title = if (isEdit) "Edit SIP" else "Add SIP",
                subtitle = if (isEdit) fundName else "Monthly recurring investment plan",
                gradientColors = listOf(Color(0xFF0284C7), Color(0xFF4F46E5), Color(0xFF0D9488)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isEdit) {
                        Text(fundName, color = p.textSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    } else {
                        SearchablePickerField("Fund Name", fundName, fundOpts, allowCustom = true, onSelected = { fundName = it; errorMsg = null })
                    }
                    SearchablePickerField("Role", role, roleOpts, allowCustom = true, onSelected = { role = it })
                    ObsidianTextField("Current SIP (₹)", currentSip, { currentSip = it; errorMsg = null }, keyboardType = KeyboardType.Text, focusRequester = sipAmountFocus)
                    AmountExpressionPreview(text = currentSip) { currentSip = it; errorMsg = null }
                    if (isEdit) {
                        SearchablePickerField("Current Status", currentStatus, statusOpts, onSelected = { currentStatus = it })
                        ObsidianTextField("Next SIP (₹)", nextSip, { nextSip = it; errorMsg = null }, keyboardType = KeyboardType.Text)
                        AmountExpressionPreview(text = nextSip) { nextSip = it; errorMsg = null }
                        SearchablePickerField("Next Status", nextStatus, statusOpts, onSelected = { nextStatus = it })
                    }
                    SearchablePickerField("Bank Account", bankAccount, accOpts, allowCustom = true, onSelected = { bankAccount = it })
                    SearchablePickerField("Platform", platform, platOpts, allowCustom = true, onSelected = { platform = it })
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
                            if (fundName.isBlank()) {
                                errorMsg = "Select or enter a fund name"
                                return@Button
                            }
                            val curAmt = FinanceCoreMath.evaluateAmountExpression(currentSip)
                            if (curAmt == null || curAmt <= 0.0) {
                                errorMsg = "Enter a valid positive SIP amount"
                                return@Button
                            }
                            val nxtAmt = if (isEdit) {
                                FinanceCoreMath.evaluateAmountExpression(nextSip) ?: curAmt
                            } else curAmt
                            if (nxtAmt < 0.0) {
                                errorMsg = "Next SIP amount cannot be negative"
                                return@Button
                            }
                            onSubmit(
                                SipDraft(
                                    fundName = fundName.trim(),
                                    role = role.trim(),
                                    currentSip = curAmt,
                                    currentMonth = existing?.currentMonth ?: "",
                                    currentStatus = currentStatus,
                                    nextSip = nxtAmt,
                                    nextMonth = existing?.nextMonth ?: "",
                                    nextStatus = nextStatus,
                                    bankAccount = bankAccount,
                                    platform = platform
                                ),
                                isEdit
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.sky)
                    ) {
                        Text(if (isEdit) "Update SIP" else "Add SIP", color = p.onColor(p.sky), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

