package com.samiy.financemanager.ui.dialog

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.databinding.DialogAddTransactionBinding
import com.samiy.financemanager.databinding.DialogSelectSubcategoryBinding
import com.samiy.financemanager.databinding.ItemFolioSuggestionBinding
import com.samiy.financemanager.databinding.ItemSpinnerAccountDropdownBinding
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class AddTransactionBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnTransactionAddedListener {
        fun onTransactionAdded()
    }

    class SourceItem private constructor(
        @JvmField val name: String,
        @JvmField val balance: Double,
        @JvmField val isLoan: Boolean,
        @JvmField var dueAmount: Double,
        @JvmField var paymentBalance: Double,
        @JvmField var isCreditCard: Boolean
    ) {
        constructor(name: String, balance: Double, isLoan: Boolean) :
            this(name, balance, isLoan, 0.0, 0.0, false)

        constructor(name: String, balance: Double, isLoan: Boolean, dueAmount: Double, paymentBalance: Double) :
            this(name, balance, isLoan, dueAmount, paymentBalance, true)

        fun getFormattedBalance(context: Context? = null): String {
            if (context != null && ThemeManager.isPrivacyMode(context)) {
                return if (isCreditCard) "Due: ₹ ••• • Pay: ₹ •••" else "₹ •••"
            }
            val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
            return if (isCreditCard) {
                val dueStr = nf.format(dueAmount).replace("INR", "₹").replace(".00", "")
                val payStr = nf.format(paymentBalance).replace("INR", "₹").replace(".00", "")
                "Due: $dueStr • Pay: $payStr"
            } else {
                nf.format(balance).replace("INR", "₹").replace(".00", "")
            }
        }

        override fun toString(): String = "$name (${getFormattedBalance()})"
    }

    class SourceSpinnerAdapter(context: Context, items: List<SourceItem>) :
        ArrayAdapter<SourceItem>(context, 0, items) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_spinner_selected, parent, false)
            val tv = view.findViewById<TextView>(android.R.id.text1)
            val item = getItem(position)
            if (item != null && tv != null) {
                tv.text = "${item.name}  •  ${item.getFormattedBalance(context)}"
            }
            return view
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
            val rowBinding = if (convertView == null) {
                ItemSpinnerAccountDropdownBinding.inflate(LayoutInflater.from(context), parent, false)
            } else {
                ItemSpinnerAccountDropdownBinding.bind(convertView)
            }
            val item = getItem(position)
            if (item != null) {
                rowBinding.tvSourceName.text = item.name
                rowBinding.tvSourceBalance.text = item.getFormattedBalance(context)
                val colorRes = when {
                    item.isCreditCard -> R.color.amber_gold
                    item.isLoan -> if (item.balance > 0) R.color.red_rose else R.color.text_secondary
                    item.balance < 0 -> R.color.red_rose
                    item.balance == 0.0 -> R.color.text_secondary
                    else -> R.color.green_mint
                }
                rowBinding.tvSourceBalance.setTextColor(ContextCompat.getColor(context, colorRes))
            }
            return rowBinding.root
        }
    }

    private var _binding: DialogAddTransactionBinding? = null
    private val binding get() = _binding!!
    private var listener: OnTransactionAddedListener? = null

    fun setListener(listener: OnTransactionAddedListener?) {
        this.listener = listener
    }

    fun setOnTransactionAddedListener(listener: OnTransactionAddedListener?) {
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

        _binding = DialogAddTransactionBinding.inflate(inflater, container, false)
        val root = binding.root

        var wasPreviouslyCredit = false

        fun updateOffsetCheckboxState() {
            val selectedCard = SearchablePickerHelper.extractKey(binding.spCreditCardSelector.selectedItem)
            val hasCardTagged = selectedCard.isNotEmpty() &&
                !selectedCard.startsWith("None") &&
                !selectedCard.equals("No cards available", ignoreCase = true)

            binding.layoutOffsetUnbilledContainer.visibility = if (hasCardTagged) View.VISIBLE else View.GONE
            if (!hasCardTagged) return

            val currentType = when {
                binding.rbIncome.isChecked -> "Income"
                binding.rbDoNotConsider.isChecked -> "Do not Consider"
                else -> "Expense"
            }

            val dVal = binding.etDebit.text.toString().trim().toDoubleOrNull() ?: 0.0
            val cVal = binding.etCredit.text.toString().trim().toDoubleOrNull() ?: 0.0
            val calculatedNet = when (currentType) {
                "Expense" -> -dVal
                "Income" -> cVal
                else -> cVal - dVal
            }

            if (calculatedNet > 0) {
                binding.cbOffsetUnbilled.isEnabled = true
                if (!wasPreviouslyCredit) {
                    binding.cbOffsetUnbilled.isChecked = false
                    wasPreviouslyCredit = true
                }
                binding.tvOffsetUnbilledDescription.text = if (binding.cbOffsetUnbilled.isChecked) {
                    "Checked: Credit will offset $selectedCard's unbilled balance."
                } else {
                    "Unchecked: Credit will pay/reduce $selectedCard's billed amount."
                }
            } else {
                wasPreviouslyCredit = false
                binding.cbOffsetUnbilled.isChecked = true
                binding.cbOffsetUnbilled.isEnabled = false
                binding.tvOffsetUnbilledDescription.text = "Net debit will affect the unbilled balance of $selectedCard."
            }
        }

        binding.cbOffsetUnbilled.setOnCheckedChangeListener { buttonView, isChecked ->
            if (!buttonView.isEnabled) return@setOnCheckedChangeListener
            val cardKey = SearchablePickerHelper.extractKey(binding.spCreditCardSelector.selectedItem)
            val cardName = cardKey.ifEmpty { "the card" }
            binding.tvOffsetUnbilledDescription.text = if (isChecked) {
                "Checked: Credit will offset $cardName's unbilled balance."
            } else {
                "Unchecked: Credit will pay/reduce $cardName's billed amount."
            }
        }

        val amountOffsetWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateOffsetCheckboxState()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        binding.etDebit.addTextChangedListener(amountOffsetWatcher)
        binding.etCredit.addTextChangedListener(amountOffsetWatcher)
        updateOffsetCheckboxState()

        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val hideFocusKeyboard = {
            dialog?.currentFocus?.let { focus ->
                imm?.hideSoftInputFromWindow(focus.windowToken, 0)
                focus.clearFocus()
            }
        }

        val allInputs = arrayOf<EditText>(
            binding.etDebit,
            binding.etCredit,
            binding.etDate,
            binding.actvSubCategory
        )
        for (et in allInputs) {
            et.setOnClickListener { view -> imm?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT) }
            et.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus && imm != null) view.post { imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT) }
            }
        }
        KeyboardHelper.setupDoneAction(*allInputs)
        installTouchToDismissKeyboard(root, imm, *allInputs)

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        binding.etDate.setText(sdf.format(Date()))
        DateTimeHelper.setupDatePicker(binding.etDate)

        val db = FinanceRepository.getInstance(requireContext()).database
        val subCatList = db?.allSubCategories?.toMutableList() ?: mutableListOf()
        db?.transactions?.forEach { t ->
            val sc = t.subCategory?.trim().orEmpty()
            if (sc.isNotEmpty() && !subCatList.contains(sc)) subCatList.add(sc)
        }
        if (subCatList.isEmpty()) {
            subCatList.addAll(listOf("Mutual Fund", "Credit Mutual Fund", "Food", "Electricity", "Shopping"))
        }
        subCatList.sort()

        binding.actvSubCategory.setAdapter(ArrayAdapter(requireContext(), R.layout.item_autocomplete_dropdown, subCatList))
        if (subCatList.isNotEmpty()) binding.actvSubCategory.setText(subCatList[0])

        KeyboardHelper.setupAutoComplete(binding.actvSubCategory, binding.btnSubCategoryDropdown, subCatList) { _, _, _, _ ->
            binding.actvSubCategory.error = null
        }

        binding.actvSubCategory.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
                if (q.isEmpty()) {
                    binding.actvSubCategory.error = null
                    return
                }
                val hasMatch = subCatList.any { it.lowercase(Locale.ROOT).contains(q) }
                if (!hasMatch) {
                    val smart = FinanceCoreMath.suggestSubCategory(q, subCatList, emptyMap())
                    binding.actvSubCategory.error = if (smart != null) {
                        "Smart match: $smart (tap search icon)"
                    } else {
                        "No matching option found"
                    }
                } else {
                    binding.actvSubCategory.error = null
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnSearchSubCategory.setOnClickListener {
            hideFocusKeyboard()
            val subCatBinding = DialogSelectSubcategoryBinding.inflate(LayoutInflater.from(requireContext()))
            val alert = AlertDialog.Builder(requireContext()).setView(subCatBinding.root).create()
            alert.window?.setBackgroundDrawableResource(android.R.color.transparent)

            KeyboardHelper.setupOutsideTouchDismiss(alert)
            KeyboardHelper.setupAutoDismissKeyboard(subCatBinding.root)
            KeyboardHelper.setupScrollToDismissKeyboard(subCatBinding.root)
            KeyboardHelper.setupDoneAction(subCatBinding.etSearchSubCategoryQuery)

            subCatBinding.btnClearSearchSubCategory.setOnClickListener {
                subCatBinding.etSearchSubCategoryQuery.setText("")
                KeyboardHelper.hideKeyboard(subCatBinding.etSearchSubCategoryQuery)
            }
            subCatBinding.btnSubCategoryDialogCancel.setOnClickListener {
                KeyboardHelper.hideKeyboard(subCatBinding.etSearchSubCategoryQuery)
                alert.dismiss()
            }

            fun addSuggestionItem(label: String, selectedValue: String) {
                val itemBinding = ItemFolioSuggestionBinding.inflate(LayoutInflater.from(requireContext()), subCatBinding.layoutSubCategoryItems, false)
                itemBinding.tvFolioValue.text = label
                itemBinding.root.setOnClickListener {
                    binding.actvSubCategory.setText(selectedValue)
                    binding.actvSubCategory.error = null
                    KeyboardHelper.hideKeyboard(subCatBinding.etSearchSubCategoryQuery)
                    KeyboardHelper.hideKeyboard(binding.actvSubCategory)
                    binding.actvSubCategory.clearFocus()
                    alert.dismiss()
                }
                subCatBinding.layoutSubCategoryItems.addView(itemBinding.root)
            }

            fun renderList(query: String?) {
                subCatBinding.layoutSubCategoryItems.removeAllViews()
                val q = query?.trim()?.lowercase(Locale.ROOT).orEmpty()
                var matchedCount = 0
                for (cat in subCatList) {
                    if (q.isEmpty() || cat.lowercase(Locale.ROOT).contains(q)) {
                        matchedCount++
                        addSuggestionItem(cat, cat)
                    }
                }
                if (matchedCount == 0) {
                    val smart = FinanceCoreMath.suggestSubCategory(q, subCatList, emptyMap())
                    if (smart != null) {
                        addSuggestionItem("$smart  (Smart match)", smart)
                    } else {
                        val tvEmpty = TextView(context).apply {
                            text = "⚠️ No matching sub-categories found. Please choose an existing option."
                            setTextColor(ContextCompat.getColor(requireContext(), R.color.red_rose))
                            textSize = 12f
                            setPadding(0, 24, 0, 24)
                        }
                        subCatBinding.layoutSubCategoryItems.addView(tvEmpty)
                    }
                }
                subCatBinding.scrollSubCategories.post {
                    val maxAllowed = (requireContext().resources.displayMetrics.heightPixels * 0.45).toInt()
                    val lp = subCatBinding.scrollSubCategories.layoutParams
                    lp.height = if (subCatBinding.layoutSubCategoryItems.height > maxAllowed) {
                        maxAllowed
                    } else {
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    }
                    subCatBinding.scrollSubCategories.layoutParams = lp
                }
            }

            renderList("")
            subCatBinding.etSearchSubCategoryQuery.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    subCatBinding.btnClearSearchSubCategory.visibility = if (!s.isNullOrEmpty()) View.VISIBLE else View.GONE
                    renderList(s?.toString())
                }
                override fun afterTextChanged(s: Editable?) {}
            })
            alert.show()
        }

        val ccDue = db?.creditCardDueAmount ?: 0.0
        val ccPay = db?.creditCardPaymentBalance ?: 0.0
        val loanList = mutableListOf<SourceItem>()
        val accountList = mutableListOf<SourceItem>()

        db?.loans?.forEach { l ->
            val name = l?.name?.trim().orEmpty()
            if (name.isNotEmpty()) {
                if ("CREDIT CARD".equals(name, ignoreCase = true)) {
                    loanList.add(SourceItem(l.name, l.outstanding, true, ccDue, ccPay))
                } else {
                    loanList.add(SourceItem(l.name, l.outstanding, true))
                }
            }
        }
        db?.accounts?.forEach { a ->
            val name = a?.name?.trim().orEmpty()
            if (name.isNotEmpty()) accountList.add(SourceItem(a.name, a.currentBalance, false))
        }
        if (loanList.isEmpty()) {
            loanList.add(SourceItem("SLICE CREDIT", 0.0, true))
            loanList.add(SourceItem("SBI CREDIT", 0.0, true))
            loanList.add(SourceItem("CREDIT CARD", 0.0, true, 0.0, 0.0))
        }
        if (accountList.isEmpty()) {
            accountList.add(SourceItem("PNB", 0.0, false))
            accountList.add(SourceItem("HDFC SAVINGS", 0.0, false))
            accountList.add(SourceItem("Slice", 0.0, false))
        }

        val creditCardOptions = mutableListOf(SearchablePickerHelper.OptionItem("", "None (Optional)"))
        db?.creditCards?.forEach { cc ->
            val cname = cc?.cardName?.trim().orEmpty()
            if (cname.isNotEmpty()) {
                creditCardOptions.add(
                    SearchablePickerHelper.OptionItem(
                        cname,
                        SearchablePickerHelper.formatCreditCardLabel(cname, cc.billedAmount, cc.unbilledAmount)
                    )
                )
            }
        }
        val ccAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_selected, creditCardOptions).apply {
            setDropDownViewResource(R.layout.item_spinner_dropdown)
        }
        binding.spCreditCardSelector.adapter = ccAdapter

        binding.btnAddCreditCardInline.setOnClickListener {
            hideFocusKeyboard()
            val addCardSheet = AddCreditCardBottomSheet.newInstance()
            addCardSheet.setOnCreditCardAddedListener { newCard ->
                val newName = newCard?.cardName?.trim().orEmpty()
                if (newName.isNotEmpty()) {
                    var pos = creditCardOptions.indexOfFirst { it.key.equals(newName, ignoreCase = true) }
                    if (pos < 0) {
                        creditCardOptions.add(
                            SearchablePickerHelper.OptionItem(
                                newName,
                                SearchablePickerHelper.formatCreditCardLabel(newName, newCard!!.billedAmount, newCard.unbilledAmount)
                            )
                        )
                        ccAdapter.notifyDataSetChanged()
                        pos = creditCardOptions.size - 1
                    }
                    binding.spCreditCardSelector.setSelection(pos)
                    updateOffsetCheckboxState()
                }
            }
            addCardSheet.show(childFragmentManager, "add_card_inline")
        }

        fun updateCreditCardVisibility() {
            val isLoan = binding.rbTagLoan.isChecked
            val selectedObj = binding.spSourceSelector.selectedItem
            val name = (selectedObj as? SourceItem)?.name ?: selectedObj?.toString().orEmpty()
            if (isLoan && "CREDIT CARD".equals(name.trim(), ignoreCase = true)) {
                binding.layoutCreditCardTagSection.visibility = View.VISIBLE
                updateOffsetCheckboxState()
            } else {
                binding.layoutCreditCardTagSection.visibility = View.GONE
            }
        }

        fun updateSourceSpinner() {
            val currentList = if (binding.rbTagLoan.isChecked) loanList else accountList
            binding.spSourceSelector.adapter = SourceSpinnerAdapter(requireContext(), currentList)
            updateCreditCardVisibility()
        }
        updateSourceSpinner()

        val args = arguments
        @Suppress("DEPRECATION")
        val editingTx = if (args != null && args.containsKey(ARG_EDIT_TRANSACTION)) {
            args.getSerializable(ARG_EDIT_TRANSACTION) as? Transaction
        } else null

        if (editingTx != null) {
            binding.etDate.setText(editingTx.formattedDate)
            val tType = editingTx.type?.trim() ?: "Expense"
            when {
                "Income".equals(tType, ignoreCase = true) -> {
                    binding.rbIncome.isChecked = true
                    binding.layoutDebitField.visibility = View.GONE
                    binding.layoutCreditField.visibility = View.VISIBLE
                }
                "Do not Consider".equals(tType, ignoreCase = true) -> {
                    binding.rbDoNotConsider.isChecked = true
                    binding.layoutDebitField.visibility = View.VISIBLE
                    binding.layoutCreditField.visibility = View.VISIBLE
                }
                else -> {
                    binding.rbExpense.isChecked = true
                    binding.layoutDebitField.visibility = View.VISIBLE
                    binding.layoutCreditField.visibility = View.GONE
                }
            }

            val dAmt = if (editingTx.debitWithoutSign > 0) editingTx.debitWithoutSign
            else if (editingTx.debit < 0) abs(editingTx.debit) else 0.0
            if (dAmt > 0) binding.etDebit.setText(dAmt.toString().replace(Regex("\\.0$"), ""))
            if (editingTx.credit > 0) binding.etCredit.setText(editingTx.credit.toString().replace(Regex("\\.0$"), ""))
            if (!editingTx.subCategory.isNullOrBlank()) {
                binding.actvSubCategory.setText(editingTx.subCategory.trim())
                binding.actvSubCategory.error = null
            }

            val hasLoan = !editingTx.loans.isNullOrBlank()
            if (hasLoan) {
                binding.rbTagLoan.isChecked = true
                updateSourceSpinner()
                val idx = loanList.indexOfFirst { it.name.equals(editingTx.loans!!.trim(), ignoreCase = true) }
                if (idx >= 0) binding.spSourceSelector.setSelection(idx)
            } else if (!editingTx.account.isNullOrBlank()) {
                binding.rbTagAccount.isChecked = true
                updateSourceSpinner()
                val idx = accountList.indexOfFirst { it.name.equals(editingTx.account!!.trim(), ignoreCase = true) }
                if (idx >= 0) binding.spSourceSelector.setSelection(idx)
            }
            updateCreditCardVisibility()

            if (!editingTx.taggedCreditCard.isNullOrBlank()) {
                val idx = creditCardOptions.indexOfFirst { it.key.equals(editingTx.taggedCreditCard!!.trim(), ignoreCase = true) }
                if (idx >= 0) binding.spCreditCardSelector.setSelection(idx)
            }
            binding.cbOffsetUnbilled.isChecked = editingTx.isOffsetUnbilled
            updateOffsetCheckboxState()
            binding.btnSubmitTransaction.text = "Update Transaction"
        }

        if (args != null && args.containsKey(ARG_LOCKED_TYPE)) {
            val lockedType = args.getString(ARG_LOCKED_TYPE, "")
            val targetName = args.getString(ARG_TARGET_NAME, "")

            fun lockSourceRadioAndSpinner() {
                binding.rbTagAccount.isEnabled = false
                binding.rbTagLoan.isEnabled = false
                binding.rgTagType.isEnabled = false
                binding.spSourceSelector.isEnabled = false
                binding.spSourceSelector.setOnTouchListener { _, _ -> true }
            }

            when {
                "account".equals(lockedType, ignoreCase = true) -> {
                    binding.rbTagAccount.isChecked = true
                    updateSourceSpinner()
                    val idx = accountList.indexOfFirst { it.name.equals(targetName, ignoreCase = true) }
                    if (idx >= 0) binding.spSourceSelector.setSelection(idx)
                    lockSourceRadioAndSpinner()
                    binding.tvSourceLockHint.visibility = View.VISIBLE
                    binding.tvSourceLockHint.text = "🔒 Auto-selected Account: $targetName (Cannot be changed)"
                }
                "loan".equals(lockedType, ignoreCase = true) -> {
                    binding.rbTagLoan.isChecked = true
                    updateSourceSpinner()
                    val idx = loanList.indexOfFirst { it.name.equals(targetName, ignoreCase = true) }
                    if (idx >= 0) binding.spSourceSelector.setSelection(idx)
                    lockSourceRadioAndSpinner()
                    binding.tvSourceLockHint.visibility = View.VISIBLE
                    binding.tvSourceLockHint.text = "🔒 Auto-selected Loan: $targetName (Cannot be changed)"
                }
                "credit_card".equals(lockedType, ignoreCase = true) -> {
                    binding.rbTagLoan.isChecked = true
                    updateSourceSpinner()
                    val cardSourceIdx = loanList.indexOfFirst { "CREDIT CARD".equals(it.name.trim(), ignoreCase = true) }
                    if (cardSourceIdx >= 0) binding.spSourceSelector.setSelection(cardSourceIdx)
                    lockSourceRadioAndSpinner()

                    binding.layoutCreditCardTagSection.visibility = View.VISIBLE
                    var foundPos = creditCardOptions.indexOfFirst { it.key.equals(targetName, ignoreCase = true) }
                    if (foundPos < 0) {
                        creditCardOptions.add(SearchablePickerHelper.OptionItem(targetName, targetName))
                        ccAdapter.notifyDataSetChanged()
                        foundPos = creditCardOptions.size - 1
                    }
                    binding.spCreditCardSelector.setSelection(foundPos)
                    binding.spCreditCardSelector.isEnabled = false
                    binding.spCreditCardSelector.setOnTouchListener { _, _ -> true }
                    binding.btnAddCreditCardInline.visibility = View.GONE
                    binding.tvSourceLockHint.visibility = View.VISIBLE
                    binding.tvSourceLockHint.text = "🔒 Auto-selected Loan: CREDIT CARD • Card: $targetName (Cannot be changed)"
                }
            }
        }

        if (binding.spSourceSelector.isEnabled) {
            SearchablePickerHelper.attachSpinner(binding.spSourceSelector, "Select Account / Loan")
        }
        if (binding.spCreditCardSelector.isEnabled) {
            SearchablePickerHelper.attachSpinner(binding.spCreditCardSelector, "Select Credit Card")
        }

        binding.spSourceSelector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                KeyboardHelper.hideKeyboard(parent)
                updateCreditCardVisibility()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                updateCreditCardVisibility()
            }
        }

        binding.spCreditCardSelector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                KeyboardHelper.hideKeyboard(parent)
                updateOffsetCheckboxState()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                updateOffsetCheckboxState()
            }
        }

        binding.rgTagType.setOnCheckedChangeListener { _, _ ->
            hideFocusKeyboard()
            updateSourceSpinner()
        }

        binding.rgType.setOnCheckedChangeListener { _, checkedId ->
            hideFocusKeyboard()
            when (checkedId) {
                R.id.rbExpense -> {
                    binding.layoutDebitField.visibility = View.VISIBLE
                    binding.layoutCreditField.visibility = View.GONE
                    binding.etDebit.requestFocus()
                }
                R.id.rbIncome -> {
                    binding.layoutDebitField.visibility = View.GONE
                    binding.layoutCreditField.visibility = View.VISIBLE
                    binding.etCredit.requestFocus()
                }
                R.id.rbDoNotConsider -> {
                    binding.layoutDebitField.visibility = View.VISIBLE
                    binding.layoutCreditField.visibility = View.VISIBLE
                }
            }
            updateOffsetCheckboxState()
        }

        binding.btnSubmitTransaction.setOnClickListener { btn ->
            hideFocusKeyboard()
            binding.etDebit.error = null
            binding.etCredit.error = null

            val selectedType = when {
                binding.rbIncome.isChecked -> "Income"
                binding.rbDoNotConsider.isChecked -> "Do not Consider"
                else -> "Expense"
            }

            var debitVal = 0.0
            var creditVal = 0.0
            val debitStr = binding.etDebit.text.toString().trim()
            val creditStr = binding.etCredit.text.toString().trim()

            when (selectedType) {
                "Expense" -> {
                    val parsed = debitStr.toDoubleOrNull()
                    if (debitStr.isEmpty() || parsed == null) {
                        val msg = if (debitStr.isEmpty()) "Please enter debit amount" else "Invalid debit amount"
                        binding.etDebit.error = msg
                        binding.etDebit.requestFocus()
                        FinMngrToast.show(context, msg, Toast.LENGTH_SHORT)
                        HapticHelper.reject(binding.etDebit)
                        return@setOnClickListener
                    }
                    debitVal = parsed
                }
                "Income" -> {
                    val parsed = creditStr.toDoubleOrNull()
                    if (creditStr.isEmpty() || parsed == null) {
                        val msg = if (creditStr.isEmpty()) "Please enter credit amount" else "Invalid credit amount"
                        binding.etCredit.error = msg
                        binding.etCredit.requestFocus()
                        FinMngrToast.show(context, msg, Toast.LENGTH_SHORT)
                        HapticHelper.reject(binding.etCredit)
                        return@setOnClickListener
                    }
                    creditVal = parsed
                }
                else -> {
                    if (debitStr.isEmpty() && creditStr.isEmpty()) {
                        binding.etDebit.error = "Enter debit or credit"
                        binding.etDebit.requestFocus()
                        FinMngrToast.show(context, "Please enter at least debit or credit amount", Toast.LENGTH_SHORT)
                        HapticHelper.reject(binding.etDebit)
                        return@setOnClickListener
                    }
                    debitVal = debitStr.toDoubleOrNull() ?: 0.0
                    creditVal = creditStr.toDoubleOrNull() ?: 0.0
                }
            }

            val rawSubCategory = binding.actvSubCategory.text.toString().trim()
            if (rawSubCategory.isEmpty()) {
                binding.actvSubCategory.error = "Sub-Category is mandatory"
                binding.actvSubCategory.requestFocus()
                FinMngrToast.showError(context, "Sub-Category is mandatory. Please select an option from the list.")
                HapticHelper.reject(binding.actvSubCategory)
                return@setOnClickListener
            }

            val matchedSubCategory = subCatList.firstOrNull { it.trim().equals(rawSubCategory, ignoreCase = true) }?.trim()
            if (matchedSubCategory == null) {
                binding.actvSubCategory.error = "No matching option found. Please select from the list."
                binding.actvSubCategory.requestFocus()
                FinMngrToast.showError(context, "No matching select option for '$rawSubCategory'. You must select a valid option to post.")
                HapticHelper.reject(binding.actvSubCategory)
                return@setOnClickListener
            }

            val date = binding.etDate.text.toString().trim()
            val selectedObj = binding.spSourceSelector.selectedItem
            val selectedSource = (selectedObj as? SourceItem)?.name ?: selectedObj?.toString().orEmpty()
            if (selectedSource.trim().isEmpty() || "Select Source".equals(selectedSource.trim(), ignoreCase = true)) {
                FinMngrToast.showError(context, "Please select an Account or Loan source.")
                HapticHelper.reject(binding.spSourceSelector)
                return@setOnClickListener
            }

            val isLoan = binding.rbTagLoan.isChecked
            var taggedCard = ""
            if (isLoan && "CREDIT CARD".equals(selectedSource.trim(), ignoreCase = true)) {
                val card = SearchablePickerHelper.extractKey(binding.spCreditCardSelector.selectedItem)
                if (card.isNotEmpty() && !card.startsWith("None") && !"No cards available".equals(card, ignoreCase = true)) {
                    taggedCard = card
                }
            }

            HapticHelper.confirm(btn)
            val tx = Transaction().apply {
                this.date = date
                type = selectedType
                subCategory = matchedSubCategory
                category = ""
                debitWithoutSign = debitVal
                credit = creditVal
                debit = -debitWithoutSign
                net = (if (creditVal > 0) creditVal else 0.0) + (if (debit != 0.0) debit else 0.0)
                remainder = 0.0

                if (isLoan) {
                    loans = selectedSource
                    account = ""
                    if ("CREDIT CARD".equals(selectedSource.trim(), ignoreCase = true)) {
                        taggedCreditCard = taggedCard
                        if (taggedCard.isNotEmpty()) {
                            val offsetUnbilled = binding.cbOffsetUnbilled.isChecked
                            isEffectingUnbilled = offsetUnbilled
                            ccOffsetTarget = if (offsetUnbilled) "unbilled" else "billed"
                        } else {
                            isEffectingUnbilled = false
                            ccOffsetTarget = ""
                        }
                    }
                } else {
                    account = selectedSource
                    loans = ""
                }

                val parts = date.split("/")
                if (parts.size == 3) {
                    runCatching {
                        val d = parts[0].trim().toInt()
                        var m = parts[1].trim().toInt()
                        var y = parts[2].trim().toInt()
                        if (d < 6) {
                            if (m == 1) {
                                m = 12
                                y -= 1
                            } else {
                                m -= 1
                            }
                        }
                        month = m
                        year = y
                    }
                }
            }

            binding.btnSubmitTransaction.isEnabled = false
            binding.btnSubmitTransaction.text = "Saving locally..."

            val submitCallback = object : FinanceRepository.DataCallback {
                override fun onLoaded(updatedDb: FinanceDatabase?) {
                    if (isAdded) {
                        FinMngrToast.show(
                            context,
                            if (editingTx != null) "Transaction updated locally — Tap Sync to push" else "Transaction saved locally — Tap Sync to push",
                            Toast.LENGTH_LONG
                        )
                        listener?.onTransactionAdded()
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded) {
                        binding.btnSubmitTransaction.isEnabled = true
                        binding.btnSubmitTransaction.text = if (editingTx != null) "Update Transaction" else "Add Transaction"
                        FinMngrToast.show(context, error ?: "Failed to save transaction", Toast.LENGTH_LONG)
                    }
                }
            }

            if (editingTx != null) {
                tx.id = editingTx.id
                tx.syncId = editingTx.syncId
                FinanceRepository.getInstance(requireContext()).editTransaction(tx, submitCallback)
            } else {
                FinanceRepository.getInstance(requireContext()).addTransaction(tx, submitCallback)
            }
        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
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
        const val ARG_LOCKED_TYPE = "arg_locked_type"
        const val ARG_TARGET_NAME = "arg_target_name"
        const val ARG_EDIT_TRANSACTION = "arg_edit_transaction"

        @JvmStatic
        fun newInstanceForEdit(transaction: Transaction?): AddTransactionBottomSheet {
            val sheet = AddTransactionBottomSheet()
            sheet.arguments = Bundle().apply { putSerializable(ARG_EDIT_TRANSACTION, transaction) }
            return sheet
        }

        @JvmStatic
        fun newInstanceForAccount(accountName: String?): AddTransactionBottomSheet =
            newInstanceLocked("account", accountName)

        @JvmStatic
        fun newInstanceForLoan(loanName: String?): AddTransactionBottomSheet =
            newInstanceLocked("loan", loanName)

        @JvmStatic
        fun newInstanceForCreditCard(cardName: String?): AddTransactionBottomSheet =
            newInstanceLocked("credit_card", cardName)

        private fun newInstanceLocked(type: String, targetName: String?): AddTransactionBottomSheet {
            val sheet = AddTransactionBottomSheet()
            sheet.arguments = Bundle().apply {
                putString(ARG_LOCKED_TYPE, type)
                putString(ARG_TARGET_NAME, targetName)
            }
            return sheet
        }
    }
}
