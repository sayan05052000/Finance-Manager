package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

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
import com.samiy.financemanager.ui.components.AmountExpressionPreview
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


private data class AllocRowState(var key: String, var pct: String)

private fun parseGoalAllocatedPct(goals: List<UiGoal>, excludeGoalName: String?): Pair<Map<String, Double>, Map<String, Double>> {
    val accUsed = HashMap<String, Double>()
    val mfUsed = HashMap<String, Double>()
    goals.forEach { g ->
        if (excludeGoalName != null && g.name.equals(excludeGoalName, true)) return@forEach
        try {
            val obj = Json.parseToJsonElement(g.contributionJson) as? JsonObject
            if (obj != null) {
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
        } catch (_: Exception) {}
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
                try {
                    val obj = Json.parseToJsonElement(existing.contributionJson) as? JsonObject
                    (obj?.get("accounts") as? JsonObject)?.forEach { (k, v) ->
                        val raw = v.jsonPrimitive.doubleOrNull ?: 0.0
                        val pct = if (raw <= 1.0) raw * 100.0 else raw
                        add(AllocRowState(k, formatEditableNumber(pct)))
                    }
                } catch (_: Exception) {}
            }
        }
    }
    val mfAllocRows = remember {
        mutableStateListOf<AllocRowState>().apply {
            if (existing != null && initiallyDynamic) {
                try {
                    val obj = Json.parseToJsonElement(existing.contributionJson) as? JsonObject
                    val arr = (obj?.get("mutual_funds") ?: obj?.get("mutualFunds")) as? JsonArray
                    arr?.forEach { el ->
                        val r = el as? JsonObject
                        val v = r?.get("value")?.jsonPrimitive?.contentOrNull.orEmpty()
                        val raw = r?.get("percentage")?.jsonPrimitive?.doubleOrNull ?: 0.0
                        val pct = if (raw <= 1.0) raw * 100.0 else raw
                        if (v.isNotBlank()) add(AllocRowState(v, formatEditableNumber(pct)))
                    }
                } catch (_: Exception) {}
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
                    ObsidianTextField("Target Amount (₹)", target, { target = it }, keyboardType = KeyboardType.Text, focusRequester = if (isEdit) primaryFocus else null)
                    AmountExpressionPreview(text = target) { target = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip("Manual", if (!isDynamic) p.accentCyan else p.textSecondary, if (!isDynamic) p.greenBg else p.bgPill, borderColor = if (!isDynamic) p.accentCyan else p.border) { isDynamic = false }
                        PillChip("Dynamic Asset Links", if (isDynamic) p.violet else p.textSecondary, if (isDynamic) p.purpleBg else p.bgPill, borderColor = if (isDynamic) p.violet else p.border) { isDynamic = true }
                    }
                    if (!isDynamic) {
                        ObsidianTextField("Current Balance (₹)", manualCurrent, { manualCurrent = it }, keyboardType = KeyboardType.Text)
                        AmountExpressionPreview(text = manualCurrent) { manualCurrent = it }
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
                                IconButton(onClick = { accAllocRows.removeAt(idx) }) { Icon(FinMngrIcons.DeleteOutline, null, tint = p.rose) }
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
                                    IconButton(onClick = { mfAllocRows.removeAt(idx) }) { Icon(FinMngrIcons.DeleteOutline, null, tint = p.rose) }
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
                                    targetAmount = FinanceCoreMath.evaluateAmountExpression(target) ?: 0.0,
                                    currentAmount = FinanceCoreMath.evaluateAmountExpression(manualCurrent) ?: 0.0,
                                    contributionJson = contribJson
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.violet)
                    ) {
                        Text(if (isEdit) "Update Goal" else "Add Goal", color = p.onColor(p.violet), fontWeight = FontWeight.Bold)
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
                try {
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
                } catch (_: Exception) {}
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
                        Text("Edit Goal", color = p.onColor(p.violet), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

