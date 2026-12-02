package com.samiy.financemanager.util

import android.annotation.SuppressLint
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.samiy.financemanager.R
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.ui.adapter.AllocationSourceAdapter
import java.util.Locale

/**
 * Searchable picker dialog helper + contextual option formatting shared across forms and filters.
 */
object SearchablePickerHelper {

    data class OptionItem @JvmOverloads constructor(
        @JvmField val key: String,
        @JvmField val label: String,
        @JvmField val enabled: Boolean = true
    ) {
        override fun toString(): String = label
    }

    @JvmStatic
    fun formatInrCompact(amount: Double): String =
        FinanceCoreMath.formatInrCompact(amount)

    @JvmStatic
    fun formatUnitsCompact(units: Double): String =
        FinanceCoreMath.formatUnitsCompact(units)

    @JvmStatic
    fun formatBankAccountLabel(name: String?, balance: Double): String =
        FinanceCoreMath.formatBankAccountLabel(name, balance)

    @JvmStatic
    fun formatCreditCardLabel(cardName: String?, billed: Double, unbilled: Double): String =
        FinanceCoreMath.formatCreditCardLabel(cardName, billed, unbilled)

    @JvmStatic
    fun formatHoldingLabel(
        schemeName: String?,
        units: Double,
        currentValue: Double,
        lastNav: Double
    ): String = FinanceCoreMath.formatHoldingLabel(schemeName, units, currentValue, lastNav)

    @JvmStatic
    fun filterOptions(allOptions: List<OptionItem>?, query: String?): List<OptionItem> {
        if (allOptions.isNullOrEmpty()) return emptyList()
        val q = query?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (q.isEmpty()) return allOptions.toList()
        return allOptions.filter {
            it.key.lowercase(Locale.ROOT).contains(q) ||
                it.label.lowercase(Locale.ROOT).contains(q)
        }
    }

    @JvmStatic
    fun extractKey(item: Any?): String {
        if (item == null) return ""
        if (item is OptionItem) return item.key
        if (item is AllocationSourceAdapter.SourceItem) return item.name
        val s = item.toString().trim()
        val sep = s.indexOf(" • ")
        return if (sep > 0) s.substring(0, sep).trim() else s
    }

    @JvmStatic
    fun buildBankAccountOptions(
        accountNames: Array<String>?,
        accounts: List<Account>?,
        defaultFirstLabel: String?
    ): List<OptionItem> {
        val balanceByName = LinkedHashMap<String, Double>()
        accounts?.forEach { acc ->
            val nm = acc?.name?.trim().orEmpty()
            if (nm.isNotEmpty()) {
                balanceByName[nm.lowercase(Locale.ROOT)] = acc.currentBalance
            }
        }

        val out = ArrayList<OptionItem>()
        val first = defaultFirstLabel?.trim().orEmpty()
        if (first.isNotEmpty()) {
            out.add(OptionItem(first, first))
        }

        val names: List<String> = if (!accountNames.isNullOrEmpty()) {
            accountNames.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
        } else {
            accounts.orEmpty().mapNotNull { it?.name?.trim()?.takeIf(String::isNotEmpty) }
        }

        val seen = HashSet<String>()
        if (first.isNotEmpty()) seen.add(first.lowercase(Locale.ROOT))

        for (rawName in names) {
            val lower = rawName.lowercase(Locale.ROOT)
            if (!seen.add(lower)) continue
            val bal = balanceByName[lower]
            val label = if (bal != null) formatBankAccountLabel(rawName, bal) else rawName
            out.add(OptionItem(rawName, label))
        }
        return out
    }

    private data class IndexedEntry(
        val originalIndex: Int,
        val display: String,
        val searchText: String,
        val enabled: Boolean
    )

    @SuppressLint("ClickableViewAccessibility")
    @JvmStatic
    fun attachSpinner(spinner: Spinner?, pickerTitle: String?) {
        if (spinner == null) return
        spinner.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                HapticHelper.tick(v)
                openSearchableDialog(spinner, pickerTitle)
                true
            } else {
                event.action == MotionEvent.ACTION_DOWN
            }
        }
    }

    private fun openSearchableDialog(spinner: Spinner, pickerTitle: String?) {
        val context: Context = spinner.context
        val adapter = spinner.adapter ?: return
        val count = adapter.count
        if (count <= 0) return

        val allEntries = ArrayList<IndexedEntry>(count)
        for (i in 0 until count) {
            val item = adapter.getItem(i)
            val display = item?.toString().orEmpty()
            val key = extractKey(item)
            val enabled = try {
                (adapter as? ListAdapter)?.isEnabled(i) ?: true
            } catch (_: Exception) {
                true
            }
            allEntries.add(IndexedEntry(i, display, "$key $display".lowercase(Locale.ROOT), enabled))
        }

        val density = context.resources.displayMetrics.density
        val padH = (16 * density).toInt()
        val padV = (10 * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, padV)
        }

        val searchBox = EditText(context).apply {
            hint = "Search..."
            setSingleLine(true)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            setHintTextColor(ContextCompat.getColor(context, R.color.text_muted))
            setBackgroundResource(R.drawable.bg_spinner_dark)
            setPadding(padH, padV, padH, padV)
        }
        root.addView(
            searchBox,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = padV
            }
        )

        val visibleEntries = ArrayList<IndexedEntry>(allEntries)
        val currentSelection = spinner.selectedItemPosition

        val listView = ListView(context).apply {
            dividerHeight = 1
        }

        val listAdapter = object : ArrayAdapter<IndexedEntry>(context, 0, visibleEntries) {
            override fun isEnabled(position: Int): Boolean =
                getItem(position)?.enabled ?: true

            override fun areAllItemsEnabled(): Boolean = false

            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val tv = (convertView as? TextView) ?: TextView(context).apply {
                    minHeight = (48 * density).toInt()
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(padV, padV, padV, padV)
                    textSize = 14f
                }
                val entry = getItem(position)
                if (entry != null) {
                    val selectedMarker = if (entry.originalIndex == currentSelection) "✓  " else ""
                    tv.text = selectedMarker + entry.display
                    tv.isEnabled = entry.enabled
                    tv.alpha = if (entry.enabled) 1.0f else 0.45f
                    val colorRes = when {
                        !entry.enabled -> R.color.text_muted
                        entry.originalIndex == currentSelection -> R.color.colorPrimary
                        else -> R.color.text_primary
                    }
                    tv.setTextColor(ContextCompat.getColor(context, colorRes))
                }
                return tv
            }
        }
        listView.adapter = listAdapter

        val listHeight = (context.resources.displayMetrics.heightPixels * 0.45f).toInt()
        root.addView(
            listView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, listHeight)
        )

        val dialog = AlertDialog.Builder(context, R.style.CustomDarkDialog)
            .setTitle(pickerTitle?.takeIf { it.isNotBlank() } ?: "Select Option")
            .setView(root)
            .setNegativeButton("Close", null)
            .create()

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
                visibleEntries.clear()
                if (q.isEmpty()) {
                    visibleEntries.addAll(allEntries)
                } else {
                    for (entry in allEntries) {
                        if (entry.searchText.contains(q)) {
                            visibleEntries.add(entry)
                        }
                    }
                }
                listAdapter.notifyDataSetChanged()
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })

        listView.setOnItemClickListener { _, view, position, _ ->
            val picked = visibleEntries.getOrNull(position) ?: return@setOnItemClickListener
            if (!picked.enabled) return@setOnItemClickListener
            HapticHelper.tick(view)
            spinner.setSelection(picked.originalIndex)
            dialog.dismiss()
        }

        dialog.show()
    }
}
