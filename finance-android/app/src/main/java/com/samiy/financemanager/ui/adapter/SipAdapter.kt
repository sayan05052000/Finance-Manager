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
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.ui.dialog.FinMngrDialog
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.SipHelper
import java.text.NumberFormat
import java.util.Locale

class SipAdapter : ListAdapter<SipItem, SipAdapter.ViewHolder>(DIFF_CALLBACK) {

    interface OnSipActionListener {
        fun onStatusChange(item: SipItem, targetMonth: String, newStatus: String)
        fun onAdvanceCycle(originalItem: SipItem, advancedItem: SipItem)
        fun onEditSip(item: SipItem)
        fun onDeleteSip(item: SipItem)
    }

    private var listener: OnSipActionListener? = null
    private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    private val deletingFundNames = HashSet<String>()
    private val updatingFundTarget = HashMap<String, String>() // fundName -> "current", "next", "cycle"
    private var privacyMasked: Boolean = false

    fun setItems(items: List<SipItem>?) {
        submitList(items?.toList() ?: emptyList())
    }

    fun setListener(listener: OnSipActionListener?) {
        this.listener = listener
    }

    fun setPrivacyMasked(masked: Boolean) {
        if (privacyMasked != masked) {
            privacyMasked = masked
            notifyDataSetChanged()
        }
    }

    fun markUpdating(fundName: String?, target: String) {
        if (fundName == null) return
        updatingFundTarget[fundName.lowercase(Locale.ROOT).trim()] = target
        notifyFundChanged(fundName)
    }

    fun unmarkUpdating(fundName: String?) {
        if (fundName == null) return
        updatingFundTarget.remove(fundName.lowercase(Locale.ROOT).trim())
        notifyFundChanged(fundName)
    }

    fun markDeleting(fundName: String?) {
        if (fundName == null) return
        deletingFundNames.add(fundName.lowercase(Locale.ROOT).trim())
        notifyFundChanged(fundName)
    }

    fun unmarkDeleting(fundName: String?) {
        if (fundName == null) return
        deletingFundNames.remove(fundName.lowercase(Locale.ROOT).trim())
        notifyFundChanged(fundName)
    }

    private fun notifyFundChanged(fundName: String) {
        val trimmed = fundName.trim()
        val list = currentList
        for (i in list.indices) {
            if (list[i].fundName?.trim().equals(trimmed, ignoreCase = true)) {
                notifyItemChanged(i)
                break
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_sip, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val sip = getItem(position)

        holder.tvFundName.text = sip.fundName?.takeIf { it.isNotEmpty() } ?: "SIP Fund"

        val role = sip.role?.trim().orEmpty()
        if (role.isNotEmpty()) {
            holder.tvRoleBadge.visibility = View.VISIBLE
            holder.tvRoleBadge.text = role
        } else {
            holder.tvRoleBadge.visibility = View.GONE
        }

        val acct = sip.bankAccount?.takeIf { it.isNotEmpty() } ?: "Bank"
        val plat = sip.platform?.takeIf { it.isNotEmpty() } ?: "Auto"
        holder.tvAccountPlatform.text = "$acct • $plat"

        val cMonth = sip.currentMonth?.trim()?.takeIf { it.isNotEmpty() } ?: "Nov"
        holder.tvCurrentLabel.text = "$cMonth SIP: ${FinanceCoreMath.maskCurrency(formatCurrency(sip.currentSip), privacyMasked)}"

        val cStatus = sip.currentStatus?.takeIf { it.isNotEmpty() } ?: "Not Paid"
        holder.btnCurrentStatus.text = cStatus
        bindStatusStyle(holder.btnCurrentStatus, cStatus)

        val nMonth = sip.nextMonth?.trim()?.takeIf { it.isNotEmpty() } ?: "Dec"
        holder.tvNextLabel.text = "$nMonth SIP: ${FinanceCoreMath.maskCurrency(formatCurrency(sip.nextSip), privacyMasked)}"

        val nStatus = sip.nextStatus?.takeIf { it.isNotEmpty() } ?: "Not Paid"
        holder.btnNextStatus.text = nStatus
        bindStatusStyle(holder.btnNextStatus, nStatus)

        val fKey = sip.fundName?.lowercase(Locale.ROOT)?.trim().orEmpty()
        val isDeleting = deletingFundNames.contains(fKey)
        val updatingTarget = updatingFundTarget[fKey]
        val isUpdating = updatingTarget != null

        when {
            isDeleting -> {
                holder.itemView.alpha = 0.35f
                holder.btnDeleteSipItem?.apply {
                    text = "⏳ Deleting..."
                    isEnabled = false
                }
                holder.btnCurrentStatus.isEnabled = false
                holder.btnNextStatus.isEnabled = false
                holder.btnEditSip?.isEnabled = false
                holder.itemView.isEnabled = false
            }
            isUpdating -> {
                holder.itemView.alpha = 0.92f
                holder.btnDeleteSipItem?.isEnabled = false
                holder.btnEditSip?.isEnabled = false
                when {
                    "current".equals(updatingTarget, ignoreCase = true) -> {
                        holder.btnCurrentStatus.text = "⏳ Updating..."
                        holder.btnCurrentStatus.setTextColor(
                            ContextCompat.getColor(holder.btnCurrentStatus.context, R.color.amber_gold)
                        )
                        holder.btnCurrentStatus.setBackgroundResource(R.drawable.bg_pill_dark)
                        holder.btnCurrentStatus.isEnabled = false
                        holder.btnNextStatus.isEnabled = false
                    }
                    "cycle".equals(updatingTarget, ignoreCase = true) -> {
                        holder.btnCurrentStatus.text = "⏳ Advancing..."
                        holder.btnCurrentStatus.setTextColor(
                            ContextCompat.getColor(holder.btnCurrentStatus.context, R.color.green_mint)
                        )
                        holder.btnCurrentStatus.setBackgroundResource(R.drawable.bg_pill_dark)
                        holder.btnCurrentStatus.isEnabled = false
                        holder.btnNextStatus.isEnabled = false
                    }
                    "next".equals(updatingTarget, ignoreCase = true) -> {
                        holder.btnNextStatus.text = "⏳ Updating..."
                        holder.btnNextStatus.setTextColor(
                            ContextCompat.getColor(holder.btnNextStatus.context, R.color.amber_gold)
                        )
                        holder.btnNextStatus.setBackgroundResource(R.drawable.bg_pill_dark)
                        holder.btnNextStatus.isEnabled = false
                        holder.btnCurrentStatus.isEnabled = false
                    }
                }
            }
            else -> {
                holder.itemView.alpha = 1.0f
                holder.itemView.isEnabled = true
                holder.btnDeleteSipItem?.apply {
                    text = "🗑️ Delete"
                    isEnabled = true
                }
                holder.btnCurrentStatus.isEnabled = true
                holder.btnNextStatus.isEnabled = true
                holder.btnEditSip?.isEnabled = true
            }
        }

        holder.btnCurrentStatus.setOnClickListener { v ->
            if (isUpdating || isDeleting) return@setOnClickListener
            HapticHelper.tick(v)
            if ("Not Paid".equals(cStatus, ignoreCase = true)) {
                val afterNext = SipHelper.getNextMonthName(nMonth)
                FinMngrDialog.showConfirmation(
                    v.context,
                    "Mark SIP as Paid?",
                    "Mark ${sip.fundName} as Paid for $cMonth (${formatCurrency(sip.currentSip)})?\n\nThis will advance the cycle:\n• Current Month becomes $nMonth (${formatCurrency(sip.nextSip)}, Not Paid)\n• Next Month becomes $afterNext (${formatCurrency(sip.nextSip)}, Not Paid)",
                    "Confirm & Advance"
                ) {
                    HapticHelper.confirm(v)
                    val advanced = SipHelper.advanceSipCycle(sip)
                    if (advanced != null) {
                        listener?.onAdvanceCycle(sip, advanced)
                    }
                }
            } else {
                FinMngrDialog.showConfirmation(
                    v.context,
                    "Mark SIP as Not Paid?",
                    "Are you sure you want to mark ${sip.fundName} as Not Paid for $cMonth?",
                    "Confirm"
                ) {
                    HapticHelper.confirm(v)
                    listener?.onStatusChange(sip, "current", "Not Paid")
                }
            }
        }

        holder.btnNextStatus.setOnClickListener { v ->
            if (isUpdating || isDeleting) return@setOnClickListener
            HapticHelper.tick(v)
            if ("Not Paid".equals(nStatus, ignoreCase = true)) {
                FinMngrDialog.showConfirmation(
                    v.context,
                    "Mark Next Month as Paid?",
                    "Are you sure you want to mark ${sip.fundName} as Paid for $nMonth (${formatCurrency(sip.nextSip)})?",
                    "Confirm"
                ) {
                    HapticHelper.confirm(v)
                    listener?.onStatusChange(sip, "next", "Paid")
                }
            } else {
                FinMngrDialog.showConfirmation(
                    v.context,
                    "Mark Next Month as Not Paid?",
                    "Are you sure you want to mark ${sip.fundName} as Not Paid for $nMonth?",
                    "Confirm"
                ) {
                    HapticHelper.confirm(v)
                    listener?.onStatusChange(sip, "next", "Not Paid")
                }
            }
        }

        holder.btnEditSip?.setOnClickListener { v ->
            if (isUpdating || isDeleting) return@setOnClickListener
            HapticHelper.tick(v)
            listener?.onEditSip(sip)
        }

        holder.btnDeleteSipItem?.setOnClickListener { v ->
            if (isUpdating || isDeleting) return@setOnClickListener
            HapticHelper.tick(v)
            FinMngrDialog.showDestructiveConfirmation(
                v.context,
                "Delete SIP",
                "Are you sure you want to delete '${sip.fundName}' from SIP Tracer? This will permanently remove it from your Google Sheet.",
                "Delete"
            ) {
                HapticHelper.reject(v)
                listener?.onDeleteSip(sip)
            }
        }

        holder.itemView.setOnClickListener { v ->
            if (isUpdating || isDeleting) return@setOnClickListener
            HapticHelper.tick(v)
            listener?.onEditSip(sip)
        }
    }

    private fun bindStatusStyle(btn: TextView, status: String) {
        if ("Paid".equals(status, ignoreCase = true)) {
            btn.setTextColor(ContextCompat.getColor(btn.context, R.color.green_mint))
            btn.setBackgroundResource(R.drawable.bg_chip_green)
        } else {
            btn.setTextColor(ContextCompat.getColor(btn.context, R.color.red_rose))
            btn.setBackgroundResource(R.drawable.bg_pill_dark)
        }
    }

    private fun formatCurrency(amount: Double): String =
        currencyFormat.format(amount).replace("INR", "₹").replace(".00", "")

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        @JvmField val tvFundName: TextView = itemView.findViewById(R.id.tvSipFundName)
        @JvmField val tvRoleBadge: TextView = itemView.findViewById(R.id.tvSipRoleBadge)
        @JvmField val btnEditSip: TextView? = itemView.findViewById(R.id.btnEditSip)
        @JvmField val btnDeleteSipItem: TextView? = itemView.findViewById(R.id.btnDeleteSipItem)
        @JvmField val tvAccountPlatform: TextView = itemView.findViewById(R.id.tvSipAccountPlatform)
        @JvmField val tvCurrentLabel: TextView = itemView.findViewById(R.id.tvSipCurrentLabel)
        @JvmField val btnCurrentStatus: TextView = itemView.findViewById(R.id.btnSipCurrentStatus)
        @JvmField val tvNextLabel: TextView = itemView.findViewById(R.id.tvSipNextLabel)
        @JvmField val btnNextStatus: TextView = itemView.findViewById(R.id.btnSipNextStatus)
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<SipItem>() {
            override fun areItemsTheSame(o: SipItem, n: SipItem): Boolean =
                o.fundName.orEmpty().equals(n.fundName.orEmpty(), ignoreCase = true)

            override fun areContentsTheSame(o: SipItem, n: SipItem): Boolean =
                o.fundName == n.fundName &&
                    o.role == n.role &&
                    o.bankAccount == n.bankAccount &&
                    o.platform == n.platform &&
                    o.currentMonth == n.currentMonth &&
                    o.currentSip == n.currentSip &&
                    o.currentStatus == n.currentStatus &&
                    o.nextMonth == n.nextMonth &&
                    o.nextSip == n.nextSip &&
                    o.nextStatus == n.nextStatus
        }
    }
}
