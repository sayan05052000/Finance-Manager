package com.samiy.financemanager.ui.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.samiy.financemanager.R
import com.samiy.financemanager.data.CalculationEngine
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.util.SearchablePickerHelper
import java.util.Locale

class AllocationSourceAdapter(
    context: Context,
    objects: List<SourceItem>
) : ArrayAdapter<AllocationSourceAdapter.SourceItem>(context, 0, objects) {

    class SourceItem {
        @JvmField val name: String
        @JvmField val balance: Double
        @JvmField val hasBalance: Boolean
        @JvmField val availablePercent: Double
        @JvmField val consumedPercent: Double

        constructor(name: String, availablePercent: Double, consumedPercent: Double) {
            this.name = name
            this.balance = 0.0
            this.hasBalance = false
            this.availablePercent = availablePercent
            this.consumedPercent = consumedPercent
        }

        constructor(
            name: String,
            balance: Double,
            hasBalance: Boolean,
            availablePercent: Double,
            consumedPercent: Double
        ) {
            this.name = name
            this.balance = balance
            this.hasBalance = hasBalance
            this.availablePercent = availablePercent
            this.consumedPercent = consumedPercent
        }

        fun isSelectable(): Boolean = availablePercent > 0.01

        fun nameWithBalance(): String =
            if (hasBalance) "$name • ${SearchablePickerHelper.formatInrCompact(balance)}" else name

        override fun toString(): String =
            if (isSelectable()) {
                "${nameWithBalance()} (${String.format(Locale.US, "%.0f%% available", availablePercent)})"
            } else {
                "${nameWithBalance()} (0% available - Fully Allocated 🔒)"
            }
    }

    private val inflater: LayoutInflater = LayoutInflater.from(context)

    override fun isEnabled(position: Int): Boolean =
        getItem(position)?.isSelectable() ?: false

    override fun areAllItemsEnabled(): Boolean = false

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = convertView ?: inflater.inflate(R.layout.item_spinner_selected, parent, false)
        val tv = v.findViewById<TextView>(android.R.id.text1)
        val item = getItem(position)
        if (item != null && tv != null) {
            if (item.isSelectable()) {
                tv.text = "${item.nameWithBalance()} (${String.format(Locale.US, "%.0f%% available", item.availablePercent)})"
                tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            } else {
                tv.text = "${item.nameWithBalance()} (0% available - Fully Allocated 🔒)"
                tv.setTextColor(ContextCompat.getColor(context, R.color.red_rose))
            }
        }
        return v
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
        val v = convertView ?: inflater.inflate(R.layout.item_spinner_dropdown, parent, false)
        val tv = v.findViewById<TextView>(android.R.id.text1)
        val item = getItem(position)
        if (item != null && tv != null) {
            if (item.isSelectable()) {
                tv.text = item.toString()
                tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                v.isEnabled = true
                v.alpha = 1.0f
            } else {
                tv.text = "${item.nameWithBalance()} • 0% available (Fully Allocated 🔒)"
                tv.setTextColor(ContextCompat.getColor(context, R.color.text_muted))
                v.isEnabled = false
                v.alpha = 0.45f
            }
        }
        return v
    }

    companion object {
        @JvmStatic
        fun buildAccountAllocationOptions(db: FinanceDatabase?, exemptGoalName: String?): List<SourceItem> {
            val out = ArrayList<SourceItem>()
            val rawAccs = ArrayList<String>()
            val accBalances = LinkedHashMap<String, Double>()
            db?.accounts?.forEach { a ->
                val nm = a?.name?.trim().orEmpty()
                if (nm.isNotEmpty()) {
                    if (!rawAccs.contains(nm)) rawAccs.add(nm)
                    accBalances[nm.lowercase(Locale.ROOT)] = a.currentBalance
                }
            }
            if (rawAccs.isEmpty()) {
                rawAccs.addAll(listOf("PNB", "HDFC SAVINGS", "SBI", "PURSE"))
            }
            for (accName in rawAccs) {
                val alreadyUsed = CalculationEngine.getAccountAllocatedPercentage(accName, db?.goals, exemptGoalName)
                val available = maxOf(0.0, 100.0 - alreadyUsed)
                val bal = accBalances[accName.lowercase(Locale.ROOT)]
                if (bal != null) {
                    out.add(SourceItem(accName, bal, true, available, alreadyUsed))
                } else {
                    out.add(SourceItem(accName, available, alreadyUsed))
                }
            }
            return out
        }

        @JvmStatic
        fun buildMfAllocationOptions(db: FinanceDatabase?, exemptGoalName: String?): List<SourceItem> {
            val out = ArrayList<SourceItem>()
            val rawMfTypes = ArrayList<String>()
            val mfBalances = LinkedHashMap<String, Double>()
            db?.holdings?.forEach { h ->
                if (h != null) {
                    val st = h.savingsType?.trim().orEmpty()
                    if (st.isNotEmpty()) {
                        if (!rawMfTypes.contains(st)) rawMfTypes.add(st)
                        val k = st.lowercase(Locale.ROOT)
                        mfBalances[k] = (mfBalances[k] ?: 0.0) + h.currentValue
                    }
                    val sc = h.savingsCategory?.trim().orEmpty()
                    if (sc.isNotEmpty()) {
                        if (!rawMfTypes.contains(sc)) rawMfTypes.add(sc)
                        if (st.isEmpty() || !sc.equals(st, ignoreCase = true)) {
                            val k = sc.lowercase(Locale.ROOT)
                            mfBalances[k] = (mfBalances[k] ?: 0.0) + h.currentValue
                        }
                    }
                }
            }
            if (rawMfTypes.isEmpty()) {
                rawMfTypes.addAll(listOf("Mutual Fund", "Emergency Mutual Fund", "Family Savings", "Kuvera Surplus(Family)"))
            }
            for (mfName in rawMfTypes) {
                val alreadyUsed = CalculationEngine.getMutualFundAllocatedPercentage(mfName, db?.goals, exemptGoalName)
                val available = maxOf(0.0, 100.0 - alreadyUsed)
                val bal = mfBalances[mfName.lowercase(Locale.ROOT)]
                if (bal != null) {
                    out.add(SourceItem(mfName, bal, true, available, alreadyUsed))
                } else {
                    out.add(SourceItem(mfName, available, alreadyUsed))
                }
            }
            return out
        }
    }
}
