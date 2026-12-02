package com.samiy.financemanager.ui.dialog

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.samiy.financemanager.R
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.databinding.DialogAddSipBinding
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import com.samiy.financemanager.util.SipHelper
import java.util.Calendar
import java.util.Locale

class AddSipBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnSipAddedListener {
        fun onSipAdded(newSip: SipItem)
    }

    private var _binding: DialogAddSipBinding? = null
    private val binding get() = _binding!!
    private var listener: OnSipAddedListener? = null
    private var currentStatus = "Not Paid"
    private var nextStatus = "Not Paid"

    fun setListener(listener: OnSipAddedListener?) {
        this.listener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener { d ->
            val bsd = d as BottomSheetDialog
            val bottomSheet = bsd.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.let {
                it.setBackgroundResource(android.R.color.transparent)
                val behavior = BottomSheetBehavior.from(it)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
            }
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogAddSipBinding.inflate(inflater, container, false)
        return binding.root
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = _binding ?: return
        val ctx = requireContext()

        b.btnAddSipClose.setOnClickListener { dismiss() }
        b.btnAddSipCancel.setOnClickListener { dismiss() }

        KeyboardHelper.setupDoneAction(b.etAddSipCurrentAmount, b.etAddSipNextAmount, b.etAddSipRole)

        val curMonthIndex = Calendar.getInstance().get(Calendar.MONTH)
        val defaultCurMonth = SipHelper.SHORT_MONTHS[curMonthIndex % 12]
        b.tvAddCurrentMonth.text = defaultCurMonth
        b.tvAddNextMonth.text = SipHelper.getNextMonthName(defaultCurMonth)

        b.btnSelectAddCurrentMonth.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            FinMngrDialog.showSingleChoice(
                ctx,
                "Select Current Month",
                SipHelper.SHORT_MONTHS,
                b.tvAddCurrentMonth.text.toString()
            ) { selected ->
                b.tvAddCurrentMonth.text = selected
                b.tvAddNextMonth.text = SipHelper.getNextMonthName(selected)
            }
        }

        b.btnSelectAddNextMonth.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            FinMngrDialog.showSingleChoice(
                ctx,
                "Select Next Month",
                SipHelper.SHORT_MONTHS,
                b.tvAddNextMonth.text.toString()
            ) { selected ->
                b.tvAddNextMonth.text = selected
            }
        }

        b.btnSelectAddPlatform.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            EditSipBottomSheet.pickPlatform(ctx, b.tvAddSelectedPlatform)
        }

        b.btnSelectAddBankAccount.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            EditSipBottomSheet.pickBankAccount(ctx, b.tvAddSelectedBankAccount)
        }

        b.btnToggleAddCurrentNotPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            if ("Paid".equals(currentStatus, ignoreCase = true)) {
                FinMngrDialog.showConfirmation(
                    ctx,
                    "Mark Current Month as Not Paid?",
                    "Are you sure you want to mark ${b.tvAddCurrentMonth.text} SIP as Not Paid?",
                    "Confirm"
                ) { setCurrentStatus("Not Paid") }
            } else {
                setCurrentStatus("Not Paid")
            }
        }

        b.btnToggleAddCurrentPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            val nMonth = b.tvAddNextMonth.text.toString().trim()
            val afterNextMonth = SipHelper.getNextMonthName(nMonth)
            val nextAmtStr = b.etAddSipNextAmount.text.toString().trim()

            FinMngrDialog.showConfirmation(
                ctx,
                "Mark SIP as Paid?",
                "Marking current month as Paid will advance the cycle:\n\n• Current Month becomes $nMonth (Not Paid)\n• Next Month becomes $afterNextMonth (Not Paid)",
                "Confirm & Advance"
            ) {
                b.tvAddCurrentMonth.text = nMonth
                if (nextAmtStr.isNotEmpty()) {
                    b.etAddSipCurrentAmount.setText(nextAmtStr)
                }
                setCurrentStatus("Not Paid")
                b.tvAddNextMonth.text = afterNextMonth
                setNextStatus("Not Paid")
            }
        }

        b.btnToggleAddNextNotPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            if ("Paid".equals(nextStatus, ignoreCase = true)) {
                FinMngrDialog.showConfirmation(
                    ctx,
                    "Mark Next Month as Not Paid?",
                    "Are you sure you want to mark ${b.tvAddNextMonth.text} SIP as Not Paid?",
                    "Confirm"
                ) { setNextStatus("Not Paid") }
            } else {
                setNextStatus("Not Paid")
            }
        }

        b.btnToggleAddNextPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            FinMngrDialog.showConfirmation(
                ctx,
                "Mark Next Month as Paid?",
                "Are you sure you want to mark ${b.tvAddNextMonth.text} SIP as Paid?",
                "Confirm"
            ) { setNextStatus("Paid") }
        }

        b.etAddSipCurrentAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (!b.etAddSipNextAmount.isFocused) {
                    b.etAddSipNextAmount.setText(s?.toString().orEmpty())
                }
            }
        })

        setupFundSuggestions()
        listOf(
            b.scrollAddSipRoot, b.layoutAddSipContainer, b.cardAddSipFundDetails,
            b.cardAddSipCurrent, b.cardAddSipNext, b.cardAddSipConfig
        ).forEach { nonEditable ->
            nonEditable.setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) hideKeyboard()
                false
            }
        }

        b.btnAddSipSubmit.setOnClickListener { v ->
            HapticHelper.tick(v)
            submitSip()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupFundSuggestions() {
        val b = _binding ?: return
        val ctx = requireContext()
        val db = FinanceRepository.getInstance(ctx).database ?: return

        val holdingStats = LinkedHashMap<String, DoubleArray>()
        db.holdings?.forEach { h ->
            val sName = h.schemeName?.trim().orEmpty()
            if (sName.isNotEmpty()) {
                val stats = holdingStats.getOrPut(sName) { DoubleArray(3) }
                stats[0] += h.units
                stats[1] += h.currentValue
                if (stats[2] <= 0 && h.nav > 0) stats[2] = h.nav
            }
        }

        val suggestions = holdingStats.entries.map { (name, st) ->
            SearchablePickerHelper.OptionItem(
                name,
                SearchablePickerHelper.formatHoldingLabel(name, st[0], st[1], st[2])
            )
        }
        val adapter = ArrayAdapter(ctx, R.layout.item_autocomplete_dropdown, suggestions)
        b.actvAddSipFundName.setAdapter(adapter)

        KeyboardHelper.setupAutoComplete(b.actvAddSipFundName, b.btnFundNameDropdown, suggestions) { parent, _, position, _ ->
            val selected = SearchablePickerHelper.extractKey(parent.getItemAtPosition(position))
            b.actvAddSipFundName.setText(selected)
            b.actvAddSipFundName.setSelection(selected.length)
            hideKeyboard()
        }
    }

    private fun hideKeyboard() {
        val ctx = context ?: return
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        val focused = dialog?.currentFocus ?: view?.findFocus()
        if (focused != null) {
            imm.hideSoftInputFromWindow(focused.windowToken, 0)
            focused.clearFocus()
        }
    }

    private fun setCurrentStatus(status: String) {
        currentStatus = status
        val b = _binding ?: return
        EditSipBottomSheet.applyStatusToggle(
            requireContext(), status, b.btnToggleAddCurrentPaid, b.btnToggleAddCurrentNotPaid
        )
    }

    private fun setNextStatus(status: String) {
        nextStatus = status
        val b = _binding ?: return
        EditSipBottomSheet.applyStatusToggle(
            requireContext(), status, b.btnToggleAddNextPaid, b.btnToggleAddNextNotPaid
        )
    }

    private fun submitSip() {
        hideKeyboard()
        val b = _binding ?: return
        val ctx = requireContext()

        val fundName = b.actvAddSipFundName.text.toString().trim()
        if (fundName.isEmpty()) {
            b.actvAddSipFundName.error = "Fund Name is mandatory"
            b.actvAddSipFundName.requestFocus()
            FinMngrToast.show(context, "Please enter or select a Fund Name", Toast.LENGTH_SHORT)
            return
        }

        val db = FinanceRepository.getInstance(ctx).database
        if (db?.sips?.any { it?.fundName?.trim().equals(fundName, ignoreCase = true) } == true) {
            b.actvAddSipFundName.error = "A SIP for this fund already exists"
            b.actvAddSipFundName.requestFocus()
            FinMngrToast.show(context, "A SIP for '$fundName' already exists", Toast.LENGTH_SHORT)
            return
        }

        val curAmtStr = b.etAddSipCurrentAmount.text.toString().trim()
        val curAmt = if (curAmtStr.isEmpty()) 0.0 else curAmtStr.toDoubleOrNull()
        if (curAmt == null) {
            b.etAddSipCurrentAmount.error = "Invalid amount"
            b.etAddSipCurrentAmount.requestFocus()
            return
        }
        if (curAmt <= 0.0) {
            b.etAddSipCurrentAmount.error = "SIP Amount must be greater than 0"
            b.etAddSipCurrentAmount.requestFocus()
            FinMngrToast.show(context, "SIP Amount must be greater than 0", Toast.LENGTH_SHORT)
            return
        }

        val nextAmtStr = b.etAddSipNextAmount.text.toString().trim()
        val nextAmt = if (nextAmtStr.isEmpty()) curAmt else nextAmtStr.toDoubleOrNull()
        if (nextAmt == null) {
            b.etAddSipNextAmount.error = "Invalid amount"
            b.etAddSipNextAmount.requestFocus()
            return
        }

        val newSip = SipItem().apply {
            this.fundName = fundName
            role = b.etAddSipRole.text.toString().trim()
            currentSip = curAmt
            currentMonth = b.tvAddCurrentMonth.text.toString().trim()
            this.currentStatus = this@AddSipBottomSheet.currentStatus
            nextSip = nextAmt
            nextMonth = b.tvAddNextMonth.text.toString().trim()
            this.nextStatus = this@AddSipBottomSheet.nextStatus
            platform = b.tvAddSelectedPlatform.text.toString().trim()
            bankAccount = b.tvAddSelectedBankAccount.text.toString().trim()
        }

        b.btnAddSipSubmit.isEnabled = false
        b.btnAddSipSubmit.text = "Saving locally..."
        b.btnAddSipCancel.isEnabled = false

        FinanceRepository.getInstance(ctx).addSip(
            newSip,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(updatedDb: FinanceDatabase?) {
                    if (isAdded) {
                        HapticHelper.confirm(view)
                        FinMngrToast.showSuccess(context, "SIP saved locally — Tap Sync to push")
                        listener?.onSipAdded(newSip)
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded) {
                        b.btnAddSipSubmit.isEnabled = true
                        b.btnAddSipSubmit.text = "Add SIP"
                        b.btnAddSipCancel.isEnabled = true
                        FinMngrToast.show(context, "Failed to add SIP: $error", Toast.LENGTH_LONG)
                    }
                }
            }
        )
    }

    companion object {
        @JvmStatic
        fun newInstance(): AddSipBottomSheet = AddSipBottomSheet()
    }
}
