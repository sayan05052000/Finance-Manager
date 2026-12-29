package com.samiy.financemanager.ui.dialogs
import com.samiy.financemanager.ui.icons.FinMngrIcons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.samiy.financemanager.core.FinanceCoreMath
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
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.ui.model.FinMngrLookups
import com.samiy.financemanager.ui.model.MfTxDraft
import com.samiy.financemanager.ui.model.UiDatabaseSnapshot
import com.samiy.financemanager.ui.model.UiHolding
import com.samiy.financemanager.ui.model.UiMfTransaction
import com.samiy.financemanager.ui.model.UiSnapshotBuilder
import com.samiy.financemanager.ui.theme.FinMngrThemeTokens
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMfTransactionDialog(
    snapshot: UiDatabaseSnapshot,
    preselectedScheme: String? = null,
    preselectedSubCategory: String? = null,
    onSubmit: (MfTxDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    var isRedeem by remember { mutableStateOf(false) }
    var scheme by remember(preselectedScheme, preselectedSubCategory) {
        mutableStateOf(preselectedScheme ?: snapshot.holdings.firstOrNull()?.schemeName.orEmpty())
    }
    fun matchingHoldingFor(
        schemeName: String,
        preferredSubCategory: String = preselectedSubCategory.orEmpty()
    ): UiHolding? = UiSnapshotBuilder.findMfHoldingForScheme(
        snapshot.holdings,
        schemeName,
        preferredSubCategory
    )
    val matchingHolding = matchingHoldingFor(scheme)
    val existingFolios = remember(snapshot.mutualFundTransactions, snapshot.holdings, scheme) {
        FinMngrLookups.foliosForFund(snapshot, scheme)
    }

    var dateText by remember { mutableStateOf(FinanceCoreMath.todayIstString()) }
    var schemeCodeText by remember(preselectedScheme, preselectedSubCategory) {
        mutableStateOf(
            matchingHolding?.schemeCode?.takeIf { it.isNotBlank() }
                ?: snapshot.mutualFundTransactions.firstOrNull {
                    it.schemeName.trim().equals(scheme.trim(), true) && it.schemeCode.isNotBlank()
                }?.schemeCode.orEmpty()
        )
    }
    var navText by remember(preselectedScheme, preselectedSubCategory) {
        mutableStateOf(matchingHolding?.nav?.takeIf { it > 0 }?.let { formatEditableNumber(it) } ?: "")
    }
    var amountText by remember { mutableStateOf("") }
    var unitsText by remember { mutableStateOf("") }
    var folio by remember { mutableStateOf(existingFolios.firstOrNull() ?: "") }
    var platform by remember { mutableStateOf("Groww") }
    var subCat by remember(preselectedScheme, preselectedSubCategory) {
        mutableStateOf(
            preselectedSubCategory?.takeIf { it.isNotBlank() }
                ?: matchingHolding?.savingsType?.ifBlank { "Mutual Fund" }
                ?: "Mutual Fund"
        )
    }
    var subCategoryWasSelected by remember(preselectedScheme, preselectedSubCategory) {
        mutableStateOf(!preselectedSubCategory.isNullOrBlank())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val amountFocus = rememberAutoFocusRequester()

    val schemeOpts = remember(snapshot.holdings, snapshot.mutualFundTransactions) {
        val holdingOpts = snapshot.holdings.map {
            PickerOption(it.schemeName, "${it.schemeName} (${FinMngrFormat.formatDecimal(it.units, 2)}u)")
        }
        val historyOnlyOpts = snapshot.mutualFundTransactions
            .map { it.schemeName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .filter { name -> snapshot.holdings.none { it.schemeName.trim().equals(name, true) } }
            .map { PickerOption(it, "$it (Past trade)") }
        (holdingOpts + historyOnlyOpts).distinctBy { it.key.trim().lowercase() }
    }
    val subCatOpts = remember {
        listOf("Mutual Fund", "Emergency Mutual Fund", "Family Mutual Fund", "Credit Mutual Fund", "Kuvera Surplus(Family)")
            .map { PickerOption(it, it) }
    }
    val platformOpts = remember {
        listOf("Groww", "Kuvera", "Zerodha Coin", "MFCentral", "Other").map { PickerOption(it, it) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(0.92f).navigationBarsPadding().imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Log Mutual Fund Trade", color = p.mint, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Units & Amount auto-compute from NAV", color = p.textMuted, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip("Buy / SIP", if (!isRedeem) p.mint else p.textSecondary, if (!isRedeem) p.greenBg else p.bgPill, borderColor = if (!isRedeem) p.mint else p.border) { isRedeem = false }
                        PillChip("Redeem", if (isRedeem) p.rose else p.textSecondary, if (isRedeem) p.redBg else p.bgPill, borderColor = if (isRedeem) p.rose else p.border) { isRedeem = true }
                    }

                    SearchablePickerField("Scheme Name", scheme, schemeOpts, allowCustom = true, onSelected = { picked ->
                        scheme = picked
                        val matched = matchingHoldingFor(
                            picked,
                            if (subCategoryWasSelected) subCat else preselectedSubCategory.orEmpty()
                        )
                        if (matched != null) {
                            if (matched.schemeCode.isNotBlank()) schemeCodeText = matched.schemeCode
                            if (matched.nav > 0) navText = formatEditableNumber(matched.nav)
                            if (!subCategoryWasSelected && matched.savingsType.isNotBlank()) {
                                subCat = matched.savingsType
                            }
                        }
                        if (matched?.schemeCode.isNullOrBlank()) {
                            schemeCodeText = snapshot.mutualFundTransactions.firstOrNull {
                                it.schemeName.trim().equals(picked.trim(), true) && it.schemeCode.isNotBlank()
                            }?.schemeCode.orEmpty()
                        }
                        val nextFolios = FinMngrLookups.foliosForFund(snapshot, picked)
                        folio = nextFolios.firstOrNull().orEmpty()
                    })

                    ObsidianTextField(
                        label = "AMFI Scheme Code (Optional for Live NAV)",
                        value = schemeCodeText,
                        onValueChange = { schemeCodeText = it.filter { ch -> ch.isDigit() } },
                        placeholder = "e.g. 125354 (auto-matched by name if blank)",
                        keyboardType = KeyboardType.Number
                    )

                    ObsidianDateField("Date (dd/MM/yyyy)", dateText, { dateText = it })

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ObsidianTextField("NAV (₹)", navText, { n ->
                            navText = n
                            val navV = FinanceCoreMath.evaluateAmountExpression(n) ?: 0.0
                            val amtV = FinanceCoreMath.evaluateAmountExpression(amountText) ?: 0.0
                            if (navV > 0 && amtV > 0) {
                                unitsText = FinMngrFormat.formatDecimal(amtV / navV, 4)
                            }
                        }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                        ObsidianTextField("Amount (₹)", amountText, { a ->
                            amountText = a
                            val navV = FinanceCoreMath.evaluateAmountExpression(navText) ?: 0.0
                            val amtV = FinanceCoreMath.evaluateAmountExpression(a) ?: 0.0
                            if (navV > 0 && amtV > 0) {
                                unitsText = FinMngrFormat.formatDecimal(amtV / navV, 4)
                            }
                        }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Text, focusRequester = amountFocus)
                    }
                    AmountExpressionPreview(text = navText, prefix = "NAV ₹") { applied ->
                        navText = applied
                        val navV = FinanceCoreMath.evaluateAmountExpression(applied) ?: 0.0
                        val amtV = FinanceCoreMath.evaluateAmountExpression(amountText) ?: 0.0
                        if (navV > 0 && amtV > 0) {
                            unitsText = FinMngrFormat.formatDecimal(amtV / navV, 4)
                        }
                    }
                    AmountExpressionPreview(text = amountText, prefix = "₹") { applied ->
                        amountText = applied
                        val navV = FinanceCoreMath.evaluateAmountExpression(navText) ?: 0.0
                        val amtV = FinanceCoreMath.evaluateAmountExpression(applied) ?: 0.0
                        if (navV > 0 && amtV > 0) {
                            unitsText = FinMngrFormat.formatDecimal(amtV / navV, 4)
                        }
                    }

                    ObsidianTextField("Units", unitsText, { u ->
                        unitsText = u
                        val navV = FinanceCoreMath.evaluateAmountExpression(navText) ?: 0.0
                        val uV = FinanceCoreMath.evaluateAmountExpression(u) ?: 0.0
                        if (navV > 0 && uV > 0) {
                            amountText = FinMngrFormat.formatDecimal(uV * navV, 2)
                        }
                    }, keyboardType = KeyboardType.Text)
                    AmountExpressionPreview(text = unitsText, prefix = "") { applied ->
                        unitsText = applied
                        val navV = FinanceCoreMath.evaluateAmountExpression(navText) ?: 0.0
                        val uV = FinanceCoreMath.evaluateAmountExpression(applied) ?: 0.0
                        if (navV > 0 && uV > 0) {
                            amountText = FinMngrFormat.formatDecimal(uV * navV, 2)
                        }
                    }

                    ObsidianTextField(
                        label = "Folio Number",
                        value = folio,
                        onValueChange = { folio = it },
                        placeholder = existingFolios.firstOrNull() ?: "Type new folio or select below"
                    )
                    if (existingFolios.isNotEmpty()) {
                        Text("Used folios for this fund (tap to select):", color = p.textMuted, fontSize = 10.5.sp)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingFolios.forEach { usedFolio ->
                                val active = folio.trim().equals(usedFolio, ignoreCase = true)
                                PillChip(
                                    label = usedFolio,
                                    textColor = if (active) p.mint else p.textSecondary,
                                    containerColor = if (active) p.greenBg else p.bgPill,
                                    borderColor = if (active) p.mint else p.border
                                ) { folio = usedFolio }
                            }
                            if (folio.isNotBlank()) {
                                PillChip(
                                    label = "+ New Folio",
                                    textColor = p.accentCyan,
                                    containerColor = p.bgPill,
                                    borderColor = p.border
                                ) { folio = "" }
                            }
                        }
                    } else {
                        Text(
                            "No previous folios recorded for this fund — type a new folio above (optional).",
                            color = p.textMuted,
                            fontSize = 10.5.sp
                        )
                    }
                    SearchablePickerField(
                        "Savings Bucket",
                        subCat,
                        subCatOpts,
                        allowCustom = true,
                        onSelected = {
                            subCat = it
                            subCategoryWasSelected = true
                        }
                    )
                    SearchablePickerField("Platform", platform, platformOpts, allowCustom = true, onSelected = { platform = it })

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
                            if (scheme.isBlank()) {
                                errorMsg = "Scheme name is required"
                                return@Button
                            }
                            if (dateText.isBlank() || FinanceCoreMath.parseFlexibleDate(dateText.trim()) == null) {
                                errorMsg = "Enter a valid date (dd/MM/yyyy)"
                                return@Button
                            }
                            val rawUnits = abs(FinanceCoreMath.evaluateAmountExpression(unitsText) ?: 0.0)
                            val navVal = FinanceCoreMath.evaluateAmountExpression(navText) ?: 0.0
                            val amtVal = FinanceCoreMath.evaluateAmountExpression(amountText) ?: (rawUnits * navVal)
                            if (rawUnits <= 0.0) {
                                errorMsg = "Units must be greater than zero"
                                return@Button
                            }
                            if (isRedeem && matchingHolding != null && rawUnits > matchingHolding.units + 0.0001) {
                                errorMsg = "Insufficient units (holding has ${FinMngrFormat.formatDecimal(matchingHolding.units, 3)}u)"
                                return@Button
                            }
                            val signedUnits = if (isRedeem) -rawUnits else rawUnits
                            onSubmit(
                                MfTxDraft(
                                    schemeName = scheme.trim(),
                                    schemeCode = schemeCodeText.trim().ifBlank { matchingHolding?.schemeCode.orEmpty() },
                                    schemeId = matchingHolding?.schemeId.orEmpty(),
                                    date = dateText.trim(),
                                    fundCategory = matchingHolding?.category?.ifBlank { "Equity" } ?: "Equity",
                                    fundSubCategory = matchingHolding?.subCategory?.ifBlank { "Small Cap" } ?: "Small Cap",
                                    platform = platform,
                                    subCategory = subCat,
                                    folioNumber = folio.trim(),
                                    amount = if (isRedeem) 0.0 else amtVal,
                                    actualInvested = if (isRedeem) 0.0 else amtVal,
                                    units = signedUnits,
                                    nav = navVal
                                )
                            )
                            onDismiss()
                        },
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.mint)
                    ) {
                        Text(if (isRedeem) "Redeem Units" else "Save Buy/SIP", color = p.onColor(p.mint), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MfHistoryDialog(
    snapshot: UiDatabaseSnapshot,
    holdingFilter: UiHolding?,
    privacyMasked: Boolean,
    onAddTrade: (String?, String?) -> Unit,
    onDeleteTrade: (UiMfTransaction) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FinMngrThemeTokens.palette
    val matchingHoldingTransactions = remember(snapshot.mutualFundTransactions, holdingFilter?.schemeName) {
        snapshot.mutualFundTransactions.filter {
            holdingFilter != null && it.schemeName.equals(holdingFilter.schemeName, ignoreCase = true)
        }
    }
    val initialCategory = holdingFilter?.category?.takeIf { it.isNotBlank() }
        ?: matchingHoldingTransactions.map { it.fundCategory.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .singleOrNull().orEmpty()
    val initialSubCategory = holdingFilter?.savingsType?.takeIf { it.isNotBlank() }
        ?: matchingHoldingTransactions.map { it.subCategory.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .singleOrNull().orEmpty()
    val filtersLocked = holdingFilter != null
    var filterType by remember(holdingFilter) { mutableStateOf("All") }
    var selectedCategory by remember(holdingFilter, initialCategory) { mutableStateOf(initialCategory) }
    var selectedSubCategory by remember(holdingFilter, initialSubCategory) { mutableStateOf(initialSubCategory) }
    var selectedScheme by remember(holdingFilter) { mutableStateOf(holdingFilter?.schemeName.orEmpty()) }
    val hasActiveFilters = selectedCategory.isNotBlank() ||
        selectedSubCategory.isNotBlank() ||
        selectedScheme.isNotBlank() ||
        filterType != "All"
    val clearFilters = {
        selectedCategory = ""
        selectedSubCategory = ""
        selectedScheme = ""
        filterType = "All"
    }
    val categoryOptions = remember(snapshot.mutualFundTransactions) {
        listOf(PickerOption("", "All Categories")) +
            snapshot.mutualFundTransactions
                .map { it.fundCategory.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
                .sortedBy { it.lowercase() }
                .map { PickerOption(it, it) }
    }
    val subCategoryOptions = remember(snapshot.mutualFundTransactions) {
        listOf(PickerOption("", "All Subcategories")) +
            snapshot.mutualFundTransactions
                .map { it.subCategory.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
                .sortedBy { it.lowercase() }
                .map { PickerOption(it, it) }
    }
    val schemeOptions = remember(snapshot.mutualFundTransactions) {
        listOf(PickerOption("", "All Schemes")) +
            snapshot.mutualFundTransactions
                .map { it.schemeName.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
                .sortedBy { it.lowercase() }
                .map { PickerOption(it, it) }
    }
    val items = remember(
        snapshot.mutualFundTransactions,
        selectedCategory,
        selectedSubCategory,
        selectedScheme,
        filterType
    ) {
        UiSnapshotBuilder.filterMfTransactions(
            transactions = snapshot.mutualFundTransactions,
            categoryFilter = selectedCategory,
            subCategoryFilter = selectedSubCategory,
            schemeFilter = selectedScheme,
            typeFilter = filterType
        )
    }

    val itemKeys = remember(items) {
        stableUniqueKeys(items) { "mf_${it.id}_${it.syncId}" }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.bgCard,
            border = BorderStroke(1.dp, p.borderLuminous),
            modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 560.dp).navigationBarsPadding().imePadding()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mutual Fund Trades", color = p.sky, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        Text("${items.size} trades", color = p.textMuted, fontSize = 11.sp)
                    }
                    PillChip("+ Add", p.mint, p.greenBg) {
                        onDismiss()
                        onAddTrade(selectedScheme.ifBlank { null }, selectedSubCategory.ifBlank { null })
                    }
                }
                Spacer(Modifier.height(10.dp))
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val useWideFilters = this.maxWidth >= 500.dp
                    if (useWideFilters) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SearchablePickerField(
                                "Category",
                                selectedCategory,
                                categoryOptions,
                                onSelected = { selectedCategory = it },
                                modifier = Modifier.weight(1f),
                                enabled = !filtersLocked
                            )
                            SearchablePickerField(
                                "Subcategory",
                                selectedSubCategory,
                                subCategoryOptions,
                                onSelected = { selectedSubCategory = it },
                                modifier = Modifier.weight(1.2f),
                                enabled = !filtersLocked
                            )
                            SearchablePickerField(
                                "Scheme",
                                selectedScheme,
                                schemeOptions,
                                onSelected = { selectedScheme = it },
                                modifier = Modifier.weight(1.7f),
                                enabled = !filtersLocked
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SearchablePickerField(
                                    "Category",
                                    selectedCategory,
                                    categoryOptions,
                                    onSelected = { selectedCategory = it },
                                    modifier = Modifier.weight(1f),
                                    enabled = !filtersLocked
                                )
                                SearchablePickerField(
                                    "Subcategory",
                                    selectedSubCategory,
                                    subCategoryOptions,
                                    onSelected = { selectedSubCategory = it },
                                    modifier = Modifier.weight(1f),
                                    enabled = !filtersLocked
                                )
                            }
                            SearchablePickerField(
                                "Scheme",
                                selectedScheme,
                                schemeOptions,
                                onSelected = { selectedScheme = it },
                                enabled = !filtersLocked
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Buy", "Redeem").forEach { f ->
                        val active = filterType == f
                        PillChip(
                            f,
                            if (active) p.accentCyan else p.textSecondary,
                            if (active) p.accentBg else p.bgPill,
                            borderColor = if (active) p.accentCyan else p.border,
                            onClick = if (filtersLocked) null else ({ filterType = f })
                        )
                    }
                    if (hasActiveFilters && !filtersLocked) {
                        Spacer(Modifier.weight(1f))
                        PillChip("Clear filters", p.textSecondary, p.bgPill, onClick = clearFilters)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (items.isEmpty()) {
                    GlassCard(contentPadding = 16.dp) {
                        Text("No matching mutual fund trades", color = p.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (hasActiveFilters && !filtersLocked) "Try clearing filters or tap + Add to log a trade."
                            else "Tap + Add above to record your first buy or redemption.",
                            color = p.textMuted,
                            fontSize = 11.5.sp
                        )
                    }
                } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(items, key = { idx, _ -> itemKeys[idx] }) { _, tx ->
                        GlassCard(contentPadding = 10.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.schemeName, color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${tx.formattedDate} • ${if (tx.isRedeem) "Redeem" else "Buy/SIP"} • ${FinMngrFormat.formatDecimal(tx.units, 3)}u @ ${FinMngrFormat.formatInr(tx.nav, privacyMasked, 2)}",
                                        color = p.textMuted,
                                        fontSize = 10.5.sp
                                    )
                                }
                                TnumText(
                                    FinMngrFormat.formatInr(tx.displayAmount, privacyMasked, 0),
                                    if (tx.isRedeem) p.rose else p.mint,
                                    12.5.sp
                                )
                                IconButton(onClick = { onDeleteTrade(tx) }) {
                                    Icon(FinMngrIcons.DeleteOutline, "Delete Trade", tint = p.rose)
                                }
                            }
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
