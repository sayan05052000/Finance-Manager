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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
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
    var fundName by remember { mutableStateOf(existing?.fundName ?: snapshot.holdings.firstOrNull()?.schemeName.orEmpty()) }
    var role by remember { mutableStateOf(existing?.role?.ifBlank { "Core" } ?: "Core") }
    var currentSip by remember { mutableStateOf(existing?.currentSip?.let { formatEditableNumber(it) } ?: "") }
    var currentStatus by remember { mutableStateOf(existing?.currentStatus?.ifBlank { "Not Paid" } ?: "Not Paid") }
    var nextSip by remember { mutableStateOf(existing?.nextSip?.let { formatEditableNumber(it) } ?: "") }
    var nextStatus by remember { mutableStateOf(existing?.nextStatus?.ifBlank { "Not Paid" } ?: "Not Paid") }
    var bankAccount by remember { mutableStateOf(existing?.bankAccount ?: snapshot.accounts.firstOrNull()?.name.orEmpty()) }
    var platform by remember { mutableStateOf(existing?.platform?.ifBlank { "Groww" } ?: "Groww") }
    val sipAmountFocus = rememberAutoFocusRequester(key = isEdit)

    val fundOpts = remember(snapshot.holdings) { snapshot.holdings.map { PickerOption(it.schemeName, it.schemeName) }.distinctBy { it.key } }
    val accOpts = remember(snapshot.accounts) { snapshot.accounts.map { PickerOption(it.name, it.name) } }
    val roleOpts = remember { listOf("Core", "Satellite", "ELSS", "Emergency", "Family").map { PickerOption(it, it) } }
    val platOpts = remember { listOf("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other").map { PickerOption(it, it) } }
    val statusOpts = remember { listOf("Paid", "Not Paid").map { PickerOption(it, it) } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.92f).imePadding()
        ) {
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
                    ObsidianTextField("Current SIP (₹)", currentSip, { currentSip = it }, keyboardType = KeyboardType.Decimal, focusRequester = sipAmountFocus)
                    if (isEdit) {
                        SearchablePickerField("Current Status", currentStatus, statusOpts, onSelected = { currentStatus = it })
                        ObsidianTextField("Next SIP (₹)", nextSip, { nextSip = it }, keyboardType = KeyboardType.Decimal)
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
    var billed by remember { mutableStateOf(existing?.billedAmount?.let { formatEditableNumber(it) } ?: "0") }
    var unbilled by remember { mutableStateOf(existing?.unbilledAmount?.let { formatEditableNumber(it) } ?: "0") }
    var dueDate by remember { mutableStateOf(existing?.dueDate?.ifBlank { FinanceCoreMath.todayIstString() } ?: FinanceCoreMath.todayIstString()) }
    var status by remember { mutableStateOf(existing?.status ?: "Unpaid") }
    val primaryFocus = rememberAutoFocusRequester(key = isEdit)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(0.92f).imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isEdit) "Edit Credit Card" else "Add Credit Card", color = p.amber, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (isEdit) {
                    Text(cardName, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                } else {
                    ObsidianTextField("Card Name", cardName, { cardName = it }, focusRequester = primaryFocus)
                }
                ObsidianTextField("Billed Amount (₹)", billed, { billed = it }, keyboardType = KeyboardType.Decimal, focusRequester = if (isEdit) primaryFocus else null)
                if (!isEdit) {
                    ObsidianTextField("Unbilled Amount (₹)", unbilled, { unbilled = it }, keyboardType = KeyboardType.Decimal)
                }
                ObsidianDateField("Due Date (dd/MM/yyyy)", dueDate, { dueDate = it })
                if (!isEdit) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Unpaid", "Paid").forEach { s ->
                            PillChip(s, if (status == s) p.mint else p.textSecondary, if (status == s) p.greenBg else p.bgPill, borderColor = if (status == s) p.mint else p.border) { status = s }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (cardName.isBlank()) return@Button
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

private fun parseGoalAllocatedPct(goals: List<UiGoal>, excludeGoalName: String?): Pair<Map<String, Double>, Map<String, Double>> {
    val accUsed = HashMap<String, Double>()
    val mfUsed = HashMap<String, Double>()
    goals.forEach { g ->
        if (excludeGoalName != null && g.name.equals(excludeGoalName, true)) return@forEach
        runCatching {
            val obj = Json.parseToJsonElement(g.contributionJson) as? JsonObject ?: return@runCatching
            (obj["accounts"] as? JsonObject)?.forEach { (k, v) ->
                val raw = v.jsonPrimitive.doubleOrNull ?: 0.0
                val pct = if (raw <= 1.0) raw * 100.0 else raw
                accUsed[k.uppercase(Locale.US)] = (accUsed[k.uppercase(Locale.US)] ?: 0.0) + pct
            }
            val mfArr = (obj["mutual_funds"] ?: obj["mutualFunds"]) as? JsonArray
            mfArr?.forEach { el ->
                val r = el as? JsonObject
                val v = r?.get("value")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val raw = r?.get("percentage")?.jsonPrimitive?.doubleOrNull ?: 0.0
                val pct = if (raw <= 1.0) raw * 100.0 else raw
                if (v.isNotBlank()) {
                    mfUsed[v.lowercase(Locale.US)] = (mfUsed[v.lowercase(Locale.US)] ?: 0.0) + pct
                }
            }
        }
    }
    return accUsed to mfUsed
}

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
    var target by remember { mutableStateOf(existing?.targetAmount?.let { formatEditableNumber(it) } ?: "") }
    var manualCurrent by remember { mutableStateOf(existing?.currentAmount?.let { formatEditableNumber(it) } ?: "0") }
    val initiallyDynamic = existing != null && existing.contributionJson.isNotBlank() && existing.contributionJson.trim() != "{}"
    var isDynamic by remember { mutableStateOf(initiallyDynamic) }
    val primaryFocus = rememberAutoFocusRequester(key = isEdit)

    val accAllocRows = remember {
        mutableStateListOf<AllocRowState>().apply {
            if (existing != null && initiallyDynamic) {
                runCatching {
                    val obj = Json.parseToJsonElement(existing.contributionJson) as? JsonObject
                    (obj?.get("accounts") as? JsonObject)?.forEach { (k, v) ->
                        val raw = v.jsonPrimitive.doubleOrNull ?: 0.0
                        val pct = if (raw <= 1.0) raw * 100.0 else raw
                        add(AllocRowState(k, formatEditableNumber(pct)))
                    }
                }
            }
        }
    }
    val mfAllocRows = remember {
        mutableStateListOf<AllocRowState>().apply {
            if (existing != null && initiallyDynamic) {
                runCatching {
                    val obj = Json.parseToJsonElement(existing.contributionJson) as? JsonObject
                    val arr = (obj?.get("mutual_funds") ?: obj?.get("mutualFunds")) as? JsonArray
                    arr?.forEach { el ->
                        val r = el as? JsonObject
                        val v = r?.get("value")?.jsonPrimitive?.contentOrNull.orEmpty()
                        val raw = r?.get("percentage")?.jsonPrimitive?.doubleOrNull ?: 0.0
                        val pct = if (raw <= 1.0) raw * 100.0 else raw
                        if (v.isNotBlank()) add(AllocRowState(v, formatEditableNumber(pct)))
                    }
                }
            }
        }
    }

    val (accUsedMap, mfUsedMap) = remember(snapshot.goals, existing) {
        parseGoalAllocatedPct(snapshot.goals, existing?.name)
    }

    val accOpts = remember(snapshot.accounts, accUsedMap) {
        snapshot.accounts.map { a ->
            val free = (100.0 - (accUsedMap[a.name.uppercase(Locale.US)] ?: 0.0)).coerceAtLeast(0.0)
            val tag = if (free <= 0.1) "0% left (Full)" else "${FinMngrFormat.formatDecimal(free, 0)}% free"
            PickerOption(a.name, "${a.name} • $tag", enabled = free > 0.1)
        }
    }
    val mfBucketOpts = remember(snapshot.holdings, mfUsedMap) {
        snapshot.holdings.mapNotNull { it.savingsType.ifBlank { null } }.distinct().map { b ->
            val free = (100.0 - (mfUsedMap[b.lowercase(Locale.US)] ?: 0.0)).coerceAtLeast(0.0)
            val tag = if (free <= 0.1) "0% left (Full)" else "${FinMngrFormat.formatDecimal(free, 0)}% free"
            PickerOption(b, "$b • $tag", enabled = free > 0.1)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(0.92f).imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(if (isEdit) "Edit Goal" else "Add Financial Goal", color = p.violet, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ObsidianTextField("Goal Name", name, { name = it }, focusRequester = if (!isEdit) primaryFocus else null)
                    ObsidianTextField("Target Amount (₹)", target, { target = it }, keyboardType = KeyboardType.Decimal, focusRequester = if (isEdit) primaryFocus else null)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip("Manual", if (!isDynamic) p.accentCyan else p.textSecondary, if (!isDynamic) p.greenBg else p.bgPill, borderColor = if (!isDynamic) p.accentCyan else p.border) { isDynamic = false }
                        PillChip("Dynamic Asset Links", if (isDynamic) p.violet else p.textSecondary, if (isDynamic) p.purpleBg else p.bgPill, borderColor = if (isDynamic) p.violet else p.border) { isDynamic = true }
                    }
                    if (!isDynamic) {
                        ObsidianTextField("Current Balance (₹)", manualCurrent, { manualCurrent = it }, keyboardType = KeyboardType.Decimal)
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Linked Bank Accounts", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            PillChip("+ Account %", p.mint, p.greenBg) {
                                val firstFree = accOpts.firstOrNull { it.enabled } ?: accOpts.firstOrNull()
                                if (firstFree != null) accAllocRows.add(AllocRowState(firstFree.key, "50"))
                            }
                        }
                        accAllocRows.forEachIndexed { idx, row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                SearchablePickerField("Account", row.key, accOpts, onSelected = { accAllocRows[idx] = row.copy(key = it) }, modifier = Modifier.weight(1.4f))
                                ObsidianTextField("%", row.pct, { accAllocRows[idx] = row.copy(pct = it) }, modifier = Modifier.weight(0.7f), keyboardType = KeyboardType.Decimal)
                                IconButton(onClick = { accAllocRows.removeAt(idx) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = p.rose) }
                            }
                        }
                        if (snapshot.holdings.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Linked Mutual Fund Buckets", color = p.sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                PillChip("+ Bucket %", p.sky, p.blueBg) {
                                    val firstFree = mfBucketOpts.firstOrNull { it.enabled } ?: mfBucketOpts.firstOrNull()
                                    if (firstFree != null) mfAllocRows.add(AllocRowState(firstFree.key, "50"))
                                }
                            }
                            mfAllocRows.forEachIndexed { idx, row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SearchablePickerField("MF Bucket", row.key, mfBucketOpts, onSelected = { mfAllocRows[idx] = row.copy(key = it) }, modifier = Modifier.weight(1.4f))
                                    ObsidianTextField("%", row.pct, { mfAllocRows[idx] = row.copy(pct = it) }, modifier = Modifier.weight(0.7f), keyboardType = KeyboardType.Decimal)
                                    IconButton(onClick = { mfAllocRows.removeAt(idx) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = p.rose) }
                                }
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
    var premium by remember { mutableStateOf(existing?.premiumAmount?.let { formatEditableNumber(it) } ?: "") }
    var sumAssured by remember { mutableStateOf(existing?.sumAssured?.let { formatEditableNumber(it) } ?: "0") }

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
    val primaryFocus = rememberAutoFocusRequester(key = isEdit)

    val providerOpts = remember {
        listOf("LIC Policies", "Tata AIA Policy", "Health Insurance", "Term Insurance", "Brother LIC Policies", "Sister LIC Policies")
            .map { PickerOption(it, it) }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.92f).imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(if (isEdit) "Update Policy #${policyNum}" else "Add Insurance Policy", color = p.accentCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isEdit) {
                        ObsidianTextField("Policy Number", policyNum, { policyNum = it }, focusRequester = primaryFocus)
                        SearchablePickerField("Provider / Bucket", subCat, providerOpts, allowCustom = true, onSelected = { subCat = it })
                        ObsidianDateField("Birth Date (dd/MM/yyyy)", birthDate, { birthDate = it })
                        ObsidianTextField("Premium Amount (₹)", premium, { premium = it }, keyboardType = KeyboardType.Decimal)
                        ObsidianTextField("Sum Assured (₹)", sumAssured, { sumAssured = it }, keyboardType = KeyboardType.Decimal)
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
                    ObsidianDateField("Last Paid (dd/MM/yyyy)", lastPaid, { lastPaid = it })
                    ObsidianDateField("Due Date (dd/MM/yyyy)", dueDate, { dueDate = it }, enabled = !markPaidChecked)
                    if (!isEdit) {
                        ObsidianDateField("Maturity Date (dd/MM/yyyy)", maturityDate, { maturityDate = it })
                        ObsidianTextField("Notes", notes, { notes = it })
                    } else {
                        ObsidianTextField("Installments Remaining", remaining, { remaining = it }, focusRequester = if (isEdit) primaryFocus else null)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = p.textSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (policyNum.isBlank()) return@Button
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
    onInspectTx: (UiTransaction) -> Unit = {},
    onOpenInLedger: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val list = remember(snapshot.transactions, account) {
        FinMngrLookups.transactionsForEntity(snapshot.transactions, account.name, isLoanEntity = false)
    }
    EntityTransactionsDialog(
        title = account.name,
        balanceLabel = "Balance: ${FinMngrFormat.formatInr(account.currentBalance, privacyMasked)}",
        accentColor = p.mint,
        list = list,
        privacyMasked = privacyMasked,
        onLogTx = { onLogTx(account.name) },
        onInspectTx = onInspectTx,
        onOpenInLedger = onOpenInLedger,
        onDismiss = onDismiss
    )
}

@Composable
fun LoanTransactionsDialog(
    loan: UiLoan,
    snapshot: UiDatabaseSnapshot,
    privacyMasked: Boolean,
    onLogTx: (loanName: String) -> Unit,
    onInspectTx: (UiTransaction) -> Unit = {},
    onOpenInLedger: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val list = remember(snapshot.transactions, loan) {
        FinMngrLookups.transactionsForEntity(snapshot.transactions, loan.name, isLoanEntity = true)
    }
    val kindLabel = when {
        loan.isDebt -> "Debt"
        loan.outstanding > 0 -> "Receivable"
        else -> "Ledger"
    }
    EntityTransactionsDialog(
        title = loan.name,
        balanceLabel = "$kindLabel: ${FinMngrFormat.formatInr(loan.outstanding, privacyMasked)}",
        accentColor = if (loan.isDebt) p.rose else p.sky,
        list = list,
        privacyMasked = privacyMasked,
        onLogTx = { onLogTx(loan.name) },
        onInspectTx = onInspectTx,
        onOpenInLedger = onOpenInLedger,
        onDismiss = onDismiss
    )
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
        balanceLabel = "Total: ${FinMngrFormat.formatInr(total, privacyMasked)} (Bill: ${FinMngrFormat.formatInr(card.billedAmount, privacyMasked, 0)} • Unb: ${FinMngrFormat.formatInr(card.unbilledAmount, privacyMasked, 0)})",
        accentColor = if (card.isDueSoon || card.isOverdue) p.rose else p.amber,
        list = list,
        privacyMasked = privacyMasked,
        onLogTx = { onLogTx(card.cardName) },
        onInspectTx = onInspectTx,
        onOpenInLedger = onOpenInLedger,
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntityTransactionsDialog(
    title: String,
    balanceLabel: String,
    accentColor: Color,
    list: List<UiTransaction>,
    privacyMasked: Boolean,
    onLogTx: () -> Unit,
    onInspectTx: (UiTransaction) -> Unit,
    onOpenInLedger: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var query by remember { mutableStateOf("") }
    val filteredList = remember(list, query) {
        val q = query.trim().lowercase()
        val matched = if (q.isEmpty()) list else list.filter { tx ->
            tx.subCategory.lowercase().contains(q) ||
                tx.description.lowercase().contains(q) ||
                tx.formattedDate.lowercase().contains(q) ||
                tx.type.lowercase().contains(q) ||
                tx.displaySource.lowercase().contains(q) ||
                tx.displayDestination.lowercase().contains(q)
        }
        matched.take(150)
    }
    val totalOut = remember(filteredList) { filteredList.filter { it.effectiveAmount < 0 }.sumOf { -it.effectiveAmount } }
    val totalIn = remember(filteredList) { filteredList.filter { it.effectiveAmount > 0 }.sumOf { it.effectiveAmount } }
    val listKeys = remember(filteredList) {
        stableUniqueKeys(filteredList) { "ent_tx_${it.id}_${it.syncId}" }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(0.92f).navigationBarsPadding().imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(title, color = accentColor, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TnumText(balanceLabel, p.textPrimary, 13.sp)
                    }
                    PillChip("+ Add Tx", p.accentCyan, p.greenBg) {
                        onDismiss()
                        onLogTx()
                    }
                }
                if (list.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FinMngrSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Filter ${list.size} transactions…"
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillChip("${filteredList.size} shown", p.textSecondary, p.bgPill)
                        PillChip("Out: ${FinMngrFormat.formatCompactInr(totalOut, privacyMasked)}", p.rose, p.redBg)
                        PillChip("In: ${FinMngrFormat.formatCompactInr(totalIn, privacyMasked)}", p.mint, p.greenBg)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (filteredList.isEmpty()) {
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            if (list.isEmpty()) "No Transactions Recorded Yet" else "No Matching Transactions",
                            color = p.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (list.isEmpty()) "Tap + Add Tx above to log the first entry for $title." else "Clear the search filter to see all entries.",
                            color = p.textMuted,
                            fontSize = 11.5.sp
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(filteredList, key = { idx, _ -> listKeys[idx] }) { _, tx ->
                            val amt = tx.effectiveAmount
                            GlassCard(contentPadding = 10.dp, onClick = {
                                onDismiss()
                                onInspectTx(tx)
                            }) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(tx.subCategory.ifBlank { tx.type }, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            listOf(tx.formattedDate, tx.description.ifBlank { tx.type }).filter { it.isNotBlank() }.joinToString(" • "),
                                            color = p.textMuted,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        TnumText((if (amt > 0) "+" else "") + FinMngrFormat.formatInr(amt, privacyMasked), if (amt >= 0) p.mint else p.rose, 12.5.sp)
                                        if (tx.remainder != 0.0) {
                                            Text("Bal: ${FinMngrFormat.formatInr(tx.remainder, privacyMasked, 0)}", color = p.textMuted, fontSize = 10.sp)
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onOpenInLedger != null) {
                        PillChip("Open in Ledger →", p.sky, p.blueBg) {
                            onDismiss()
                            onOpenInLedger()
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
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
    val qKeys = remember(items) {
        stableUniqueKeys(items) { "q_${it.category}_${it.index}_${it.summary}" }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(0.92f).navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Offline Mutation Queue (${items.size})", color = p.amber, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Pending edits synced atomically on next Sync", color = p.textMuted, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(items, key = { idx, _ -> qKeys[idx] }) { _, item ->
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
    sheetSyncEnabled: Boolean = true,
    driveSyncEnabled: Boolean = true,
    allowVitalTableManagement: Boolean = false,
    onOpenManageCategories: () -> Unit = {},
    onOpenAddAccount: () -> Unit = {},
    onOpenAddLoan: () -> Unit = {},
    onOpenSetBudget: () -> Unit = {},
    onOpenPeerSync: () -> Unit = {},
    onOpenChangePin: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenThemes: () -> Unit = {},
    onTogglePrivacy: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val currentPreset = FinMngrThemeTokens.preset
    var q by remember { mutableStateOf("") }
    val searchFocus = rememberAutoFocusRequester()
    data class Cmd(val title: String, val subtitle: String, val run: () -> Unit)
    val allCmds = remember(snapshot, sheetSyncEnabled, driveSyncEnabled, allowVitalTableManagement, currentPreset) {
        buildList {
            FinMngrTab.entries
                .filter { sheetSyncEnabled || it != FinMngrTab.HOLDINGS }
                .forEach { t -> add(Cmd("Go to ${t.label}", "Switch tab") { onNavigateTab(t) }) }
            add(Cmd("Log Transaction", "Add Expense, Income, or Transfer") { onOpenAddTx() })
            add(Cmd("Private Offline Chat Assistant", "Log by chat or ask local spend Q&A (100% offline)") { onOpenAssistant() })
            if (sheetSyncEnabled) {
                add(Cmd("Add MF Trade", "Buy, SIP, or Redeem Units") { onOpenAddMf() })
            }
            add(Cmd("Add SIP", "Add scheme to SIP Tracer") { onOpenAddSip() })
            add(Cmd("Add Goal", "Create Financial Goal") { onOpenAddGoal() })
            add(Cmd("Manage Categories", "Add/Remove Category Tables entries") { onOpenManageCategories() })
            if (allowVitalTableManagement) {
                add(Cmd("Add Bank Account", "Account Opening Balance entry") { onOpenAddAccount() })
                add(Cmd("Add Loan / Ledger", "Loans Opening Balance entry") { onOpenAddLoan() })
                add(Cmd("Set Cycle Budget", "Configure Budget sheet target") { onOpenSetBudget() })
            }
            if (sheetSyncEnabled) {
                add(Cmd("Sync Live Google Sheets", "Pull/Push latest balances") { onSync() })
            } else if (driveSyncEnabled) {
                add(Cmd("Sync Google Drive", "Back up & sync data via Google Drive") { onSync() })
            }
            add(Cmd("Google Drive & LAN Peer Sync", "Sync Android ↔ Windows without Sheets") { onOpenPeerSync() })
            add(Cmd("Change Shared Security PIN", "Update 4–8 digit PIN") { onOpenChangePin() })
            add(Cmd("Lock App Now", "Require PIN / Fingerprint to unlock") { onLockNow() })
            add(Cmd("Toggle Privacy Mode", "Mask or reveal rupee balances") { onTogglePrivacy() })
            add(Cmd("Choose App Theme", "Current: ${currentPreset.label} (5 Dark & Light presets)") { onOpenThemes() })
            add(Cmd("Toggle Dark / Light Theme", "Quick flip between Dark & Light presets") { onToggleTheme() })
            snapshot.creditCards.forEach { c -> add(Cmd("Card: ${c.cardName}", "View credit cards") { onNavigateTab(FinMngrTab.ACCOUNTS) }) }
            if (sheetSyncEnabled) {
                snapshot.holdings.take(12).forEach { h -> add(Cmd("Holding: ${h.schemeName}", h.savingsType) { onNavigateTab(FinMngrTab.HOLDINGS) }) }
            }
        }
    }
    val matches = remember(q, allCmds) {
        val term = q.trim().lowercase()
        if (term.isEmpty()) allCmds.take(12) else allCmds.filter { it.title.lowercase().contains(term) || it.subtitle.lowercase().contains(term) }.take(15)
    }

    val matchKeys = remember(matches) {
        stableUniqueKeys(matches) { "cmd_${it.title}" }
    }

    val runTopMatch = {
        val top = matches.firstOrNull()
        if (top != null) {
            onDismiss()
            top.run()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.92f)
                .navigationBarsPadding()
                .imePadding()
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter) {
                        runTopMatch()
                        true
                    } else {
                        false
                    }
                }
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Quick Command Palette", color = p.accentCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                FinMngrSearchField(
                    query = q,
                    onQueryChange = { q = it },
                    placeholder = "Jump to tab, action, card, or fund...",
                    focusRequester = searchFocus,
                    imeAction = ImeAction.Go,
                    onImeAction = runTopMatch
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(matches, key = { idx, _ -> matchKeys[idx] }) { _, cmd ->
                        val cmdShape = RoundedCornerShape(12.dp)
                        Surface(
                            shape = cmdShape,
                            color = p.bgCardSecondary,
                            modifier = Modifier.fillMaxWidth().clip(cmdShape).clickable {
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
                        val raw = v.jsonPrimitive.doubleOrNull ?: 0.0
                        val ratio = if (raw <= 1.0) raw else raw / 100.0
                        val matched = accBalances.entries.firstOrNull { it.key.equals(k, true) }?.value ?: 0.0
                        add("Bank: $k (${FinMngrFormat.formatDecimal(ratio * 100, 0)}%)" to (matched * ratio))
                    }
                    val mfArr = (obj?.get("mutual_funds") ?: obj?.get("mutualFunds")) as? JsonArray
                    mfArr?.forEach { el ->
                        val r = el as? JsonObject
                        val v = r?.get("value")?.jsonPrimitive?.contentOrNull.orEmpty()
                        val raw = r?.get("percentage")?.jsonPrimitive?.doubleOrNull ?: 0.0
                        val ratio = if (raw <= 1.0) raw else raw / 100.0
                        val matched = bucketBalances.entries.firstOrNull { it.key.equals(v, true) }?.value ?: 0.0
                        if (v.isNotBlank()) add("MF: $v (${FinMngrFormat.formatDecimal(ratio * 100, 0)}%)" to (matched * ratio))
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(0.92f)
        ) {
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
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.92f)
        ) {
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

@Composable
fun ThemePickerDialog(
    currentPreset: FinMngrThemePreset,
    onSelectPreset: (FinMngrThemePreset) -> Unit,
    onToggleDarkLight: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Themes & Appearance", color = p.accentCyan, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Active: ${currentPreset.label}", color = p.textSecondary, fontSize = 11.5.sp)
                    }
                    PillChip(
                        label = if (currentPreset.isDark) "Switch Light" else "Switch Dark",
                        textColor = p.sky,
                        containerColor = p.blueBg,
                        onClick = onToggleDarkLight
                    )
                }

                FinMngrThemePreset.entries.forEach { preset ->
                    val pal = paletteForPreset(preset)
                    val selected = preset == currentPreset
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) p.accentBg else p.bgCardSecondary.copy(alpha = 0.7f),
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) p.accentCyan else p.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelectPreset(preset)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(pal.bgCanvas)
                                        .border(1.dp, pal.borderLuminous, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(pal.bgCard)
                                        .border(1.dp, pal.borderLuminous, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(pal.accentCyan)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(pal.violet)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        preset.label,
                                        color = p.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PillChip(
                                        label = if (preset.isDark) "Dark" else "Light",
                                        textColor = pal.accentCyan,
                                        containerColor = pal.accentBg
                                    )
                                }
                                Text(preset.subtitle, color = p.textMuted, fontSize = 11.sp)
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active theme",
                                    tint = p.accentCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = p.textSecondary) }
                }
            }
        }
    }
}
