package com.samiy.financemanager.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.samiy.financemanager.R
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.util.HapticHelper
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class HoldingsAdapter : ListAdapter<Holding, HoldingsAdapter.ViewHolder>(DIFF_CALLBACK) {

    fun interface OnHoldingClickListener {
        fun onHoldingClick(holding: Holding)
    }

    interface OnHoldingActionListener {
        fun onViewTransactions(holding: Holding?)
        fun onAddTransaction(holding: Holding?)
    }

    private var listener: OnHoldingClickListener? = null
    private var actionListener: OnHoldingActionListener? = null
    private val txCounts = HashMap<String, Int>()
    private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private var privacyMasked: Boolean = false

    fun setOnHoldingClickListener(listener: OnHoldingClickListener?) {
        this.listener = listener
    }

    fun setOnHoldingActionListener(actionListener: OnHoldingActionListener?) {
        this.actionListener = actionListener
    }

    fun setPrivacyMasked(masked: Boolean) {
        if (privacyMasked != masked) {
            privacyMasked = masked
            notifyDataSetChanged()
        }
    }

    fun setItems(items: List<Holding>?) {
        submitList(items?.toList() ?: emptyList())
    }

    fun setMutualFundTransactions(transactions: List<MutualFundTransaction>?) {
        txCounts.clear()
        transactions?.forEach { tx ->
            val key = tx?.schemeName?.trim()?.lowercase(Locale.US).orEmpty()
            if (key.isNotEmpty()) {
                txCounts[key] = (txCounts[key] ?: 0) + 1
            }
        }
        if (itemCount > 0) {
            notifyItemRangeChanged(0, itemCount)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_holding, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val h = getItem(position)
        val context = holder.itemView.context

        holder.tvSchemeName.text = h.schemeName
        holder.tvSavingsType.text = h.savingsType?.takeIf { it.isNotEmpty() } ?: "Mutual Fund"

        val subCatText = "${h.category ?: "Equity"} • ${h.subCategory ?: ""} • ${h.source ?: "Groww"}"
        holder.tvSubCategory.text = subCatText

        holder.tvCurrentValue.text = FinanceCoreMath.maskCurrency(formatCurrency(h.currentValue), privacyMasked)
        holder.tvInvested.text = if (privacyMasked) {
            "Inv: ${FinanceCoreMath.MASKED_CURRENCY}"
        } else {
            "Inv: ${formatCurrency(h.investedValue)}"
        }

        // 1-Day Change
        when {
            h.oneDayChange < 0 -> {
                holder.tv1DChange.text = if (privacyMasked) {
                    FinanceCoreMath.MASKED_CURRENCY
                } else {
                    "-${formatCurrency(abs(h.oneDayChange))}"
                }
                holder.tv1DChange.setTextColor(ContextCompat.getColor(context, R.color.red_rose))
                holder.tv1DChangeLabel?.text = "1-Day Loss"
            }
            h.oneDayChange > 0 -> {
                holder.tv1DChange.text = if (privacyMasked) {
                    FinanceCoreMath.MASKED_CURRENCY
                } else {
                    "+${formatCurrency(h.oneDayChange)}"
                }
                holder.tv1DChange.setTextColor(ContextCompat.getColor(context, R.color.green_mint))
                holder.tv1DChangeLabel?.text = "1-Day Gain"
            }
            else -> {
                holder.tv1DChange.text = FinanceCoreMath.maskCurrency(formatCurrency(0.0), privacyMasked)
                holder.tv1DChange.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                holder.tv1DChangeLabel?.text = "1-Day Change"
            }
        }

        // Total Returns & Current Value
        val isLoss = h.returns < 0 || h.absReturn < 0 || (h.investedValue > 0 && h.currentValue < h.investedValue)
        if (isLoss) {
            val absReturnStr = String.format(Locale.US, "%.2f", abs(h.absReturn))
            holder.tvReturns.text = if (privacyMasked) {
                "Tot: ${FinanceCoreMath.MASKED_CURRENCY} (-$absReturnStr%)"
            } else {
                "Tot: -${formatCurrency(abs(h.returns))} (-$absReturnStr%)"
            }
            holder.tvReturns.setTextColor(ContextCompat.getColor(context, R.color.red_rose))
            holder.tvCurrentValue.setTextColor(ContextCompat.getColor(context, R.color.red_rose))
        } else {
            val returnsSign = if (h.returns >= 0) "+" else ""
            val pctStr = String.format(Locale.US, "%.2f", h.absReturn)
            holder.tvReturns.text = if (privacyMasked) {
                "Tot: ${FinanceCoreMath.MASKED_CURRENCY} ($pctStr%)"
            } else {
                "Tot: $returnsSign${formatCurrency(h.returns)} ($pctStr%)"
            }
            holder.tvReturns.setTextColor(ContextCompat.getColor(context, R.color.green_emerald))
            holder.tvCurrentValue.setTextColor(ContextCompat.getColor(context, R.color.green_mint))
        }

        // NAV and NAV Date
        val navStr = h.formattedNav
        holder.tvNav?.let { tv ->
            if (navStr.isNotEmpty()) {
                tv.text = "NAV: $navStr"
                tv.visibility = View.VISIBLE
            } else {
                tv.visibility = View.GONE
            }
        }

        val navDateStr = h.formattedNavDate
        holder.tvNavDate?.let { tv ->
            if (navDateStr.isNotEmpty()) {
                tv.text = "NAV Date: $navDateStr"
                tv.visibility = View.VISIBLE
            } else {
                tv.visibility = View.GONE
            }
        }

        // Transaction count and units badge
        val key = h.schemeName?.trim()?.lowercase(Locale.US).orEmpty()
        val count = txCounts[key] ?: 0
        val unitsStr = if (h.units > 0) String.format(Locale.US, "%.3f units", h.units) else ""
        holder.tvHoldingTxCount.text = when {
            count > 0 && unitsStr.isNotEmpty() -> "$count txs • $unitsStr"
            count > 0 -> "$count txs"
            unitsStr.isNotEmpty() -> unitsStr
            else -> h.savingsType?.takeIf { it.isNotEmpty() } ?: "Mutual Fund"
        }

        val viewTxClick = View.OnClickListener { v ->
            HapticHelper.tick(v)
            if (actionListener != null) {
                actionListener?.onViewTransactions(h)
            } else {
                listener?.onHoldingClick(h)
            }
        }
        holder.itemView.setOnClickListener(viewTxClick)
        holder.btnViewTransactions?.setOnClickListener(viewTxClick)

        holder.btnAddTransaction?.setOnClickListener { v ->
            HapticHelper.tick(v)
            actionListener?.onAddTransaction(h)
        }
    }

    private fun formatCurrency(amount: Double): String =
        currencyFormat.format(amount).replace("INR", "₹").replace(".00", "")

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        @JvmField val tvSchemeName: TextView = itemView.findViewById(R.id.tvHoldingSchemeName)
        @JvmField val tvSavingsType: TextView = itemView.findViewById(R.id.tvHoldingSavingsType)
        @JvmField val tvSubCategory: TextView = itemView.findViewById(R.id.tvHoldingSubCategory)
        @JvmField val tvCurrentValue: TextView = itemView.findViewById(R.id.tvHoldingCurrentValue)
        @JvmField val tvInvested: TextView = itemView.findViewById(R.id.tvHoldingInvested)
        @JvmField val tvNav: TextView? = itemView.findViewById(R.id.tvHoldingNav)
        @JvmField val tv1DChangeLabel: TextView? = itemView.findViewById(R.id.tvHolding1DChangeLabel)
        @JvmField val tv1DChange: TextView = itemView.findViewById(R.id.tvHolding1DChange)
        @JvmField val tvReturns: TextView = itemView.findViewById(R.id.tvHoldingReturns)
        @JvmField val tvNavDate: TextView? = itemView.findViewById(R.id.tvHoldingNavDate)
        @JvmField val tvHoldingTxCount: TextView = itemView.findViewById(R.id.tvHoldingTxCount)
        @JvmField val btnViewTransactions: TextView? = itemView.findViewById<TextView>(R.id.btnViewHoldingTransactions)?.also {
            HapticHelper.expandTouchTarget(it)
        }
        @JvmField val btnAddTransaction: TextView? = itemView.findViewById<TextView>(R.id.btnAddHoldingTransaction)?.also {
            HapticHelper.expandTouchTarget(it)
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Holding>() {
            override fun areItemsTheSame(oldItem: Holding, newItem: Holding): Boolean =
                oldItem.schemeName.orEmpty().equals(newItem.schemeName.orEmpty(), ignoreCase = true) &&
                    oldItem.source.orEmpty().equals(newItem.source.orEmpty(), ignoreCase = true)

            override fun areContentsTheSame(o: Holding, n: Holding): Boolean =
                o.schemeName == n.schemeName &&
                    o.savingsType == n.savingsType &&
                    o.category == n.category &&
                    o.subCategory == n.subCategory &&
                    o.source == n.source &&
                    o.currentValue == n.currentValue &&
                    o.investedValue == n.investedValue &&
                    o.oneDayChange == n.oneDayChange &&
                    o.returns == n.returns &&
                    o.absReturn == n.absReturn &&
                    o.units == n.units &&
                    o.formattedNav == n.formattedNav &&
                    o.formattedNavDate == n.formattedNavDate
        }
    }
}
