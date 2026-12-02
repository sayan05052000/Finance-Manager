package com.samiy.financemanager.ui.adapter

import android.graphics.Paint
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
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.util.HapticHelper
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class TransactionsAdapter :
    ListAdapter<Transaction, TransactionsAdapter.ViewHolder>(DIFF_CALLBACK) {

    fun interface OnTransactionClickListener {
        fun onTransactionClick(transaction: Transaction)
    }

    fun interface OnTransactionDeleteClickListener {
        fun onTransactionDelete(transaction: Transaction)
    }

    fun interface OnTransactionLongClickListener {
        fun onTransactionLongClick(transaction: Transaction)
    }

    private var listener: OnTransactionClickListener? = null
    private var deleteClickListener: OnTransactionDeleteClickListener? = null
    private var longClickListener: OnTransactionLongClickListener? = null
    private val deletingTxIds = HashSet<Long>()
    private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private var privacyMasked: Boolean = false

    fun setOnTransactionClickListener(listener: OnTransactionClickListener?) {
        this.listener = listener
    }

    fun setOnTransactionDeleteClickListener(listener: OnTransactionDeleteClickListener?) {
        this.deleteClickListener = listener
    }

    fun setOnTransactionLongClickListener(listener: OnTransactionLongClickListener?) {
        this.longClickListener = listener
    }

    fun setPrivacyMasked(masked: Boolean) {
        if (privacyMasked != masked) {
            privacyMasked = masked
            notifyDataSetChanged()
        }
    }

    fun isPrivacyMasked(): Boolean = privacyMasked

    fun markDeleting(id: Long) {
        deletingTxIds.add(id)
        notifyTxChanged(id)
    }

    fun unmarkDeleting(id: Long) {
        deletingTxIds.remove(id)
        notifyTxChanged(id)
    }

    fun getTransactionAt(position: Int): Transaction? =
        if (position in 0 until itemCount) getItem(position) else null

    private fun notifyTxChanged(id: Long) {
        val list = currentList
        for (i in list.indices) {
            if (list[i].id.toLong() == id) {
                notifyItemChanged(i)
                break
            }
        }
    }

    fun setItems(newItems: List<Transaction>?) {
        submitList(newItems?.toList() ?: emptyList())
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val tx = getItem(position)
        val ctx = holder.itemView.context

        holder.tvSourceBadge.text = tx.displaySource.uppercase(Locale.ROOT)
        holder.tvDate.text = tx.formattedDate

        val taggedCard = tx.taggedCreditCard?.trim().orEmpty()
        holder.tvCardBadge?.let { badge ->
            if (taggedCard.isNotEmpty()) {
                badge.text = "💳 $taggedCard"
                badge.visibility = View.VISIBLE
            } else {
                badge.visibility = View.GONE
            }
        }

        // Value in debit does NOT mean expense.
        // It is an expense only if marked as "Expense".
        // A positive debit in an expense balances out (refund/cashback).
        var effectiveNet = tx.net
        if (effectiveNet == 0.0 && !tx.isBalancingOut) {
            effectiveNet = (if (tx.credit > 0) tx.credit else 0.0) +
                (if (tx.debit != 0.0) tx.debit else if (tx.debitWithoutSign > 0) -tx.debitWithoutSign else 0.0)
        }

        when {
            tx.isBalancingOut -> {
                holder.tvAmount.text = if (privacyMasked) FinanceCoreMath.MASKED_CURRENCY else "+${formatCurrency(tx.debit)}"
                holder.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            }
            effectiveNet < 0 -> {
                holder.tvAmount.text = if (privacyMasked) FinanceCoreMath.MASKED_CURRENCY else "-${formatCurrency(abs(effectiveNet))}"
                holder.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            }
            effectiveNet > 0 -> {
                holder.tvAmount.text = if (privacyMasked) FinanceCoreMath.MASKED_CURRENCY else "+${formatCurrency(effectiveNet)}"
                holder.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            }
            else -> {
                holder.tvAmount.text = if (privacyMasked) FinanceCoreMath.MASKED_CURRENCY else formatCurrency(0.0)
                holder.tvAmount.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted))
            }
        }

        val catDesc = buildString {
            append(tx.subCategory?.takeIf { it.isNotEmpty() } ?: "General")
            if (!tx.category.isNullOrEmpty()) append(" • ${tx.category}")
            if (taggedCard.isNotEmpty()) append(" • 💳 $taggedCard")
            if (tx.isBalancingOut) append(" (Balancing Out)")
        }
        holder.tvCategoryDesc.text = catDesc

        if (tx.remainder != 0.0) {
            holder.tvRemainder.text = FinanceCoreMath.maskCurrency(formatCurrency(tx.remainder), privacyMasked)
            holder.tvRemainder.visibility = View.VISIBLE
        } else {
            holder.tvRemainder.visibility = View.GONE
        }

        val isDeleting = deletingTxIds.contains(tx.id.toLong())
        if (isDeleting) {
            holder.itemView.alpha = 0.35f
            holder.tvAmount.paintFlags = holder.tvAmount.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            holder.btnDelete?.apply {
                text = "⏳ Deleting..."
                isEnabled = false
            }
            holder.itemView.isEnabled = false
        } else {
            holder.itemView.alpha = 1.0f
            holder.tvAmount.paintFlags = holder.tvAmount.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            holder.btnDelete?.apply {
                text = "🗑️ Delete"
                isEnabled = true
            }
            holder.itemView.isEnabled = true
        }

        holder.itemView.setOnClickListener { v ->
            if (isDeleting) return@setOnClickListener
            HapticHelper.tick(v)
            listener?.onTransactionClick(tx)
        }

        holder.btnDelete?.setOnClickListener { v ->
            if (isDeleting) return@setOnClickListener
            HapticHelper.tick(v)
            if (deleteClickListener != null) {
                deleteClickListener?.onTransactionDelete(tx)
            } else {
                listener?.onTransactionClick(tx)
            }
        }

        holder.itemView.setOnLongClickListener { v ->
            if (isDeleting) return@setOnLongClickListener false
            longClickListener?.let {
                HapticHelper.tick(v)
                it.onTransactionLongClick(tx)
                true
            } ?: false
        }
    }

    private fun formatCurrency(amount: Double): String =
        currencyFormat.format(amount).replace("INR", "₹").replace(".00", "")

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        @JvmField val tvSourceBadge: TextView = itemView.findViewById(R.id.tvTxSourceBadge)
        @JvmField val tvCardBadge: TextView? = itemView.findViewById(R.id.tvTxCardBadge)
        @JvmField val tvDate: TextView = itemView.findViewById(R.id.tvTxDate)
        @JvmField val tvAmount: TextView = itemView.findViewById(R.id.tvTxAmount)
        @JvmField val tvCategoryDesc: TextView = itemView.findViewById(R.id.tvTxCategoryDesc)
        @JvmField val tvRemainder: TextView = itemView.findViewById(R.id.tvTxRemainder)
        @JvmField val btnDelete: TextView? = itemView.findViewById<TextView>(R.id.btnDeleteTxItem)?.also {
            HapticHelper.expandTouchTarget(it)
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Transaction>() {
            override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(o: Transaction, n: Transaction): Boolean =
                o.id == n.id &&
                    o.credit == n.credit &&
                    o.debit == n.debit &&
                    o.debitWithoutSign == n.debitWithoutSign &&
                    o.net == n.net &&
                    o.remainder == n.remainder &&
                    o.isEffectingUnbilled == n.isEffectingUnbilled &&
                    o.date == n.date &&
                    o.type == n.type &&
                    o.category == n.category &&
                    o.subCategory == n.subCategory &&
                    o.account == n.account &&
                    o.loans == n.loans &&
                    o.description == n.description &&
                    o.taggedCreditCard == n.taggedCreditCard &&
                    o.ccOffsetTarget == n.ccOffsetTarget &&
                    o.syncId == n.syncId &&
                    o.syncState == n.syncState
        }
    }
}
