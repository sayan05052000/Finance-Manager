package com.samiy.financemanager

import android.accounts.Account as AndroidAccount
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.model.Account
import com.samiy.financemanager.data.model.CreditCard
import com.samiy.financemanager.data.model.FinanceDatabase
import com.samiy.financemanager.data.model.GoalItem
import com.samiy.financemanager.data.model.Holding
import com.samiy.financemanager.data.model.InsurancePolicy
import com.samiy.financemanager.data.model.Loan
import com.samiy.financemanager.data.model.MutualFundTransaction
import com.samiy.financemanager.data.model.SipItem
import com.samiy.financemanager.data.model.Transaction
import com.samiy.financemanager.ui.dialog.AccountTransactionsBottomSheet
import com.samiy.financemanager.ui.dialog.AddCreditCardBottomSheet
import com.samiy.financemanager.ui.dialog.AddGoalBottomSheet
import com.samiy.financemanager.ui.dialog.AddMutualFundTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.AddPolicyBottomSheet
import com.samiy.financemanager.ui.dialog.AddSipBottomSheet
import com.samiy.financemanager.ui.dialog.AddTransactionBottomSheet
import com.samiy.financemanager.ui.dialog.EditCreditCardBottomSheet
import com.samiy.financemanager.ui.dialog.EditGoalBottomSheet
import com.samiy.financemanager.ui.dialog.EditPolicyBottomSheet
import com.samiy.financemanager.ui.dialog.EditSipBottomSheet
import com.samiy.financemanager.ui.dialog.GoalContributionBottomSheet
import com.samiy.financemanager.ui.dialog.SipTracerBottomSheet
import com.samiy.financemanager.ui.dialog.TransactionDetailsBottomSheet
import com.samiy.financemanager.ui.dialog.ViewMfTransactionsBottomSheet
import com.samiy.financemanager.ui.fragment.AccountsFragment
import com.samiy.financemanager.ui.fragment.CycleFragment
import com.samiy.financemanager.ui.fragment.HoldingsFragment
import com.samiy.financemanager.ui.fragment.OverviewFragment
import com.samiy.financemanager.util.ThemeManager
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class FinMngrFragmentsAndDialogsRobolectricTest {

    class TestHostActivity : FragmentActivity()

    private lateinit var ctx: Context
    private lateinit var sampleHolding: Holding
    private lateinit var sampleTx: Transaction
    private lateinit var sampleGoal: GoalItem
    private lateinit var sampleSip: SipItem
    private lateinit var samplePolicy: InsurancePolicy
    private lateinit var sampleCard: CreditCard

    @Before
    fun setup() {
        ctx = ApplicationProvider.getApplicationContext()
        ThemeManager.setPrivacyMode(ctx, false)
        authorizeTestUser()
        seedDatabase()
    }

    private fun authorizeTestUser() {
        val auth = GoogleAuthManager.getInstance(ctx)
        val fakeAcc = GoogleSignInAccount.fromAccount(
            AndroidAccount(GoogleAuthManager.AUTHORIZED_EMAIL, "com.google")
        )
        val field = GoogleAuthManager::class.java.getDeclaredField("currentAccount")
        field.isAccessible = true
        field.set(auth, fakeAcc)
    }

    private fun seedDatabase() {
        sampleCard = CreditCard(1, "HDFC Millennia", 8000.0, 1200.0, "15/12/2026", "", "Unpaid")
        sampleHolding = Holding().apply {
            schemeName = "BANDHAN SMALL CAP FUND"
            category = "Equity"
            subCategory = "Small Cap"
            savingsType = "Mutual Fund"
            source = "Groww"
            units = 100.0
            nav = 60.5
            investedValue = 5000.0
            currentValue = 6050.0
            oneDayChange = 120.0
            returns = 1050.0
            absReturn = 21.0
            navDate = "01/12/2026"
        }
        sampleTx = Transaction().apply {
            id = 1L
            date = "10/11/2026"
            type = "Expense"
            subCategory = "Food"
            account = "HDFC SAVINGS"
            debitWithoutSign = 450.0
            debit = -450.0
            net = -450.0
            month = 11
            year = 2026
        }
        sampleSip = SipItem().apply {
            fundName = "BANDHAN SMALL CAP FUND"
            role = "Core"
            currentSip = 2000.0
            currentStatus = "Paid"
            nextSip = 2000.0
            nextStatus = "Not Paid"
            bankAccount = "HDFC SAVINGS"
            platform = "Groww"
            currentMonth = "Dec 2026"
            nextMonth = "Jan 2027"
        }
        sampleGoal = GoalItem(
            "Emergency Fund",
            100000.0,
            20000.0,
            20.0,
            0.0,
            """{"accounts":{"HDFC SAVINGS":0.5}}"""
        )
        samplePolicy = InsurancePolicy().apply {
            policyNumber = "POL123"
            subCategory = "Term Plan"
            category = "LIC"
            premiumAmount = 15000.0
            dueDate = "15/12/2026"
            lastPaid = "15/12/2025"
            installmentsRemaining = "14"
            sumAssured = 5000000.0
        }

        val db = FinanceDatabase().apply {
            accounts = arrayListOf(
                Account().apply { name = "HDFC SAVINGS"; currentBalance = 50000.0 },
                Account().apply { name = "PNB"; currentBalance = 12000.0 }
            )
            loans = arrayListOf(
                Loan().apply { name = "CREDIT CARD"; isDebt = true; outstanding = -8000.0 },
                Loan().apply { name = "PAYMENT"; isDebt = false; outstanding = 1500.0 }
            )
            creditCards = arrayListOf(sampleCard)
            holdings = arrayListOf(sampleHolding)
            mutualFundTransactions = arrayListOf(
                MutualFundTransaction().apply {
                    date = "01/11/2026"
                    schemeName = "BANDHAN SMALL CAP FUND"
                    fundCategory = "Equity"
                    fundSubCategory = "Small Cap"
                    subCategory = "Mutual Fund"
                    platform = "Groww"
                    folioNumber = "12345"
                    units = 100.0
                    nav = 50.0
                    currentNav = 60.5
                    amount = 5000.0
                    actualInvested = 5000.0
                }
            )
            transactions = arrayListOf(sampleTx)
            sips = arrayListOf(sampleSip)
            goals = arrayListOf(sampleGoal)
            insurance = arrayListOf(samplePolicy)
        }
        FinanceRepository.getInstance(ctx).applyFreshDatabase(db)
    }

    private fun attachAndRender(fragment: Fragment, widthPx: Int = 1080): TestHostActivity {
        val controller = Robolectric.buildActivity(TestHostActivity::class.java).setup()
        val activity = controller.get()
        activity.setTheme(R.style.AppTheme)
        val container = FrameLayout(activity).apply { id = android.R.id.content }
        activity.setContentView(container)

        activity.supportFragmentManager.beginTransaction()
            .replace(android.R.id.content, fragment)
            .commitNow()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, widthPx, 1920)
        val bmp = Bitmap.createBitmap(widthPx, 1920, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        activity.supportFragmentManager.beginTransaction()
            .replace(android.R.id.content, OverviewFragment())
            .commitNow()
        activity.supportFragmentManager.beginTransaction()
            .replace(android.R.id.content, fragment)
            .commitNow()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        return activity
    }

    @Test
    fun `holdings fragment renders draws clicks cards and launches MF bottom sheets without crash`() {
        val frag = HoldingsFragment()
        val activity = attachAndRender(frag, widthPx = 1080)
        ThemeManager.setPrivacyMode(ctx, true)
        frag.populateUI()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        val rv = frag.requireView().findViewById<RecyclerView>(R.id.rvHoldings)
        rv.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY)
        )
        rv.layout(0, 0, 1080, 1920)

        // Position 0 = header, position 1 = first Holding item
        val holdingCard = rv.findViewHolderForAdapterPosition(1)?.itemView
        assertNotNull(holdingCard)
        holdingCard?.findViewById<View>(R.id.btnViewHoldingTransactions)?.performClick()
        holdingCard?.findViewById<View>(R.id.btnAddHoldingTransaction)?.performClick()
        frag.requireView().findViewById<View>(R.id.btnAddMfTx)?.performClick()
        frag.requireView().findViewById<View>(R.id.btnViewMfTransactions)?.performClick()
        frag.requireView().findViewById<View>(R.id.btnSipTracer)?.performClick()
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()

        assertTrue(frag.isAdded && activity.supportFragmentManager.fragments.isNotEmpty())
    }

    @Test
    @Config(qualifiers = "w720dp")
    fun `holdings cycle overview and accounts render cleanly on w600dp tablet`() {
        attachAndRender(HoldingsFragment(), widthPx = 1440)
        attachAndRender(CycleFragment(), widthPx = 1440)
        attachAndRender(AccountsFragment(), widthPx = 1440)
        attachAndRender(OverviewFragment(), widthPx = 1440)
    }

    @Test
    fun `all converted Kotlin dialogs instantiate and bind cleanly when authorized`() {
        val controller = Robolectric.buildActivity(TestHostActivity::class.java).setup()
        val activity = controller.get()
        activity.setTheme(R.style.AppTheme)
        activity.setContentView(FrameLayout(activity).apply { id = android.R.id.content })

        val sheets = listOf(
            AddTransactionBottomSheet(),
            AddTransactionBottomSheet.newInstanceForEdit(sampleTx),
            AddTransactionBottomSheet.newInstanceForCreditCard("HDFC Millennia"),
            AddMutualFundTransactionBottomSheet(),
            AddMutualFundTransactionBottomSheet.newInstanceForHolding(sampleHolding),
            ViewMfTransactionsBottomSheet.newInstance(sampleHolding.schemeName, null),
            SipTracerBottomSheet(),
            AddSipBottomSheet.newInstance(),
            EditSipBottomSheet.newInstance(sampleSip),
            AddGoalBottomSheet.newInstance(),
            EditGoalBottomSheet.newInstance(sampleGoal),
            GoalContributionBottomSheet.newInstance(sampleGoal),
            EditPolicyBottomSheet.newInstance(samplePolicy, false),
            AccountTransactionsBottomSheet.newInstanceForAccount("HDFC SAVINGS", "₹50,000"),
            TransactionDetailsBottomSheet.newInstance(sampleTx),
            AddCreditCardBottomSheet.newInstance(),
            EditCreditCardBottomSheet.newInstance(sampleCard),
            AddPolicyBottomSheet()
        )

        sheets.forEachIndexed { idx, sheet ->
            sheet.show(activity.supportFragmentManager, "sheet_$idx")
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            assertTrue("Expected ${sheet::class.java.simpleName} view created", sheet.view != null)
            sheet.dismissAllowingStateLoss()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        }
    }
}
