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
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.util.HapticHelper
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

class MfTransactionsAdapter :
    ListAdapter<MutualFundTransaction, MfTransactionsAdapter.ViewHolder>(DIFF_CALLBACK) {

    fun interface OnDeleteClickListener {
        fun onDeleteClick(tx: MutualFundTransaction)
    }

    private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private var deleteClickListener: OnDeleteClickListener? = null
    private var privacyMasked: Boolean = false

    fun setOnDeleteClickListener(listener: OnDeleteClickListener?) {
        this.deleteClickListener = listener
    }

    fun setPrivacyMasked(masked: Boolean) {
        if (privacyMasked != masked) {
            privacyMasked = masked
            notifyDataSetChanged()
        }
    }

    fun setItems(items: List<MutualFundTransaction>?) {
        submitList(items?.toList() ?: emptyList())
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mf_transaction, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val tx = getItem(position)
        val ctx = holder.itemView.context

        holder.tvDate.text = tx.formattedDate.ifEmpty {
            tx.date?.takeIf { it.isNotEmpty() } ?: "—"
        }
        holder.tvSchemeName.text = tx.schemeName?.takeIf { it.isNotEmpty() } ?: "Mutual Fund Scheme"

        val meta = listOfNotNull(
            tx.fundCategory?.takeIf { it.isNotEmpty() },
            tx.fundSubCategory?.takeIf { it.isNotEmpty() },
            tx.platform?.takeIf { it.isNotEmpty() }
        ).joinToString(" • ")
        holder.tvMeta.text = meta

        val folio = tx.folioNumber?.trim().orEmpty()
        if (folio.isNotEmpty()) {
            holder.tvFolio.visibility = View.VISIBLE
            holder.tvFolio.text = "Folio: $folio"
        } else {
            holder.tvFolio.visibility = View.GONE
        }

        if (tx.isRedeem) {
            holder.tvTypeBadge.text = "Redeem"
            holder.tvTypeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.red_rose))
            holder.tvTypeBadge.setBackgroundResource(R.drawable.bg_pill_dark)
        } else {
            holder.tvTypeBadge.text = "Buy / SIP"
            holder.tvTypeBadge.setTextColor(ContextCompat.getColor(ctx, R.color.green_mint))
            holder.tvTypeBadge.setBackgroundResource(R.drawable.bg_chip_green)
        }

        holder.tvAmount.text = FinanceCoreMath.maskCurrency(formatCurrency(tx.displayAmount), privacyMasked)
        holder.tvUnits.text = String.format(Locale.US, "%.3f", abs(tx.units))
        holder.tvNav.text = FinanceCoreMath.maskCurrency(formatCurrency(tx.nav), privacyMasked)

        holder.btnDelete?.setOnClickListener { v ->
            HapticHelper.tick(v)
            deleteClickListener?.onDeleteClick(tx)
        }
    }

    private fun formatCurrency(amount: Double): String =
        currencyFormat.format(amount).replace("INR", "₹").replace(".00", "")

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        @JvmField val tvDate: TextView = itemView.findViewById(R.id.tvMfTxDate)
        @JvmField val tvFolio: TextView = itemView.findViewById(R.id.tvMfTxFolio)
        @JvmField val tvTypeBadge: TextView = itemView.findViewById(R.id.tvMfTxTypeBadge)
        @JvmField val btnDelete: TextView? = itemView.findViewById(R.id.btnDeleteMfTx)
        @JvmField val tvSchemeName: TextView = itemView.findViewById(R.id.tvMfTxSchemeName)
        @JvmField val tvMeta: TextView = itemView.findViewById(R.id.tvMfTxMeta)
        @JvmField val tvAmount: TextView = itemView.findViewById(R.id.tvMfTxAmount)
        @JvmField val tvUnits: TextView = itemView.findViewById(R.id.tvMfTxUnits)
        @JvmField val tvNav: TextView = itemView.findViewById(R.id.tvMfTxNav)
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<MutualFundTransaction>() {
            override fun areItemsTheSame(o: MutualFundTransaction, n: MutualFundTransaction): Boolean =
                o.id == n.id && o.schemeName == n.schemeName && o.date == n.date

            override fun areContentsTheSame(o: MutualFundTransaction, n: MutualFundTransaction): Boolean =
                o.id == n.id &&
                    o.date == n.date &&
                    o.schemeName == n.schemeName &&
                    o.fundCategory == n.fundCategory &&
                    o.fundSubCategory == n.fundSubCategory &&
                    o.platform == n.platform &&
                    o.folioNumber == n.folioNumber &&
                    o.units == n.units &&
                    o.nav == n.nav &&
                    o.displayAmount == n.displayAmount &&
                    o.isRedeem == n.isRedeem
        }
    }
}
