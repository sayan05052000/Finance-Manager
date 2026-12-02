package com.samiy.financemanager.ui.dialog

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.samiy.financemanager.R
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.databinding.DialogFinmngrModalBinding
import com.samiy.financemanager.databinding.DialogFinmngrSingleChoiceBinding
import com.samiy.financemanager.databinding.ItemDialogSingleChoiceBinding
import com.samiy.financemanager.util.HapticHelper
import com.samiy.financemanager.util.KeyboardHelper
import com.samiy.financemanager.util.SearchablePickerHelper
import kotlin.math.min

object FinMngrDialog {

    fun interface OnConfirmListener {
        fun onConfirm()
    }

    fun interface OnChoiceSelectedListener {
        fun onSelected(selected: String)
    }

    @JvmStatic
    fun showSingleChoice(
        context: Context,
        title: String?,
        items: Array<String>?,
        currentSelection: String?,
        onSelected: OnChoiceSelectedListener?
    ): Dialog {
        val options = items.orEmpty().filterNotNull().map {
            SearchablePickerHelper.OptionItem(it, it)
        }
        return showSingleChoiceOptions(context, title, options, currentSelection, onSelected)
    }

    @JvmStatic
    fun showSingleChoiceOptions(
        context: Context,
        title: String?,
        items: List<SearchablePickerHelper.OptionItem>?,
        currentSelectionKey: String?,
        onSelected: OnChoiceSelectedListener?
    ): Dialog {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val binding = DialogFinmngrSingleChoiceBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)

        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val width = (context.resources.displayMetrics.widthPixels * 0.90).toInt()
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        binding.tvChoiceTitle.text = title
        val allItems = items.orEmpty()
        val visibleItems = ArrayList(allItems)
        val selectedKey = currentSelectionKey?.trim().orEmpty()

        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = visibleItems.size
            override fun getItem(position: Int): Any = visibleItems[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun isEnabled(position: Int): Boolean = visibleItems[position].enabled

            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val itemBinding = if (convertView == null) {
                    ItemDialogSingleChoiceBinding.inflate(LayoutInflater.from(context), parent, false)
                } else {
                    ItemDialogSingleChoiceBinding.bind(convertView)
                }
                val opt = visibleItems[position]
                itemBinding.tvChoiceLabel.text = opt.label
                val isSelected = selectedKey.isNotEmpty() &&
                    (opt.key.equals(selectedKey, ignoreCase = true) ||
                        opt.label.equals(selectedKey, ignoreCase = true))
                itemBinding.rbChoiceItem.isChecked = isSelected
                itemBinding.root.isEnabled = opt.enabled
                itemBinding.root.alpha = if (opt.enabled) 1.0f else 0.45f
                itemBinding.tvChoiceLabel.setTextColor(
                    ContextCompat.getColor(context, if (opt.enabled) R.color.text_primary else R.color.red_rose)
                )
                itemBinding.root.setOnClickListener { v ->
                    if (!opt.enabled) return@setOnClickListener
                    HapticHelper.tick(v)
                    KeyboardHelper.hideKeyboard(binding.etChoiceSearch)
                    dialog.dismiss()
                    onSelected?.onSelected(opt.key)
                }
                return itemBinding.root
            }
        }

        binding.lvChoiceList.adapter = adapter
        val preselected = visibleItems.indexOfFirst { opt ->
            selectedKey.isNotEmpty() &&
                (opt.key.equals(selectedKey, ignoreCase = true) ||
                    opt.label.equals(selectedKey, ignoreCase = true))
        }
        if (preselected >= 0) binding.lvChoiceList.setSelection(preselected)

        val adjustListHeight = Runnable {
            binding.tvChoiceEmpty.visibility = if (visibleItems.isEmpty()) View.VISIBLE else View.GONE
            binding.lvChoiceList.visibility = if (visibleItems.isEmpty()) View.GONE else View.VISIBLE
            if (visibleItems.isEmpty()) return@Runnable
            var totalHeight = 0
            val maxAllowed = (context.resources.displayMetrics.heightPixels * 0.45).toInt()
            val listW = if (binding.lvChoiceList.width > 0) binding.lvChoiceList.width
            else (context.resources.displayMetrics.widthPixels * 0.80).toInt()
            val widthSpec = View.MeasureSpec.makeMeasureSpec(listW, View.MeasureSpec.AT_MOST)
            val heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            for (i in 0 until adapter.count) {
                val itemView = adapter.getView(i, null, binding.lvChoiceList)
                itemView.measure(widthSpec, heightSpec)
                totalHeight += itemView.measuredHeight
                if (totalHeight >= maxAllowed) {
                    totalHeight = maxAllowed
                    break
                }
            }
            if (totalHeight > 0) {
                binding.lvChoiceList.layoutParams = binding.lvChoiceList.layoutParams.apply {
                    height = min(totalHeight + (adapter.count * 1.5f).toInt(), maxAllowed)
                }
            }
        }

        binding.lvChoiceList.post(adjustListHeight)

        KeyboardHelper.setupDoneAction(binding.etChoiceSearch)
        binding.btnClearChoiceSearch.setOnClickListener { binding.etChoiceSearch.setText("") }
        binding.etChoiceSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString().orEmpty()
                binding.btnClearChoiceSearch.visibility = if (q.isEmpty()) View.GONE else View.VISIBLE
                visibleItems.clear()
                visibleItems.addAll(SearchablePickerHelper.filterOptions(allItems, q))
                adapter.notifyDataSetChanged()
                binding.lvChoiceList.post(adjustListHeight)
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })

        binding.btnChoiceCancel.setOnClickListener {
            KeyboardHelper.hideKeyboard(binding.etChoiceSearch)
            dialog.dismiss()
        }
        KeyboardHelper.setupOutsideTouchDismiss(dialog)

        dialog.show()
        if (allItems.size >= 6) {
            binding.etChoiceSearch.post {
                binding.etChoiceSearch.requestFocus()
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(binding.etChoiceSearch, InputMethodManager.SHOW_IMPLICIT)
            }
        }
        return dialog
    }

    @JvmStatic
    fun showConfirmation(
        context: Context,
        title: String?,
        message: String?,
        positiveText: String?,
        onConfirm: OnConfirmListener?
    ): Dialog = showModalDialog(context, title, message, positiveText, destructive = false, onConfirm = onConfirm)

    @JvmStatic
    fun showDestructiveConfirmation(
        context: Context,
        title: String?,
        message: String?,
        destructiveText: String?,
        onConfirm: OnConfirmListener?
    ): Dialog = showModalDialog(context, title, message, destructiveText, destructive = true, onConfirm = onConfirm)

    private fun showModalDialog(
        context: Context,
        title: String?,
        message: String?,
        confirmText: String?,
        destructive: Boolean,
        onConfirm: OnConfirmListener?
    ): Dialog {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val binding = DialogFinmngrModalBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)

        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            w.setLayout(
                (context.resources.displayMetrics.widthPixels * 0.90).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        binding.tvDialogTitle.text = title
        binding.tvDialogMessage.text = message
        binding.btnDialogConfirm.text = confirmText

        if (destructive) {
            binding.btnDialogConfirm.backgroundTintList = ContextCompat.getColorStateList(context, R.color.red_bg)
            binding.btnDialogConfirm.strokeColor = ContextCompat.getColorStateList(context, R.color.red_rose)
            binding.btnDialogConfirm.strokeWidth = 1
            binding.btnDialogConfirm.setTextColor(ContextCompat.getColor(context, R.color.red_rose))
        }

        binding.btnDialogCancel.setOnClickListener { dialog.dismiss() }
        binding.btnDialogConfirm.setOnClickListener { v ->
            if (destructive) HapticHelper.reject(v) else HapticHelper.confirm(v)
            dialog.dismiss()
            onConfirm?.onConfirm()
        }
        dialog.show()
        return dialog
    }

    @JvmStatic
    fun showAccountDialog(
        context: Context,
        name: String?,
        email: String?,
        authorized: Boolean,
        onSwitchAccount: Runnable?,
        onSignOut: Runnable?
    ): Dialog {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val binding = DialogFinmngrModalBinding.inflate(LayoutInflater.from(context))
        dialog.setContentView(binding.root)

        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            w.setLayout(
                (context.resources.displayMetrics.widthPixels * 0.90).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        binding.tvDialogTitle.text = "Google Account"
        val status = if (authorized) {
            "Status: Authorized (Full Access)"
        } else {
            "Status: Not Authorized (samiyasti@gmail.com required)"
        }
        binding.tvDialogMessage.text = "Signed in as:\n$name\n$email\n\n$status"
        binding.btnDialogCancel.text = "Sign Out"
        binding.btnDialogCancel.setTextColor(ContextCompat.getColor(context, R.color.red_rose))
        binding.btnDialogConfirm.text = "Switch Account"

        binding.btnDialogCancel.setOnClickListener {
            dialog.dismiss()
            onSignOut?.run()
        }
        binding.btnDialogConfirm.setOnClickListener {
            dialog.dismiss()
            onSwitchAccount?.run()
        }
        dialog.show()
        return dialog
    }

    @JvmStatic
    fun showQueueInspector(
        context: Context,
        onSyncNow: Runnable?,
        onQueueUpdated: Runnable?
    ): Dialog {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val density = context.resources.displayMetrics.density
        val pad = (18 * density).toInt()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(pad, pad, pad, pad)
        }

        val tvTitle = TextView(context).apply {
            text = "Queued Local Changes"
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
        }
        root.addView(tvTitle)

        root.addView(TextView(context).apply {
            text = "Discard accidental edits before syncing, or Sync Now to push all."
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            textSize = 12f
            setPadding(0, (4 * density).toInt(), 0, (10 * density).toInt())
        })

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val maxH = (context.resources.displayMetrics.heightPixels * 0.48f).toInt()
        val listContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(listContainer)
        root.addView(scroll)

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, (12 * density).toInt(), 0, 0)
        }
        val btnClear = MaterialButton(context).apply {
            text = "Clear All"
            isAllCaps = false
            cornerRadius = (20 * density).toInt()
            setTextColor(ContextCompat.getColor(context, R.color.red_rose))
            backgroundTintList = ContextCompat.getColorStateList(context, R.color.bg_card_secondary)
        }
        val btnSync = MaterialButton(context).apply {
            text = "Sync Now"
            isAllCaps = false
            cornerRadius = (20 * density).toInt()
            setTextColor(ContextCompat.getColor(context, R.color.text_on_primary))
            backgroundTintList = ContextCompat.getColorStateList(context, R.color.colorPrimary)
        }
        actions.addView(
            btnClear,
            LinearLayout.LayoutParams(0, (48 * density).toInt(), 1f).apply {
                marginEnd = (8 * density).toInt()
            }
        )
        actions.addView(btnSync, LinearLayout.LayoutParams(0, (48 * density).toInt(), 1f))
        root.addView(actions)

        val btnClose = MaterialButton(context).apply {
            text = "Close"
            isAllCaps = false
            cornerRadius = (20 * density).toInt()
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            backgroundTintList = ContextCompat.getColorStateList(context, R.color.bg_card_secondary)
        }
        root.addView(
            btnClose,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (44 * density).toInt()).apply {
                topMargin = (8 * density).toInt()
            }
        )

        lateinit var render: () -> Unit
        render = {
            listContainer.removeAllViews()
            val items = OfflineSyncBridge.getQueuedItems(context)
            tvTitle.text = "Queued Local Changes (${items.size})"
            btnClear.isEnabled = items.isNotEmpty()
            if (items.isEmpty()) {
                listContainer.addView(TextView(context).apply {
                    text = "No pending local mutations in queue."
                    setTextColor(ContextCompat.getColor(context, R.color.text_muted))
                    setPadding(0, (18 * density).toInt(), 0, (18 * density).toInt())
                    gravity = Gravity.CENTER
                })
            } else {
                for (item in items) {
                    val row = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setBackgroundResource(R.drawable.bg_pill_dark)
                        val rPadH = (12 * density).toInt()
                        val rPadV = (10 * density).toInt()
                        setPadding(rPadH, rPadV, rPadH, rPadV)
                    }
                    val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                    col.addView(TextView(context).apply {
                        text = item.summary
                        setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                        textSize = 13f
                        setTypeface(null, Typeface.BOLD)
                    })
                    if (item.detail.isNotEmpty()) {
                        col.addView(TextView(context).apply {
                            text = item.detail
                            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                            textSize = 11.5f
                        })
                    }
                    row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                    val btnDrop = TextView(context).apply {
                        text = "✕ Discard"
                        setTextColor(ContextCompat.getColor(context, R.color.red_rose))
                        textSize = 11.5f
                        setTypeface(null, Typeface.BOLD)
                        minHeight = (44 * density).toInt()
                        gravity = Gravity.CENTER
                        setPadding((10 * density).toInt(), (6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt())
                        setOnClickListener { vDrop ->
                            HapticHelper.reject(vDrop)
                            OfflineSyncBridge.discardQueuedItem(context, item.category, item.index)
                            render()
                            onQueueUpdated?.run()
                        }
                    }
                    row.addView(btnDrop)
                    listContainer.addView(
                        row,
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { bottomMargin = (6 * density).toInt() }
                    )
                }
                scroll.post {
                    if (listContainer.height > maxH) {
                        scroll.layoutParams.height = maxH
                        scroll.requestLayout()
                    }
                }
            }
        }

        render()
        btnClear.setOnClickListener { v ->
            HapticHelper.reject(v)
            OfflineSyncBridge.clearAllQueued(context)
            render()
            onQueueUpdated?.run()
        }
        btnSync.setOnClickListener { v ->
            HapticHelper.confirm(v)
            dialog.dismiss()
            onSyncNow?.run()
        }
        btnClose.setOnClickListener { dialog.dismiss() }

        dialog.setContentView(root)
        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            w.setLayout(
                (context.resources.displayMetrics.widthPixels * 0.92).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.show()
        return dialog
    }
}
