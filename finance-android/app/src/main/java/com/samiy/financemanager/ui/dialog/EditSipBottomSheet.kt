package com.samiy.financemanager.ui.dialog

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.databinding.DialogEditSipBinding
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import com.samiy.financemanager.util.SipHelper

class EditSipBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnSipUpdatedListener {
        fun onSipUpdated(updatedSip: SipItem?)
    }

    private var _binding: DialogEditSipBinding? = null
    private val binding get() = _binding!!
    private lateinit var originalSip: SipItem
    private var listener: OnSipUpdatedListener? = null
    private var currentStatus = "Not Paid"
    private var nextStatus = "Not Paid"

    fun setListener(listener: OnSipUpdatedListener?) {
        this.listener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        originalSip = (arguments?.getSerializable(ARG_SIP) as? SipItem) ?: SipItem()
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
        @Suppress("DEPRECATION")
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        return dialog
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
        _binding = DialogEditSipBinding.inflate(inflater, container, false)
        return binding.root
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = _binding ?: return
        val ctx = requireContext()

        KeyboardHelper.setupDoneAction(b.etSipCurrentAmount, b.etSipNextAmount)

        b.btnEditSipClose.setOnClickListener { dismiss() }
        b.btnSipCancel.setOnClickListener { dismiss() }

        b.btnSelectCurrentMonth.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            FinMngrDialog.showSingleChoice(
                ctx, "Select Current Month", MONTHS, b.tvCurrentMonth.text.toString()
            ) { selected -> b.tvCurrentMonth.text = selected }
        }

        b.btnSelectNextMonth.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            FinMngrDialog.showSingleChoice(
                ctx, "Select Next Month", MONTHS, b.tvNextMonth.text.toString()
            ) { selected -> b.tvNextMonth.text = selected }
        }

        b.btnSelectPlatform.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            pickPlatform(ctx, b.tvSelectedPlatform)
        }

        b.btnSelectBankAccount.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            pickBankAccount(ctx, b.tvSelectedBankAccount)
        }

        b.btnToggleCurrentNotPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            if ("Paid".equals(currentStatus, ignoreCase = true)) {
                FinMngrDialog.showConfirmation(
                    ctx,
                    "Mark Current Month as Not Paid?",
                    "Are you sure you want to mark ${b.tvCurrentMonth.text} SIP as Not Paid?",
                    "Confirm"
                ) { setCurrentStatus("Not Paid") }
            } else {
                setCurrentStatus("Not Paid")
            }
        }

        b.btnToggleCurrentPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            val cMonth = b.tvCurrentMonth.text.toString().trim()
            val nMonth = b.tvNextMonth.text.toString().trim()
            val afterNextMonth = SipHelper.getNextMonthName(nMonth)
            val nextAmtStr = b.etSipNextAmount.text.toString().trim()

            FinMngrDialog.showConfirmation(
                ctx,
                "Mark SIP as Paid?",
                "Marking ${originalSip.fundName ?: "SIP"} as Paid for $cMonth will advance the cycle:\n\n• Current Month becomes $nMonth (Not Paid)\n• Next Month becomes $afterNextMonth (Not Paid)",
                "Confirm & Advance"
            ) {
                b.tvCurrentMonth.text = nMonth
                if (nextAmtStr.isNotEmpty()) b.etSipCurrentAmount.setText(nextAmtStr)
                setCurrentStatus("Not Paid")
                b.tvNextMonth.text = afterNextMonth
                setNextStatus("Not Paid")
                FinMngrToast.show(context, "Cycle advanced to $nMonth", Toast.LENGTH_SHORT)
            }
        }

        b.btnToggleNextNotPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            if ("Paid".equals(nextStatus, ignoreCase = true)) {
                FinMngrDialog.showConfirmation(
                    ctx,
                    "Mark Next Month as Not Paid?",
                    "Are you sure you want to mark ${b.tvNextMonth.text} SIP as Not Paid?",
                    "Confirm"
                ) { setNextStatus("Not Paid") }
            } else {
                setNextStatus("Not Paid")
            }
        }

        b.btnToggleNextPaid.setOnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            FinMngrDialog.showConfirmation(
                ctx,
                "Mark Next Month as Paid?",
                "Are you sure you want to mark ${b.tvNextMonth.text} SIP as Paid?",
                "Confirm"
            ) { setNextStatus("Paid") }
        }

        val deleteClickListener = View.OnClickListener { v ->
            HapticHelper.tick(v)
            hideKeyboard()
            FinMngrDialog.showDestructiveConfirmation(
                ctx,
                "Delete SIP",
                "Are you sure you want to delete '${originalSip.fundName}' from SIP Tracer? This will permanently remove it from your Google Sheet.",
                "Delete"
            ) { deleteSip() }
        }
        b.btnEditSipDelete.setOnClickListener(deleteClickListener)
        b.btnSipDelete.setOnClickListener(deleteClickListener)

        listOf(
            b.scrollEditSipRoot, b.layoutEditSipContainer, b.cardEditSipCurrent,
            b.cardEditSipNext, b.cardEditSipConfig, b.tvEditSipFundName, b.tvEditSipRole
        ).forEach { nonEditable ->
            nonEditable.setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) hideKeyboard()
                false
            }
        }

        populateData()
        b.btnSipSave.setOnClickListener { v ->
            HapticHelper.tick(v)
            saveSip()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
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

    private fun deleteSip() {
        val fundName = originalSip.fundName?.trim().orEmpty()
        if (fundName.isEmpty()) {
            dismiss()
            return
        }
        val b = _binding ?: return
        b.btnSipDelete.text = "⏳ Deleting..."
        b.btnSipDelete.isEnabled = false
        b.btnSipSave.isEnabled = false
        b.btnSipCancel.isEnabled = false

        FinanceRepository.getInstance(requireContext()).deleteSip(
            fundName,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    if (isAdded) {
                        HapticHelper.reject(view)
                        FinMngrToast.showSuccess(context, "SIP deleted successfully")
                        listener?.onSipUpdated(null)
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded) {
                        b.btnSipDelete.isEnabled = true
                        b.btnSipSave.isEnabled = true
                        b.btnSipCancel.isEnabled = true
                        FinMngrToast.show(context, "Failed to delete: $error", Toast.LENGTH_LONG)
                    }
                }
            }
        )
    }

    private fun setCurrentStatus(status: String) {
        currentStatus = status
        val b = _binding ?: return
        applyStatusToggle(requireContext(), status, b.btnToggleCurrentPaid, b.btnToggleCurrentNotPaid)
    }

    private fun setNextStatus(status: String) {
        nextStatus = status
        val b = _binding ?: return
        applyStatusToggle(requireContext(), status, b.btnToggleNextPaid, b.btnToggleNextNotPaid)
    }

    private fun populateData() {
        val b = _binding ?: return
        b.tvEditSipFundName.text = originalSip.fundName
        b.tvEditSipRole.text = originalSip.role?.trim()?.takeIf { it.isNotEmpty() } ?: "SIP Fund"

        b.etSipCurrentAmount.setText(formatEditAmount(originalSip.currentSip))
        b.etSipNextAmount.setText(formatEditAmount(originalSip.nextSip))
        b.tvCurrentMonth.text = originalSip.currentMonth?.trim()?.takeIf { it.isNotEmpty() } ?: "Nov"
        b.tvNextMonth.text = originalSip.nextMonth?.trim()?.takeIf { it.isNotEmpty() } ?: "Dec"

        setCurrentStatus(originalSip.currentStatus?.trim()?.takeIf { it.isNotEmpty() } ?: "Not Paid")
        setNextStatus(originalSip.nextStatus?.trim()?.takeIf { it.isNotEmpty() } ?: "Not Paid")

        b.tvSelectedPlatform.text = originalSip.platform?.trim()?.takeIf { it.isNotEmpty() } ?: "amc/upiauto"
        b.tvSelectedBankAccount.text = originalSip.bankAccount?.trim()?.takeIf { it.isNotEmpty() } ?: "Slice"
    }

    private fun formatEditAmount(amount: Double): String = when {
        amount <= 0.0 -> "0"
        amount == kotlin.math.floor(amount) -> amount.toLong().toString()
        else -> amount.toString()
    }

    private fun saveSip() {
        hideKeyboard()
        val b = _binding ?: return
        val curAmtStr = b.etSipCurrentAmount.text.toString().trim()
        val nextAmtStr = b.etSipNextAmount.text.toString().trim()

        val curAmt = if (curAmtStr.isEmpty()) 0.0 else curAmtStr.toDoubleOrNull()
        if (curAmt == null) {
            b.etSipCurrentAmount.error = "Invalid amount"
            return
        }
        val nextAmt = if (nextAmtStr.isEmpty()) 0.0 else nextAmtStr.toDoubleOrNull()
        if (nextAmt == null) {
            b.etSipNextAmount.error = "Invalid amount"
            return
        }

        val updated = originalSip.copy().apply {
            currentSip = curAmt
            nextSip = nextAmt
            currentMonth = b.tvCurrentMonth.text.toString().trim()
            nextMonth = b.tvNextMonth.text.toString().trim()
            currentStatus = this@EditSipBottomSheet.currentStatus
            nextStatus = this@EditSipBottomSheet.nextStatus
            platform = b.tvSelectedPlatform.text.toString().trim()
            bankAccount = b.tvSelectedBankAccount.text.toString().trim()
        }

        b.btnSipSave.isEnabled = false
        b.btnSipSave.text = "Saving locally..."
        b.btnSipDelete.isEnabled = false
        b.btnSipCancel.isEnabled = false

        FinanceRepository.getInstance(requireContext()).updateSip(
            updated,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    if (isAdded) {
                        HapticHelper.confirm(view)
                        FinMngrToast.show(context, "SIP saved locally — Tap Sync to push", Toast.LENGTH_SHORT)
                        listener?.onSipUpdated(updated)
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded) {
                        b.btnSipSave.isEnabled = true
                        b.btnSipSave.text = "Save Changes"
                        b.btnSipDelete.isEnabled = true
                        b.btnSipCancel.isEnabled = true
                        FinMngrToast.show(context, "Failed to save: $error", Toast.LENGTH_LONG)
                    }
                }
            }
        )
    }

    companion object {
        private const val ARG_SIP = "arg_sip"

        @JvmField
        val MONTHS = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        @JvmField
        val DEFAULT_PLATFORMS = arrayOf(
            "amc/upiauto", "indmoney", "amc/enach", "groww", "NA"
        )

        @JvmField
        val DEFAULT_BANKS = arrayOf(
            "Slice", "sbi", "Pnb", "Hdfc"
        )

        @JvmStatic
        fun newInstance(sip: SipItem?): EditSipBottomSheet = EditSipBottomSheet().apply {
            arguments = Bundle().apply {
                putSerializable(ARG_SIP, sip)
            }
        }

        fun applyStatusToggle(ctx: Context, status: String, btnPaid: TextView, btnNotPaid: TextView) {
            if ("Paid".equals(status, ignoreCase = true)) {
                btnPaid.setBackgroundResource(R.drawable.bg_chip_green)
                btnPaid.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                btnNotPaid.setBackgroundResource(R.drawable.bg_pill_dark)
                btnNotPaid.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
            } else {
                btnNotPaid.setBackgroundResource(R.drawable.bg_pill_dark)
                btnNotPaid.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                btnPaid.setBackgroundResource(R.drawable.bg_pill_dark)
                btnPaid.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
            }
        }

        fun pickPlatform(ctx: Context, targetView: TextView) {
            val platforms = DEFAULT_PLATFORMS.toMutableList()
            val curPlat = targetView.text.toString().trim()
            if (curPlat.isNotEmpty() && !platforms.contains(curPlat)) {
                platforms.add(curPlat)
            }
            FinMngrDialog.showSingleChoice(
                ctx, "Select Platform / Mode", platforms.toTypedArray(), curPlat
            ) { selected -> targetView.text = selected }
        }

        fun pickBankAccount(ctx: Context, targetView: TextView) {
            val db = FinanceRepository.getInstance(ctx).database
            val curBank = targetView.text.toString().trim()
            val options = SearchablePickerHelper.buildBankAccountOptions(DEFAULT_BANKS, db?.accounts, curBank)
            FinMngrDialog.showSingleChoiceOptions(
                ctx, "Select Linked Bank Account", options, curBank
            ) { selectedKey -> targetView.text = selectedKey }
        }
    }
}
