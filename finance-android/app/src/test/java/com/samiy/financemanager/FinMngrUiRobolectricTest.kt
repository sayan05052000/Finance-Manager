package com.samiy.financemanager

import android.app.Application
import android.content.Context
import android.view.ContextThemeWrapper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.local.FinMngrRoomDatabase
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.local.TransactionEntity
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.ui.compose.AndroidUiMapper
import com.samiy.financemanager.ui.model.FinMngrFormat
import com.samiy.financemanager.util.DateTimeHelper
import com.samiy.financemanager.util.ThemeManager
import com.samiy.financemanager.widget.BudgetWidgetProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.text.NumberFormat
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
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
    fun `queue inspector lists staged local mutations and discards cleanly`() {
        OfflineSyncBridge.clearAllQueued(themedContext)
        OfflineSyncBridge.stageAddTransaction(
            themedContext,
            """{"op":"add","syncId":"sync_1","subCategory":"Coffee","description":"Latte","net":-250}""",
            "sync_1"
        )
        assertEquals(1, OfflineSyncBridge.getPendingCount(themedContext))

        val entries = OfflineSyncBridge.getQueuedItems(themedContext)
        assertEquals(1, entries.size)
        assertTrue(entries[0].summary.contains("Coffee") || entries[0].detail.contains("Coffee"))

        OfflineSyncBridge.discardQueuedItem(themedContext, entries[0].category, entries[0].index)
        assertEquals(0, OfflineSyncBridge.getPendingCount(themedContext))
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

        val nf = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN"))
        val visible = ThemeManager.formatInr(themedContext, 12500.0, nf)
        assertTrue(visible.contains("12,500"))

        val next = ThemeManager.togglePrivacyMode(themedContext)
        assertTrue(next)
        assertEquals(FinanceCoreMath.MASKED_CURRENCY, ThemeManager.formatInr(themedContext, 12500.0, nf))

        ThemeManager.setPrivacyMode(themedContext, false)
    }

    @Test
    fun `budgetWidgetProvider respects privacy mode and masks rupee amounts`() {
        val db = FinanceDatabase().apply {
            currentCycle.cycleName = "Nov 2026"
            currentCycle.daysLeft = 10
            currentCycle.remainder = 15000.0
            currentCycle.canSpendPerDay = 1500.0
        }

        ThemeManager.setPrivacyMode(themedContext, false)
        val unmaskedRoot = BudgetWidgetProvider.buildRemoteViews(themedContext, db)
            .apply(themedContext, android.widget.FrameLayout(themedContext))
        val tvUnmaskedRem = unmaskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetRemaining)
        val tvUnmaskedDay = unmaskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetPerDay)
        assertTrue(tvUnmaskedRem.text.toString().contains("15,000"))
        assertTrue(tvUnmaskedDay.text.toString().contains("1,500"))

        ThemeManager.setPrivacyMode(themedContext, true)
        val maskedRoot = BudgetWidgetProvider.buildRemoteViews(themedContext, db)
            .apply(themedContext, android.widget.FrameLayout(themedContext))
        val tvMaskedRem = maskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetRemaining)
        val tvMaskedDay = maskedRoot.findViewById<android.widget.TextView>(R.id.tvWidgetPerDay)
        assertEquals(FinanceCoreMath.MASKED_CURRENCY, tvMaskedRem.text.toString())
        assertTrue(tvMaskedDay.text.toString().contains(FinanceCoreMath.MASKED_CURRENCY))

        ThemeManager.setPrivacyMode(themedContext, false)
    }

    @Test
    fun `app shortcuts xml resolves cleanly under AppTheme`() {
        assertTrue(themedContext.resources.getXml(R.xml.shortcuts).next() >= 0)
        assertEquals("com.samiy.financemanager.ACTION_ADD_TX", MainActivity.ACTION_ADD_TX)
        assertEquals("com.samiy.financemanager.ACTION_ADD_MF", MainActivity.ACTION_ADD_MF)
        assertEquals("com.samiy.financemanager.ACTION_OPEN_LEDGER", MainActivity.ACTION_OPEN_LEDGER)
    }

    @Test
    fun `financeRepository awaits async initial cache and bumps databaseVersion`() {
        val appCtx = ApplicationProvider.getApplicationContext<Context>()
        val auth = com.samiy.financemanager.auth.GoogleAuthManager.getInstance(appCtx)
        val acct = com.google.android.gms.auth.api.signin.GoogleSignInAccount.fromAccount(
            android.accounts.Account(com.samiy.financemanager.auth.GoogleAuthManager.AUTHORIZED_EMAIL, "com.google")
        )
        com.samiy.financemanager.auth.GoogleAuthManager::class.java.getDeclaredField("currentAccount").apply {
            isAccessible = true
            set(auth, acct)
        }
        val repo = FinanceRepository.getInstance(appCtx)
        repo.awaitInitialCache(3000L)
        OfflineSyncBridge.clearAllQueued(appCtx)
        val beforeVersion = repo.databaseVersion

        val fresh = FinanceDatabase().apply {
            accounts.add(Account().apply {
                name = "HDFC"
                currentBalance = 12345.0
            })
        }
        repo.applyFreshDatabase(fresh)
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        assertTrue(repo.databaseVersion > beforeVersion)
        assertNotNull(repo.database)
        assertEquals(1, repo.database!!.accounts.size)
        assertEquals(12345.0, repo.awaitInitialCache(500L)!!.accounts[0].currentBalance, 0.01)
    }

    @Test
    fun `dateTimeHelper converts UTC ISO to IST and shifts months deterministically`() {
        assertEquals("01/12/2026", DateTimeHelper.formatDisplayDate("2026-11-30T20:00:00Z"))
        assertEquals("01/01/2027", DateTimeHelper.advanceDateByOneMonth("01/12/2026"))
        assertEquals("01/11/2026", DateTimeHelper.rollbackDateByOneMonth("01/12/2026"))
    }

    @Test
    fun `androidUiMapper maps complete database into immutable compose snapshot`() {
        val db = FinanceDatabase().apply {
            accounts.add(Account().apply { name = "HDFC"; currentBalance = 40000.0 })
            holdings.add(Holding().apply {
                schemeName = "Parag Parikh"
                savingsType = "Mutual Fund"
                units = 100.0
                investedValue = 80000.0
                currentValue = 95000.0
            })
            portfolioSummary.currentValuation = 95000.0
            portfolioSummary.totalInvested = 80000.0
            sips.add(SipItem().apply { fundName = "Parag Parikh"; currentSip = 10000.0 })
            goals.add(GoalItem("Emergency", 100000.0, 25000.0, 25.0, 0.0, """{"accounts":{"HDFC":0.5}}"""))
            creditCards.add(CreditCard(1, "HDFC Millennia", 3200.0, 450.0, FinanceCoreMath.todayIstString(), "", "Unpaid"))
        }

        val snap = AndroidUiMapper.toSnapshot(db, emptyList(), version = 7L, appVersion = "5.0")
        assertEquals(135000.0, snap.estimatedNetWorth, 0.01)
        assertEquals(10000.0, snap.totalSipMonthly, 0.01)
        assertEquals(20000.0, snap.goals.first().resolvedCurrent, 0.01)
        assertEquals(1, snap.reminders.size)
        assertEquals("₹1.35L", FinMngrFormat.formatCompactInr(snap.estimatedNetWorth, privacyMasked = false))
    }

    @Test
    fun `signedOut blocks repository database and scopes pin filenames by account`() {
        val appCtx = ApplicationProvider.getApplicationContext<Context>()
        val auth = com.samiy.financemanager.auth.GoogleAuthManager.getInstance(appCtx)
        com.samiy.financemanager.auth.GoogleAuthManager::class.java.getDeclaredField("currentAccount").apply {
            isAccessible = true
            set(auth, null)
        }
        val repo = FinanceRepository.getInstance(appCtx)
        assertNull(repo.database)
        assertNull(EncryptedCacheHelper.readPinCredential(appCtx, null))
        assertNull(EncryptedCacheHelper.readPinCredential(appCtx, "   "))

        val aliceLower = EncryptedCacheHelper.pinFileName("alice@gmail.com")
        val aliceUpper = EncryptedCacheHelper.pinFileName("  ALICE@GMAIL.COM ")
        val bob = EncryptedCacheHelper.pinFileName("bob@gmail.com")
        assertNotNull(aliceLower)
        assertEquals(aliceLower, aliceUpper)
        assertNotEquals(aliceLower, bob)
        assertNull(EncryptedCacheHelper.pinFileName(null))
        assertNull(EncryptedCacheHelper.pinFileName("  "))
    }

    @Test
    fun `empty FinanceDatabase has zeroed defaults and account switch resets clean`() {
        val empty = FinanceDatabase()
        assertEquals(0.0, empty.portfolioSummary.currentValuation, 0.001)
        assertEquals(0.0, empty.portfolioSummary.oneDayGain, 0.001)
        assertEquals(0, empty.portfolioSummary.totalAssetsCount)
        assertEquals(0.0, empty.currentCycle.budget, 0.001)
        assertEquals(0.0, empty.currentCycle.totalSpend, 0.001)

        com.samiy.financemanager.data.CalculationEngine.recalculate(empty)
        assertEquals(0.0, empty.currentCycle.budget, 0.001)
        assertEquals(0.0, empty.currentCycle.totalSpend, 0.001)
        assertEquals(0.0, empty.portfolioSummary.currentValuation, 0.001)
        assertTrue(empty.expenseTracker.isEmpty())
        assertTrue(empty.goals.isEmpty())
        assertTrue(empty.insurance.isEmpty())
        assertTrue(empty.accounts.isEmpty())
    }

    @Test
    fun `AndroidUiMapper with holdingsEnabled false hides holdings and excludes valuation`() {
        val db = FinanceDatabase().apply {
            accounts.add(com.samiy.financemanager.data.model.Account().apply {
                name = "HDFC"
                currentBalance = 30_000.0
            })
            holdings.add(com.samiy.financemanager.data.model.Holding().apply {
                schemeName = "Parag Parikh Flexi Cap"
                currentValue = 200_000.0
                investedValue = 150_000.0
                oneDayChange = 800.0
            })
            mutualFundTransactions.add(com.samiy.financemanager.data.model.MutualFundTransaction().apply {
                schemeName = "Parag Parikh Flexi Cap"
                units = 100.0
                nav = 2000.0
            })
            com.samiy.financemanager.data.CalculationEngine.recalculate(this)
        }

        val enabledSnap = com.samiy.financemanager.ui.compose.AndroidUiMapper.toSnapshot(db, emptyList(), 1L, holdingsEnabled = true)
        assertEquals(1, enabledSnap.holdings.size)
        assertEquals(230_000.0, enabledSnap.estimatedNetWorth, 0.01)

        val disabledSnap = com.samiy.financemanager.ui.compose.AndroidUiMapper.toSnapshot(db, emptyList(), 1L, holdingsEnabled = false)
        assertTrue(disabledSnap.holdings.isEmpty())
        assertTrue(disabledSnap.mutualFundTransactions.isEmpty())
        assertTrue(disabledSnap.savingsBreakdown.isEmpty())
        assertEquals(0.0, disabledSnap.totalHoldingsCurrent, 0.01)
        assertEquals(0.0, disabledSnap.totalHoldingsInvested, 0.01)
        assertEquals(0.0, disabledSnap.totalUnits, 0.01)
        assertEquals(30_000.0, disabledSnap.estimatedNetWorth, 0.01)
    }

    @Test
    fun `transaction subcategories only come from their configured categories`() {
        val db = FinanceDatabase()

        val emptySnapshot = com.samiy.financemanager.ui.compose.AndroidUiMapper.toSnapshot(
            db,
            emptyList(),
            version = 1L,
            holdingsEnabled = false
        )
        assertTrue(emptySnapshot.allSubCategories.isEmpty())
        assertTrue(emptySnapshot.categories.isEmpty())

        db.categories.add(com.samiy.financemanager.data.model.CategoryItem("Personal").apply {
            subCategories.add("Coffee")
        })
        val customSnapshot = com.samiy.financemanager.ui.compose.AndroidUiMapper.toSnapshot(
            db,
            emptyList(),
            version = 2L,
            holdingsEnabled = false
        )
        assertEquals(listOf("Coffee"), customSnapshot.allSubCategories)
        assertEquals("Personal", customSnapshot.categories.single().name)
        assertEquals(listOf("Coffee"), customSnapshot.categories.single().subCategories)
    }

    @Test
    fun `custom cycleStartDay recalculates Android cycle window and re-buckets transactions`() {
        val today = FinanceCoreMath.currentIstDate()
        val (cy, cm) = FinanceCoreMath.cycleForDate(today, cycleStartDay = 1)
        val (expectedStart, expectedEnd) = FinanceCoreMath.cycleBounds(cy, cm, cycleStartDay = 1)
        val dateOnThird = String.format(Locale.US, "%02d/%02d/%04d", 3, cm, cy)

        val db = FinanceDatabase().apply {
            cycleStartDay = 1
            budget.add(com.samiy.financemanager.data.model.BudgetItem().apply {
                year = cy
                monthNumber = cm
                month = "Custom"
                budget = 30_000.0
            })
            transactions.add(com.samiy.financemanager.data.model.Transaction().apply {
                id = 501L
                date = dateOnThird
                type = "Expense"
                subCategory = "Groceries"
                debit = -750.0
                debitWithoutSign = 750.0
                net = -750.0
                // Deliberately stored under the old 6th-to-5th prior month tag
                year = if (cm == 1) cy - 1 else cy
                month = if (cm == 1) 12 else cm - 1
            })
            com.samiy.financemanager.data.CalculationEngine.recalculate(this)
        }

        assertEquals(cy, db.currentCycle.cycleYear)
        assertEquals(cm, db.currentCycle.cycleMonthNumber)
        assertEquals(750.0, db.currentCycle.totalSpend, 0.01)

        val snap = com.samiy.financemanager.ui.compose.AndroidUiMapper.toSnapshot(db, emptyList(), 1L, holdingsEnabled = false)
        assertEquals(1, snap.currentCycle.cycleStartDay)
        assertEquals(FinanceCoreMath.formatDisplayDate(expectedStart.toString()), snap.currentCycle.cycleStart)
        assertEquals(FinanceCoreMath.formatDisplayDate(expectedEnd.toString()), snap.currentCycle.cycleEnd)
        assertEquals(750.0, snap.currentCycle.totalSpend, 0.01)
        assertEquals(cy, snap.transactions[0].cycleYear)
        assertEquals(cm, snap.transactions[0].cycleMonth)
    }

    @Test
    fun `driveSyncEnabled defaults off for non-owner accounts and persists toggle`() {
        val otherEmail = "optional-drive-android@example.com"
        assertTrue(EncryptedCacheHelper.isDriveSyncEnabled(themedContext, "samiyasti@gmail.com"))
        assertEquals(false, EncryptedCacheHelper.isDriveSyncEnabled(themedContext, otherEmail))

        EncryptedCacheHelper.setDriveSyncEnabled(themedContext, otherEmail, true)
        assertTrue(EncryptedCacheHelper.isDriveSyncEnabled(themedContext, otherEmail))

        EncryptedCacheHelper.setDriveSyncEnabled(themedContext, otherEmail, false)
        assertEquals(false, EncryptedCacheHelper.isDriveSyncEnabled(themedContext, otherEmail))
    }

    @Test
    fun `userGuideSeen defaults false per user and stays isolated across accounts`() {
        val userOne = "guide-user-one@example.com"
        val userTwo = "guide-user-two@example.com"
        assertEquals(false, EncryptedCacheHelper.hasSeenUserGuide(themedContext, userOne))
        assertEquals(false, EncryptedCacheHelper.hasSeenUserGuide(themedContext, userTwo))

        EncryptedCacheHelper.markUserGuideSeen(themedContext, userOne)
        assertTrue(EncryptedCacheHelper.hasSeenUserGuide(themedContext, userOne))
        assertEquals(false, EncryptedCacheHelper.hasSeenUserGuide(themedContext, userTwo))
    }
}
