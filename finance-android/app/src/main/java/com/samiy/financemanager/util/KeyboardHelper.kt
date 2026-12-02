package com.samiy.financemanager.util

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.Filter
import android.widget.ScrollView
import androidx.appcompat.view.WindowCallbackWrapper
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.RecyclerView
import com.samiy.financemanager.R
import java.util.Locale

object KeyboardHelper {

    @JvmStatic
    fun hideKeyboard(view: View?) {
        if (view == null) return
        if (view is AutoCompleteTextView) {
            runCatching { view.dismissDropDown() }
        }
        val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        if (imm != null) {
            imm.hideSoftInputFromWindow(view.windowToken, 0)
            view.rootView?.windowToken?.let { imm.hideSoftInputFromWindow(it, 0) }
        }
        view.clearFocus()
    }

    @JvmStatic
    fun hideKeyboard(activity: Activity?) {
        if (activity == null) return
        val focus = activity.currentFocus ?: activity.window?.decorView
        hideKeyboard(focus)
    }

    @JvmStatic
    fun hideKeyboard(dialog: Dialog?) {
        if (dialog == null) return
        val focus = dialog.currentFocus ?: dialog.window?.decorView
        hideKeyboard(focus)
    }

    @JvmStatic
    fun setupDoneAction(editText: EditText?) {
        if (editText == null) return
        editText.imeOptions = EditorInfo.IME_ACTION_DONE
        editText.setOnEditorActionListener { v, _, _ ->
            hideKeyboard(v)
            true
        }
    }

    @JvmStatic
    fun setupDoneAction(vararg editTexts: EditText?) {
        editTexts.forEach { setupDoneAction(it) }
    }

    @JvmStatic
    @JvmOverloads
    fun setupAutoComplete(
        actv: AutoCompleteTextView?,
        extraListener: AdapterView.OnItemClickListener? = null
    ) {
        setupAutoComplete(actv, null, null, extraListener)
    }

    @JvmStatic
    fun createSubstringAdapter(context: Context, items: List<*>?): ArrayAdapter<Any> {
        val all: List<Any> = items?.filterNotNull().orEmpty()
        return object : ArrayAdapter<Any>(context, R.layout.item_autocomplete_dropdown, ArrayList(all)) {
            private val substringFilter = object : Filter() {
                override fun performFiltering(constraint: CharSequence?): FilterResults {
                    val q = constraint?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
                    val filtered = if (q.isEmpty()) {
                        all
                    } else {
                        all.filter { it.toString().lowercase(Locale.ROOT).contains(q) }
                    }
                    return FilterResults().apply {
                        values = filtered
                        count = filtered.size
                    }
                }

                @Suppress("UNCHECKED_CAST")
                override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                    clear()
                    val list = results?.values as? List<Any>
                    if (list != null) addAll(list)
                    notifyDataSetChanged()
                }

                override fun convertResultToString(resultValue: Any?): CharSequence =
                    SearchablePickerHelper.extractKey(resultValue)
            }

            override fun getFilter(): Filter = substringFilter
        }
    }

    @JvmStatic
    fun setupAutoComplete(
        actv: AutoCompleteTextView?,
        dropdownArrow: View?,
        allItems: List<*>?,
        extraListener: AdapterView.OnItemClickListener?
    ) {
        if (actv == null) return
        setupDoneAction(actv)
        runCatching {
            actv.setDropDownBackgroundResource(R.drawable.bg_dropdown_popup)
            actv.dropDownHeight = ViewGroup.LayoutParams.WRAP_CONTENT
        }
        if (allItems != null) {
            actv.setAdapter(createSubstringAdapter(actv.context, allItems))
        }

        val showDropdownClean = {
            if (allItems != null && actv.text.toString().trim().isEmpty()) {
                actv.setAdapter(createSubstringAdapter(actv.context, allItems))
            }
            runCatching { actv.showDropDown() }
        }

        actv.setOnClickListener { if (!actv.isPopupShowing) showDropdownClean() }

        if (dropdownArrow != null) {
            dropdownArrow.setOnClickListener {
                if (actv.isPopupShowing) actv.dismissDropDown() else showDropdownClean()
            }
        } else {
            actv.setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    val rightEdge = actv.width - actv.paddingEnd - 48
                    if (event.x >= rightEdge) {
                        if (actv.isPopupShowing) actv.dismissDropDown() else showDropdownClean()
                        return@setOnTouchListener true
                    }
                }
                false
            }
        }

        actv.setOnItemClickListener { parent, view, position, id ->
            extraListener?.onItemClick(parent, view, position, id)
            hideKeyboard(actv)
        }
    }

    @JvmStatic
    fun setupAutoDismissKeyboard(root: View?) {
        if (root == null) return
        if (root !is EditText) {
            root.setOnTouchListener { v, event ->
                if (event.action == MotionEvent.ACTION_DOWN) hideKeyboard(v)
                false
            }
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                setupAutoDismissKeyboard(root.getChildAt(i))
            }
        }
    }

    @JvmStatic
    fun setupScrollToDismissKeyboard(root: View?) {
        if (root == null) return
        when (root) {
            is NestedScrollView -> root.setOnScrollChangeListener(
                NestedScrollView.OnScrollChangeListener { v, _, _, _, _ -> hideKeyboard(v) }
            )
            is ScrollView -> root.setOnScrollChangeListener { v, _, _, _, _ -> hideKeyboard(v) }
            is RecyclerView -> root.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_DRAGGING) hideKeyboard(recyclerView)
                }
            })
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                setupScrollToDismissKeyboard(root.getChildAt(i))
            }
        }
    }

    @JvmStatic
    @SuppressLint("RestrictedApi")
    fun setupOutsideTouchDismiss(dialog: Dialog?) {
        val window: Window = dialog?.window ?: return
        val originalCallback = window.callback ?: return
        window.setCallback(object : WindowCallbackWrapper(originalCallback) {
            override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    val currentFocus = dialog.currentFocus
                    if (currentFocus is EditText) {
                        val outRect = Rect()
                        currentFocus.getGlobalVisibleRect(outRect)
                        if (!outRect.contains(event.rawX.toInt(), event.rawY.toInt())) {
                            currentFocus.clearFocus()
                            hideKeyboard(currentFocus)
                        }
                    }
                }
                return super.dispatchTouchEvent(event)
            }
        })
    }
}
