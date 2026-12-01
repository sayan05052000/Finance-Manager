package com.samiy.financemanager.ui.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.databinding.DialogAddPolicyBinding
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.KeyboardHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddPolicyBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnPolicyAddedListener {
        fun onPolicyAdded()
    }

    private var _binding: DialogAddPolicyBinding? = null
    private val binding get() = _binding!!
    private var listener: OnPolicyAddedListener? = null

    fun setOnPolicyAddedListener(listener: OnPolicyAddedListener?) {
        this.listener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener { dialogInterface ->
            val d = dialogInterface as BottomSheetDialog
            d.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)?.let { bs ->
                bs.setBackgroundResource(android.R.color.transparent)
                BottomSheetBehavior.from(bs).apply {
                    state = BottomSheetBehavior.STATE_EXPANDED
                    skipCollapsed = true
                }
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
            FinMngrToast.show(context, "You are not authorized to add policies.", Toast.LENGTH_SHORT)
            dismiss()
            return null
        }

        _binding = DialogAddPolicyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (_binding == null) return

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        binding.etAddPolicyLastPaid.setText(sdf.format(Date()))

        DateTimeHelper.setupPastDatePicker(binding.etAddPolicyBirthDate)
        DateTimeHelper.setupFutureDatePicker(binding.etAddPolicyDueDate)
        DateTimeHelper.setupPastDatePicker(binding.etAddPolicyLastPaid)
        DateTimeHelper.setupFutureDatePicker(binding.etAddPolicyMaturityDate)
        KeyboardHelper.setupDoneAction(
            binding.etAddPolicyNumber, binding.etAddPolicyBirthDate,
            binding.etAddPolicyAmount, binding.etAddPolicySumAssured,
            binding.etAddPolicyDueDate, binding.etAddPolicyLastPaid,
            binding.etAddPolicyMaturityDate, binding.etAddPolicyNotes
        )

        val subCategoryOptions = arrayOf(
            "LIC Policies",
            "Tata AIA Policy",
            "Health Insurance",
            "Term Insurance",
            "Brother LIC Policies",
            "Sister LIC Policies"
        )
        binding.btnSelectPolicySubCategory.setOnClickListener { v ->
            KeyboardHelper.hideKeyboard(v)
            FinMngrDialog.showSingleChoice(
                requireContext(),
                "Select Policy Provider / Sub-Category",
                subCategoryOptions,
                binding.tvAddPolicySubCategory.text.toString()
            ) { selected ->
                binding.tvAddPolicySubCategory.text = selected
                KeyboardHelper.hideKeyboard(v)
            }
        }

        binding.btnAddPolicySubmit.setOnClickListener { submitPolicy() }
    }

    private fun submitPolicy() {
        val policyNum = binding.etAddPolicyNumber.text.toString().trim()
        val birthDate = binding.etAddPolicyBirthDate.text.toString().trim()
        val amountStr = binding.etAddPolicyAmount.text.toString().trim()
        val due = binding.etAddPolicyDueDate.text.toString().trim()
        val lastPaid = binding.etAddPolicyLastPaid.text.toString().trim()
        val maturityDate = binding.etAddPolicyMaturityDate.text.toString().trim()
        val subCat = binding.tvAddPolicySubCategory.text.toString().trim()
        val sumAssuredStr = binding.etAddPolicySumAssured.text.toString().trim()
        val notes = binding.etAddPolicyNotes.text.toString().trim()

        if (subCat.isEmpty() ||
            "Select Sub-Category / Provider".equals(subCat, ignoreCase = true) ||
            "Select Policy Provider / Sub-Category".equals(subCat, ignoreCase = true)
        ) {
            FinMngrToast.show(context, "Sub-Category / Provider is mandatory. Please select an option.", Toast.LENGTH_SHORT)
            return
        }
        if (policyNum.isEmpty()) {
            FinMngrToast.show(context, "Please enter policy number", Toast.LENGTH_SHORT)
            return
        }
        if (amountStr.isEmpty()) {
            FinMngrToast.show(context, "Please enter premium amount", Toast.LENGTH_SHORT)
            return
        }
        if (due.isNotEmpty() && maturityDate.isNotEmpty()) {
            try {
                val dateCmp = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                val dDate = dateCmp.parse(DateTimeHelper.formatDisplayDate(due))
                val mDate = dateCmp.parse(DateTimeHelper.formatDisplayDate(maturityDate))
                if (dDate != null && mDate != null && dDate.after(mDate)) {
                    FinMngrToast.show(context, "Due date cannot be greater than maturity date", Toast.LENGTH_SHORT)
                    return
                }
            } catch (_: Exception) {}
        }
        if (due.isEmpty()) {
            FinMngrToast.show(context, "Please select due date from calendar", Toast.LENGTH_SHORT)
            return
        }

        val premium = amountStr.toDoubleOrNull() ?: run {
            FinMngrToast.show(context, "Invalid premium amount", Toast.LENGTH_SHORT)
            return
        }
        val sumAssured = sumAssuredStr.toDoubleOrNull() ?: 0.0

        val category = when {
            subCat.contains("Brother") -> "Brother Savings"
            subCat.contains("Sister") -> "Sister Savings"
            subCat.contains("Insurance") -> "Insurance"
            else -> "Savings"
        }

        val p = InsurancePolicy(
            policyNum, birthDate, premium, lastPaid, due,
            maturityDate, "", subCat, category, sumAssured, notes
        )

        binding.btnAddPolicySubmit.isEnabled = false
        binding.btnAddPolicySubmit.text = "Saving locally..."

        FinanceRepository.getInstance(requireContext()).addPolicy(
            p,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(updatedDb: FinanceDatabase?) {
                    if (isAdded) {
                        FinMngrToast.show(context, "Policy saved locally — Tap Sync to push", Toast.LENGTH_SHORT)
                        listener?.onPolicyAdded()
                        dismiss()
                    }
                }

                override fun onError(error: String?) {
                    if (isAdded && _binding != null) {
                        binding.btnAddPolicySubmit.isEnabled = true
                        binding.btnAddPolicySubmit.text = "Add Policy"
                        FinMngrToast.show(context, "Failed to add policy: $error", Toast.LENGTH_LONG)
                    }
                }
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        @JvmStatic
        fun newInstance(): AddPolicyBottomSheet = AddPolicyBottomSheet()
    }
}
