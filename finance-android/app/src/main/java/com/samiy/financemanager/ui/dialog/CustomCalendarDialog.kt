package com.samiy.financemanager.ui.dialog

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.samiy.financemanager.R
import com.samiy.financemanager.databinding.DialogCustomCalendarBinding
import com.samiy.financemanager.databinding.DialogSelectMonthYearBinding
import com.samiy.financemanager.databinding.ItemCalendarDayBinding
import com.samiy.financemanager.databinding.ItemCalendarYearBinding
import com.samiy.financemanager.util.HapticHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

class CustomCalendarDialog(
    context: Context,
    private val initialDateStr: String?,
    private val listener: OnDateSelectedListener?
) : Dialog(context) {

    fun interface OnDateSelectedListener {
        fun onDateSelected(day: Int, month: Int, year: Int, formattedDate: String)
    }

    private lateinit var binding: DialogCustomCalendarBinding
    private lateinit var adapter: CalendarDayAdapter

    private var selectedYear = 0
    private var selectedMonth = 0 // 0-based
    private var selectedDay = 0
    private var displayYear = 0
    private var displayMonth = 0 // 0-based
    private var todayYear = 0
    private var todayMonth = 0
    private var todayDay = 0

    private var minDate: Calendar? = null
    private var maxDate: Calendar? = null

    fun setMinDate(min: Calendar?) {
        minDate = if (min != null) {
            Calendar.getInstance().apply {
                time = min.time
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } else null
        clampDates()
    }

    fun setMaxDate(max: Calendar?) {
        maxDate = if (max != null) {
            Calendar.getInstance().apply {
                time = max.time
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }
        } else null
        clampDates()
    }

    private fun clampDates() {
        val checkCal = Calendar.getInstance().apply {
            set(selectedYear, selectedMonth, selectedDay, 12, 0, 0)
        }
        minDate?.let { minC ->
            if (checkCal.before(minC)) {
                selectedYear = minC.get(Calendar.YEAR)
                selectedMonth = minC.get(Calendar.MONTH)
                selectedDay = minC.get(Calendar.DAY_OF_MONTH)
                displayYear = selectedYear
                displayMonth = selectedMonth
            }
        }
        maxDate?.let { maxC ->
            if (checkCal.after(maxC)) {
                selectedYear = maxC.get(Calendar.YEAR)
                selectedMonth = maxC.get(Calendar.MONTH)
                selectedDay = maxC.get(Calendar.DAY_OF_MONTH)
                displayYear = selectedYear
                displayMonth = selectedMonth
            }
        }
        if (::binding.isInitialized) {
            updateCalendarGrid()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        binding = DialogCustomCalendarBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)

        window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val dialogWidth = (context.resources.displayMetrics.widthPixels * 0.92).toInt()
            w.setLayout(dialogWidth, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        initDates()
        initViews()
        updateCalendarGrid()
    }

    private fun initDates() {
        val today = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        todayYear = today.get(Calendar.YEAR)
        todayMonth = today.get(Calendar.MONTH)
        todayDay = today.get(Calendar.DAY_OF_MONTH)

        selectedYear = todayYear
        selectedMonth = todayMonth
        selectedDay = todayDay

        if (!initialDateStr.isNullOrBlank() && initialDateStr.contains("/")) {
            val parts = initialDateStr.trim().split("/")
            if (parts.size == 3) {
                try {
                    val d = parts[0].trim().toInt()
                    val m = parts[1].trim().toInt() - 1
                    val y = parts[2].trim().toInt()
                    if (d in 1..31 && m in 0..11 && y in 1900..2100) {
                        selectedDay = d
                        selectedMonth = m
                        selectedYear = y
                    }
                } catch (_: Exception) {
                }
            }
        }

        displayYear = selectedYear
        displayMonth = selectedMonth
        clampDates()
    }

    private fun initViews() {
        binding.tvCalendarClose.setOnClickListener { dismiss() }
        binding.btnCalendarCancel.setOnClickListener { dismiss() }
        binding.btnPrevMonth.setOnClickListener { v ->
            HapticHelper.tick(v)
            navigateMonth(-1)
        }
        binding.btnNextMonth.setOnClickListener { v ->
            HapticHelper.tick(v)
            navigateMonth(1)
        }

        binding.btnMonthYearContainer.setOnClickListener { showMonthYearPickerDialog() }
        binding.tvMonthYear.setOnClickListener { showMonthYearPickerDialog() }

        binding.btnPresetToday.setOnClickListener { v ->
            HapticHelper.tick(v)
            selectedYear = todayYear
            selectedMonth = todayMonth
            selectedDay = todayDay
            displayYear = todayYear
            displayMonth = todayMonth
            updateCalendarGrid()
        }

        binding.btnPresetYesterday.setOnClickListener { v ->
            HapticHelper.tick(v)
            val yCal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
                add(Calendar.DAY_OF_YEAR, -1)
            }
            selectedYear = yCal.get(Calendar.YEAR)
            selectedMonth = yCal.get(Calendar.MONTH)
            selectedDay = yCal.get(Calendar.DAY_OF_MONTH)
            displayYear = selectedYear
            displayMonth = selectedMonth
            updateCalendarGrid()
        }

        binding.btnPresetCycleStart.setOnClickListener { v ->
            HapticHelper.tick(v)
            selectedDay = 6
            selectedMonth = displayMonth
            selectedYear = displayYear
            updateCalendarGrid()
        }

        binding.btnPresetMonthStart.setOnClickListener { v ->
            HapticHelper.tick(v)
            selectedDay = 1
            selectedMonth = displayMonth
            selectedYear = displayYear
            updateCalendarGrid()
        }

        binding.btnCalendarConfirm.setOnClickListener { v ->
            val checkCal = Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, selectedDay, 12, 0, 0)
            }
            if (maxDate != null && checkCal.after(maxDate)) {
                Toast.makeText(context, "Selected date cannot be in the future", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (minDate != null && checkCal.before(minDate)) {
                Toast.makeText(context, "Selected date cannot be in the past", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            HapticHelper.confirm(v)
            val formatted = String.format(Locale.US, "%02d/%02d/%04d", selectedDay, selectedMonth + 1, selectedYear)
            listener?.onDateSelected(selectedDay, selectedMonth + 1, selectedYear, formatted)
            dismiss()
        }

        binding.rvCalendarGrid.layoutManager = GridLayoutManager(context, 7)
        adapter = CalendarDayAdapter()
        binding.rvCalendarGrid.adapter = adapter
    }

    private fun navigateMonth(delta: Int) {
        displayMonth += delta
        if (displayMonth < 0) {
            displayMonth = 11
            displayYear--
        } else if (displayMonth > 11) {
            displayMonth = 0
            displayYear++
        }
        updateCalendarGrid()
    }

    private fun showMonthYearPickerDialog() {
        val pickerDialog = Dialog(context)
        pickerDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val pBinding = DialogSelectMonthYearBinding.inflate(LayoutInflater.from(context))
        pickerDialog.setContentView(pBinding.root)

        pickerDialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            w.setLayout(
                (context.resources.displayMetrics.widthPixels * 0.92).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        var tempMonth = displayMonth
        var tempYear = displayYear

        val monthViews = arrayOf(
            pBinding.btnMonth0, pBinding.btnMonth1, pBinding.btnMonth2, pBinding.btnMonth3,
            pBinding.btnMonth4, pBinding.btnMonth5, pBinding.btnMonth6, pBinding.btnMonth7,
            pBinding.btnMonth8, pBinding.btnMonth9, pBinding.btnMonth10, pBinding.btnMonth11
        )

        fun updateMonthUI() {
            monthViews.forEachIndexed { idx, tv ->
                if (idx == tempMonth) {
                    tv.setBackgroundResource(R.drawable.bg_pill_emerald)
                    tv.setTextColor(Color.parseColor("#0B0F19"))
                } else {
                    tv.setBackgroundResource(R.drawable.bg_pill_dark)
                    tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                }
            }
        }
        monthViews.forEachIndexed { idx, tv ->
            tv.setOnClickListener { v ->
                HapticHelper.tick(v)
                tempMonth = idx
                updateMonthUI()
            }
        }
        updateMonthUI()

        pBinding.tvCurrentYearSelectedBadge.text = tempYear.toString()
        val gridLayoutManager = GridLayoutManager(context, 4)
        pBinding.rvYearGrid.layoutManager = gridLayoutManager

        val startYear = 1940
        val endYear = 2070
        val yearCount = endYear - startYear + 1

        val decadeRows = arrayOf(
            intArrayOf(1990, 2000, 2010, 2020),
            intArrayOf(2025, 2030, 2040, 2050)
        )
        pBinding.layoutDecadeChips.removeAllViews()
        decadeRows.forEachIndexed { r, row ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { if (r > 0) topMargin = 12 }
            }
            for (dec in row) {
                val chip = TextView(context).apply {
                    text = "${dec}s"
                    textSize = 11f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                    setBackgroundResource(R.drawable.bg_pill_dark)
                    gravity = Gravity.CENTER
                    setPadding(12, 14, 12, 14)
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f).apply {
                        setMargins(6, 0, 6, 0)
                    }
                    setOnClickListener { v ->
                        HapticHelper.tick(v)
                        gridLayoutManager.scrollToPositionWithOffset(max(0, dec - startYear), 0)
                    }
                }
                rowLayout.addView(chip)
            }
            pBinding.layoutDecadeChips.addView(rowLayout)
        }

        lateinit var yearAdapter: YearAdapter
        yearAdapter = YearAdapter(startYear, yearCount, { tempYear }) { selectedY ->
            tempYear = selectedY
            pBinding.tvCurrentYearSelectedBadge.text = selectedY.toString()
            yearAdapter.notifyDataSetChanged()
        }
        pBinding.rvYearGrid.adapter = yearAdapter
        pBinding.rvYearGrid.post {
            gridLayoutManager.scrollToPositionWithOffset(max(0, tempYear - startYear - 4), 0)
        }

        pBinding.tvCloseMonthYear.setOnClickListener { pickerDialog.dismiss() }
        pBinding.btnCancelMonthYear.setOnClickListener { pickerDialog.dismiss() }
        pBinding.btnApplyMonthYear.setOnClickListener { v ->
            HapticHelper.confirm(v)
            displayMonth = tempMonth
            displayYear = tempYear
            updateCalendarGrid()
            pickerDialog.dismiss()
        }
        pickerDialog.show()
    }

    private inner class YearAdapter(
        private val startYear: Int,
        private val count: Int,
        private val selectedYearProvider: () -> Int,
        private val onYearClick: (Int) -> Unit
    ) : RecyclerView.Adapter<YearAdapter.YearViewHolder>() {

        inner class YearViewHolder(val binding: ItemCalendarYearBinding) :
            RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): YearViewHolder =
            YearViewHolder(
                ItemCalendarYearBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )

        override fun onBindViewHolder(holder: YearViewHolder, position: Int) {
            val year = startYear + position
            val tv = holder.binding.tvYearItem
            tv.text = year.toString()
            if (year == selectedYearProvider()) {
                tv.setBackgroundResource(R.drawable.bg_pill_emerald)
                tv.setTextColor(Color.parseColor("#0B0F19"))
            } else {
                tv.setBackgroundResource(R.drawable.bg_pill_dark)
                tv.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.text_primary))
            }
            holder.itemView.setOnClickListener { v ->
                HapticHelper.tick(v)
                onYearClick(year)
            }
        }

        override fun getItemCount(): Int = count
    }

    private fun updateCalendarGrid() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        binding.tvMonthYear.text = SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
        updatePreview()
        if (::adapter.isInitialized) adapter.notifyDataSetChanged()
    }

    private fun updatePreview() {
        val sel = Calendar.getInstance().apply { set(selectedYear, selectedMonth, selectedDay) }
        val previewFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
        binding.tvSelectedDatePreview.text = "Selected: ${previewFormat.format(sel.time)}"
    }

    private inner class CalendarDayAdapter : RecyclerView.Adapter<CalendarDayAdapter.DayViewHolder>() {

        inner class DayViewHolder(val binding: ItemCalendarDayBinding) :
            RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder =
            DayViewHolder(
                ItemCalendarDayBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )

        override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, displayYear)
                set(Calendar.MONTH, displayMonth)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val offset = cal.get(Calendar.DAY_OF_WEEK) - 1
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

            val tv = holder.binding.tvDayNumber
            val cell = holder.binding.layoutDayCell

            if (position < offset || position >= offset + daysInMonth) {
                tv.text = ""
                tv.background = null
                cell.isClickable = false
                cell.setOnClickListener(null)
                return
            }

            val day = position - offset + 1
            tv.text = day.toString()
            cell.isClickable = true

            val isBeforeMin = minDate?.let { minC ->
                Calendar.getInstance().apply { set(displayYear, displayMonth, day, 23, 59, 59) }.before(minC)
            } ?: false

            val isAfterMax = maxDate?.let { maxC ->
                Calendar.getInstance().apply { set(displayYear, displayMonth, day, 0, 0, 0) }.after(maxC)
            } ?: false

            if (isBeforeMin || isAfterMax) {
                tv.background = null
                tv.setTextColor(Color.parseColor("#475569"))
                cell.setOnClickListener {
                    val msg = if (isAfterMax) "Cannot select future date" else "Cannot select past date for Due Date"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            } else {
                val isSelected = day == selectedDay && displayMonth == selectedMonth && displayYear == selectedYear
                val isToday = day == todayDay && displayMonth == todayMonth && displayYear == todayYear
                when {
                    isSelected -> {
                        tv.setBackgroundResource(R.drawable.bg_calendar_day_selected)
                        tv.setTextColor(Color.WHITE)
                    }
                    isToday -> {
                        tv.setBackgroundResource(R.drawable.bg_calendar_day_today)
                        tv.setTextColor(ContextCompat.getColor(context, R.color.green_mint))
                    }
                    else -> {
                        tv.background = null
                        tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                    }
                }
                cell.setOnClickListener { v ->
                    selectedDay = day
                    selectedMonth = displayMonth
                    selectedYear = displayYear
                    v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    updatePreview()
                    notifyDataSetChanged()
                }
            }
        }

        override fun getItemCount(): Int {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, displayYear)
                set(Calendar.MONTH, displayMonth)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val offset = cal.get(Calendar.DAY_OF_WEEK) - 1
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            return if (offset + daysInMonth <= 35) 35 else 42
        }
    }
}
