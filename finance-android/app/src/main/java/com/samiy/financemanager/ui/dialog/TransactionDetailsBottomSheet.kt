package com.samiy.financemanager.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.databinding.DialogTransactionDetailsBinding
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class TransactionDetailsBottomSheet : BaseBottomSheetDialogFragment() {

    fun interface OnTransactionDeleteRequestedListener {
        fun onDeleteRequested(tx: Transaction)
    }

    fun interface OnTransactionEditRequestedListener {
        fun onEditRequested(tx: Transaction)
    }

    private var _binding: DialogTransactionDetailsBinding? = null
    private val binding get() = _binding!!
    private var transaction: Transaction? = null
    private var deleteListener: OnTransactionDeleteRequestedListener? = null
    private var editListener: OnTransactionEditRequestedListener? = null

    fun setOnTransactionDeleteRequestedListener(listener: OnTransactionDeleteRequestedListener?) {
        this.deleteListener = listener
    }

    fun setOnTransactionEditRequestedListener(listener: OnTransactionEditRequestedListener?) {
        this.editListener = listener
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            Toast.makeText(requireContext(), "You are not authorized", Toast.LENGTH_SHORT).show()
            dismissAllowingStateLoss()
            return null
        }

        @Suppress("DEPRECATION")
        transaction = arguments?.getSerializable(ARG_TRANSACTION) as? Transaction
        if (transaction == null) {
            dismiss()
            return null
        }

        _binding = DialogTransactionDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val tx = transaction ?: return
        if (_binding == null) return
        val ctx = requireContext()

        binding.tvTxDetailsSubtitle.text = "Transactions Sheet • Row #${tx.id}"
        binding.btnTxDetailsClose.setOnClickListener { dismiss() }

        val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        val effectiveNet = if (tx.isBalancingOut) tx.net else FinanceCoreMath.resolveEffectiveTransactionAmount(
            tx.net, tx.credit, tx.debit, tx.debitWithoutSign
        )

        when {
            tx.isBalancingOut -> {
                binding.tvTxDetailsAmount.text = "+${formatCurrency(currencyFormat, tx.debit)}"
                binding.tvTxDetailsAmount.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                binding.tvTxDetailsBalancingOutBadge.visibility = View.VISIBLE
            }
            effectiveNet < 0 -> {
                binding.tvTxDetailsAmount.text = "-${formatCurrency(currencyFormat, abs(effectiveNet))}"
                binding.tvTxDetailsAmount.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                binding.tvTxDetailsBalancingOutBadge.visibility = View.GONE
            }
            effectiveNet > 0 -> {
                binding.tvTxDetailsAmount.text = "+${formatCurrency(currencyFormat, effectiveNet)}"
                binding.tvTxDetailsAmount.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                binding.tvTxDetailsBalancingOutBadge.visibility = View.GONE
            }
            else -> {
                binding.tvTxDetailsAmount.text = formatCurrency(currencyFormat, 0.0)
                binding.tvTxDetailsAmount.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
                binding.tvTxDetailsBalancingOutBadge.visibility = View.GONE
            }
        }

        val typeStr = tx.type ?: "Expense"
        binding.tvTxDetailsTypeBadge.text = typeStr
        when {
            "Income".equals(typeStr, ignoreCase = true) -> {
                binding.tvTxDetailsTypeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                binding.tvTxDetailsTypeBadge.setBackgroundResource(R.drawable.bg_chip_green)
            }
            "Do not Consider".equals(typeStr, ignoreCase = true) -> {
                binding.tvTxDetailsTypeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.blue_sky))
                binding.tvTxDetailsTypeBadge.setBackgroundResource(R.drawable.bg_chip_blue)
            }
            else -> {
                binding.tvTxDetailsTypeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                binding.tvTxDetailsTypeBadge.setBackgroundResource(R.drawable.bg_badge_red)
            }
        }

        val formattedDate = tx.formattedDate
        val cycleLabel = tx.cycleLabel
        binding.tvTxDetailsDate.text =
            formattedDate + if (!cycleLabel.isNullOrEmpty()) " ($cycleLabel)" else ""

        val sourceName = when {
            !tx.loans.isNullOrBlank() -> tx.loans.trim()
            !tx.account.isNullOrBlank() -> tx.account.trim()
            else -> "General"
        }
        binding.tvTxDetailsSource.text = sourceName.uppercase(Locale.ROOT)

        val taggedCard = tx.taggedCreditCard?.trim() ?: ""
        if (taggedCard.isNotEmpty()) {
            binding.layoutTxDetailsTaggedCard.visibility = View.VISIBLE
            binding.tvTxDetailsTaggedCard.text = "💳 $taggedCard"
        } else {
            binding.layoutTxDetailsTaggedCard.visibility = View.GONE
        }

        val subCat = tx.subCategory?.trim()?.takeIf { it.isNotEmpty() } ?: "General"
        val catSuffix = tx.category?.trim()?.takeIf { it.isNotEmpty() }?.let { " • $it" } ?: ""
        binding.tvTxDetailsCategory.text = "$subCat$catSuffix"
        binding.tvTxDetailsRemainder.text =
            if (tx.remainder != 0.0) formatCurrency(currencyFormat, tx.remainder) else "₹0.00"

        binding.btnEditTxInModal.setOnClickListener {
            dismiss()
            editListener?.onEditRequested(tx)
        }
        binding.btnDeleteTxInModal.setOnClickListener {
            dismiss()
            deleteListener?.onDeleteRequested(tx)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun formatCurrency(format: NumberFormat, amount: Double): String =
        format.format(amount).replace("INR", "₹").replace(".00", "")

    companion object {
        private const val ARG_TRANSACTION = "transaction"

        @JvmStatic
        fun newInstance(transaction: Transaction?): TransactionDetailsBottomSheet =
            TransactionDetailsBottomSheet().apply {
                arguments = Bundle().apply { putSerializable(ARG_TRANSACTION, transaction) }
            }
    }
}
