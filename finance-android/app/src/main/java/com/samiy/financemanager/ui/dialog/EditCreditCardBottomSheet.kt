package com.samiy.financemanager.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.databinding.DialogEditCreditCardBinding
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.KeyboardHelper
import java.text.NumberFormat
import java.util.Locale

class EditCreditCardBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnCreditCardUpdatedListener {
        fun onCreditCardUpdated()
    }

    private var _binding: DialogEditCreditCardBinding? = null
    private val binding get() = _binding!!
    private var card: CreditCard? = null
    private var listener: OnCreditCardUpdatedListener? = null

    fun setOnCreditCardUpdatedListener(listener: OnCreditCardUpdatedListener?) {
        this.listener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        card = arguments?.getSerializable(ARG_CREDIT_CARD) as? CreditCard
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        _binding = DialogEditCreditCardBinding.inflate(inflater, container, false)
        if (card == null) {
            dismissAllowingStateLoss()
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val cur = card ?: return

        val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        binding.tvEditCardName.text = cur.cardName ?: "Credit Card"
        binding.tvEditCardUnbilledSpends.text =
            "Unbilled Spends: ${currencyFormat.format(cur.unbilledAmount).replace("INR", "₹").replace(".00", "")}"

        binding.etEditBilledAmount.setText(
            if (cur.billedAmount > 0) String.format(Locale.US, "%.2f", cur.billedAmount) else "0.00"
        )
        if (!cur.dueDate.isNullOrBlank()) {
            binding.etEditDueDate.setText(cur.dueDate.trim())
        }

        DateTimeHelper.setupDatePicker(binding.etEditDueDate)
        KeyboardHelper.setupDoneAction(binding.etEditBilledAmount, binding.etEditDueDate)

        binding.btnEditCardCancel.setOnClickListener { dismiss() }
        binding.btnEditCardSubmit.setOnClickListener {
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                FinMngrToast.show(context, "You are not authorized", Toast.LENGTH_SHORT)
                return@setOnClickListener
            }

            val billedStr = binding.etEditBilledAmount.text.toString().trim()
            val dueStr = binding.etEditDueDate.text.toString().trim()
            if (billedStr.isEmpty()) {
                FinMngrToast.show(context, "Please enter billed amount", Toast.LENGTH_SHORT)
                return@setOnClickListener
            }
            val billedAmount = billedStr.toDoubleOrNull() ?: run {
                FinMngrToast.show(context, "Invalid billed amount", Toast.LENGTH_SHORT)
                return@setOnClickListener
            }
            if (dueStr.isEmpty()) {
                FinMngrToast.show(context, "Please select or enter due date", Toast.LENGTH_SHORT)
                return@setOnClickListener
            }

            val updatedCard = CreditCard().apply {
                cardName = cur.cardName
                this.billedAmount = billedAmount
                dueDate = dueStr
                unbilledAmount = cur.unbilledAmount
            }

            binding.btnEditCardSubmit.isEnabled = false
            binding.btnEditCardSubmit.text = "Saving locally..."

            FinanceRepository.getInstance(requireContext()).updateCreditCard(
                updatedCard,
                object : FinanceRepository.DataCallback {
                    override fun onLoaded(db: FinanceDatabase?) {
                        if (isAdded) {
                            FinMngrToast.show(context, "${cur.cardName} saved locally — Tap Sync to push", Toast.LENGTH_SHORT)
                            listener?.onCreditCardUpdated()
                            dismiss()
                        }
                    }

                    override fun onError(error: String?) {
                        if (isAdded && _binding != null) {
                            binding.btnEditCardSubmit.isEnabled = true
                            binding.btnEditCardSubmit.text = "Save Changes"
                            FinMngrToast.show(context, "Update failed: $error", Toast.LENGTH_SHORT)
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

    companion object {
        private const val ARG_CREDIT_CARD = "arg_credit_card"

        @JvmStatic
        fun newInstance(card: CreditCard?): EditCreditCardBottomSheet =
            EditCreditCardBottomSheet().apply {
                arguments = Bundle().apply { putSerializable(ARG_CREDIT_CARD, card) }
            }
    }
}
