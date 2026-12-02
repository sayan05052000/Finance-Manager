package com.samiy.financemanager.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.samiy.financemanager.MainActivity
import com.samiy.financemanager.R
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.CurrentCycle
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.databinding.FragmentOverviewBinding
import com.samiy.financemanager.databinding.ItemDueReminderBinding
import com.samiy.financemanager.ui.dialog.AddMutualFundTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.EditCreditCardBottomSheet
import com.samiy.financemanager.ui.dialog.EditPolicyBottomSheet
import com.samiy.financemanager.util.FinMngrToast
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.ReminderNotificationManager
import com.samiy.financemanager.util.SwipeRefreshHelper
import com.samiy.financemanager.util.ThemeManager
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class OverviewFragment : Fragment() {

    private var _binding: FragmentOverviewBinding? = null
    private val binding get() = _binding!!
    private var lastRenderedVersion = -1L
    private var lastRenderedPrivacy: Boolean? = null

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOverviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnOverviewAddTx.setOnClickListener { v ->
            HapticHelper.tick(v)
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized()) {
                FinMngrToast.showError(context, "You are not authorized")
                return@setOnClickListener
            }
            AddTransactionBottomSheet().apply {
                setListener(::onLocalDataUpdated)
            }.show(childFragmentManager, "AddTxDialog")
        }

        binding.btnOverviewAddMfTx.setOnClickListener { v ->
            HapticHelper.tick(v)
            if (!GoogleAuthManager.getInstance(requireContext()).isAuthorized()) {
                FinMngrToast.showError(context, "You are not authorized")
                return@setOnClickListener
            }
            AddMutualFundTransactionBottomSheet().apply {
                setListener(::onLocalDataUpdated)
            }.show(childFragmentManager, "AddMfTxDialog")
        }

        binding.swipeRefresh.setOnRefreshListener { refreshData() }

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
        SwipeRefreshHelper.stop(_binding?.swipeRefresh)
        populateUI()
    }

    override fun onStop() {
        super.onStop()
        SwipeRefreshHelper.stop(_binding?.swipeRefresh)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        lastRenderedVersion = -1L
        lastRenderedPrivacy = null
        _binding = null
    }

    fun scrollToTop() {
        _binding?.scrollOverview?.smoothScrollTo(0, 0)
    }

    fun populateUI() {
        val b = _binding ?: return
        val ctx = context ?: return
        val repo = FinanceRepository.getInstance(ctx)
        val db = repo.database
        if (db == null) {
            b.layoutOverviewSkeleton.visibility = View.VISIBLE
            return
        }
        b.layoutOverviewSkeleton.visibility = View.GONE

        val isPrivacy = ThemeManager.isPrivacyMode(ctx)
        val version = repo.databaseVersion
        if (lastRenderedVersion == version && lastRenderedPrivacy == isPrivacy) {
            return
        }
        lastRenderedVersion = version
        lastRenderedPrivacy = isPrivacy

        val netWorth = db.estimatedNetWorth
        val bankBalances = db.totalBankBalance
        val assets = db.portfolioSummary?.currentValuation ?: 0.0
        val loanDebt = db.totalLoanDebt

        b.tvNetWorthValue.text = formatCurrency(netWorth)
        b.tvNetWorthValue.setTextColor(
            ContextCompat.getColor(ctx, if (netWorth >= 0) R.color.green_mint else R.color.red_rose)
        )
        b.tvBankBalancesValue.text = formatCurrency(bankBalances)
        b.tvBankBalancesValue.setTextColor(
            ContextCompat.getColor(
                ctx,
                when {
                    bankBalances > 0 -> R.color.green_mint
                    bankBalances < 0 -> R.color.red_rose
                    else -> R.color.text_secondary
                }
            )
        )
        b.tvBankAccountsCount.text =
            if (db.accounts != null) "${db.accounts.size} Accounts (Loans Excluded)" else "0 Accounts"

        b.tvAssetsValue.text = formatCurrency(assets)
        val holdingsCount = db.holdings?.size ?: 13
        b.tvHoldingsCountText.text = "$holdingsCount Active Holdings"

        b.tvLoanDebtValue.text = formatCurrency(loanDebt)
        b.tvLoanDebtValue.setTextColor(
            ContextCompat.getColor(ctx, if (loanDebt > 0) R.color.red_rose else R.color.green_mint)
        )

        val cycle = db.currentCycle ?: CurrentCycle()
        b.tvBudgetSpentText.text = "Budget: ${formatCurrency(cycle.budget)} – Spent: ${formatCurrency(cycle.totalSpend)}"

        b.tvCycleHeaderTitle.text = "✨ Cycle Snapshot Metrics (${cycle.cycleMonth})"
        b.tvCycleDates.text = "Active cycle: ${cycle.cycleStart} – ${cycle.cycleEnd} • ${cycle.daysLeft} Days Remaining"
        b.tvCycleRemainder.text = formatCurrency(cycle.remainder)
        b.tvCycleDaily.text = "${formatCurrency(cycle.canSpendPerDay)}/day"
        b.tvCycleInterest.text = formatCurrency(cycle.interestThisCycle)
        b.tvCycleReceivables.text = formatCurrency(cycle.totalReceivables)

        populateDueReminders(b, db)

        b.layoutSubCategoriesContainer.removeAllViews()
        cycle.subCategories?.forEach { sc ->
            val item = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card)
                setPadding(32, 24, 32, 24)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 16) }
            }

            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            val name = TextView(ctx).apply {
                text = sc.name
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
            }
            val amt = TextView(ctx).apply {
                text = "${formatCurrency(sc.amount)} (${String.format(Locale.US, "%.1f", sc.percentage)}%)"
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                textSize = 13f
            }

            row.addView(name)
            row.addView(amt)
            item.addView(row)
            b.layoutSubCategoriesContainer.addView(item)
        }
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
                    SwipeRefreshHelper.stop(_binding?.swipeRefresh)
                    if (isAdded) {
                        populateUI()
                        FinMngrToast.showSuccess(context, "Synced with Google Sheet")
                    }
                }

                override fun onError(error: String?) {
                    SwipeRefreshHelper.stop(_binding?.swipeRefresh)
                    if (isAdded) {
                        FinMngrToast.showError(context, "Sync failed: $error")
                    }
                }
            }
        )
    }

    private fun formatCurrency(amount: Double): String =
        ThemeManager.formatInr(context, amount, currencyFormat)

    private fun populateDueReminders(b: FragmentOverviewBinding, db: FinanceDatabase) {
        val ctx = context ?: return
        b.layoutDueRemindersList.removeAllViews()
        var reminderCount = 0
        val inflater = LayoutInflater.from(ctx)

        db.insurance?.forEach { p ->
            if (p == null || !p.isLicOrTataAia) return@forEach
            if (EditPolicyBottomSheet.isPolicyFullyPaidOrMatured(p)) return@forEach
            val days = p.daysRemaining
            if (days != null && days in 0..14) {
                reminderCount++
                val itemBinding = ItemDueReminderBinding.inflate(inflater, b.layoutDueRemindersList, false)
                itemBinding.tvReminderTypeBadge.text = "🛡️ POLICY PREMIUM"
                itemBinding.tvReminderTypeBadge.setBackgroundResource(R.drawable.bg_chip_blue)
                itemBinding.tvReminderTypeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.blue_sky))
                styleDaysBadge(ctx, itemBinding.tvReminderDaysCounter, days)

                val name = p.subCategory?.trim()?.takeIf { it.isNotEmpty() } ?: "Insurance Policy"
                itemBinding.tvReminderTitle.text = "$name (${p.policyNumber})"
                val mat = p.lastDate?.takeIf { it.isNotEmpty() }?.let { " • Maturity: $it" } ?: ""
                itemBinding.tvReminderSubtitle.text = "Due Date: ${p.dueDate}$mat"
                itemBinding.tvReminderAmount.text = formatCurrency(p.premiumAmount)

                itemBinding.root.setOnClickListener {
                    if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                        FinMngrToast.showError(ctx, "You are not authorized")
                        return@setOnClickListener
                    }
                    EditPolicyBottomSheet.newInstance(p).apply {
                        setOnPolicyUpdatedListener(::onLocalDataUpdated)
                    }.show(childFragmentManager, "reminder_policy_${p.policyNumber}")
                }
                b.layoutDueRemindersList.addView(itemBinding.root)
            }
        }

        db.creditCards?.forEach { c ->
            if (c == null || c.billedAmount <= 0) return@forEach
            val days = c.daysRemaining
            if (days != null && days in 0..14) {
                reminderCount++
                val itemBinding = ItemDueReminderBinding.inflate(inflater, b.layoutDueRemindersList, false)
                itemBinding.tvReminderTypeBadge.text = "💳 CREDIT CARD BILL"
                itemBinding.tvReminderTypeBadge.setBackgroundResource(R.drawable.bg_chip_green)
                itemBinding.tvReminderTypeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
                styleDaysBadge(ctx, itemBinding.tvReminderDaysCounter, days)

                itemBinding.tvReminderTitle.text = c.cardName
                itemBinding.tvReminderSubtitle.text =
                    "Due Date: ${c.dueDate} • Unbilled: ${formatCurrency(c.unbilledAmount)}"
                itemBinding.tvReminderAmount.text = formatCurrency(c.billedAmount)

                itemBinding.root.setOnClickListener {
                    if (!GoogleAuthManager.getInstance(ctx).isAuthorized) {
                        FinMngrToast.showError(ctx, "You are not authorized")
                        return@setOnClickListener
                    }
                    EditCreditCardBottomSheet.newInstance(c).apply {
                        setOnCreditCardUpdatedListener { refreshData() }
                    }.show(childFragmentManager, "reminder_card_${c.cardName}")
                }
                b.layoutDueRemindersList.addView(itemBinding.root)
            }
        }

        if (reminderCount > 0) {
            b.layoutDueRemindersContainer.visibility = View.VISIBLE
            b.tvRemindersCountBadge.text = "$reminderCount ${if (reminderCount == 1) "Due" else "Dues"}"
        } else {
            b.layoutDueRemindersContainer.visibility = View.GONE
        }

        ReminderNotificationManager.checkAndSendReminders(ctx, db)
    }

    private fun styleDaysBadge(ctx: android.content.Context, tv: TextView, days: Int) {
        when (days) {
            0 -> {
                tv.text = "🚨 DUE TODAY!"
                tv.setBackgroundResource(R.drawable.bg_badge_red)
                tv.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            }
            1 -> {
                tv.text = "⚠️ DUE TOMORROW (1 day left)"
                tv.setBackgroundResource(R.drawable.bg_badge_amber)
                tv.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
            }
            else -> {
                tv.text = "⏳ $days days remaining"
                tv.setBackgroundResource(R.drawable.bg_badge_amber)
                tv.setTextColor(ContextCompat.getColor(ctx, R.color.amber_gold))
            }
        }
    }
}
