package com.samiy.financemanager.ui.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.databinding.DialogEditPolicyBinding
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class EditPolicyBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnPolicyUpdatedListener {
        fun onPolicyUpdated()
    }

    private var _binding: DialogEditPolicyBinding? = null
    private val binding get() = _binding!!
    private var policy: InsurancePolicy? = null
    private var listener: OnPolicyUpdatedListener? = null

    fun setOnPolicyUpdatedListener(listener: OnPolicyUpdatedListener?) {
        this.listener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener { dialogInterface ->
            val d = dialogInterface as BottomSheetDialog
            val bottomSheetInternal = d.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheetInternal?.let {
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
            FinMngrToast.show(context, "You are not authorized to update policies.", Toast.LENGTH_SHORT)
            dismiss()
            return null
        }
        @Suppress("DEPRECATION")
        policy = arguments?.getSerializable(ARG_POLICY) as? InsurancePolicy
        if (policy == null) {
            dismiss()
            return null
        }
        _binding = DialogEditPolicyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val b = _binding ?: return
        val p = policy ?: return
        val ctx = requireContext()

        val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        val subCat = p.subCategory?.trim().orEmpty()
        b.tvEditPolicySubCategory.text = subCat.ifEmpty { "Insurance Policy" }
        val subCatUpper = subCat.uppercase(Locale.ROOT)
        val tintRes = when {
            subCatUpper.contains("HEALTH") -> R.color.green_mint
            subCatUpper.contains("TATA") || subCatUpper.contains("TERM") -> R.color.blue_sky
            else -> R.color.amber_gold
        }
        b.tvEditPolicySubCategory.setTextColor(ContextCompat.getColor(ctx, tintRes))
        b.tvEditPolicyNumber.text = p.policyNumber
        b.tvEditPolicyPremium.text = ThemeManager.formatInr(ctx, p.premiumAmount, nf)

        val originalDue = p.dueDate ?: ""
        val originalLastPaid = p.lastPaid ?: ""
        b.etEditPolicyDueDate.setText(originalDue)
        b.etEditPolicyLastPaid.setText(originalLastPaid)
        KeyboardHelper.setupDoneAction(b.etEditPolicyDueDate, b.etEditPolicyLastPaid)

        val isMatured = isPolicyFullyPaidOrMatured(p)
        val todayStr = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date())

        if (isMatured) {
            b.cardMarkPolicyPaid.visibility = View.GONE
            b.cardPolicyMaturedNotice.visibility = View.VISIBLE
            b.tvDueDateLockedTag.visibility = View.GONE
            b.tvDueDateHelper.visibility = View.GONE
            DateTimeHelper.setupDueDatePicker(b.etEditPolicyDueDate, p.lastDate)
            DateTimeHelper.setupPastDatePicker(b.etEditPolicyLastPaid)
        } else {
            b.cardPolicyMaturedNotice.visibility = View.GONE
            b.cardMarkPolicyPaid.visibility = View.VISIBLE

            val calculatedDue = calculateNextDueDate(originalDue, p.lastDate)

            val applyMarkAsPaid = {
                b.cbMarkPolicyPaid.isChecked = true
                b.etEditPolicyLastPaid.setText(todayStr)
                DateTimeHelper.setupPastDatePicker(b.etEditPolicyLastPaid)

                b.etEditPolicyDueDate.setText(calculatedDue)
                b.etEditPolicyDueDate.setOnClickListener(null)
                b.etEditPolicyDueDate.isClickable = false
                b.etEditPolicyDueDate.isFocusable = false
                b.tvDueDateLockedTag.visibility = View.VISIBLE
                b.tvDueDateHelper.visibility = View.VISIBLE

                b.tvMarkPaidSub.text = "Payment set to Today ($todayStr) • Due auto-shifted to $calculatedDue"
                b.btnUpdatePolicy.text = "Mark Paid & Update Dates"
            }

            val revertMarkAsPaid = {
                b.cbMarkPolicyPaid.isChecked = false
                b.etEditPolicyDueDate.setText(originalDue)
                b.etEditPolicyLastPaid.setText(originalLastPaid)
                DateTimeHelper.setupDueDatePicker(b.etEditPolicyDueDate, p.lastDate)
                DateTimeHelper.setupPastDatePicker(b.etEditPolicyLastPaid)

                b.tvDueDateLockedTag.visibility = View.GONE
                b.tvDueDateHelper.visibility = View.GONE
                b.tvMarkPaidSub.text = "Defaults to Today • Auto-shifts Due Date +1 year"
                b.btnUpdatePolicy.text = "Update Policy Dates"
            }

            b.cardMarkPolicyPaid.setOnClickListener { v ->
                HapticHelper.tick(v)
                if (!b.cbMarkPolicyPaid.isChecked) {
                    applyMarkAsPaid()
                    FinMngrToast.show(
                        context,
                        "Payment date set to Today! Due date auto-shifted to $calculatedDue",
                        Toast.LENGTH_SHORT
                    )
                } else {
                    revertMarkAsPaid()
                }
            }

            if (arguments?.getBoolean(ARG_AUTO_MARK_PAID, false) == true) {
                applyMarkAsPaid()
            } else {
                revertMarkAsPaid()
            }
        }

        b.btnUpdatePolicy.setOnClickListener { v ->
            val newDue = b.etEditPolicyDueDate.text.toString().trim()
            val newLastPaid = b.etEditPolicyLastPaid.text.toString().trim()
            if (newDue.isEmpty()) {
                b.etEditPolicyDueDate.error = "Select a due date"
                FinMngrToast.show(context, "Please select a due date", Toast.LENGTH_SHORT)
                return@setOnClickListener
            }

            if (b.cbMarkPolicyPaid.isChecked && !p.lastDate.isNullOrBlank()) {
                val matClean = DateTimeHelper.formatDisplayDate(p.lastDate)
                val dueClean = DateTimeHelper.formatDisplayDate(newDue)
                val origDueClean = DateTimeHelper.formatDisplayDate(originalDue)
                if (dueClean == matClean || origDueClean == matClean) {
                    p.installmentsRemaining = "0"
                }
            }

            p.dueDate = newDue
            p.lastPaid = newLastPaid
            b.btnUpdatePolicy.isEnabled = false
            b.btnUpdatePolicy.text = "Saving locally..."
            HapticHelper.confirm(v)

            FinanceRepository.getInstance(ctx).updatePolicy(
                p,
                object : FinanceRepository.DataCallback {
                    override fun onLoaded(updatedDb: FinanceDatabase?) {
                        if (isAdded) {
                            FinMngrToast.show(context, "Policy saved locally — Tap Sync to push", Toast.LENGTH_SHORT)
                            listener?.onPolicyUpdated()
                            dismiss()
                        }
                    }

                    override fun onError(error: String?) {
                        if (isAdded) {
                            b.btnUpdatePolicy.isEnabled = true
                            b.btnUpdatePolicy.text = "Update Policy Dates"
                            FinMngrToast.show(context, "Failed to update: $error", Toast.LENGTH_LONG)
                        }
                    }
                }
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun calculateNextDueDate(currentDueStr: String, maturityDateStr: String?): String {
        val shifted = shiftDateByOneYear(currentDueStr)
        if (!maturityDateStr.isNullOrBlank()) {
            try {
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                val shiftedDate = sdf.parse(DateTimeHelper.formatDisplayDate(shifted))
                val matDate = sdf.parse(DateTimeHelper.formatDisplayDate(maturityDateStr))
                if (shiftedDate != null && matDate != null && shiftedDate.after(matDate)) {
                    return DateTimeHelper.formatDisplayDate(maturityDateStr)
                }
            } catch (_: Exception) {
            }
        }
        return shifted
    }

    private fun shiftDateByOneYear(dateStr: String?): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        if (dateStr.isNullOrBlank()) {
            val c = Calendar.getInstance().apply { add(Calendar.YEAR, 1) }
            return sdf.format(c.time)
        }
        try {
            sdf.parse(DateTimeHelper.formatDisplayDate(dateStr))?.let { d ->
                val c = Calendar.getInstance().apply {
                    time = d
                    add(Calendar.YEAR, 1)
                }
                return sdf.format(c.time)
            }
        } catch (_: Exception) {
        }

        val parts = dateStr.trim().split("/")
        if (parts.size == 3) {
            try {
                val day = parts[0].trim().toInt()
                val month = parts[1].trim().toInt()
                val year = parts[2].trim().toInt() + 1
                return String.format(Locale.US, "%02d/%02d/%04d", day, month, year)
            } catch (_: Exception) {
            }
        }

        val c = Calendar.getInstance().apply { add(Calendar.YEAR, 1) }
        return sdf.format(c.time)
    }

    companion object {
        private const val ARG_POLICY = "policy"
        private const val ARG_AUTO_MARK_PAID = "auto_mark_paid"

        @JvmStatic
        @JvmOverloads
        fun newInstance(policy: InsurancePolicy?, autoMarkPaid: Boolean = false): EditPolicyBottomSheet =
            EditPolicyBottomSheet().apply {
                arguments = Bundle().apply {
                    putSerializable(ARG_POLICY, policy)
                    putBoolean(ARG_AUTO_MARK_PAID, autoMarkPaid)
                }
            }

        @JvmStatic
        fun isPolicyFullyPaidOrMatured(policy: InsurancePolicy?): Boolean {
            if (policy == null) return false

            policy.installmentsRemaining?.trim()?.takeIf { it.isNotEmpty() }?.let { rem ->
                rem.toDoubleOrNull()?.let { if (it <= 0.0) return true }
                if (rem.equals("0", true) || rem.equals("0.0", true) ||
                    rem.equals("matured", true) || rem.equals("completed", true)
                ) {
                    return true
                }
            }

            policy.notes?.lowercase(Locale.ROOT)?.let { n ->
                if (n.contains("fully paid") || n.contains("matured") ||
                    n.contains("surrender pending") || n.contains("stopped")
                ) {
                    return true
                }
            }

            if (!policy.lastDate.isNullOrBlank() && !policy.lastPaid.isNullOrBlank()) {
                try {
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                    val mat = sdf.parse(DateTimeHelper.formatDisplayDate(policy.lastDate))
                    val paid = sdf.parse(DateTimeHelper.formatDisplayDate(policy.lastPaid))
                    if (mat != null && paid != null) {
                        val matCal = Calendar.getInstance().apply { time = mat }
                        val paidCal = Calendar.getInstance().apply { time = paid }
                        if (paidCal.get(Calendar.YEAR) >= matCal.get(Calendar.YEAR)) return true
                    }
                } catch (_: Exception) {
                }
            }

            if (!policy.lastDate.isNullOrBlank() && !policy.dueDate.isNullOrBlank() && !policy.lastPaid.isNullOrBlank()) {
                try {
                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
                    val mat = sdf.parse(DateTimeHelper.formatDisplayDate(policy.lastDate))
                    val due = sdf.parse(DateTimeHelper.formatDisplayDate(policy.dueDate))
                    val paid = sdf.parse(DateTimeHelper.formatDisplayDate(policy.lastPaid))
                    if (mat != null && due != null && paid != null &&
                        due >= mat && (paid >= due || paid >= mat)
                    ) {
                        return true
                    }
                } catch (_: Exception) {
                }
            }
            return false
        }
    }
}
