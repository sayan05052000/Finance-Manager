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
import com.samiy.financemanager.databinding.DialogAddCreditCardBinding
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.KeyboardHelper

class AddCreditCardBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnCreditCardAddedListener {
        fun onCreditCardAdded(newCard: CreditCard)
    }

    private var _binding: DialogAddCreditCardBinding? = null
    private val binding get() = _binding!!
    private var listener: OnCreditCardAddedListener? = null

    fun setOnCreditCardAddedListener(listener: OnCreditCardAddedListener?) {
        this.listener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.show(context, "You are not authorized", Toast.LENGTH_SHORT)
            dismissAllowingStateLoss()
            return null
        }

        _binding = DialogAddCreditCardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (_binding == null) return

        DateTimeHelper.setupDatePicker(binding.etAddCardDueDate)
        KeyboardHelper.setupDoneAction(binding.etAddCardName, binding.etAddCardDueDate, binding.etAddCardBilledAmount)

        binding.btnAddCardCancel.setOnClickListener { dismiss() }
        binding.btnAddCardSubmit.setOnClickListener {
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                FinMngrToast.show(context, "You are not authorized", Toast.LENGTH_SHORT)
                return@setOnClickListener
            }

            val cardName = binding.etAddCardName.text.toString().trim()
            if (cardName.isEmpty()) {
                binding.etAddCardName.error = "Card name is required"
                binding.etAddCardName.requestFocus()
                return@setOnClickListener
            }

            val db = FinanceRepository.getInstance(requireContext()).database
            val duplicate = db?.creditCards?.any {
                it?.cardName?.trim()?.equals(cardName, ignoreCase = true) == true
            } == true
            if (duplicate) {
                binding.etAddCardName.error = "A card with this name already exists"
                binding.etAddCardName.requestFocus()
                FinMngrToast.show(
                    context,
                    "Card '$cardName' already exists! Card names must be unique.",
                    Toast.LENGTH_LONG
                )
                return@setOnClickListener
            }

            val dueStr = binding.etAddCardDueDate.text.toString().trim()
            val billedStr = binding.etAddCardBilledAmount.text.toString().trim()
            val billedAmount = if (billedStr.isNotEmpty()) {
                billedStr.toDoubleOrNull() ?: run {
                    binding.etAddCardBilledAmount.error = "Invalid billed amount"
                    binding.etAddCardBilledAmount.requestFocus()
                    return@setOnClickListener
                }
            } else 0.0

            val newCard = CreditCard().apply {
                this.cardName = cardName
                this.dueDate = dueStr
                this.billedAmount = billedAmount
                this.unbilledAmount = 0.0
                this.status = if (billedAmount > 0) "Unpaid" else "Paid"
            }

            binding.btnAddCardSubmit.isEnabled = false
            binding.btnAddCardSubmit.text = "Adding Card..."

            FinanceRepository.getInstance(requireContext()).addCreditCard(
                newCard,
                object : FinanceRepository.DataCallback {
                    override fun onLoaded(updatedDb: FinanceDatabase?) {
                        if (isAdded) {
                            FinMngrToast.show(context, "Credit Card ${newCard.cardName} added!", Toast.LENGTH_SHORT)
                            listener?.onCreditCardAdded(newCard)
                            dismiss()
                        }
                    }

                    override fun onError(error: String?) {
                        if (isAdded && _binding != null) {
                            binding.btnAddCardSubmit.isEnabled = true
                            binding.btnAddCardSubmit.text = "+ Add Card"
                            FinMngrToast.show(context, "Failed to add card: $error", Toast.LENGTH_SHORT)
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
        @JvmStatic
        fun newInstance(): AddCreditCardBottomSheet = AddCreditCardBottomSheet()
    }
}
