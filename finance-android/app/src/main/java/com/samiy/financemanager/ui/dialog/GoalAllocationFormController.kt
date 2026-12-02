package com.samiy.financemanager.ui.dialog

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.samiy.financemanager.R
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.databinding.ItemGoalAccountRowBinding
import com.samiy.financemanager.databinding.ItemGoalMfRowBinding
import com.samiy.financemanager.ui.adapter.AllocationSourceAdapter
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Shared form controller for AddGoalBottomSheet and EditGoalBottomSheet.
 * Manages dynamic linked bank-account and mutual-fund allocation rows, duplicate exclusion,
 * capacity badges, and JSON serialization.
 */
internal class GoalAllocationFormController(
    private val context: Context,
    private val db: FinanceDatabase?,
    private val exemptGoalName: String?,
    private val etGoalName: EditText,
    private val etGoalTargetAmount: EditText,
    private val etGoalCurrentAmount: EditText,
    private val rgGoalLinkType: RadioGroup,
    private val rbLinkNone: RadioButton,
    private val rbLinkAssets: RadioButton,
    private val layoutLinkedAssetsContainer: LinearLayout,
    private val layoutAccountsContainer: LinearLayout,
    private val tvEmptyAccounts: TextView,
    private val btnAddAccountRow: TextView,
    private val layoutMfContainer: LinearLayout,
    private val tvEmptyMf: TextView,
    private val btnAddMfRow: TextView
) {

    data class ValidatedGoalInput(
        val goalName: String,
        val targetAmount: Double,
        val currentAmount: Double,
        val contributionJson: String
    )

    private class SourceRowHolder(
        val rowView: View,
        val spinner: Spinner,
        val etPercent: EditText,
        val tvInfo: TextView,
        var selectedName: String?,
        var isUpdatingAdapter: Boolean = false
    )

    private val baseAccountItems: List<AllocationSourceAdapter.SourceItem> =
        AllocationSourceAdapter.buildAccountAllocationOptions(db, exemptGoalName).orEmpty()

    private val baseMfItems: List<AllocationSourceAdapter.SourceItem> =
        AllocationSourceAdapter.buildMfAllocationOptions(db, exemptGoalName).orEmpty()

    private val accountHolders = mutableListOf<SourceRowHolder>()
    private val mfHolders = mutableListOf<SourceRowHolder>()

    fun bind(initialContributionJson: String?) {
        KeyboardHelper.setupDoneAction(etGoalName, etGoalTargetAmount, etGoalCurrentAmount)

        btnAddAccountRow.setOnClickListener { v ->
            KeyboardHelper.hideKeyboard(v)
            HapticHelper.tick(v)
            addAccountRow(null, 100.0)
        }
        btnAddMfRow.setOnClickListener { v ->
            KeyboardHelper.hideKeyboard(v)
            HapticHelper.tick(v)
            addMfRow(null, 100.0)
        }

        rgGoalLinkType.setOnCheckedChangeListener { group, checkedId ->
            KeyboardHelper.hideKeyboard(group)
            if (checkedId == R.id.rbLinkNone) {
                layoutLinkedAssetsContainer.visibility = View.GONE
                etGoalCurrentAmount.isEnabled = true
            } else if (checkedId == R.id.rbLinkAssets) {
                layoutLinkedAssetsContainer.visibility = View.VISIBLE
                etGoalCurrentAmount.isEnabled = false
                if (accountHolders.isEmpty() && mfHolders.isEmpty()) {
                    addAccountRow(null, 100.0)
                }
            }
        }

        val parsedLinked = populateFromContributionJson(initialContributionJson)
        if (parsedLinked) {
            rbLinkAssets.isChecked = true
            layoutLinkedAssetsContainer.visibility = View.VISIBLE
            etGoalCurrentAmount.isEnabled = false
        } else {
            rbLinkNone.isChecked = true
            layoutLinkedAssetsContainer.visibility = View.GONE
            etGoalCurrentAmount.isEnabled = true
        }

        refreshAllAccountAdapters()
        refreshAllMfAdapters()
    }

    private fun populateFromContributionJson(contribJson: String?): Boolean {
        val raw = contribJson?.trim().orEmpty()
        if (raw.isEmpty() || raw == "{}") return false

        var addedAny = false
        try {
            val obj = JsonParser.parseString(raw).asJsonObject
            if (obj.has("accounts") && obj.get("accounts").isJsonObject) {
                val accObj = obj.getAsJsonObject("accounts")
                for ((key, value) in accObj.entrySet()) {
                    val fraction = runCatching { value.asDouble }.getOrDefault(0.0)
                    if (fraction > 0) {
                        addAccountRow(key, fraction * 100.0)
                        addedAny = true
                    }
                }
            }
            if (obj.has("mutual_funds") && obj.get("mutual_funds").isJsonArray) {
                val mfArr = obj.getAsJsonArray("mutual_funds")
                for (el in mfArr) {
                    if (!el.isJsonObject) continue
                    val rule = el.asJsonObject
                    val value = if (rule.has("value")) rule.get("value").asString.trim() else ""
                    val fraction = if (rule.has("percentage")) runCatching { rule.get("percentage").asDouble }.getOrDefault(0.0) else 0.0
                    if (value.isNotEmpty() && fraction > 0) {
                        addMfRow(value, fraction * 100.0)
                        addedAny = true
                    }
                }
            }
        } catch (_: Exception) {
            return false
        }
        return addedAny
    }

    fun validateAndCollect(isDuplicateName: (String) -> Boolean): ValidatedGoalInput? {
        etGoalName.error = null
        etGoalTargetAmount.error = null

        val goalName = etGoalName.text.toString().trim()
        if (goalName.isEmpty()) {
            etGoalName.error = "Goal name is required"
            etGoalName.requestFocus()
            FinMngrToast.showError(context, "Goal Name cannot be empty.")
            HapticHelper.reject(etGoalName)
            return null
        }

        if (isDuplicateName(goalName)) {
            etGoalName.error = "Goal already exists"
            etGoalName.requestFocus()
            FinMngrToast.showError(context, "A goal named '$goalName' already exists.")
            HapticHelper.reject(etGoalName)
            return null
        }

        val targetStr = etGoalTargetAmount.text.toString().trim()
        val targetAmount = targetStr.toDoubleOrNull()
        if (targetAmount == null || targetAmount <= 0.0) {
            etGoalTargetAmount.error = "Enter an amount > 0"
            etGoalTargetAmount.requestFocus()
            FinMngrToast.showError(
                context,
                if (targetAmount == null) "Please enter a valid numeric target amount."
                else "Target Goal Amount must be greater than 0."
            )
            HapticHelper.reject(etGoalTargetAmount)
            return null
        }

        if (rbLinkNone.isChecked) {
            val curStr = etGoalCurrentAmount.text.toString().trim()
            val currentAmount = if (curStr.isEmpty()) 0.0 else (curStr.toDoubleOrNull() ?: 0.0)
            return ValidatedGoalInput(goalName, targetAmount, currentAmount, "{}")
        }

        val contribObj = JsonObject()
        val accountsObj = JsonObject()
        val mfArray = JsonArray()

        val seenAccounts = mutableSetOf<String>()
        for (holder in accountHolders) {
            val accName = holder.selectedName?.trim().orEmpty()
            if (accName.isEmpty()) continue
            val keyUpper = accName.uppercase(Locale.US)
            if (!seenAccounts.add(keyUpper)) {
                FinMngrToast.showError(
                    context,
                    "Bank Account '$accName' is selected multiple times. Please adjust its percentage in a single row."
                )
                HapticHelper.reject(holder.spinner)
                return null
            }

            holder.etPercent.error = null
            val pct = holder.etPercent.text.toString().trim().toDoubleOrNull()
            if (pct == null) {
                holder.etPercent.error = "Invalid %"
                holder.etPercent.requestFocus()
                FinMngrToast.showError(context, "Please enter a valid allocation percentage for account '$accName'.")
                HapticHelper.reject(holder.etPercent)
                return null
            }
            if (pct <= 0.0 || pct > 100.0) {
                holder.etPercent.error = "1% – 100%"
                holder.etPercent.requestFocus()
                FinMngrToast.showError(context, "Allocation percentage for account '$accName' must be between 1% and 100%.")
                HapticHelper.reject(holder.etPercent)
                return null
            }

            val baseItem = findBaseItem(baseAccountItems, accName)
            val available = baseItem?.availablePercent ?: 100.0
            if (pct > available + 0.001) {
                holder.etPercent.error = "Max ${String.format(Locale.US, "%.1f", available)}%"
                holder.etPercent.requestFocus()
                FinMngrToast.showError(
                    context,
                    "Allocation for account '$accName' ($pct%) exceeds available capacity (${String.format(Locale.US, "%.1f", available)}%)."
                )
                HapticHelper.reject(holder.etPercent)
                return null
            }
            accountsObj.addProperty(accName, pct / 100.0)
        }

        val seenMfs = mutableSetOf<String>()
        for (holder in mfHolders) {
            val mfName = holder.selectedName?.trim().orEmpty()
            if (mfName.isEmpty()) continue
            val keyLower = mfName.lowercase(Locale.US)
            if (!seenMfs.add(keyLower)) {
                FinMngrToast.showError(
                    context,
                    "Holding '$mfName' is selected multiple times. Please adjust its percentage in a single row."
                )
                HapticHelper.reject(holder.spinner)
                return null
            }

            holder.etPercent.error = null
            val pct = holder.etPercent.text.toString().trim().toDoubleOrNull()
            if (pct == null) {
                holder.etPercent.error = "Invalid %"
                holder.etPercent.requestFocus()
                FinMngrToast.showError(context, "Please enter a valid allocation percentage for holding '$mfName'.")
                HapticHelper.reject(holder.etPercent)
                return null
            }
            if (pct <= 0.0 || pct > 100.0) {
                holder.etPercent.error = "1% – 100%"
                holder.etPercent.requestFocus()
                FinMngrToast.showError(context, "Allocation percentage for holding '$mfName' must be between 1% and 100%.")
                HapticHelper.reject(holder.etPercent)
                return null
            }

            val baseItem = findBaseItem(baseMfItems, mfName)
            val available = baseItem?.availablePercent ?: 100.0
            if (pct > available + 0.001) {
                holder.etPercent.error = "Max ${String.format(Locale.US, "%.1f", available)}%"
                holder.etPercent.requestFocus()
                FinMngrToast.showError(
                    context,
                    "Allocation for holding '$mfName' ($pct%) exceeds available capacity (${String.format(Locale.US, "%.1f", available)}%)."
                )
                HapticHelper.reject(holder.etPercent)
                return null
            }

            val rule = JsonObject().apply {
                addProperty("column", "catgory")
                addProperty("value", mfName)
                addProperty("percentage", pct / 100.0)
            }
            mfArray.add(rule)
        }

        if (accountsObj.keySet().isEmpty() && mfArray.size() == 0) {
            FinMngrToast.showError(context, "Please link at least one bank account or mutual fund, or switch to Manual Tracking.")
            HapticHelper.reject(rgGoalLinkType)
            return null
        }

        if (accountsObj.keySet().isNotEmpty()) {
            contribObj.add("accounts", accountsObj)
        }
        if (mfArray.size() > 0) {
            contribObj.add("mutual_funds", mfArray)
        }

        return ValidatedGoalInput(goalName, targetAmount, 0.0, contribObj.toString())
    }

    private fun pickNextAvailable(
        preferred: String?,
        baseItems: List<AllocationSourceAdapter.SourceItem>,
        holders: List<SourceRowHolder>,
        normalize: (String) -> String
    ): String? {
        val pref = preferred?.trim().orEmpty()
        if (pref.isNotEmpty()) return pref

        val selected = holders.mapNotNull { it.selectedName?.trim()?.takeIf(String::isNotEmpty)?.let(normalize) }.toSet()
        return baseItems.firstOrNull { !selected.contains(normalize(it.name.trim())) && it.isSelectable() }?.name?.trim()
            ?: baseItems.firstOrNull { !selected.contains(normalize(it.name.trim())) }?.name?.trim()
    }

    private fun addAccountRow(preferredAccountName: String?, initialPct: Double) {
        val accountToPick = pickNextAvailable(
            preferredAccountName,
            baseAccountItems,
            accountHolders
        ) { it.uppercase(Locale.US) }

        if (accountToPick == null) {
            FinMngrToast.show(context, "All available bank accounts have already been added.", Toast.LENGTH_SHORT)
            return
        }

        val rowBinding = ItemGoalAccountRowBinding.inflate(LayoutInflater.from(context), layoutAccountsContainer, false)
        val holder = SourceRowHolder(
            rowView = rowBinding.root,
            spinner = rowBinding.spRowAccount,
            etPercent = rowBinding.etRowAccountPercent,
            tvInfo = rowBinding.tvRowAccountInfo,
            selectedName = accountToPick
        )

        rowBinding.etRowAccountPercent.setText(String.format(Locale.US, "%d", initialPct.roundToInt()))
        KeyboardHelper.setupDoneAction(rowBinding.etRowAccountPercent)

        rowBinding.spRowAccount.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                KeyboardHelper.hideKeyboard(parent)
                if (holder.isUpdatingAdapter) return
                val item = rowBinding.spRowAccount.getItemAtPosition(position) as? AllocationSourceAdapter.SourceItem
                if (item != null && !item.name.equals(holder.selectedName, ignoreCase = true)) {
                    holder.selectedName = item.name
                    refreshAllAccountAdapters()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        rowBinding.btnRemoveAccountRow.setOnClickListener { vRow ->
            KeyboardHelper.hideKeyboard(vRow)
            HapticHelper.tick(vRow)
            accountHolders.remove(holder)
            layoutAccountsContainer.removeView(rowBinding.root)
            refreshAllAccountAdapters()
        }

        accountHolders.add(holder)
        layoutAccountsContainer.addView(rowBinding.root)
        refreshAllAccountAdapters()
    }

    private fun addMfRow(preferredMfName: String?, initialPct: Double) {
        val mfToPick = pickNextAvailable(
            preferredMfName,
            baseMfItems,
            mfHolders
        ) { it.lowercase(Locale.US) }

        if (mfToPick == null) {
            FinMngrToast.show(context, "All available holdings have already been added.", Toast.LENGTH_SHORT)
            return
        }

        val rowBinding = ItemGoalMfRowBinding.inflate(LayoutInflater.from(context), layoutMfContainer, false)
        val holder = SourceRowHolder(
            rowView = rowBinding.root,
            spinner = rowBinding.spRowMf,
            etPercent = rowBinding.etRowMfPercent,
            tvInfo = rowBinding.tvRowMfInfo,
            selectedName = mfToPick
        )

        rowBinding.etRowMfPercent.setText(String.format(Locale.US, "%d", initialPct.roundToInt()))
        KeyboardHelper.setupDoneAction(rowBinding.etRowMfPercent)

        rowBinding.spRowMf.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                KeyboardHelper.hideKeyboard(parent)
                if (holder.isUpdatingAdapter) return
                val item = rowBinding.spRowMf.getItemAtPosition(position) as? AllocationSourceAdapter.SourceItem
                if (item != null && !item.name.equals(holder.selectedName, ignoreCase = true)) {
                    holder.selectedName = item.name
                    refreshAllMfAdapters()
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        rowBinding.btnRemoveMfRow.setOnClickListener { vRow ->
            KeyboardHelper.hideKeyboard(vRow)
            HapticHelper.tick(vRow)
            mfHolders.remove(holder)
            layoutMfContainer.removeView(rowBinding.root)
            refreshAllMfAdapters()
        }

        mfHolders.add(holder)
        layoutMfContainer.addView(rowBinding.root)
        refreshAllMfAdapters()
    }

    private fun refreshAllAccountAdapters() = refreshAdapters(
        holders = accountHolders,
        baseItems = baseAccountItems,
        pickerTitle = "Select Bank Account",
        addButton = btnAddAccountRow,
        emptyView = tvEmptyAccounts,
        normalize = { it.uppercase(Locale.US) }
    )

    private fun refreshAllMfAdapters() = refreshAdapters(
        holders = mfHolders,
        baseItems = baseMfItems,
        pickerTitle = "Select Mutual Fund",
        addButton = btnAddMfRow,
        emptyView = tvEmptyMf,
        normalize = { it.lowercase(Locale.US) }
    )

    private fun refreshAdapters(
        holders: List<SourceRowHolder>,
        baseItems: List<AllocationSourceAdapter.SourceItem>,
        pickerTitle: String,
        addButton: TextView,
        emptyView: TextView,
        normalize: (String) -> String
    ) {
        val selectedKeys = holders.mapNotNull { it.selectedName?.trim()?.takeIf(String::isNotEmpty)?.let(normalize) }.toSet()

        for (holder in holders) {
            val availableForRow = mutableListOf<AllocationSourceAdapter.SourceItem>()
            var selectedIndex = 0

            for (base in baseItems) {
                val isCurrentRow = holder.selectedName != null && base.name.trim().equals(holder.selectedName?.trim(), ignoreCase = true)
                val usedByOther = selectedKeys.contains(normalize(base.name.trim())) && !isCurrentRow
                if (!usedByOther) {
                    if (isCurrentRow) selectedIndex = availableForRow.size
                    availableForRow.add(base)
                }
            }

            holder.isUpdatingAdapter = true
            holder.spinner.adapter = AllocationSourceAdapter(context, availableForRow)
            SearchablePickerHelper.attachSpinner(holder.spinner, pickerTitle)
            if (availableForRow.isNotEmpty()) {
                holder.spinner.setSelection(selectedIndex)
            }
            holder.isUpdatingAdapter = false

            updateRowInfo(holder, baseItems)
        }

        val unselectedCount = baseItems.size - selectedKeys.size
        addButton.alpha = if (unselectedCount > 0) 1.0f else 0.45f
        emptyView.visibility = if (holders.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun updateRowInfo(holder: SourceRowHolder, baseItems: List<AllocationSourceAdapter.SourceItem>) {
        val item = findBaseItem(baseItems, holder.selectedName.orEmpty()) ?: return
        if (!item.isSelectable()) {
            holder.tvInfo.text = "⚠️ Fully Allocated: ${String.format(Locale.US, "%.1f", item.consumedPercent)}% used by other goals (0% remaining)"
            holder.tvInfo.setTextColor(ContextCompat.getColor(context, R.color.red_rose))
            holder.etPercent.isEnabled = false
        } else {
            holder.tvInfo.text = "Available to allocate: ${String.format(Locale.US, "%.1f", item.availablePercent)}% (${String.format(Locale.US, "%.1f", item.consumedPercent)}% used by other goals)"
            holder.tvInfo.setTextColor(ContextCompat.getColor(context, R.color.green_mint))
            holder.etPercent.isEnabled = true
        }
    }

    private fun findBaseItem(
        items: List<AllocationSourceAdapter.SourceItem>,
        name: String
    ): AllocationSourceAdapter.SourceItem? = items.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
}
