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
import com.samiy.financemanager.core.FinanceCoreRollup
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


private data class AllocRowState(val key: String, val pct: String)

private fun parseGoalAllocatedPct(goals: List<UiGoal>, excludeGoalName: String?): Pair<Map<String, Double>, Map<String, Double>> {
    val accUsed = HashMap<String, Double>()
    val mfUsed = HashMap<String, Double>()
    val cleanExclude = excludeGoalName?.trim()?.takeIf { it.isNotEmpty() }
    goals.forEach { g ->
        if (cleanExclude != null && g.name.trim().equals(cleanExclude, true)) return@forEach
        val parsed = FinanceCoreRollup.parseGoalContributions(g.contributionJson)
        parsed.accounts.forEach { (k, pct) ->
            val norm = k.trim().uppercase(Locale.US)
            if (norm.isNotEmpty()) accUsed[norm] = (accUsed[norm] ?: 0.0) + pct
        }
        parsed.mutualFunds.forEach { rule ->
            val norm = rule.value.trim().lowercase(Locale.US)
            if (norm.isNotEmpty()) mfUsed[norm] = (mfUsed[norm] ?: 0.0) + rule.percent
        }
    }
    return accUsed to mfUsed
}

private fun buildAllocationPickerOption(
    key: String,
    otherGoalPct: Double,
    otherRowsInThisGoalPct: Double,
    currentRowPct: Double
): PickerOption {
    val free = (100.0 - otherGoalPct - otherRowsInThisGoalPct).coerceAtLeast(0.0)
    val availForRow = free
    val enabled = availForRow > 0.1 || currentRowPct > 0.1
    val tag = when {
        otherGoalPct <= 0.1 && otherRowsInThisGoalPct <= 0.1 && currentRowPct <= 0.1 -> "100% free"
        currentRowPct > 0.1 && otherGoalPct <= 0.1 && otherRowsInThisGoalPct <= 0.1 ->
            "${FinMngrFormat.formatDecimal(currentRowPct, 0)}% here • ${FinMngrFormat.formatDecimal((100.0 - currentRowPct).coerceAtLeast(0.0), 0)}% free"
        currentRowPct > 0.1 ->
            "${FinMngrFormat.formatDecimal(currentRowPct, 0)}% here • ${FinMngrFormat.formatDecimal((free - currentRowPct).coerceAtLeast(0.0), 0)}% free"
        availForRow <= 0.1 && otherRowsInThisGoalPct > 0.1 -> "0% left (in this goal)"
        availForRow <= 0.1 -> "0% left (Full)"
        otherRowsInThisGoalPct > 0.1 -> "${FinMngrFormat.formatDecimal(availForRow, 0)}% free (${FinMngrFormat.formatDecimal(otherRowsInThisGoalPct, 0)}% here)"
        else -> "${FinMngrFormat.formatDecimal(availForRow, 0)}% free"
    }
    return PickerOption(key, "$key • $tag", enabled = enabled)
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
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var target by remember(existing) { mutableStateOf(existing?.targetAmount?.let { formatEditableNumber(it) } ?: "") }
    var manualCurrent by remember(existing) { mutableStateOf(existing?.currentAmount?.let { formatEditableNumber(it) } ?: "0") }
    val existingParsed = remember(existing) {
        FinanceCoreRollup.parseGoalContributions(existing?.contributionJson)
    }
    val initiallyDynamic = existing != null && !existingParsed.isEmpty
    var isDynamic by remember(existing) { mutableStateOf(initiallyDynamic) }
    var errorMsg by remember(existing) { mutableStateOf<String?>(null) }
    val primaryFocus = rememberAutoFocusRequester(key = existing?.name ?: "new_goal")

    val accAllocRows = remember(existing) {
        mutableStateListOf<AllocRowState>().apply {
            existingParsed.accounts.forEach { (k, pct) ->
                add(AllocRowState(k, formatEditableNumber(pct)))
            }
        }
    }
    val mfAllocRows = remember(existing) {
        mutableStateListOf<AllocRowState>().apply {
            existingParsed.mutualFunds.forEach { rule ->
                add(AllocRowState(rule.value, formatEditableNumber(rule.percent)))
            }
        }
    }

    val (accOtherUsedMap, mfOtherUsedMap) = remember(snapshot.goals, existing) {
        parseGoalAllocatedPct(snapshot.goals, existing?.name)
    }
    val mfBuckets = remember(snapshot.holdings) {
        buildList {
            snapshot.holdings.forEach { h ->
                h.savingsType.trim().takeIf { it.isNotEmpty() }?.let(::add)
                h.savingsCategory.trim().takeIf { it.isNotEmpty() }?.let(::add)
            }
        }.distinctBy { it.lowercase(Locale.US) }
    }

    val newAccOpts = remember(snapshot.accounts, accOtherUsedMap, accAllocRows.toList()) {
        val thisGoalMap = HashMap<String, Double>()
        accAllocRows.forEach { r ->
            val k = r.key.trim().uppercase(Locale.US)
            val v = FinanceCoreMath.evaluateAmountExpression(r.pct) ?: 0.0
            if (k.isNotEmpty()) thisGoalMap[k] = (thisGoalMap[k] ?: 0.0) + v
        }
        snapshot.accounts.map { a ->
            val norm = a.name.trim().uppercase(Locale.US)
            buildAllocationPickerOption(
                key = a.name,
                otherGoalPct = accOtherUsedMap[norm] ?: 0.0,
                otherRowsInThisGoalPct = thisGoalMap[norm] ?: 0.0,
                currentRowPct = 0.0
            )
        }
    }
    val newMfOpts = remember(mfBuckets, mfOtherUsedMap, mfAllocRows.toList()) {
        val thisGoalMap = HashMap<String, Double>()
        mfAllocRows.forEach { r ->
            val k = r.key.trim().lowercase(Locale.US)
            val v = FinanceCoreMath.evaluateAmountExpression(r.pct) ?: 0.0
            if (k.isNotEmpty()) thisGoalMap[k] = (thisGoalMap[k] ?: 0.0) + v
        }
        mfBuckets.map { b ->
            val norm = b.trim().lowercase(Locale.US)
            buildAllocationPickerOption(
                key = b,
                otherGoalPct = mfOtherUsedMap[norm] ?: 0.0,
                otherRowsInThisGoalPct = thisGoalMap[norm] ?: 0.0,
                currentRowPct = 0.0
            )
        }
    }

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 540.dp, maxHeight = 720.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.Flag,
                title = if (isEdit) "Edit Goal" else "Add Financial Goal",
                subtitle = "Track manual savings or % linked banks & funds",
                gradientColors = listOf(Color(0xFF7E22CE), Color(0xFFBE185D), Color(0xFF4F46E5)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ObsidianTextField("Goal Name", name, { name = it; errorMsg = null }, focusRequester = if (!isEdit) primaryFocus else null)
                    ObsidianTextField("Target Amount (₹)", target, { target = it; errorMsg = null }, keyboardType = KeyboardType.Text, focusRequester = if (isEdit) primaryFocus else null)
                    AmountExpressionPreview(text = target) { target = it; errorMsg = null }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip("Manual", if (!isDynamic) p.accentCyan else p.textSecondary, if (!isDynamic) p.greenBg else p.bgCardSecondary) { isDynamic = false; errorMsg = null }
                        PillChip("Dynamic Asset Links", if (isDynamic) p.violet else p.textSecondary, if (isDynamic) p.purpleBg else p.bgCardSecondary) { isDynamic = true; errorMsg = null }
                    }
                    if (!isDynamic) {
                        ObsidianTextField("Current Balance (₹)", manualCurrent, { manualCurrent = it; errorMsg = null }, keyboardType = KeyboardType.Text)
                        AmountExpressionPreview(text = manualCurrent) { manualCurrent = it; errorMsg = null }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Linked Bank Accounts", color = p.mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            PillChip("+ Account %", p.mint, p.greenBg) {
                                val firstFree = newAccOpts.firstOrNull { it.enabled } ?: newAccOpts.firstOrNull()
                                if (firstFree != null) {
                                    val norm = firstFree.key.trim().uppercase(Locale.US)
                                    val usedOther = (accOtherUsedMap[norm] ?: 0.0) +
                                        accAllocRows.filter { it.key.trim().equals(firstFree.key.trim(), true) }
                                            .sumOf { FinanceCoreMath.evaluateAmountExpression(it.pct) ?: 0.0 }
                                    val defaultPct = (100.0 - usedOther).coerceIn(1.0, 100.0)
                                    accAllocRows.add(AllocRowState(firstFree.key, formatEditableNumber(defaultPct)))
                                    errorMsg = null
                                }
                            }
                        }
                        accAllocRows.forEachIndexed { idx, row ->
                            val rowAccOpts = remember(snapshot.accounts, accOtherUsedMap, accAllocRows.toList(), idx) {
                                val currentPct = FinanceCoreMath.evaluateAmountExpression(row.pct) ?: 0.0
                                snapshot.accounts.map { a ->
                                    val norm = a.name.trim().uppercase(Locale.US)
                                    val otherRowPct = accAllocRows.filterIndexed { i, r ->
                                        i != idx && r.key.trim().uppercase(Locale.US) == norm
                                    }.sumOf { FinanceCoreMath.evaluateAmountExpression(it.pct) ?: 0.0 }
                                    buildAllocationPickerOption(
                                        key = a.name,
                                        otherGoalPct = accOtherUsedMap[norm] ?: 0.0,
                                        otherRowsInThisGoalPct = otherRowPct,
                                        currentRowPct = if (row.key.trim().equals(a.name.trim(), true)) currentPct else 0.0
                                    )
                                }
                            }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SearchablePickerField("Account", row.key, rowAccOpts, onSelected = { accAllocRows[idx] = row.copy(key = it); errorMsg = null }, modifier = Modifier.weight(1.4f))
                                    ObsidianTextField("%", row.pct, { accAllocRows[idx] = row.copy(pct = it); errorMsg = null }, modifier = Modifier.weight(0.7f), keyboardType = KeyboardType.Decimal)
                                    IconButton(onClick = { accAllocRows.removeAt(idx); errorMsg = null }, modifier = Modifier.size(40.dp)) { Icon(FinMngrIcons.DeleteOutline, null, tint = p.rose, modifier = Modifier.size(20.dp)) }
                                }
                        }
                        if (mfBuckets.isNotEmpty()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Linked Mutual Fund Buckets", color = p.sky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                PillChip("+ Bucket %", p.sky, p.blueBg) {
                                    val firstFree = newMfOpts.firstOrNull { it.enabled } ?: newMfOpts.firstOrNull()
                                    if (firstFree != null) {
                                        val norm = firstFree.key.trim().lowercase(Locale.US)
                                        val usedOther = (mfOtherUsedMap[norm] ?: 0.0) +
                                            mfAllocRows.filter { it.key.trim().equals(firstFree.key.trim(), true) }
                                                .sumOf { FinanceCoreMath.evaluateAmountExpression(it.pct) ?: 0.0 }
                                        val defaultPct = (100.0 - usedOther).coerceIn(1.0, 100.0)
                                        mfAllocRows.add(AllocRowState(firstFree.key, formatEditableNumber(defaultPct)))
                                        errorMsg = null
                                    }
                                }
                            }
                            mfAllocRows.forEachIndexed { idx, row ->
                                val rowMfOpts = remember(mfBuckets, mfOtherUsedMap, mfAllocRows.toList(), idx) {
                                    val currentPct = FinanceCoreMath.evaluateAmountExpression(row.pct) ?: 0.0
                                    mfBuckets.map { b ->
                                        val norm = b.trim().lowercase(Locale.US)
                                        val otherRowPct = mfAllocRows.filterIndexed { i, r ->
                                            i != idx && r.key.trim().lowercase(Locale.US) == norm
                                        }.sumOf { FinanceCoreMath.evaluateAmountExpression(it.pct) ?: 0.0 }
                                        buildAllocationPickerOption(
                                            key = b,
                                            otherGoalPct = mfOtherUsedMap[norm] ?: 0.0,
                                            otherRowsInThisGoalPct = otherRowPct,
                                            currentRowPct = if (row.key.trim().equals(b.trim(), true)) currentPct else 0.0
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SearchablePickerField("MF Bucket", row.key, rowMfOpts, onSelected = { mfAllocRows[idx] = row.copy(key = it); errorMsg = null }, modifier = Modifier.weight(1.4f))
                                    ObsidianTextField("%", row.pct, { mfAllocRows[idx] = row.copy(pct = it); errorMsg = null }, modifier = Modifier.weight(0.7f), keyboardType = KeyboardType.Decimal)
                                    IconButton(onClick = { mfAllocRows.removeAt(idx); errorMsg = null }, modifier = Modifier.size(40.dp)) { Icon(FinMngrIcons.DeleteOutline, null, tint = p.rose, modifier = Modifier.size(20.dp)) }
                                }
                            }
                        }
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
                            val cleanName = name.trim()
                            if (cleanName.isBlank()) {
                                errorMsg = "Enter a goal name"
                                return@Button
                            }
                            val targetAmt = FinanceCoreMath.evaluateAmountExpression(target)
                            if (targetAmt == null || targetAmt <= 0.0) {
                                errorMsg = "Enter a valid positive target amount"
                                return@Button
                            }
                            if (isDynamic) {
                                val accTotals = LinkedHashMap<String, Double>()
                                for (r in accAllocRows) {
                                    val k = r.key.trim()
                                    val pv = FinanceCoreMath.evaluateAmountExpression(r.pct) ?: 0.0
                                    if (k.isBlank() || pv <= 0.0) {
                                        errorMsg = "Every linked bank row needs an account and % > 0"
                                        return@Button
                                    }
                                    val norm = k.uppercase(Locale.US)
                                    val nextTotal = (accTotals[norm] ?: 0.0) + pv
                                    val otherPct = accOtherUsedMap[norm] ?: 0.0
                                    if (otherPct + nextTotal > 100.0001) {
                                        errorMsg = "Total allocation for '$k' would be ${FinMngrFormat.formatDecimal(otherPct + nextTotal, 1)}% (max 100%)"
                                        return@Button
                                    }
                                    accTotals[norm] = nextTotal
                                }
                                val mfTotals = LinkedHashMap<String, Double>()
                                for (r in mfAllocRows) {
                                    val k = r.key.trim()
                                    val pv = FinanceCoreMath.evaluateAmountExpression(r.pct) ?: 0.0
                                    if (k.isBlank() || pv <= 0.0) {
                                        errorMsg = "Every linked mutual fund row needs a bucket and % > 0"
                                        return@Button
                                    }
                                    val norm = k.lowercase(Locale.US)
                                    val nextTotal = (mfTotals[norm] ?: 0.0) + pv
                                    val otherPct = mfOtherUsedMap[norm] ?: 0.0
                                    if (otherPct + nextTotal > 100.0001) {
                                        errorMsg = "Total allocation for '$k' would be ${FinMngrFormat.formatDecimal(otherPct + nextTotal, 1)}% (max 100%)"
                                        return@Button
                                    }
                                    mfTotals[norm] = nextTotal
                                }
                            }
                            val contribJson = if (!isDynamic) "{}" else buildJsonObject {
                                val mergedAccs = LinkedHashMap<String, Double>()
                                accAllocRows.forEach { r ->
                                    val k = r.key.trim()
                                    val pv = FinanceCoreMath.evaluateAmountExpression(r.pct) ?: 0.0
                                    if (k.isNotBlank() && pv > 0) mergedAccs[k] = (mergedAccs[k] ?: 0.0) + (pv / 100.0)
                                }
                                val accObj = buildJsonObject {
                                    mergedAccs.forEach { (k, ratio) -> put(k, ratio) }
                                }
                                val mfArr = buildJsonArray {
                                    mfAllocRows.forEach { r ->
                                        val k = r.key.trim()
                                        val pv = FinanceCoreMath.evaluateAmountExpression(r.pct) ?: 0.0
                                        if (k.isNotBlank() && pv > 0) {
                                            add(buildJsonObject {
                                                put("column", "catgory")
                                                put("value", k)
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
                                    name = cleanName,
                                    targetAmount = targetAmt,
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
    val accBalances = remember(snapshot.accounts) { snapshot.accounts.associate { it.name.trim() to it.currentBalance } }
    val lines = remember(goal, accBalances, snapshot.holdings) {
        buildList {
            val parsed = FinanceCoreRollup.parseGoalContributions(goal.contributionJson)
            if (parsed.isEmpty) {
                add("Manual Balance" to goal.currentAmount)
            } else {
                parsed.accounts.forEach { (k, pct) ->
                    val ratio = pct / 100.0
                    val matched = accBalances.entries.firstOrNull { it.key.equals(k.trim(), true) }?.value ?: 0.0
                    add("Bank: $k (${FinMngrFormat.formatDecimal(pct, 0)}%)" to (matched * ratio))
                }
                parsed.mutualFunds.forEach { rule ->
                    val valLower = rule.value.trim().lowercase(Locale.US)
                    val ratio = rule.percent / 100.0
                    val matched = snapshot.holdings.filter { h ->
                        h.savingsCategory.trim().equals(valLower, ignoreCase = true) ||
                            h.savingsType.trim().equals(valLower, ignoreCase = true) ||
                            h.schemeName.trim().equals(valLower, ignoreCase = true)
                    }.sumOf { it.currentValue }
                    add("MF: ${rule.value} (${FinMngrFormat.formatDecimal(rule.percent, 0)}%)" to (matched * ratio))
                }
            }
        }
    }

    AdaptiveDialogSheet(onDismissRequest = onDismiss, maxWidth = 480.dp, maxHeight = 560.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AuroraDialogHeader(
                icon = FinMngrIcons.Flag,
                title = goal.name,
                subtitle = "${FinMngrFormat.formatDecimal(goal.achievedPercent, 1)}% funded toward target",
                gradientColors = listOf(Color(0xFF7E22CE), Color(0xFF0D9488)),
                onClose = onDismiss
            )
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

