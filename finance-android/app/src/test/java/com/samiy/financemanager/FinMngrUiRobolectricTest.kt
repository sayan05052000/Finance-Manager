package com.samiy.financemanager

import android.app.Application
import android.content.Context
import android.view.ContextThemeWrapper
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.Spinner
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.samiy.financemanager.data.local.FinMngrRoomDatabase
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.local.TransactionEntity
import com.samiy.financemanager.ui.dialog.FinMngrDialog
import com.samiy.financemanager.util.SearchablePickerHelper
import com.samiy.financemanager.util.ThemeManager
import java.text.NumberFormat
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class FinMngrUiRobolectricTest {

    private lateinit var themedContext: Context
    private lateinit var roomDb: FinMngrRoomDatabase

    @Before
    fun setUp() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        themedContext = ContextThemeWrapper(baseContext, R.style.AppTheme)
        roomDb = Room.inMemoryDatabaseBuilder(baseContext, FinMngrRoomDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        roomDb.close()
    }

    @Test
    fun `searchable single choice modal filters options and delivers selected key`() {
        val options = listOf(
            SearchablePickerHelper.OptionItem("HDFC", "HDFC • ₹50k"),
            SearchablePickerHelper.OptionItem("SBI", "SBI • ₹12k"),
            SearchablePickerHelper.OptionItem("PNB", "PNB • ₹4k")
        )
        var pickedKey: String? = null
        val dialog = FinMngrDialog.showSingleChoiceOptions(
            themedContext,
            "Select Account",
            options,
            "HDFC"
        ) { selected -> pickedKey = selected }

        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertTrue(dialog.isShowing)

        val etSearch = dialog.findViewById<EditText>(R.id.etChoiceSearch)
        val lvList = dialog.findViewById<ListView>(R.id.lvChoiceList)
        assertNotNull(etSearch)
        assertNotNull(lvList)
        assertEquals(3, lvList.adapter.count)

        etSearch.setText("sbi")
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertEquals(1, lvList.adapter.count)

        val itemView = lvList.adapter.getView(0, null, lvList)
        itemView.performClick()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        assertEquals("SBI", pickedKey)
        assertTrue(!dialog.isShowing)
    }

    @Test
    fun `queue inspector displays staged local mutations and discards cleanly`() {
        OfflineSyncBridge.clearAllQueued(themedContext)
        OfflineSyncBridge.stageAddTransaction(
            themedContext,
            """{"op":"add","syncId":"sync_1","subCategory":"Coffee","description":"Latte","net":-250}""",
            "sync_1"
        )
        assertEquals(1, OfflineSyncBridge.getPendingCount(themedContext))

        var updatedCallbacks = 0
        val dialog = FinMngrDialog.showQueueInspector(
            themedContext,
            {},
            { updatedCallbacks++ }
        )
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        assertTrue(dialog.isShowing)

        val entries = OfflineSyncBridge.getQueuedItems(themedContext)
        assertEquals(1, entries.size)
        assertTrue(entries[0].summary.contains("Coffee") || entries[0].detail.contains("Coffee"))

        OfflineSyncBridge.discardQueuedItem(themedContext, entries[0].category, entries[0].index)
        assertEquals(0, OfflineSyncBridge.getPendingCount(themedContext))
        dialog.dismiss()
    }

    @Test
    fun `searchable picker attaches cleanly to spinner with OptionItem extraction`() {
        val spinner = Spinner(themedContext)
        val options = listOf(
            SearchablePickerHelper.OptionItem("All Accounts", "All Accounts"),
            SearchablePickerHelper.OptionItem("HDFC", "HDFC • ₹25k")
        )
        val adapter = ArrayAdapter(themedContext, R.layout.item_spinner_selected, options)
        spinner.adapter = adapter
        SearchablePickerHelper.attachSpinner(spinner, "Filter by Account")
        spinner.setSelection(1)

        assertEquals("HDFC", SearchablePickerHelper.extractKey(spinner.selectedItem))
    }

    @Test
    fun `room transactionDao queryFilteredSync searches indexed fields accurately`() {
        val dao = roomDb.transactionDao()
        dao.replaceAll(
            listOf(
                TransactionEntity(
                    id = 101L,
                    date = "10/11/2026",
                    credit = 0.0,
                    debit = -450.0,
                    net = -450.0,
                    remainder = 0.0,
                    subCategory = "Food",
                    type = "Expense",
                    loans = "",
                    account = "HDFC",
                    category = "Lifestyle",
                    year = 2026,
                    month = 11,
                    debitWithoutSign = 450.0,
                    description = "Espresso bar",
                    taggedCreditCard = "",
                    epochDay = 20261110L
                ),
                TransactionEntity(
                    id = 102L,
                    date = "01/01/2025",
                    credit = 50000.0,
                    debit = 0.0,
                    net = 50000.0,
                    remainder = 0.0,
                    subCategory = "Salary",
                    type = "Income",
                    loans = "",
                    account = "SBI",
                    category = "Income",
                    year = 2025,
                    month = 1,
                    debitWithoutSign = 0.0,
                    description = "Monthly payroll",
                    taggedCreditCard = "",
                    epochDay = 20250101L
                )
            )
        )

        assertEquals(2, dao.countSync())
        val filtered2026Food = dao.queryFilteredSync(year = 2026, month = 0, typeFilter = "Expense", query = "espresso")
        assertEquals(1, filtered2026Food.size)
        assertEquals(101L, filtered2026Food[0].id)

        val allIncome = dao.queryFilteredSync(year = 0, month = 0, typeFilter = "Income", query = "")
        assertEquals(1, allIncome.size)
        assertEquals(102L, allIncome[0].id)
    }

    @Test
    fun `themeManager privacy mode toggles persistently and masks formatted rupees`() {
        ThemeManager.setPrivacyMode(themedContext, false)
        assertTrue(!ThemeManager.isPrivacyMode(themedContext))

        val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        val visible = ThemeManager.formatInr(themedContext, 12500.0, nf)
        assertTrue(visible.contains("12,500"))

        val next = ThemeManager.togglePrivacyMode(themedContext)
        assertTrue(next)
        assertEquals(com.samiy.financemanager.core.FinanceCoreMath.MASKED_CURRENCY, ThemeManager.formatInr(themedContext, 12500.0, nf))

        ThemeManager.setPrivacyMode(themedContext, false)
    }

    @Test
    fun `budgetWidgetProvider respects privacy mode and masks rupee amounts`() {
        val db = com.samiy.financemanager.data.model.FinanceDatabase().apply {
            currentCycle.cycleName = "Nov 2026"
            currentCycle.daysLeft = 10
            currentCycle.remainder = 15000.0
            currentCycle.canSpendPerDay = 1500.0
        }

        ThemeManager.setPrivacyMode(themedContext, false)
        val unmaskedRoot = com.samiy.financemanager.widget.BudgetWidgetProvider.buildRemoteViews(themedContext, db)
            .apply(themedContext, android.widget.FrameLayout(themedContext))
        val tvUnmaskedRem = unmaskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetRemaining)
        val tvUnmaskedDay = unmaskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetPerDay)
        assertTrue(tvUnmaskedRem.text.toString().contains("15,000"))
        assertTrue(tvUnmaskedDay.text.toString().contains("1,500"))

        ThemeManager.setPrivacyMode(themedContext, true)
        val maskedRoot = com.samiy.financemanager.widget.BudgetWidgetProvider.buildRemoteViews(themedContext, db)
            .apply(themedContext, android.widget.FrameLayout(themedContext))
        val tvMaskedRem = maskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetRemaining)
        val tvMaskedDay = maskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetPerDay)
        assertEquals(com.samiy.financemanager.core.FinanceCoreMath.MASKED_CURRENCY, tvMaskedRem.text.toString())
        assertTrue(tvMaskedDay.text.toString().contains(com.samiy.financemanager.core.FinanceCoreMath.MASKED_CURRENCY))

        ThemeManager.setPrivacyMode(themedContext, false)
    }

    @Test
    fun `app shortcuts xml and dialog layouts inflate cleanly under AppTheme`() {
        assertTrue(themedContext.resources.getXml(R.xml.shortcuts).next() >= 0)
        assertEquals("com.samiy.financemanager.ACTION_ADD_TX", MainActivity.ACTION_ADD_TX)
        assertEquals("com.samiy.financemanager.ACTION_ADD_MF", MainActivity.ACTION_ADD_MF)
        assertEquals("com.samiy.financemanager.ACTION_OPEN_LEDGER", MainActivity.ACTION_OPEN_LEDGER)

        val inflater = android.view.LayoutInflater.from(themedContext)
        val goalBinding = com.samiy.financemanager.databinding.DialogAddGoalBinding.inflate(inflater)
        assertNotNull(goalBinding.btnSubmitGoal)
        val txBinding = com.samiy.financemanager.databinding.DialogAddTransactionBinding.inflate(inflater)
        assertNotNull(txBinding.btnSubmitTransaction)
    }

    @Test
    fun `financeRepository awaits async initial cache and bumps databaseVersion`() {
        val appCtx = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.samiy.financemanager.data.FinanceRepository.getInstance(appCtx)
        // Must complete without blocking forever even when cache is empty
        repo.awaitInitialCache(3000L)
        val beforeVersion = repo.databaseVersion

        val fresh = com.samiy.financemanager.data.model.FinanceDatabase().apply {
            accounts.add(com.samiy.financemanager.data.model.Account().apply {
                name = "HDFC"
                currentBalance = 12345.0
            })
        }
        repo.applyFreshDatabase(fresh)

        assertTrue(repo.databaseVersion > beforeVersion)
        assertNotNull(repo.database)
        assertEquals(1, repo.database!!.accounts.size)
        assertEquals(12345.0, repo.awaitInitialCache(500L)!!.accounts[0].currentBalance, 0.01)
    }

    @Test
    fun `dateTimeHelper converts UTC ISO to IST and shifts months deterministically`() {
        // 2026-11-30T20:00:00Z is 01/12/2026 01:30 AM IST
        assertEquals("01/12/2026", com.samiy.financemanager.util.DateTimeHelper.formatDisplayDate("2026-11-30T20:00:00Z"))
        assertEquals("01/01/2027", com.samiy.financemanager.util.DateTimeHelper.advanceDateByOneMonth("01/12/2026"))
        assertEquals("01/11/2026", com.samiy.financemanager.util.DateTimeHelper.rollbackDateByOneMonth("01/12/2026"))
    }

    @Test
    fun `activityMain header fits within narrow 360dp phone width without right-edge clipping`() {
        val density = themedContext.resources.displayMetrics.density
        val width360 = (360f * density).toInt()
        val height800 = (800f * density).toInt()
        val mainBinding = com.samiy.financemanager.databinding.ActivityMainBinding.inflate(
            android.view.LayoutInflater.from(themedContext)
        )
        mainBinding.tvHeaderNetWorth.text = "₹7,12,325.80"
        mainBinding.tvHeaderCycle.text = "⏳ Nov 2026 • 4d"
        mainBinding.tvGoogleAuthText.text = "Sayan"
        mainBinding.root.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(width360, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(height800, android.view.View.MeasureSpec.EXACTLY)
        )
        mainBinding.root.layout(0, 0, width360, height800)

        assertTrue(mainBinding.btnGoogleAuth.right <= width360)
        assertTrue(mainBinding.btnGoogleAuth.measuredWidth > 0)
        assertTrue(mainBinding.btnThemeToggle.right <= mainBinding.btnGoogleAuth.left)
    }
}
