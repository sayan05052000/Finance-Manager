package com.samiy.financemanager.ui.dialog

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.databinding.DialogAddMfTransactionBinding
import com.samiy.financemanager.databinding.DialogSelectFolioBinding
import com.samiy.financemanager.databinding.ItemFolioSuggestionBinding
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddMutualFundTransactionBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnMfTransactionAddedListener {
        fun onMfTransactionAdded()
    }

    class SchemeItem {
        @JvmField var schemeName: String = ""
        @JvmField var schemeCode: String = ""
        @JvmField var schemeId: String = ""
        @JvmField var fundCategory: String = "Equity"
        @JvmField var fundSubCategory: String = "Small Cap"
        @JvmField var platform: String = "Groww"
        @JvmField var savingsType: String = "Mutual Fund"
        @JvmField var defaultFolio: String = ""
        @JvmField val folios: MutableList<String> = mutableListOf()
        @JvmField var lastNav: Double = 0.0
        @JvmField var totalUnits: Double = 0.0
        @JvmField var totalValue: Double = 0.0

        override fun toString(): String =
            SearchablePickerHelper.formatHoldingLabel(schemeName, totalUnits, totalValue, lastNav)
    }

    private var _binding: DialogAddMfTransactionBinding? = null
    private val binding get() = _binding!!
    private var listener: OnMfTransactionAddedListener? = null
    private var lastSelectedSchemePosition = -1

    fun setListener(listener: OnMfTransactionAddedListener?) {
        this.listener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.show(requireContext(), "You are not authorized", Toast.LENGTH_SHORT)
            dismissAllowingStateLoss()
            return null
        }

        _binding = DialogAddMfTransactionBinding.inflate(inflater, container, false)
        val root = binding.root

        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val hideFocusKeyboard = {
            dialog?.currentFocus?.let { focus ->
                imm?.hideSoftInputFromWindow(focus.windowToken, 0)
                focus.clearFocus()
            }
        }

        val touchDismissListener = View.OnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) hideFocusKeyboard()
            false
        }

        root.setOnTouchListener(touchDismissListener)
        listOf(
            binding.spMfFund,
            binding.spMfCategory,
            binding.spMfSubCategory,
            binding.spMfSavingsType,
            binding.spMfPlatform,
            binding.rgMfType
        ).forEach { it.setOnTouchListener(touchDismissListener) }

        val mfSpinnerDismissListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                KeyboardHelper.hideKeyboard(parent)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.spMfCategory.onItemSelectedListener = mfSpinnerDismissListener
        binding.spMfSubCategory.onItemSelectedListener = mfSpinnerDismissListener
        binding.spMfSavingsType.onItemSelectedListener = mfSpinnerDismissListener
        binding.spMfPlatform.onItemSelectedListener = mfSpinnerDismissListener

        val allInputs = arrayOf<EditText>(
            binding.etMfAmount,
            binding.etMfNav,
            binding.etMfUnits,
            binding.etMfDate,
            binding.etMfFolio
        )
        for (et in allInputs) {
            et.setOnClickListener { view -> imm?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT) }
            et.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus && imm != null) view.post { imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT) }
            }
            KeyboardHelper.setupDoneAction(et)
        }
        installTouchToDismissKeyboard(root, imm, *allInputs)

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        binding.etMfDate.setText(sdf.format(Date()))
        DateTimeHelper.setupPastDatePicker(binding.etMfDate)

        val args = arguments
        var isLocked = false
        var lockedSchemeName = ""
        var lockedSubCategory = ""
        var lockedSavingsType = ""
        var lockedCategory = ""
        var lockedPlatform = ""
        var lockedSchemeCode = ""
        var lockedSchemeId = ""
        var lockedNav = 0.0

        if (args != null && args.containsKey(ARG_LOCKED_SCHEME_NAME)) {
            val nameArg = args.getString(ARG_LOCKED_SCHEME_NAME, "").trim()
            if (nameArg.isNotEmpty()) {
                isLocked = true
                lockedSchemeName = nameArg
                lockedSubCategory = args.getString(ARG_LOCKED_SUB_CATEGORY, "")
                lockedSavingsType = args.getString(ARG_LOCKED_SAVINGS_TYPE, "")
                lockedCategory = args.getString(ARG_LOCKED_CATEGORY, "")
                lockedPlatform = args.getString(ARG_LOCKED_PLATFORM, "")
                lockedSchemeCode = args.getString(ARG_LOCKED_SCHEME_CODE, "")
                lockedSchemeId = args.getString(ARG_LOCKED_SCHEME_ID, "")
                lockedNav = args.getDouble(ARG_LOCKED_NAV, 0.0)
            }
        }

        val db = FinanceRepository.getInstance(requireContext()).database
        val schemeMap = LinkedHashMap<String, SchemeItem>()

        db?.holdings?.forEach { h ->
            val sName = h.schemeName?.trim().orEmpty()
            if (sName.isNotEmpty()) {
                val item = schemeMap.getOrPut(sName) {
                    SchemeItem().apply {
                        schemeName = sName
                        schemeCode = h.schemeCode?.trim().orEmpty()
                        schemeId = h.schemeId?.trim().orEmpty()
                        fundCategory = h.category ?: "Equity"
                        fundSubCategory = h.subCategory ?: "Small Cap"
                        platform = h.source ?: "Groww"
                        savingsType = h.savingsType ?: "Mutual Fund"
                        lastNav = h.nav
                    }
                }
                if (item.lastNav <= 0 && h.nav > 0) item.lastNav = h.nav
                item.totalUnits += h.units
                item.totalValue += h.currentValue
            }
        }

        db?.mutualFundTransactions?.forEach { tx ->
            val name = tx.schemeName?.trim().orEmpty()
            if (name.isNotEmpty()) {
                var item = schemeMap[name]
                if (item == null) {
                    item = schemeMap.values.firstOrNull { si ->
                        si.schemeName.equals(name, ignoreCase = true) ||
                            (si.schemeCode.isNotEmpty() && !tx.schemeCode.isNullOrBlank() && si.schemeCode == tx.schemeCode.trim()) ||
                            (si.schemeId.isNotEmpty() && !tx.schemeId.isNullOrBlank() && si.schemeId.equals(tx.schemeId.trim(), ignoreCase = true))
                    }
                }
                if (item == null) {
                    item = SchemeItem().apply {
                        schemeName = name
                        schemeCode = tx.schemeCode?.trim().orEmpty()
                        schemeId = tx.schemeId?.trim().orEmpty()
                        fundCategory = tx.fundCategory ?: "Equity"
                        fundSubCategory = tx.fundSubCategory ?: "Small Cap"
                        platform = tx.platform ?: "Groww"
                        savingsType = tx.subCategory ?: "Mutual Fund"
                        defaultFolio = tx.folioNumber?.trim().orEmpty()
                        lastNav = tx.nav
                    }
                    schemeMap[name] = item
                } else {
                    if (item.schemeCode.isEmpty() && !tx.schemeCode.isNullOrBlank()) {
                        item.schemeCode = tx.schemeCode.trim()
                    }
                    if (item.defaultFolio.isEmpty() && !tx.folioNumber.isNullOrBlank()) {
                        item.defaultFolio = tx.folioNumber.trim()
                    }
                }
                val fol = tx.folioNumber?.trim().orEmpty()
                if (fol.isNotEmpty() && !item.folios.contains(fol)) {
                    item.folios.add(fol)
                }
            }
        }

        val schemeList = ArrayList(schemeMap.values)
        if (schemeList.isEmpty()) {
            schemeList.add(SchemeItem().apply {
                schemeName = "BANDHAN SMALL CAP FUND"
                schemeCode = "147946"
                schemeId = "INF194KB1AL4"
            })
            schemeList.add(SchemeItem().apply {
                schemeName = "ICICI PRUDENTIAL LIQUID FUND"
                schemeCode = "120197"
                schemeId = "INF109K012F1"
            })
        }

        if (isLocked) {
            val existing = schemeList.firstOrNull { it.schemeName.equals(lockedSchemeName, ignoreCase = true) }
            if (existing != null) {
                if (lockedNav > 0 && existing.lastNav <= 0) existing.lastNav = lockedNav
                if (lockedSchemeCode.isNotEmpty() && existing.schemeCode.isEmpty()) existing.schemeCode = lockedSchemeCode
                if (lockedSchemeId.isNotEmpty() && existing.schemeId.isEmpty()) existing.schemeId = lockedSchemeId
            } else {
                schemeList.add(0, SchemeItem().apply {
                    schemeName = lockedSchemeName
                    schemeCode = lockedSchemeCode
                    schemeId = lockedSchemeId
                    fundCategory = lockedCategory.ifEmpty { "Equity" }
                    fundSubCategory = lockedSubCategory.ifEmpty { "Small Cap" }
                    platform = lockedPlatform.ifEmpty { "Groww" }
                    savingsType = lockedSavingsType.ifEmpty { "Mutual Fund" }
                    lastNav = lockedNav
                })
            }
        }

        fun makeSpinnerAdapter(items: List<String>) =
            ArrayAdapter(requireContext(), R.layout.item_spinner_selected, items).apply {
                setDropDownViewResource(R.layout.item_spinner_dropdown)
            }

        val fundAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_selected, schemeList).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }
        binding.spMfFund.adapter = fundAdapter

        val savingsTypes = mutableListOf(
            "Mutual Fund",
            "Credit Mutual Fund",
            "Family Mutual Fund",
            "Emergency Mutual Fund",
            "Kuvera Surplus(Family)",
            "Brother Mutual Fund"
        )
        val effectiveSavingsType = lockedSavingsType.trim().ifEmpty { lockedSubCategory.trim().ifEmpty { "Mutual Fund" } }
        if (isLocked && !savingsTypes.contains(effectiveSavingsType)) savingsTypes.add(effectiveSavingsType)
        binding.spMfSavingsType.adapter = makeSpinnerAdapter(savingsTypes)

        val platforms = mutableListOf("Groww", "Kuvera", "Coin")
        if (isLocked && lockedPlatform.trim().isNotEmpty() && !platforms.contains(lockedPlatform.trim())) {
            platforms.add(lockedPlatform.trim())
        }
        binding.spMfPlatform.adapter = makeSpinnerAdapter(platforms)

        val fundCategories = mutableListOf("Equity", "Debt", "Commodities")
        if (isLocked && lockedCategory.trim().isNotEmpty() && !fundCategories.contains(lockedCategory.trim())) {
            fundCategories.add(lockedCategory.trim())
        }
        binding.spMfCategory.adapter = makeSpinnerAdapter(fundCategories)

        val fundSubCategories = mutableListOf(
            "Silver", "Gold", "Liquid", "Flexi Cap", "Mid Cap",
            "Small Cap", "International", "Short Duration", "Index", "Value"
        )
        if (isLocked && lockedSubCategory.trim().isNotEmpty() && !fundSubCategories.contains(lockedSubCategory.trim())) {
            fundSubCategories.add(lockedSubCategory.trim())
        }
        binding.spMfSubCategory.adapter = makeSpinnerAdapter(fundSubCategories)

        fun getFolioSuggestions(scheme: SchemeItem?): List<String> {
            val out = mutableListOf<String>()
            if (scheme != null) {
                val def = scheme.defaultFolio.trim()
                if (def.isNotEmpty() && !out.contains(def)) out.add(def)
                for (f in scheme.folios) {
                    val trimmed = f.trim()
                    if (trimmed.isNotEmpty() && !out.contains(trimmed)) out.add(trimmed)
                }
            }
            return out
        }

        KeyboardHelper.setupAutoComplete(binding.etMfFolio)
        binding.etMfFolio.setOnClickListener { binding.etMfFolio.showDropDown() }
        binding.etMfFolio.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) binding.etMfFolio.showDropDown() }

        binding.btnMfFolioDropdown.setOnClickListener {
            val idx = binding.spMfFund.selectedItemPosition
            val currentScheme = schemeList.getOrNull(idx)
            val suggestions = getFolioSuggestions(currentScheme)
            if (suggestions.isEmpty()) {
                FinMngrToast.show(context, "No previously used folios for this scheme. Please type your folio number.", Toast.LENGTH_SHORT)
                return@setOnClickListener
            }

            val folioBinding = DialogSelectFolioBinding.inflate(LayoutInflater.from(requireContext()))
            folioBinding.tvFolioDialogScheme.text = currentScheme?.schemeName ?: "Selected Scheme"

            val alert = AlertDialog.Builder(requireContext()).setView(folioBinding.root).create()
            alert.window?.setBackgroundDrawableResource(android.R.color.transparent)
            KeyboardHelper.setupOutsideTouchDismiss(alert)
            KeyboardHelper.setupAutoDismissKeyboard(folioBinding.root)
            KeyboardHelper.setupScrollToDismissKeyboard(folioBinding.root)

            folioBinding.btnFolioDialogCancel.setOnClickListener {
                KeyboardHelper.hideKeyboard(alert)
                alert.dismiss()
            }

            for (folio in suggestions) {
                val itemBinding = ItemFolioSuggestionBinding.inflate(inflater, folioBinding.layoutFolioItems, false)
                itemBinding.tvFolioValue.text = folio
                itemBinding.root.setOnClickListener {
                    binding.etMfFolio.setText(folio)
                    binding.etMfFolio.setSelection(binding.etMfFolio.text.length)
                    KeyboardHelper.hideKeyboard(binding.etMfFolio)
                    binding.etMfFolio.clearFocus()
                    alert.dismiss()
                }
                folioBinding.layoutFolioItems.addView(itemBinding.root)
            }
            alert.show()
        }

        val lockedMode = isLocked
        binding.spMfFund.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = schemeList.getOrNull(position) ?: return
                val isSchemeChanged = lastSelectedSchemePosition != -1 && lastSelectedSchemePosition != position
                lastSelectedSchemePosition = position

                val suggestions = getFolioSuggestions(selected)
                binding.etMfFolio.setAdapter(ArrayAdapter(requireContext(), R.layout.item_autocomplete_dropdown, suggestions))
                binding.tvMfFolioHint.text = if (suggestions.isNotEmpty()) {
                    "${suggestions.size} saved folio${if (suggestions.size > 1) "s" else ""} for this scheme"
                } else {
                    "No previous folio for this scheme (Type new)"
                }

                if (lockedMode) {
                    if (binding.etMfFolio.text.toString().trim().isEmpty()) {
                        val f = selected.folios.firstOrNull() ?: selected.defaultFolio
                        if (f.isNotEmpty()) binding.etMfFolio.setText(f)
                    }
                    if (binding.etMfNav.text.toString().trim().isEmpty() && selected.lastNav > 0) {
                        binding.etMfNav.setText(String.format(Locale.US, "%.3f", selected.lastNav))
                    }
                    return
                }

                if (isSchemeChanged) {
                    binding.etMfAmount.setText("")
                    binding.etMfUnits.setText("")
                    binding.rbMfBuy.isChecked = true
                    binding.tvMfAmountLabel.text = "Invested Amount (₹)"
                    binding.etMfAmount.hint = "e.g. 5000.00"
                    binding.etMfUnits.hint = "e.g. 89.605"
                    binding.etMfNav.setText(if (selected.lastNav > 0) String.format(Locale.US, "%.3f", selected.lastNav) else "")
                    binding.etMfFolio.setText(selected.folios.firstOrNull() ?: selected.defaultFolio)
                    FinMngrToast.show(context, "Form reset for ${selected.schemeName}", Toast.LENGTH_SHORT)
                } else {
                    if (selected.lastNav > 0 && binding.etMfNav.text.toString().trim().isEmpty()) {
                        binding.etMfNav.setText(String.format(Locale.US, "%.3f", selected.lastNav))
                    }
                    if (binding.etMfFolio.text.toString().trim().isEmpty()) {
                        val f = selected.folios.firstOrNull() ?: selected.defaultFolio
                        if (f.isNotEmpty()) binding.etMfFolio.setText(f)
                    }
                }

                selectMatching(binding.spMfSavingsType, savingsTypes, selected.savingsType)
                selectMatching(binding.spMfPlatform, platforms, selected.platform)
                selectMatching(binding.spMfCategory, fundCategories, selected.fundCategory)
                selectMatching(binding.spMfSubCategory, fundSubCategories, selected.fundSubCategory)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        if (isLocked) {
            val fundPos = schemeList.indexOfFirst { it.schemeName.equals(lockedSchemeName, ignoreCase = true) }
            if (fundPos >= 0) {
                binding.spMfFund.setSelection(fundPos)
                lastSelectedSchemePosition = fundPos
            }
            lockSpinner(binding.spMfFund)

            selectMatching(binding.spMfSavingsType, savingsTypes, effectiveSavingsType)
            lockSpinner(binding.spMfSavingsType)

            if (lockedSubCategory.trim().isNotEmpty()) {
                selectMatching(binding.spMfSubCategory, fundSubCategories, lockedSubCategory.trim())
                lockSpinner(binding.spMfSubCategory)
            }
            if (lockedCategory.trim().isNotEmpty()) {
                selectMatching(binding.spMfCategory, fundCategories, lockedCategory.trim())
                lockSpinner(binding.spMfCategory)
            }
            if (lockedPlatform.trim().isNotEmpty()) {
                selectMatching(binding.spMfPlatform, platforms, lockedPlatform.trim())
                lockSpinner(binding.spMfPlatform)
            }
            if (lockedNav > 0) {
                binding.etMfNav.setText(String.format(Locale.US, "%.3f", lockedNav))
            }
            binding.tvMfLockHint.visibility = View.VISIBLE
            binding.tvMfLockHint.text = "🔒 Auto-selected Fund: $lockedSchemeName • Sub-Category: $effectiveSavingsType (Cannot be changed)"
        }

        if (binding.spMfFund.isEnabled) SearchablePickerHelper.attachSpinner(binding.spMfFund, "Select Mutual Fund Scheme")
        if (binding.spMfSavingsType.isEnabled) SearchablePickerHelper.attachSpinner(binding.spMfSavingsType, "Select Savings Type")
        if (binding.spMfPlatform.isEnabled) SearchablePickerHelper.attachSpinner(binding.spMfPlatform, "Select Platform")
        if (binding.spMfCategory.isEnabled) SearchablePickerHelper.attachSpinner(binding.spMfCategory, "Select Fund Category")
        if (binding.spMfSubCategory.isEnabled) SearchablePickerHelper.attachSpinner(binding.spMfSubCategory, "Select Fund Sub-Category")

        binding.rgMfType.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbMfRedeem) {
                binding.tvMfAmountLabel.text = "Amount (₹) [Not required for Redeem]"
                binding.etMfAmount.hint = "Not required for Redeem"
                binding.etMfUnits.hint = "Units (Auto negative)"
            } else {
                binding.tvMfAmountLabel.text = "Invested Amount (₹)"
                binding.etMfAmount.hint = "e.g. 5000.00"
                binding.etMfUnits.hint = "e.g. 89.605"
            }
        }

        val finalLockedSchemeName = lockedSchemeName
        val finalLockedSchemeCode = lockedSchemeCode
        val finalLockedSchemeId = lockedSchemeId

        binding.btnSubmitMfTransaction.setOnClickListener { btn ->
            val isBuy = binding.rbMfBuy.isChecked
            val amtStr = binding.etMfAmount.text.toString().trim()
            val navStr = binding.etMfNav.text.toString().trim()
            val unitsStr = binding.etMfUnits.text.toString().trim()
            val folioStr = binding.etMfFolio.text.toString().trim()

            binding.etMfAmount.error = null
            binding.etMfNav.error = null
            binding.etMfUnits.error = null

            var amount = 0.0
            if (isBuy) {
                val parsedAmt = amtStr.toDoubleOrNull()
                if (amtStr.isEmpty() || parsedAmt == null) {
                    val msg = if (amtStr.isEmpty()) "Please enter an amount for Buy transaction" else "Invalid amount"
                    binding.etMfAmount.error = msg
                    binding.etMfAmount.requestFocus()
                    FinMngrToast.show(context, msg, Toast.LENGTH_SHORT)
                    HapticHelper.reject(binding.etMfAmount)
                    return@setOnClickListener
                }
                amount = parsedAmt
            } else if (amtStr.isNotEmpty()) {
                amount = amtStr.toDoubleOrNull() ?: 0.0
            }

            val nav = navStr.toDoubleOrNull()
            if (navStr.isEmpty() || nav == null) {
                val msg = if (navStr.isEmpty()) "Please enter NAV" else "Invalid NAV"
                binding.etMfNav.error = msg
                binding.etMfNav.requestFocus()
                FinMngrToast.show(context, msg, Toast.LENGTH_SHORT)
                HapticHelper.reject(binding.etMfNav)
                return@setOnClickListener
            }

            var units = unitsStr.toDoubleOrNull()
            if (unitsStr.isEmpty() || units == null) {
                val msg = if (unitsStr.isEmpty()) "Please enter Units" else "Invalid Units"
                binding.etMfUnits.error = msg
                binding.etMfUnits.requestFocus()
                FinMngrToast.show(context, msg, Toast.LENGTH_SHORT)
                HapticHelper.reject(binding.etMfUnits)
                return@setOnClickListener
            }

            if (!isBuy) {
                units = -kotlin.math.abs(units)
                if (amount > 0) amount = -amount
            } else {
                units = kotlin.math.abs(units)
                amount = kotlin.math.abs(amount)
            }

            val selectedItem = schemeList.getOrNull(binding.spMfFund.selectedItemPosition)
            if (selectedItem == null && finalLockedSchemeName.isEmpty()) {
                FinMngrToast.showError(context, "Mutual Fund scheme is mandatory. Please select a fund scheme.")
                HapticHelper.reject(binding.spMfFund)
                return@setOnClickListener
            }

            HapticHelper.confirm(btn)
            val mfTx = MutualFundTransaction().apply {
                date = binding.etMfDate.text.toString().trim()
                this.amount = amount
                actualInvested = amount
                this.nav = nav
                currentNav = nav
                this.units = units
                investedRedeemedAmount = ""
                folioNumber = folioStr
                platform = binding.spMfPlatform.selectedItem?.toString() ?: "Groww"
                subCategory = binding.spMfSavingsType.selectedItem?.toString() ?: "Mutual Fund"
                if (selectedItem != null) {
                    schemeName = selectedItem.schemeName
                    schemeId = selectedItem.schemeId.ifEmpty { finalLockedSchemeId }
                    schemeCode = selectedItem.schemeCode.ifEmpty { finalLockedSchemeCode }
                    fundCategory = binding.spMfCategory.selectedItem?.toString() ?: selectedItem.fundCategory
                    fundSubCategory = binding.spMfSubCategory.selectedItem?.toString() ?: selectedItem.fundSubCategory
                } else {
                    schemeName = finalLockedSchemeName.ifEmpty { binding.spMfFund.selectedItem?.toString() ?: "Mutual Fund" }
                    schemeCode = finalLockedSchemeCode
                    schemeId = finalLockedSchemeId
                    fundCategory = binding.spMfCategory.selectedItem?.toString() ?: "Equity"
                    fundSubCategory = binding.spMfSubCategory.selectedItem?.toString() ?: "Small Cap"
                }
            }

            binding.btnSubmitMfTransaction.isEnabled = false
            binding.btnSubmitMfTransaction.text = "Saving locally..."

            FinanceRepository.getInstance(requireContext()).addMutualFundTransaction(mfTx, object : FinanceRepository.DataCallback {
                override fun onLoaded(updatedDb: FinanceDatabase?) {
                    if (isAdded) {
                        FinMngrToast.show(context, "Saved locally — Tap Sync to push to Sheet", Toast.LENGTH_LONG)
                        listener?.onMfTransactionAdded()
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded) {
                        binding.btnSubmitMfTransaction.isEnabled = true
                        binding.btnSubmitMfTransaction.text = "Record MF Transaction"
                        FinMngrToast.show(context, error ?: "Failed to save MF transaction", Toast.LENGTH_LONG)
                    }
                }
            })
        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun selectMatching(spinner: android.widget.Spinner, options: List<String>, target: String?) {
        if (target == null) return
        val idx = options.indexOfFirst { it.equals(target, ignoreCase = true) }
        if (idx >= 0) spinner.setSelection(idx)
    }

    private fun lockSpinner(spinner: android.widget.Spinner) {
        spinner.isEnabled = false
        spinner.setOnTouchListener { _, _ -> true }
    }

    private fun installTouchToDismissKeyboard(view: View?, imm: InputMethodManager?, vararg inputs: EditText) {
        if (view == null) return
        val isInput = inputs.any { it === view } || view is EditText
        if (!isInput) {
            view.setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    dialog?.currentFocus?.let { focus ->
                        imm?.hideSoftInputFromWindow(focus.windowToken, 0)
                        focus.clearFocus()
                    }
                }
                false
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                installTouchToDismissKeyboard(view.getChildAt(i), imm, *inputs)
            }
        }
    }

    companion object {
        const val ARG_LOCKED_SCHEME_NAME = "arg_locked_scheme_name"
        const val ARG_LOCKED_SUB_CATEGORY = "arg_locked_sub_category"
        const val ARG_LOCKED_SAVINGS_TYPE = "arg_locked_savings_type"
        const val ARG_LOCKED_CATEGORY = "arg_locked_category"
        const val ARG_LOCKED_PLATFORM = "arg_locked_platform"
        const val ARG_LOCKED_SCHEME_CODE = "arg_locked_scheme_code"
        const val ARG_LOCKED_SCHEME_ID = "arg_locked_scheme_id"
        const val ARG_LOCKED_NAV = "arg_locked_nav"

        @JvmStatic
        fun newInstanceForHolding(holding: Holding?): AddMutualFundTransactionBottomSheet {
            val sheet = AddMutualFundTransactionBottomSheet()
            sheet.arguments = Bundle().apply {
                if (holding != null) {
                    holding.schemeName?.let { putString(ARG_LOCKED_SCHEME_NAME, it) }
                    holding.subCategory?.let { putString(ARG_LOCKED_SUB_CATEGORY, it) }
                    holding.savingsType?.let { putString(ARG_LOCKED_SAVINGS_TYPE, it) }
                    holding.category?.let { putString(ARG_LOCKED_CATEGORY, it) }
                    holding.source?.let { putString(ARG_LOCKED_PLATFORM, it) }
                    holding.schemeCode?.let { putString(ARG_LOCKED_SCHEME_CODE, it) }
                    holding.schemeId?.let { putString(ARG_LOCKED_SCHEME_ID, it) }
                    putDouble(ARG_LOCKED_NAV, holding.nav)
                }
            }
            return sheet
        }

        @JvmStatic
        fun newInstanceForFund(schemeName: String?, subCategory: String?): AddMutualFundTransactionBottomSheet {
            val sheet = AddMutualFundTransactionBottomSheet()
            sheet.arguments = Bundle().apply {
                if (schemeName != null) putString(ARG_LOCKED_SCHEME_NAME, schemeName)
                if (subCategory != null) {
                    putString(ARG_LOCKED_SUB_CATEGORY, subCategory)
                    putString(ARG_LOCKED_SAVINGS_TYPE, subCategory)
                }
            }
            return sheet
        }
    }
}
