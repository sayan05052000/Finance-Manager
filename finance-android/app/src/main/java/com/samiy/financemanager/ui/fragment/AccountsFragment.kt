package com.samiy.financemanager.ui.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.samiy.financemanager.MainActivity
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.Loan
import com.samiy.financemanager.databinding.FragmentAccountsBinding
import com.samiy.financemanager.databinding.ItemAccountBinding
import com.samiy.financemanager.databinding.ItemCreditCardBinding
import com.samiy.financemanager.databinding.ItemGoalBinding
import com.samiy.financemanager.databinding.ItemLoanBinding
import com.samiy.financemanager.databinding.ItemPolicyBinding
import com.samiy.financemanager.ui.dialog.AccountTransactionsBottomSheet
import com.samiy.financemanager.ui.dialog.AddCreditCardBottomSheet
import com.samiy.financemanager.ui.dialog.AddGoalBottomSheet
import com.samiy.financemanager.ui.dialog.AddPolicyBottomSheet
import com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.EditCreditCardBottomSheet
import com.samiy.financemanager.ui.dialog.EditGoalBottomSheet
import com.samiy.financemanager.ui.dialog.EditPolicyBottomSheet
import com.samiy.financemanager.ui.dialog.FinMngrDialog
import com.samiy.financemanager.ui.dialog.GoalContributionBottomSheet
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.SwipeRefreshHelper
import com.samiy.financemanager.util.ThemeManager
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class AccountsFragment : Fragment() {

    private var _binding: FragmentAccountsBinding? = null
    private val binding get() = _binding!!

    private var currentSection = "ALL"
    private var isNonZeroOnly = false
    private var lastRenderedVersion = -1L
    private var lastRenderedPrivacy: Boolean? = null
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        isNonZeroOnly = requireContext().getSharedPreferences("prefs", Context.MODE_PRIVATE)
            .getBoolean("accounts_non_zero_only", false)
        updateToggleUI()

        binding.btnToggleNonZero.setOnClickListener { v ->
            HapticHelper.tick(v)
            isNonZeroOnly = !isNonZeroOnly
            requireContext().getSharedPreferences("prefs", Context.MODE_PRIVATE)
                .edit().putBoolean("accounts_non_zero_only", isNonZeroOnly).apply()
            updateToggleUI()
            populateBankAndLoanAccounts()
        }

        binding.btnSectionFilterAll.setOnClickListener { setSectionFilter("ALL") }
        binding.btnSectionFilterBanks.setOnClickListener { setSectionFilter("BANKS") }
        binding.btnSectionFilterInsurance.setOnClickListener { setSectionFilter("INSURANCE") }
        binding.btnSectionFilterCreditCards.setOnClickListener { setSectionFilter("CREDIT_CARDS") }
        binding.btnSectionFilterGoals.setOnClickListener { setSectionFilter("GOALS") }

        binding.btnAddCreditCard.setOnClickListener {
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                Toast.makeText(context, "You are not authorized to add credit cards.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AddCreditCardBottomSheet.newInstance().apply {
                setOnCreditCardAddedListener { onLocalDataUpdated() }
            }.show(childFragmentManager, "add_credit_card")
        }

        binding.btnAddPolicy.setOnClickListener {
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                Toast.makeText(context, "You are not authorized to add policies.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AddPolicyBottomSheet.newInstance().apply {
                setOnPolicyAddedListener(::onLocalDataUpdated)
            }.show(childFragmentManager, "add_policy")
        }

        binding.btnAddGoal.setOnClickListener {
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized) {
                Toast.makeText(context, "You are not authorized to add goals.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AddGoalBottomSheet.newInstance().apply {
                setOnGoalAddedListener { onLocalDataUpdated() }
            }.show(childFragmentManager, "add_goal")
        }

        binding.swipeRefreshAccounts.setOnRefreshListener { refreshData() }

        applySectionFilterUI()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                FinanceRepository.getInstance(requireContext()).databaseFlow.collect {
                    if (isAdded && _binding != null) {
                        populateUI()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SwipeRefreshHelper.stop(_binding?.swipeRefreshAccounts)
        populateUI()
    }

    override fun onStop() {
        super.onStop()
        SwipeRefreshHelper.stop(_binding?.swipeRefreshAccounts)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        lastRenderedVersion = -1L
        lastRenderedPrivacy = null
        _binding = null
    }

    private fun setSectionFilter(section: String) {
        currentSection = section
        applySectionFilterUI()
    }

    private fun applySectionFilterUI() {
        val b = _binding ?: return
        val ctx = context ?: return
        if (!isAdded) return

        val pills = listOf(
            b.btnSectionFilterAll,
            b.btnSectionFilterBanks,
            b.btnSectionFilterInsurance,
            b.btnSectionFilterCreditCards,
            b.btnSectionFilterGoals
        )
        pills.forEach {
            it.background = null
            it.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
        }

        fun highlight(tv: TextView) {
            tv.setBackgroundResource(R.drawable.bg_pill_emerald)
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_on_primary))
        }

        val showBanks = currentSection == "ALL" || currentSection == "BANKS"
        val showIns = currentSection == "ALL" || currentSection == "INSURANCE"
        val showCc = currentSection == "ALL" || currentSection == "CREDIT_CARDS"
        val showGoals = currentSection == "ALL" || currentSection == "GOALS"

        b.layoutSectionBanksAndLoans.visibility = if (showBanks) View.VISIBLE else View.GONE
        b.layoutSectionInsurance.visibility = if (showIns) View.VISIBLE else View.GONE
        b.layoutSectionCreditCards.visibility = if (showCc) View.VISIBLE else View.GONE
        b.layoutSectionGoals.visibility = if (showGoals) View.VISIBLE else View.GONE

        when (currentSection) {
            "BANKS" -> highlight(b.btnSectionFilterBanks)
            "INSURANCE" -> highlight(b.btnSectionFilterInsurance)
            "CREDIT_CARDS" -> highlight(b.btnSectionFilterCreditCards)
            "GOALS" -> highlight(b.btnSectionFilterGoals)
            else -> highlight(b.btnSectionFilterAll)
        }
    }

    private fun updateToggleUI() {
        val b = _binding ?: return
        val ctx = context ?: return
        if (!isAdded) return

        if (isNonZeroOnly) {
            b.btnToggleNonZero.setBackgroundResource(R.drawable.bg_chip_green)
            b.tvToggleNonZeroIcon.text = "● "
            b.tvToggleNonZeroIcon.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            b.tvToggleNonZeroText.text = "Showing Non-Zero Only"
            b.tvToggleNonZeroText.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
        } else {
            b.btnToggleNonZero.setBackgroundResource(R.drawable.bg_pill_dark)
            b.tvToggleNonZeroIcon.text = "○ "
            b.tvToggleNonZeroIcon.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            b.tvToggleNonZeroText.text = "Hide ₹0 Balances"
            b.tvToggleNonZeroText.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
        }
    }

    fun scrollToTop() {
        _binding?.scrollAccounts?.smoothScrollTo(0, 0)
    }

    fun populateUI() {
        val ctx = context ?: return
        val repo = FinanceRepository.getInstance(ctx)
        val db = repo.database ?: return
        val isPrivacy = ThemeManager.isPrivacyMode(ctx)
        val version = repo.databaseVersion
        if (lastRenderedVersion == version && lastRenderedPrivacy == isPrivacy) {
            return
        }
        lastRenderedVersion = version
        lastRenderedPrivacy = isPrivacy
        populateBankAndLoanAccounts()
        populateInsuranceFinancing(db)
        populateInsurancePolicies(db)
        populateCreditCards(db)
        populateGoals(db)
    }

    private fun populateBankAndLoanAccounts() {
        val b = _binding ?: return
        val ctx = context ?: return
        val db = FinanceRepository.getInstance(ctx).database ?: return
        val inflater = LayoutInflater.from(ctx)

        val totalBank = db.totalBankBalance
        b.tvTotalBankBalance.text = formatCurrency(totalBank)
        b.tvTotalBankBalance.setTextColor(
            ContextCompat.getColor(
                ctx,
                when {
                    totalBank > 0 -> R.color.green_mint
                    totalBank < 0 -> R.color.red_rose
                    else -> R.color.text_secondary
                }
            )
        )

        b.layoutBankAccountsList.removeAllViews()
        var visibleBankCount = 0
        db.accounts?.forEach { a ->
            if (isNonZeroOnly && abs(a.currentBalance) < 0.01) return@forEach
            visibleBankCount++
            val row = ItemAccountBinding.inflate(inflater, b.layoutBankAccountsList, false)
            row.tvAccountName.text = a.name
            row.tvAccountBalance.text = formatCurrency(a.currentBalance)
            row.tvAccountBalance.setTextColor(
                ContextCompat.getColor(
                    ctx,
                    when {
                        a.currentBalance > 0 -> R.color.green_mint
                        a.currentBalance < 0 -> R.color.red_rose
                        else -> R.color.text_secondary
                    }
                )
            )
            val txCount = db.transactions?.count {
                it != null && it.account != null && it.account.trim().equals(a.name.trim(), ignoreCase = true)
            } ?: 0
            row.tvAccountTxCount.text = "$txCount txs"

            row.btnViewAccountTransactions.setOnClickListener {
                AccountTransactionsBottomSheet.newInstanceForAccount(a.name).apply {
                    setOnDismissCallback(::onLocalDataUpdated)
                }.show(childFragmentManager, "txs_acc_${a.name}")
            }
            row.btnAddAccountTransaction.setOnClickListener {
                if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                    FinMngrToast.showError(ctx, "You are not authorized")
                    return@setOnClickListener
                }
                AddTransactionBottomSheet.newInstanceForAccount(a.name).apply {
                    setListener(::onLocalDataUpdated)
                }.show(childFragmentManager, "add_tx_acc_${a.name}")
            }
            b.layoutBankAccountsList.addView(row.root)
        }
        if (visibleBankCount == 0 && isNonZeroOnly) {
            addEmptyNote(ctx, b.layoutBankAccountsList, "No bank accounts with non-zero balances.")
        }

        val debtLoans = ArrayList<Loan>()
        val receivableLoans = ArrayList<Loan>()
        val ledgerLoans = ArrayList<Loan>()
        db.loans?.forEach { l ->
            when {
                l == null -> Unit
                l.isDebt -> debtLoans.add(l)
                l.outstanding > 0 -> receivableLoans.add(l)
                else -> ledgerLoans.add(l)
            }
        }

        val totalDebt = db.totalLoanDebt
        b.tvTotalLoanDebt.text = formatCurrency(totalDebt)
        b.tvTotalLoanDebt.setTextColor(
            ContextCompat.getColor(ctx, if (totalDebt > 0) R.color.red_rose else R.color.green_mint)
        )

        b.layoutLoanAccountsList.removeAllViews()
        var visibleDebtCount = 0
        for (l in debtLoans) {
            val ccAmount = abs(l.outstanding)
            val isCc = "CREDIT CARD".equals(l.name?.trim(), ignoreCase = true)
            val ccPayBal = if (isCc) db.creditCardPaymentBalance else 0.0
            val due = if (isCc) kotlin.math.max(0.0, kotlin.math.round((ccAmount - ccPayBal) * 100.0) / 100.0) else ccAmount
            if (isNonZeroOnly && ccAmount < 0.01) continue
            visibleDebtCount++

            val row = createLoanRowBinding(inflater, b.layoutLoanAccountsList, db, l, ctx)
            if (isCc) {
                row.tvLoanBadge.text = "Payment Bal: ${formatCurrency(ccPayBal)} • Due: ${formatCurrency(due)}"
                row.tvLoanBadge.setTextColor(ContextCompat.getColor(ctx, if (due > 0) R.color.amber_gold else R.color.green_mint))
            } else {
                row.tvLoanBadge.text = "Actual Loan (Debt)"
                row.tvLoanBadge.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            }
            row.tvLoanOutstanding.text = formatCurrency(ccAmount)
            row.tvLoanOutstanding.setTextColor(ContextCompat.getColor(ctx, if (ccAmount > 0) R.color.red_rose else R.color.green_mint))
            val balSheetText = if (isCc) "${formatCurrency(ccAmount)} • Due: ${formatCurrency(due)}" else formatCurrency(ccAmount)
            row.btnViewLoanTransactions.setOnClickListener {
                AccountTransactionsBottomSheet.newInstanceForLoan(l.name, balSheetText).apply {
                    setOnDismissCallback(::onLocalDataUpdated)
                }.show(childFragmentManager, "txs_loan_${l.name}")
            }
            b.layoutLoanAccountsList.addView(row.root)
        }
        if (visibleDebtCount == 0 && isNonZeroOnly) {
            addEmptyNote(ctx, b.layoutLoanAccountsList, "No loan accounts with non-zero balances.")
        }

        val totalReceivables = db.totalReceivables
        b.tvTotalReceivables.text = "+${formatCurrency(totalReceivables)}"
        b.tvTotalReceivables.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))

        b.layoutReceivablesList.removeAllViews()
        var visibleRecCount = 0
        for (l in receivableLoans) {
            if (isNonZeroOnly && l.outstanding < 0.01) continue
            visibleRecCount++
            val row = createLoanRowBinding(inflater, b.layoutReceivablesList, db, l, ctx)
            row.tvLoanBadge.text = "Receivable"
            row.tvLoanBadge.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            row.tvLoanBadge.setBackgroundResource(R.drawable.bg_chip_green)
            row.tvLoanOutstanding.text = "+${formatCurrency(l.outstanding)}"
            row.tvLoanOutstanding.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            row.btnViewLoanTransactions.setOnClickListener {
                AccountTransactionsBottomSheet.newInstanceForLoan(l.name, "+${formatCurrency(l.outstanding)}").apply {
                    setOnDismissCallback(::onLocalDataUpdated)
                }.show(childFragmentManager, "txs_rec_${l.name}")
            }
            b.layoutReceivablesList.addView(row.root)
        }
        if (visibleRecCount == 0 && isNonZeroOnly) {
            addEmptyNote(ctx, b.layoutReceivablesList, "No receivables with non-zero balances.")
        }

        val totalLedgers = db.totalLedgers
        b.tvTotalLedgers.text = "-${formatCurrency(totalLedgers)}"
        b.tvTotalLedgers.setTextColor(
            ContextCompat.getColor(ctx, if (totalLedgers > 0) R.color.red_rose else R.color.text_secondary)
        )

        b.layoutLedgersList.removeAllViews()
        var visibleLedgerCount = 0
        for (l in ledgerLoans) {
            if (isNonZeroOnly && abs(l.outstanding) < 0.01) continue
            visibleLedgerCount++
            val row = createLoanRowBinding(inflater, b.layoutLedgersList, db, l, ctx)
            val balText: String
            if (l.outstanding < -0.001) {
                row.tvLoanBadge.text = "Ledger (Owed)"
                row.tvLoanBadge.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
                row.tvLoanBadge.setBackgroundResource(R.drawable.bg_badge_red)
                balText = "-${formatCurrency(abs(l.outstanding))}"
                row.tvLoanOutstanding.text = balText
                row.tvLoanOutstanding.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            } else {
                row.tvLoanBadge.text = "Settled"
                row.tvLoanBadge.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                row.tvLoanBadge.setBackgroundResource(R.drawable.bg_pill_dark)
                balText = formatCurrency(0.0)
                row.tvLoanOutstanding.text = balText
                row.tvLoanOutstanding.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            }
            row.btnViewLoanTransactions.setOnClickListener {
                AccountTransactionsBottomSheet.newInstanceForLoan(l.name, balText).apply {
                    setOnDismissCallback(::onLocalDataUpdated)
                }.show(childFragmentManager, "txs_ledger_${l.name}")
            }
            b.layoutLedgersList.addView(row.root)
        }
        if (visibleLedgerCount == 0 && isNonZeroOnly) {
            addEmptyNote(ctx, b.layoutLedgersList, "No ledger accounts with non-zero balances.")
        }
    }

    private fun createLoanRowBinding(
        inflater: LayoutInflater,
        parent: LinearLayout,
        db: FinanceDatabase,
        l: Loan,
        ctx: Context
    ): ItemLoanBinding {
        val row = ItemLoanBinding.inflate(inflater, parent, false)
        row.tvLoanName.text = l.name
        val txCount = db.transactions?.count {
            it != null && it.loans != null && it.loans.trim().equals(l.name.trim(), ignoreCase = true)
        } ?: 0
        row.tvLoanTxCount.text = "$txCount txs"
        row.btnAddLoanTransaction.setOnClickListener {
            if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                FinMngrToast.showError(ctx, "You are not authorized")
                return@setOnClickListener
            }
            AddTransactionBottomSheet.newInstanceForLoan(l.name).apply {
                setListener(::onLocalDataUpdated)
            }.show(childFragmentManager, "add_tx_loan_${l.name}")
        }
        return row
    }

    private fun populateInsuranceFinancing(db: FinanceDatabase) {
        val b = _binding ?: return
        val ctx = context ?: return

        val totalPremiums = db.totalAnnualInsurancePremiums
        val healthGoal = db.healthAndLifeInsuranceGoal
        val goalFunded = healthGoal?.currentAmount ?: 0.0
        val goalTarget = healthGoal?.targetAmount ?: 0.0

        b.tvTotalInsurancePremiums.text = formatCurrency(totalPremiums)
        b.tvGoalFundedAmount.text = formatCurrency(goalFunded)
        b.tvGoalTargetAmount.text = formatCurrency(goalTarget)

        val pctFunded = if (totalPremiums > 0) (goalFunded / totalPremiums) * 100.0 else 0.0
        b.pbInsuranceFinancing.progress = pctFunded.roundToInt().coerceAtMost(100)
        b.tvFinancingPercentBadge.text = String.format(Locale.US, "%.1f%% Funded", pctFunded)

        if (pctFunded >= 100.0) {
            b.tvFinancingPercentBadge.setBackgroundResource(R.drawable.bg_badge_good)
            b.tvFinancingPercentBadge.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            b.tvFinancingRemainingNote.text = "Annual insurance premiums are 100% funded by your Health & Life Goal!"
            b.tvFinancingRemainingNote.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
        } else {
            b.tvFinancingPercentBadge.setBackgroundResource(R.drawable.bg_badge_amber)
            b.tvFinancingPercentBadge.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
            val remaining = kotlin.math.max(0.0, totalPremiums - goalFunded)
            b.tvFinancingRemainingNote.text =
                "${formatCurrency(remaining)} remaining in goal to fully fund annual premiums"
            b.tvFinancingRemainingNote.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
        }
    }

    private fun populateInsurancePolicies(db: FinanceDatabase) {
        val b = _binding ?: return
        val ctx = context ?: return
        b.layoutInsurancePoliciesList.removeAllViews()

        if (db.insurance.isNullOrEmpty()) {
            addEmptyNote(ctx, b.layoutInsurancePoliciesList, "No insurance policies recorded.")
            return
        }

        val inflater = LayoutInflater.from(ctx)
        for (p in db.insurance) {
            val row = ItemPolicyBinding.inflate(inflater, b.layoutInsurancePoliciesList, false)
            val subCat = p.subCategory?.trim()?.takeIf { it.isNotEmpty() } ?: "Insurance"
            row.tvPolicySubCategory.text = subCat

            val subUpper = subCat.uppercase(Locale.ROOT)
            when {
                subUpper.contains("HEALTH") -> {
                    row.tvPolicySubCategory.setBackgroundResource(R.drawable.bg_chip_green)
                    row.tvPolicySubCategory.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                }
                subUpper.contains("TATA") || subUpper.contains("TERM") -> {
                    row.tvPolicySubCategory.setBackgroundResource(R.drawable.bg_chip_blue)
                    row.tvPolicySubCategory.setTextColor(ContextCompat.getColor(ctx, R.color.blue_sky))
                }
                else -> {
                    row.tvPolicySubCategory.setBackgroundResource(R.drawable.bg_badge_amber)
                    row.tvPolicySubCategory.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
                }
            }

            row.tvPolicyNumber.text = p.policyNumber ?: "Unknown Policy"
            val cat = p.category?.trim() ?: ""
            if (cat.isNotEmpty() && !cat.equals("Insurance", ignoreCase = true) && !cat.equals(subCat, ignoreCase = true)) {
                row.tvPolicyCategory.text = cat
                row.tvPolicyCategory.visibility = View.VISIBLE
            } else {
                row.tvPolicyCategory.visibility = View.GONE
            }

            row.tvPolicyPremium.text = formatCurrency(p.premiumAmount)
            val isMatured = EditPolicyBottomSheet.isPolicyFullyPaidOrMatured(p)

            if (isMatured) {
                row.tvPolicyDueDateLabel.text = "Policy Status"
                row.tvPolicyDueDate.text = "Stopped / Fully Paid"
                row.tvPolicyDueDate.setBackgroundResource(R.drawable.bg_badge_good)
                row.tvPolicyDueDate.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            } else {
                row.tvPolicyDueDateLabel.text = "Next Due Date"
                val due = p.dueDate?.trim() ?: ""
                if (due.isNotEmpty()) {
                    row.tvPolicyDueDate.text = due
                    row.tvPolicyDueDate.setBackgroundResource(R.drawable.bg_badge_amber)
                    row.tvPolicyDueDate.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
                } else {
                    row.tvPolicyDueDate.text = "No Due Date"
                    row.tvPolicyDueDate.setBackgroundResource(R.drawable.bg_pill_dark)
                    row.tvPolicyDueDate.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                }
            }
            row.tvPolicyDueDate.visibility = View.VISIBLE

            row.tvPolicyLastPaid.text = if (!p.lastPaid.isNullOrBlank()) "Last Paid: ${p.lastPaid}" else "Last Paid: N/A"
            if (p.sumAssured > 0) {
                row.tvPolicySumAssured.text = "Sum Assured: ${formatCurrency(p.sumAssured)}"
                row.tvPolicySumAssured.visibility = View.VISIBLE
            } else {
                row.tvPolicySumAssured.visibility = View.GONE
            }

            val mat = p.lastDate?.trim() ?: ""
            val rem = p.installmentsRemaining?.trim() ?: ""
            when {
                mat.isNotEmpty() -> {
                    row.tvPolicyInstallments.text = if (rem.isNotEmpty()) "Maturity: $mat • Rem: $rem" else "Maturity: $mat"
                    row.tvPolicyInstallments.visibility = View.VISIBLE
                }
                rem.isNotEmpty() -> {
                    row.tvPolicyInstallments.text = "Installments Remaining: $rem"
                    row.tvPolicyInstallments.visibility = View.VISIBLE
                }
                else -> row.tvPolicyInstallments.visibility = View.GONE
            }

            if (!p.notes.isNullOrBlank()) {
                row.tvPolicyNotes.text = "Note: ${p.notes}"
                row.tvPolicyNotes.visibility = View.VISIBLE
            } else {
                row.tvPolicyNotes.visibility = View.GONE
            }

            if (isMatured) {
                row.btnMarkPolicyPaidQuick.visibility = View.GONE
                row.tvPolicyMaturedBadge.visibility = View.VISIBLE
            } else {
                row.tvPolicyMaturedBadge.visibility = View.GONE
                row.btnMarkPolicyPaidQuick.visibility = View.VISIBLE
                row.btnMarkPolicyPaidQuick.setOnClickListener {
                    if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                        Toast.makeText(ctx, "You are not authorized to update policies.", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    EditPolicyBottomSheet.newInstance(p, true).apply {
                        setOnPolicyUpdatedListener(::onLocalDataUpdated)
                    }.show(childFragmentManager, "mark_paid_${p.policyNumber}")
                }
            }

            row.btnEditPolicyDates.setOnClickListener {
                if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                    Toast.makeText(ctx, "You are not authorized to update policies.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                EditPolicyBottomSheet.newInstance(p).apply {
                    setOnPolicyUpdatedListener(::onLocalDataUpdated)
                }.show(childFragmentManager, "edit_policy_${p.policyNumber}")
            }

            b.layoutInsurancePoliciesList.addView(row.root)
        }
    }

    private fun populateCreditCards(db: FinanceDatabase) {
        val b = _binding ?: return
        val ctx = context ?: return
        b.layoutCreditCardsList.removeAllViews()

        if (db.creditCards.isNullOrEmpty()) {
            addEmptyNote(ctx, b.layoutCreditCardsList, "No credit cards recorded.")
            return
        }

        b.tvCreditCardsSummary.text =
            "Total Billed: ${formatCurrency(db.totalCreditCardBilledAmount)} • Total Unbilled: ${formatCurrency(db.totalCreditCardUnbilledAmount)}"

        val inflater = LayoutInflater.from(ctx)
        for (card in db.creditCards) {
            if (card == null) continue
            val row = ItemCreditCardBinding.inflate(inflater, b.layoutCreditCardsList, false)

            val cardTxCount = db.transactions?.count {
                it != null && it.taggedCreditCard != null &&
                    it.taggedCreditCard.trim().equals(card.cardName.trim(), ignoreCase = true)
            } ?: 0
            row.btnViewCardTransactions.text = "📜 Tagged Txs ($cardTxCount)"

            row.btnViewCardTransactions.setOnClickListener {
                AccountTransactionsBottomSheet.newInstanceForCreditCard(card.cardName).apply {
                    setOnDismissCallback(::onLocalDataUpdated)
                }.show(childFragmentManager, "txs_card_${card.cardName}")
            }

            row.btnAddCardTransaction.setOnClickListener {
                if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                    FinMngrToast.showError(ctx, "You are not authorized")
                    return@setOnClickListener
                }
                AddTransactionBottomSheet.newInstanceForCreditCard(card.cardName).apply {
                    setListener(::onLocalDataUpdated)
                }.show(childFragmentManager, "add_tx_card_${card.cardName}")
            }

            row.tvCreditCardName.text = card.cardName ?: "Credit Card"
            row.tvCreditCardBilledAmount.text = formatCurrency(card.billedAmount)
            row.tvCreditCardUnbilledAmount.text = formatCurrency(card.unbilledAmount)
            row.tvCreditCardDueDate.text =
                if (!card.dueDate.isNullOrBlank()) "Due Date: ${card.dueDate.trim()}" else "Due Date: N/A"
            row.tvCreditCardLastPaid.text =
                if (!card.lastPaid.isNullOrBlank()) "Last Paid: ${card.lastPaid.trim()}" else "Last Paid: N/A"

            styleCardStatus(ctx, row, card)

            if (card.unbilledAmount > 0) {
                row.btnMarkBillGenerated.visibility = View.VISIBLE
                row.btnMarkBillGenerated.setOnClickListener {
                    if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                        FinMngrToast.showError(ctx, "You are not authorized")
                        return@setOnClickListener
                    }
                    val amountToBill = card.unbilledAmount
                    FinMngrDialog.showConfirmation(
                        ctx,
                        "Mark Bill Generated for ${card.cardName}?",
                        "This will set the Billed Amount to ${formatCurrency(amountToBill)} (the current unbilled spending), and reset Unbilled Spends to ₹0.",
                        "Yes, Generate Bill"
                    ) {
                        FinanceRepository.getInstance(ctx).markCreditCardBillGenerated(
                            card,
                            object : FinanceRepository.DataCallback {
                                override fun onLoaded(updatedDb: FinanceDatabase?) {
                                    if (isAdded) {
                                        FinMngrToast.showSuccess(ctx, "Bill generated locally for ${card.cardName} — Tap Sync to push")
                                        onLocalDataUpdated()
                                    }
                                }

                                override fun onError(error: String?) {
                                    if (isAdded) FinMngrToast.showError(ctx, error)
                                }
                            }
                        )
                    }
                }
            } else {
                row.btnMarkBillGenerated.visibility = View.GONE
            }

            row.btnEditCreditCard.setOnClickListener {
                if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                    FinMngrToast.showError(ctx, "You are not authorized")
                    return@setOnClickListener
                }
                EditCreditCardBottomSheet.newInstance(card).apply {
                    setOnCreditCardUpdatedListener(::onLocalDataUpdated)
                }.show(childFragmentManager, "edit_card_${card.cardName}")
            }

            b.layoutCreditCardsList.addView(row.root)
        }
    }

    private fun styleCardStatus(ctx: Context, row: ItemCreditCardBinding, card: CreditCard) {
        if (card.billedAmount <= 0) {
            row.tvCreditCardStatusBadge.text = "Paid"
            row.tvCreditCardStatusBadge.setBackgroundResource(R.drawable.bg_chip_green)
            row.tvCreditCardStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            row.btnMarkCreditCardPaidQuick.visibility = View.GONE
            return
        }

        val days = card.daysRemaining
        when {
            days == null -> {
                row.tvCreditCardStatusBadge.text = "Unpaid"
                row.tvCreditCardStatusBadge.setBackgroundResource(R.drawable.bg_pill_dark)
                row.tvCreditCardStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            }
            days == 0 -> {
                row.tvCreditCardStatusBadge.text = "🚨 Due TODAY"
                row.tvCreditCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_red)
                row.tvCreditCardStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            }
            days == 1 -> {
                row.tvCreditCardStatusBadge.text = "⚠️ Due Tomorrow (1d)"
                row.tvCreditCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                row.tvCreditCardStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
            }
            days in 2..14 -> {
                row.tvCreditCardStatusBadge.text = "⏳ Due in ${days}d"
                row.tvCreditCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                row.tvCreditCardStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
            }
            days < 0 -> {
                row.tvCreditCardStatusBadge.text = "🚨 Overdue (${abs(days)}d)"
                row.tvCreditCardStatusBadge.setBackgroundResource(R.drawable.bg_badge_red)
                row.tvCreditCardStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            }
            else -> {
                row.tvCreditCardStatusBadge.text = "Unpaid (${days}d)"
                row.tvCreditCardStatusBadge.setBackgroundResource(R.drawable.bg_pill_dark)
                row.tvCreditCardStatusBadge.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
            }
        }

        row.btnMarkCreditCardPaidQuick.visibility = View.VISIBLE
        row.btnMarkCreditCardPaidQuick.setOnClickListener { v ->
            HapticHelper.tick(v)
            if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                FinMngrToast.showError(ctx, "You are not authorized")
                return@setOnClickListener
            }
            val billedPaid = card.billedAmount
            FinMngrDialog.showConfirmation(
                ctx,
                "Mark ${card.cardName} as Paid?",
                "This will set the billed amount (${formatCurrency(billedPaid)}) to ₹0, automatically advance the due date by 1 month, and record today as the paid date in Google Sheets.",
                "Yes, Mark Paid"
            ) {
                HapticHelper.confirm(v)
                FinanceRepository.getInstance(ctx).markCreditCardPaid(
                    card,
                    object : FinanceRepository.DataCallback {
                        override fun onLoaded(updatedDb: FinanceDatabase?) {
                            if (isAdded) {
                                FinMngrToast.showSuccess(ctx, "${card.cardName} marked Paid locally — Tap Sync to push")
                                onLocalDataUpdated()
                            }
                        }

                        override fun onError(error: String?) {
                            if (isAdded) FinMngrToast.showError(ctx, error)
                        }
                    }
                )
            }
        }
    }

    private fun populateGoals(db: FinanceDatabase) {
        val b = _binding ?: return
        val ctx = context ?: return
        b.layoutGoalsList.removeAllViews()

        if (db.goals.isNullOrEmpty()) {
            addEmptyNote(ctx, b.layoutGoalsList, "No financial goals configured.")
            return
        }

        val inflater = LayoutInflater.from(ctx)
        for (g in db.goals) {
            val row = ItemGoalBinding.inflate(inflater, b.layoutGoalsList, false)
            row.btnEditGoal.setOnClickListener {
                EditGoalBottomSheet.newInstance(g).apply {
                    setOnGoalUpdatedListener { populateUI() }
                }.show(childFragmentManager, "edit_goal_${g.name}")
            }

            row.tvGoalName.text = g.name ?: "Financial Goal"
            row.tvGoalCurrentAmount.text = formatCurrency(g.currentAmount)
            row.tvGoalTargetAmount.text = formatCurrency(g.targetAmount)
            row.pbGoalProgress.progress = g.achievedPercent.roundToInt().coerceAtMost(100)
            row.tvGoalAchievedPercent.text = String.format(Locale.US, "%.1f%% Achieved", g.achievedPercent)
            row.tvGoalSavingAllocation.text = g.contributionSummary

            val openContrib = View.OnClickListener {
                GoalContributionBottomSheet.newInstance(g).show(childFragmentManager, "contrib_${g.name}")
            }
            row.btnViewContribution.setOnClickListener(openContrib)
            row.tvGoalSavingAllocation.setOnClickListener(openContrib)

            row.btnRemoveGoal.setOnClickListener {
                FinMngrDialog.showDestructiveConfirmation(
                    ctx,
                    "Remove Goal",
                    "Are you sure you want to remove goal \"${g.name}\"? This will delete this goal from your Goals tracker and Google Sheets.",
                    "Remove"
                ) {
                    FinanceRepository.getInstance(ctx).deleteGoal(
                        g.name,
                        object : FinanceRepository.DataCallback {
                            override fun onLoaded(updatedDb: FinanceDatabase?) {
                                if (isAdded) {
                                    onLocalDataUpdated()
                                    FinMngrToast.showSuccess(ctx, "Goal \"${g.name}\" removed locally — Tap Sync to push")
                                }
                            }

                            override fun onError(error: String?) {
                                if (isAdded) {
                                    populateUI()
                                    FinMngrToast.showError(ctx, error)
                                }
                            }
                        }
                    )
                }
            }

            b.layoutGoalsList.addView(row.root)
        }
    }

    private fun addEmptyNote(ctx: Context, container: LinearLayout, message: String) {
        container.addView(
            TextView(ctx).apply {
                text = message
                setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
                textSize = 12f
                setPadding(0, 16, 0, 16)
            }
        )
    }

    private fun onLocalDataUpdated() {
        if (!isAdded) return
        (activity as? MainActivity)?.updateHeaderInfo()
        populateUI()
    }

    private fun refreshData() {
        FinanceRepository.getInstance(requireContext()).syncWithGoogleSheets(
            true,
            object : FinanceRepository.DataCallback {
                override fun onLoaded(db: FinanceDatabase?) {
                    SwipeRefreshHelper.stop(_binding?.swipeRefreshAccounts)
                    if (isAdded) {
                        populateUI()
                        FinMngrToast.showSuccess(context, "Synced with Google Sheet")
                    }
                }

                override fun onError(error: String?) {
                    SwipeRefreshHelper.stop(_binding?.swipeRefreshAccounts)
                    if (isAdded) FinMngrToast.showError(context, "Sync failed: $error")
                }
            }
        )
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)
}
