package com.samiy.financemanager.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import com.samiy.financemanager.MainActivity
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.databinding.DialogAccountTransactionsBinding
import com.samiy.financemanager.ui.adapter.TransactionsAdapter
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class AccountTransactionsBottomSheet : BaseBottomSheetDialogFragment() {

    private var _binding: DialogAccountTransactionsBinding? = null
    private val binding get() = _binding!!

    private var entityType: String = TYPE_ACCOUNT
    private var entityName: String = ""
    private var entitySubtitle: String = ""

    private lateinit var adapter: TransactionsAdapter
    private var onDismissCallback: Runnable? = null
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    fun setOnDismissCallback(callback: Runnable?) {
        onDismissCallback = callback
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NORMAL, R.style.FinMngrBottomSheetDialogTheme)
        arguments?.let { args ->
            entityType = args.getString("entity_type", TYPE_ACCOUNT)
            entityName = args.getString("entity_name", "")
            entitySubtitle = args.getString("entity_subtitle", "")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogAccountTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnCloseAccountSheet.setOnClickListener { dismiss() }
        binding.tvAccountSheetTitle.text = "$entityName Transactions"
        binding.tvAccountSheetSubtitle.text = entitySubtitle
        binding.btnSheetAddTransaction.text = "＋ Add Transaction for $entityName"
        binding.btnSheetAddTransaction.setOnClickListener { v ->
            HapticHelper.tick(v)
            openLockedAddTransaction()
        }

        binding.btnOpenInLedger.setOnClickListener { v ->
            HapticHelper.tick(v)
            dismiss()
            val ma = activity as? MainActivity ?: return@setOnClickListener
            if (TYPE_LOAN == entityType || TYPE_CREDIT_CARD == entityType) {
                val target = if ("CREDIT CARD".equals(entityName, ignoreCase = true) || TYPE_CREDIT_CARD == entityType) {
                    "CREDIT CARD"
                } else {
                    entityName
                }
                ma.openLedgerWithFilter(null, target)
            } else {
                ma.openLedgerWithFilter(entityName, null)
            }
        }

        binding.rvAccountTransactions.layoutManager = LinearLayoutManager(context)
        adapter = TransactionsAdapter().apply {
            setOnTransactionClickListener(::showTransactionDetailsModal)
            setOnTransactionDeleteClickListener(::confirmDeleteTransaction)
        }
        binding.rvAccountTransactions.adapter = adapter

        loadTransactions()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun openLockedAddTransaction() {
        val ctx = requireContext()
        if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
            FinMngrToast.showError(ctx, "You are not authorized")
            return
        }

        val sheet = when (entityType) {
            TYPE_CREDIT_CARD -> AddTransactionBottomSheet.newInstanceForCreditCard(entityName)
            TYPE_LOAN -> AddTransactionBottomSheet.newInstanceForLoan(entityName)
            else -> AddTransactionBottomSheet.newInstanceForAccount(entityName)
        }
        sheet.setOnTransactionAddedListener {
            loadTransactions()
            onDismissCallback?.run()
            (activity as? MainActivity)?.updateHeaderInfo()
        }
        sheet.show(childFragmentManager, "add_tx_locked")
    }

    private fun loadTransactions() {
        val b = _binding ?: return
        val ctx = requireContext()
        val db = FinanceRepository.getInstance(ctx).database
        if (db?.transactions == null) {
            showEmpty("No database loaded.")
            return
        }

        val isPrivate = ThemeManager.isPrivacyMode(ctx)
        adapter.setPrivacyMasked(isPrivate)

        val matching = ArrayList<Transaction>()
        var totalInflow = 0.0
        var totalOutflow = 0.0

        for (t in db.transactions) {
            val matches = when (entityType) {
                TYPE_CREDIT_CARD -> "CREDIT CARD".equals(t.loans?.trim().orEmpty(), ignoreCase = true) &&
                    t.taggedCreditCard?.trim().equals(entityName, ignoreCase = true)
                TYPE_LOAN -> t.loans?.trim().equals(entityName, ignoreCase = true)
                else -> t.account?.trim().equals(entityName, ignoreCase = true)
            }

            if (matches) {
                matching.add(t)
                val debitAmount = when {
                    t.debit != 0.0 -> t.debit
                    t.debitWithoutSign != 0.0 -> -t.debitWithoutSign
                    else -> 0.0
                }
                if (debitAmount < 0) totalOutflow += abs(debitAmount)
                totalInflow += t.credit
            }
        }

        b.tvSheetTxCount.text = "${matching.size} txns"
        b.tvSheetTotalInflow.text = if (isPrivate) formatCurrency(totalInflow) else "+${formatCurrency(totalInflow)}"
        b.tvSheetTotalOutflow.text = if (isPrivate) formatCurrency(totalOutflow) else "-${formatCurrency(totalOutflow)}"

        if (matching.isEmpty()) {
            b.rvAccountTransactions.visibility = View.GONE
            b.tvEmptyAccountTransactions.visibility = View.VISIBLE
            b.tvEmptyAccountTransactions.text = "No transactions recorded for $entityName."
        } else {
            matching.sortWith(Transaction.DATE_DESC_COMPARATOR)
            b.rvAccountTransactions.visibility = View.VISIBLE
            b.tvEmptyAccountTransactions.visibility = View.GONE
            adapter.setItems(matching)
        }
    }

    private fun showEmpty(msg: String) {
        val b = _binding ?: return
        b.rvAccountTransactions.visibility = View.GONE
        b.tvEmptyAccountTransactions.visibility = View.VISIBLE
        b.tvEmptyAccountTransactions.text = msg
    }

    private fun showTransactionDetailsModal(tx: Transaction) {
        if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
            FinMngrToast.showError(context, "You are not authorized")
            return
        }
        TransactionDetailsBottomSheet.newInstance(tx).apply {
            setOnTransactionDeleteRequestedListener(::confirmDeleteTransaction)
            setOnTransactionEditRequestedListener { editTx ->
                AddTransactionBottomSheet.newInstanceForEdit(editTx).apply {
                    setOnTransactionAddedListener {
                        if (isAdded) {
                            loadTransactions()
                            onDismissCallback?.run()
                            (activity as? MainActivity)?.updateHeaderInfo()
                        }
                    }
                }.show(this@AccountTransactionsBottomSheet.childFragmentManager, "EditTxModal")
            }
        }.show(childFragmentManager, "TxDetailsModal")
    }

    private fun confirmDeleteTransaction(tx: Transaction) {
        val ctx = requireContext()
        if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
            FinMngrToast.showError(ctx, "You are not authorized")
            return
        }

        var taggedCard = tx.taggedCreditCard?.trim().orEmpty()
        if (taggedCard.isEmpty() && "CREDIT CARD".equals(tx.loans?.trim().orEmpty(), ignoreCase = true)) {
            val db = FinanceRepository.getInstance(ctx).database
            if (db?.creditCards?.size == 1) {
                taggedCard = db.creditCards[0].cardName.orEmpty()
            }
        }

        val details = buildString {
            append(tx.displaySource ?: "")
            if (!tx.date.isNullOrEmpty()) append(" • ${tx.date}")
            if (!tx.subCategory.isNullOrEmpty()) append("\n${tx.subCategory}")
        }

        var message = "Are you sure you want to permanently delete this transaction from your Google Sheet?\n\n$details"
        if (taggedCard.isNotEmpty()) {
            var delta = if (tx.debitWithoutSign > 0) (tx.debitWithoutSign - tx.credit) else -tx.credit
            if (delta == 0.0 && tx.net != 0.0) delta = abs(tx.net)
            message += "\n\n💳 $taggedCard unbilled spend (${formatCurrency(delta)}) will be reversed."
        }

        FinMngrDialog.showDestructiveConfirmation(ctx, "Delete Transaction", message, "Delete") {
            adapter.markDeleting(tx.id.toLong())
            FinanceRepository.getInstance(ctx).deleteTransaction(
                tx.id,
                object : FinanceRepository.DataCallback {
                    override fun onLoaded(updatedDb: FinanceDatabase?) {
                        if (isAdded) {
                            adapter.unmarkDeleting(tx.id.toLong())
                            loadTransactions()
                            onDismissCallback?.run()
                            (activity as? MainActivity)?.updateHeaderInfo()
                        }
                    }

                    override fun onError(error: String?) {
                        if (isAdded) {
                            adapter.unmarkDeleting(tx.id.toLong())
                        }
                    }
                }
            )
        }
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)

    companion object {
        const val TYPE_ACCOUNT = "ACCOUNT"
        const val TYPE_LOAN = "LOAN"
        const val TYPE_CREDIT_CARD = "CREDIT_CARD"

        @JvmStatic
        @JvmOverloads
        fun newInstanceForAccount(accountName: String, balanceText: String = ""): AccountTransactionsBottomSheet =
            AccountTransactionsBottomSheet().apply {
                arguments = Bundle().apply {
                    putString("entity_type", TYPE_ACCOUNT)
                    putString("entity_name", accountName)
                    putString(
                        "entity_subtitle",
                        if (balanceText.isEmpty()) "Bank Account" else "Bank Account • Balance: $balanceText"
                    )
                }
            }

        @JvmStatic
        @JvmOverloads
        fun newInstanceForLoan(loanName: String, balanceText: String = ""): AccountTransactionsBottomSheet =
            AccountTransactionsBottomSheet().apply {
                arguments = Bundle().apply {
                    putString("entity_type", TYPE_LOAN)
                    putString("entity_name", loanName)
                    putString(
                        "entity_subtitle",
                        if (balanceText.isEmpty()) "Loan Account" else "Loan Account • Outstanding: $balanceText"
                    )
                }
            }

        @JvmStatic
        @JvmOverloads
        fun newInstanceForCreditCard(cardName: String, cardDetails: String = ""): AccountTransactionsBottomSheet =
            AccountTransactionsBottomSheet().apply {
                arguments = Bundle().apply {
                    putString("entity_type", TYPE_CREDIT_CARD)
                    putString("entity_name", cardName)
                    putString(
                        "entity_subtitle",
                        if (cardDetails.isEmpty()) "Credit Card" else "Credit Card • $cardDetails"
                    )
                }
            }
    }
}
