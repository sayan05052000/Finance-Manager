package com.samiy.financemanager.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.QueuedMutationItem
import com.samiy.financemanager.ui.components.FinMngrSearchField
import com.samiy.financemanager.ui.components.GlassCard
import com.samiy.financemanager.ui.components.PickerOption
import com.samiy.financemanager.ui.components.PillChip
import com.samiy.financemanager.ui.components.SearchablePickerField
import com.samiy.financemanager.ui.components.TnumText
import com.samiy.financemanager.ui.model.CardDraft
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrTab
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.PolicyDraft
import com.samiy.financemanager.ui.model.SipDraft
import com.samiy.financemanager.ui.model.UiAccount
import com.samiy.financemanager.ui.model.UiCreditCard
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiGoal
import com.samiy.financemanager.ui.model.UiInsurance
import com.samiy.financemanager.ui.model.UiSip
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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
    onSubmit: (SipDraft, isEdit: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    var fundName by remember { mutableStateOf(existing?.fundName ?: "") }
    var role by remember { mutableStateOf(existing?.role?.ifBlank { "Core" } ?: "Core") }
    var currentSip by remember { mutableStateOf(existing?.currentSip?.toString() ?: "") }
    var currentStatus by remember { mutableStateOf(existing?.currentStatus ?: "Not Paid") }
    var nextSip by remember { mutableStateOf(existing?.nextSip?.toString() ?: "") }
    var nextStatus by remember { mutableStateOf(existing?.nextStatus ?: "Not Paid") }
    var bankAccount by remember { mutableStateOf(existing?.bankAccount ?: "") }
    var platform by remember { mutableStateOf(existing?.platform?.ifBlank { "Groww" } ?: "Groww") }

    val fundOpts = remember(snapshot.holdings) { snapshot.holdings.map { PickerOption(it.schemeName, it.schemeName) }.distinctBy { it.key } }
    val roleOpts = remember { listOf("Core", "Satellite", "Emergency Corpus Build", "Insurance Shield", "Aggressor", "Debt", "Other").map { PickerOption(it, it) } }
    val statusOpts = remember { listOf("Not Paid", "Paid", "Skipped").map { PickerOption(it, it) } }
    val accOpts = remember(snapshot.accounts) { listOf(PickerOption("", "(None)")) + snapshot.accounts.map { PickerOption(it.name, it.name) } }
    val platOpts = remember { listOf("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other").map { PickerOption(it, it) } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(if (isEdit) "Edit SIP" else "Add SIP", color = p.sky, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isEdit) {
                        Text(fundName, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    } else {
                        SearchablePickerField("Fund Name", fundName, fundOpts, allowCustom = true, onSelected = { fundName = it })
                    }
                    SearchablePickerField("Role", role, roleOpts, allowCustom = true, onSelected = { role = it })
                    ObsidianTextField("Current SIP (₹)", currentSip, { currentSip = it })
                    if (isEdit) {
                        SearchablePickerField("Current Status", currentStatus, statusOpts, onSelected = { currentStatus = it })
                        ObsidianTextField("Next SIP (₹)", nextSip, { nextSip = it })
                        SearchablePickerField("Next Status", nextStatus, statusOpts, onSelected = { nextStatus = it })
                    }
                    SearchablePickerField("Bank Account", bankAccount, accOpts, allowCustom = true, onSelected = { bankAccount = it })
                    SearchablePickerField("Platform", platform, platOpts, allowCustom = true, onSelected = { platform = it })
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val curAmt = currentSip.toDoubleOrNull() ?: 0.0
                            val nxtAmt = if (isEdit) (nextSip.toDoubleOrNull() ?: curAmt) else curAmt
                            onSubmit(
                                SipDraft(
                                    fundName = fundName.trim(),
                                    role = role,
                                    currentSip = curAmt,
                                    currentMonth = existing?.currentMonth.orEmpty(),
                                    currentStatus = currentStatus,
                                    nextSip = nxtAmt,
                                    nextMonth = existing?.nextMonth.orEmpty(),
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
                        Text(if (isEdit) "Update SIP" else "Add SIP", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CardFormDialog(
    existing: UiCreditCard?,
    onSubmit: (CardDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    var cardName by remember { mutableStateOf(existing?.cardName ?: "") }
    var billed by remember { mutableStateOf(existing?.billedAmount?.toString() ?: "0") }
    var unbilled by remember { mutableStateOf(existing?.unbilledAmount?.toString() ?: "0") }
    var dueDate by remember { mutableStateOf(existing?.dueDate?.ifBlank { FinanceCoreMath.todayIstString() } ?: FinanceCoreMath.todayIstString()) }
    var status by remember { mutableStateOf(existing?.status ?: "Unpaid") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isEdit) "Edit Credit Card" else "Add Credit Card", color = p.amber, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (isEdit) {
                    Text(cardName, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                } else {
                    ObsidianTextField("Card Name", cardName, { cardName = it })
                }
                ObsidianTextField("Billed Amount (₹)", billed, { billed = it })
                if (!isEdit) {
                    ObsidianTextField("Unbilled Amount (₹)", unbilled, { unbilled = it })
                }
                ObsidianTextField("Due Date (dd/MM/yyyy)", dueDate, { dueDate = it })
                if (!isEdit) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Unpaid", "Paid").forEach { s ->
                            PillChip(s, if (status == s) p.mint else p.textSecondary, if (status == s) p.greenBg else p.bgPill) { status = s }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSubmit(
                                CardDraft(
                                    cardName = cardName.trim(),
                                    billedAmount = billed.toDoubleOrNull() ?: 0.0,
                                    unbilledAmount = unbilled.toDoubleOrNull() ?: 0.0,
                                    dueDate = dueDate.trim(),
                                    status = status
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.amber)
                    ) {
                        Text(if (isEdit) "Update Card" else "Add Card", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private data class AllocRowState(var key: String, var pct: String)

@Composable
fun GoalFormDialog(
    snapshot: UiDatabaseSnapshot,
    existing: UiGoal?,
    onSubmit: (GoalDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val isEdit = existing != null
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var target by remember { mutableStateOf(existing?.targetAmount?.toString() ?: "") }
    var manualCurrent by remember { mutableStateOf(existing?.currentAmount?.toString() ?: "0") }
    val initiallyDynamic = existing != null && existing.contributionJson.isNotBlank() && existing.contributionJson.trim() != "{}"
    var isDynamic by remember { mutableStateOf(initiallyDynamic) }

    val accAllocRows = remember {
        mutableStateListOf<AllocRowState>().apply {
            if (initiallyDynamic && existing != null) {
                runCatching {
                    val obj = Json.parseToJsonElement(existing.contributionJson) as? JsonObject
                    (obj?.get("accounts") as? JsonObject)?.forEach { (k, v) ->
                        val pct = ((v.jsonPrimitive.doubleOrNull ?: 0.0) * 100.0).toInt().toString()
                        add(AllocRowState(k, pct))
                    }
                }
            }
        }
    }
    val mfAllocRows = remember {
        mutableStateListOf<AllocRowState>().apply {
            if (initiallyDynamic && existing != null) {
                runCatching {
                    val obj = Json.parseToJsonElement(existing.contributionJson) as? JsonObject
                    val arr = (obj?.get("mutual_funds") ?: obj?.get("mutualFunds")) as? JsonArray
                    arr?.forEach { el ->
                        val r = el as? JsonObject
                        val v = r?.get("value")?.jsonPrimitive?.contentOrNull.orEmpty()
                        val pct = ((r?.get("percentage")?.jsonPrimitive?.doubleOrNull ?: 0.0) * 100.0).toInt().toString()
                        if (v.isNotBlank()) add(AllocRowState(v, pct))
                    }
                }
            }
        }
    }

    val accOpts = remember(snapshot.accounts) { snapshot.accounts.map { PickerOption(it.name, it.name) } }
    val mfBucketOpts = remember(snapshot.holdings) {
        snapshot.holdings.mapNotNull { it.savingsType.ifBlank { null } }.distinct().map { PickerOption(it, it) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(if (isEdit) "Edit Goal" else "Add Financial Goal", color = p.violet, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ObsidianTextField("Goal Name", name, { name = it })
                    ObsidianTextField("Target Amount (₹)", target, { target = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip("Manual", if (!isDynamic) p.accentCyan else p.textSecondary, if (!isDynamic) p.greenBg else p.bgPill) { isDynamic = false }
                        PillChip("Dynamic Asset Links", if (isDynamic) p.violet else p.textSecondary, if (isDynamic) p.purpleBg else p.bgPill) { isDynamic = true }
                    }
                    if (!isDynamic) {
                        ObsidianTextField("Current Balance (₹)", manualCurrent, { manualCurrent = it })
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Linked Bank Accounts", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            PillChip("+ Account %", p.mint, p.greenBg) {
                                if (accOpts.isNotEmpty()) accAllocRows.add(AllocRowState(accOpts.first().key, "50"))
                            }
                        }
                        accAllocRows.forEachIndexed { idx, row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                SearchablePickerField("Account", row.key, accOpts, onSelected = { accAllocRows[idx] = row.copy(key = it) }, modifier = Modifier.weight(1.4f))
                                ObsidianTextField("%", row.pct, { accAllocRows[idx] = row.copy(pct = it) }, modifier = Modifier.weight(0.7f))
                                IconButton(onClick = { accAllocRows.removeAt(idx) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = p.rose) }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Linked Mutual Fund Buckets", color = p.sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            PillChip("+ Bucket %", p.sky, p.blueBg) {
                                if (mfBucketOpts.isNotEmpty()) mfAllocRows.add(AllocRowState(mfBucketOpts.first().key, "50"))
                            }
                        }
                        mfAllocRows.forEachIndexed { idx, row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                SearchablePickerField("MF Bucket", row.key, mfBucketOpts, onSelected = { mfAllocRows[idx] = row.copy(key = it) }, modifier = Modifier.weight(1.4f))
                                ObsidianTextField("%", row.pct, { mfAllocRows[idx] = row.copy(pct = it) }, modifier = Modifier.weight(0.7f))
                                IconButton(onClick = { mfAllocRows.removeAt(idx) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = p.rose) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isBlank()) return@Button
                            val contribJson = if (!isDynamic) "{}" else buildJsonObject {
                                val accObj = buildJsonObject {
                                    accAllocRows.forEach { r ->
                                        val pv = r.pct.toDoubleOrNull() ?: 0.0
                                        if (r.key.isNotBlank() && pv > 0) put(r.key, pv / 100.0)
                                    }
                                }
                                val mfArr = buildJsonArray {
                                    mfAllocRows.forEach { r ->
                                        val pv = r.pct.toDoubleOrNull() ?: 0.0
                                        if (r.key.isNotBlank() && pv > 0) {
                                            add(buildJsonObject {
                                                put("column", "catgory")
                                                put("value", r.key)
                                                put("percentage", pv / 100.0)
                                            })
                                        }
                                    }
                                }
                                if (accObj.isNotEmpty()) put("accounts", accObj)
                                if (mfArr.isNotEmpty()) put("mutual_funds", mfArr)
                            }.toString()
                            onSubmit(
                                GoalDraft(
                                    oldName = existing?.name,
                                    name = name.trim(),
                                    targetAmount = target.toDoubleOrNull() ?: 0.0,
                                    currentAmount = manualCurrent.toDoubleOrNull() ?: 0.0,
                                    contributionJson = contribJson
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.violet)
                    ) {
                        Text(if (isEdit) "Update Goal" else "Add Goal", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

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
    var policyNum by remember { mutableStateOf(existing?.policyNumber ?: "") }
    var subCat by remember { mutableStateOf(existing?.subCategory?.ifBlank { "LIC Policies" } ?: "LIC Policies") }
    var birthDate by remember { mutableStateOf(existing?.birthDate?.ifBlank { "05/05/2000" } ?: "05/05/2000") }
    var premium by remember { mutableStateOf(existing?.premiumAmount?.toString() ?: "") }
    var sumAssured by remember { mutableStateOf(existing?.sumAssured?.toString() ?: "0") }

    val origDue = existing?.formattedDueDate.orEmpty()
    val origLastPaid = existing?.formattedLastPaid.orEmpty()
    val shiftedDue = remember(origDue, existing?.formattedLastDate) {
        val base = FinanceCoreMath.parseFlexibleDate(origDue) ?: FinanceCoreMath.currentIstDate()
        val plus1 = base.plusYears(1)
        val mat = FinanceCoreMath.parseFlexibleDate(existing?.formattedLastDate.orEmpty())
        val capped = if (mat != null && plus1.isAfter(mat)) mat else plus1
        String.format(Locale.US, "%02d/%02d/%04d", capped.dayOfMonth, capped.monthValue, capped.year)
    }

    var markPaidChecked by remember { mutableStateOf(isEdit && autoMarkPaid && existing?.isMatured == false) }
    var dueDate by remember { mutableStateOf(if (markPaidChecked) shiftedDue else (origDue.ifBlank { today })) }
    var lastPaid by remember { mutableStateOf(if (markPaidChecked) today else (origLastPaid.ifBlank { today })) }
    var maturityDate by remember { mutableStateOf(existing?.formattedLastDate ?: "") }
    var remaining by remember { mutableStateOf(existing?.installmentsRemaining ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    val providerOpts = remember {
        listOf("LIC Policies", "Tata AIA Policy", "Health Insurance", "Term Insurance", "Brother LIC Policies", "Sister LIC Policies")
            .map { PickerOption(it, it) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(if (isEdit) "Update Policy #${policyNum}" else "Add Insurance Policy", color = p.accentCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isEdit) {
                        ObsidianTextField("Policy Number", policyNum, { policyNum = it })
                        SearchablePickerField("Provider / Bucket", subCat, providerOpts, allowCustom = true, onSelected = { subCat = it })
                        ObsidianTextField("Birth Date (dd/MM/yyyy)", birthDate, { birthDate = it })
                        ObsidianTextField("Premium Amount (₹)", premium, { premium = it })
                        ObsidianTextField("Sum Assured (₹)", sumAssured, { sumAssured = it })
                    } else if (existing?.isMatured == false) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = markPaidChecked,
                                onCheckedChange = { c ->
                                    markPaidChecked = c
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
                    ObsidianTextField("Last Paid (dd/MM/yyyy)", lastPaid, { lastPaid = it })
                    ObsidianTextField("Due Date (dd/MM/yyyy)", dueDate, { dueDate = it }, enabled = !markPaidChecked)
                    if (!isEdit) {
                        ObsidianTextField("Maturity Date (dd/MM/yyyy)", maturityDate, { maturityDate = it })
                        ObsidianTextField("Notes", notes, { notes = it })
                    } else {
                        ObsidianTextField("Installments Remaining", remaining, { remaining = it })
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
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
                                    premiumAmount = premium.toDoubleOrNull() ?: (existing?.premiumAmount ?: 0.0),
                                    sumAssured = sumAssured.toDoubleOrNull() ?: (existing?.sumAssured ?: 0.0),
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
                        Text(if (markPaidChecked) "Mark Paid +1 Yr" else if (isEdit) "Update Policy" else "Add Policy", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AccountTransactionsDialog(
    account: UiAccount,
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    onLogTx: (accountName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val list = remember(snapshot.transactions, account) {
        snapshot.transactions.filter { it.account.equals(account.name, true) }.take(60)
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(account.name, color = p.mint, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        TnumText("Balance: ${FinMngrFormat.formatInr(account.currentBalance, privacyMasked)}", p.textPrimary, 13.5.sp)
                    }
                    PillChip("+ Log", p.accentCyan, p.greenBg) {
                        onDismiss()
                        onLogTx(account.name)
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 350.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(list, key = { "acc_${it.id}_${it.syncId}" }) { tx ->
                        val amt = tx.effectiveAmount
                        GlassCard(contentPadding = 10.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text("${tx.formattedDate} • ${tx.description.ifBlank { tx.type }}", color = p.textMuted, fontSize = 10.5.sp)
                                }
                                TnumText((if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked), if (amt >= 0) p.mint else p.rose, 12.5.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                }
            }
        }
    }
}

@Composable
fun QueueInspectorDialog(
    items: List<QueuedMutationItem>,
    onSyncNow: () -> Unit,
    onDiscard: (category: String, index: Int) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Offline Mutation Queue (${items.size})", color = p.amber, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Pending edits synced atomically on next Sync", color = p.textMuted, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items) { item ->
                        GlassCard(contentPadding = 10.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.summary, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text(item.detail, color = p.textMuted, fontSize = 10.5.sp)
                                }
                                IconButton(onClick = { onDiscard(item.category, item.index) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Discard", tint = p.rose)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onClearAll(); onDismiss() }, shape = RoundedCornerShape(100.dp), border = BorderStroke(1.dp, p.rose)) {
                        Text("Clear All", color = p.rose, fontSize = 12.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                    Button(onClick = { onDismiss(); onSyncNow() }, shape = RoundedCornerShape(100.dp), colors = ButtonDefaults.buttonColors(containerColor = p.mint)) {
                        Text("Sync Now", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CommandPaletteDialog(
    snapshot: UiDatabaseSnapshot,
    onNavigateTab: (FinMngrTab) -> Unit,
    onOpenAddTx: () -> Unit,
    onOpenAddMf: () -> Unit,
    onOpenAddSip: () -> Unit,
    onOpenAddGoal: () -> Unit,
    onSync: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var q by remember { mutableStateOf("") }
    data class Cmd(val title: String, val subtitle: String, val run: () -> Unit)
    val allCmds = remember(snapshot) {
        buildList {
            FinMngrTab.entries.forEach { t -> add(Cmd("Go to ${t.label}", "Switch tab") { onNavigateTab(t) }) }
            add(Cmd("Log Transaction", "Add Expense, Income, or Transfer") { onOpenAddTx() })
            add(Cmd("Add MF Trade", "Buy, SIP, or Redeem Units") { onOpenAddMf() })
            add(Cmd("Add SIP", "Add scheme to SIP Tracer") { onOpenAddSip() })
            add(Cmd("Add Goal", "Create Financial Goal") { onOpenAddGoal() })
            add(Cmd("Sync Live Google Sheets", "Pull/Push latest balances") { onSync() })
            add(Cmd("Toggle Privacy Mode", "Mask or reveal rupee balances") { onTogglePrivacy() })
            add(Cmd("Toggle Dark / Light Theme", "Switch Obsidian Dark / Mist Light") { onToggleTheme() })
            snapshot.creditCards.forEach { c -> add(Cmd("Card: ${c.cardName}", "View credit cards") { onNavigateTab(FinMngrTab.ACCOUNTS) }) }
            snapshot.holdings.take(12).forEach { h -> add(Cmd("Holding: ${h.schemeName}", h.savingsType) { onNavigateTab(FinMngrTab.HOLDINGS) }) }
        }
    }
    val matches = remember(q, allCmds) {
        val term = q.trim().lowercase()
        if (term.isEmpty()) allCmds.take(12) else allCmds.filter { it.title.lowercase().contains(term) || it.subtitle.lowercase().contains(term) }.take(15)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Quick Command Palette", color = p.accentCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                FinMngrSearchField(q, { q = it }, "Jump to tab, action, card, or fund...")
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(matches) { cmd ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.bgCardSecondary,
                            modifier = Modifier.fillMaxWidth().clickable {
                                onDismiss()
                                cmd.run()
                            }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cmd.title, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(cmd.subtitle, color = p.textMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalContributionsDialog(
    goal: UiGoal,
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val accBalances = remember(snapshot.accounts) { snapshot.accounts.associate { it.name to it.currentBalance } }
    val bucketBalances = remember(snapshot.holdings) {
        snapshot.holdings.groupBy { it.savingsType.ifBlank { "Mutual Fund" } }
            .mapValues { (_, list) -> list.sumOf { it.currentValue } }
    }
    val lines = remember(goal, accBalances, bucketBalances) {
        buildList {
            if (goal.contributionJson.isBlank() || goal.contributionJson.trim() == "{}") {
                add("Manual Balance" to goal.currentAmount)
            } else {
                runCatching {
                    val obj = Json.parseToJsonElement(goal.contributionJson) as? JsonObject
                    (obj?.get("accounts") as? JsonObject)?.forEach { (k, v) ->
                        val ratio = v.jsonPrimitive.doubleOrNull ?: 0.0
                        val matched = accBalances.entries.firstOrNull { it.key.equals(k, true) }?.value ?: 0.0
                        add("Bank: $k (${FinMngrFormat.formatDecimal(ratio * 100, 0)}%)" to (matched * ratio))
                    }
                    val mfArr = (obj?.get("mutual_funds") ?: obj?.get("mutualFunds")) as? JsonArray
                    mfArr?.forEach { el ->
                        val r = el as? JsonObject
                        val v = r?.get("value")?.jsonPrimitive?.contentOrNull.orEmpty()
                        val ratio = r?.get("percentage")?.jsonPrimitive?.doubleOrNull ?: 0.0
                        val matched = bucketBalances.entries.firstOrNull { it.key.equals(v, true) }?.value ?: 0.0
                        if (v.isNotBlank()) add("MF: $v (${FinMngrFormat.formatDecimal(ratio * 100, 0)}%)" to (matched * ratio))
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(goal.name, color = p.violet, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                DetailRow("Target", FinMngrFormat.formatInr(goal.targetAmount, privacyMasked, 0))
                DetailRow("Funded", FinMngrFormat.formatInr(goal.resolvedCurrent, privacyMasked, 0))
                DetailRow("Achieved", "${FinMngrFormat.formatDecimal(goal.achievedPercent, 1)}%")
                if (lines.isNotEmpty()) {
                    Text("Breakdown", color = p.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    lines.forEach { (label, amt) ->
                        DetailRow(label, FinMngrFormat.formatInr(amt, privacyMasked, 0))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onDismiss(); onEdit() },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.violet)
                    ) {
                        Text("Edit Goal", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShortcutsHelpDialog(onDismiss: () -> Unit) {
    val p = FinMngrThemeTokens.palette
    val items = listOf(
        "Ctrl + K" to "Open Quick Command Palette",
        "Ctrl + N" to "Log New Transaction",
        "Ctrl + F" to "Jump to Ledger & Search",
        "Ctrl + H" to "Toggle Privacy Mode (Mask ₹)",
        "Ctrl + T" to "Toggle Dark / Light Theme",
        "F5" to "Sync Live Google Sheets",
        "F1" to "Show Keyboard Shortcuts"
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = p.bgCard, border = BorderStroke(1.dp, p.borderLuminous), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Keyboard Shortcuts", color = p.accentCyan, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                items.forEach { (k, desc) -> DetailRow(k, desc) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                }
            }
        }
    }
}
