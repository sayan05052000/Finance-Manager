package com.samiy.financemanager

import android.accounts.Account as AndroidAccount
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.data.FinanceRepository
import com.samiy.financemanager.data.local.OfflineSyncBridge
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
import com.samiy.financemanager.ui.compose.AndroidUiActions
import com.samiy.financemanager.ui.compose.AndroidUiMapper
import com.samiy.financemanager.ui.model.GoalDraft
import com.samiy.financemanager.ui.model.TxDraft
import com.samiy.financemanager.util.ThemeManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
class FinMngrFragmentsAndDialogsRobolectricTest {

    private lateinit var ctx: Context

    @Before
    fun setup() {
        ctx = ApplicationProvider.getApplicationContext()
        ThemeManager.setPrivacyMode(ctx, false)
        authorizeTestUser()
        seedDatabase()
    }

    private fun authorizeTestUser() {
        val auth = GoogleAuthManager.getInstance(ctx)
        val acct = GoogleSignInAccount.fromAccount(
            AndroidAccount(GoogleAuthManager.AUTHORIZED_EMAIL, "com.google")
        )
        val f = GoogleAuthManager::class.java.getDeclaredField("currentAccount")
        f.isAccessible = true
        f.set(auth, acct)
    }

    private fun seedDatabase() {
        val repo = FinanceRepository.getInstance(ctx)
        val db = FinanceDatabase().apply {
            accounts.add(Account().apply { name = "HDFC"; currentBalance = 42000.0 })
            loans.add(Loan().apply { name = "CREDIT CARD"; outstanding = -5000.0; isDebt = true })
            loans.add(Loan().apply { name = "PAYMENT"; outstanding = 5000.0; isDebt = false })
            creditCards.add(CreditCard(1, "HDFC Millennia", 5000.0, 1200.0, "25/12/2026", "25/11/2026", "Unpaid"))
            holdings.add(Holding().apply {
                schemeName = "Parag Parikh Flexi Cap"
                savingsType = "Mutual Fund"
                units = 120.5
                nav = 85.4
                investedValue = 9000.0
                currentValue = 10290.7
            })
            portfolioSummary.currentValuation = 10290.7
            portfolioSummary.totalInvested = 9000.0
            sips.add(SipItem().apply {
                fundName = "Parag Parikh Flexi Cap"
                role = "Core"
                currentSip = 5000.0
                currentMonth = "Nov 2026"
                currentStatus = "Paid"
                nextSip = 5000.0
                nextMonth = "Dec 2026"
                nextStatus = "Not Paid"
                bankAccount = "HDFC"
                platform = "Groww"
            })
            goals.add(GoalItem("Emergency Corpus", 100000.0, 25000.0, 25.0, 20.0, """{"accounts":{"HDFC":0.5}}"""))
            insurance.add(InsurancePolicy("POL-101", "05/05/2000", 18000.0, "10/11/2026", "10/11/2027", "10/11/2035", "9", "LIC Policies", "Savings", 500000.0, "Active"))
            transactions.add(Transaction().apply {
                id = 101L
                date = "01/12/2026"
                debit = -500.0
                debitWithoutSign = 500.0
                net = -500.0
                subCategory = "Food"
                type = "Expense"
                account = "HDFC"
                year = 2026
                month = 11
            })
            mutualFundTransactions.add(MutualFundTransaction().apply {
                id = 1L
                schemeName = "Parag Parikh Flexi Cap"
                date = "15/11/2026"
                units = 10.0
                nav = 80.0
                amount = 800.0
            })
        }
        repo.applyFreshDatabase(db)
    }

    @Test
    fun `financeDatabase roundTrips via reflectionless kotlinx serialization`() {
        val db = FinanceRepository.getInstance(ctx).database!!
        val encoded = FinanceCoreJson.encode(db)
        val decoded = FinanceCoreJson.decodeOrNull<FinanceDatabase>(encoded)!!
        assertEquals(db.accounts.size, decoded.accounts.size)
        assertEquals(db.holdings.first().schemeName, decoded.holdings.first().schemeName)
        assertEquals(db.goals.first().name, decoded.goals.first().name)
    }

    @Test
    fun `androidUiActions validates goal over-allocation before staging`() {
        val repo = FinanceRepository.getInstance(ctx)
        var lastError: String? = null
        val actions = AndroidUiActions(
            context = ctx,
            repository = repo,
            onSyncRequested = {},
            onToggleThemeUi = {},
            onTogglePrivacyUi = {},
            onOpenAuthDialogUi = {},
            onShowToast = { msg, err -> if (err) lastError = msg },
            onRefreshQueueUi = {},
            onStageUndoTx = { _, _ -> },
            onRequestHapticTick = {},
            onRequestHapticConfirm = {},
            onLaunchCsvSave = { _, _ -> }
        )

        actions.onSaveGoal(
            GoalDraft(
                name = "Second Goal",
                targetAmount = 50000.0,
                currentAmount = 0.0,
                contributionJson = """{"accounts":{"HDFC":0.75}}"""
            )
        )
        assertTrue(lastError != null && lastError!!.contains("100%"))
    }

    @Test
    fun `androidUiActions stages local transaction and updates snapshot`() {
        val repo = FinanceRepository.getInstance(ctx)
        var toastMsg: String? = null
        val actions = AndroidUiActions(
            context = ctx,
            repository = repo,
            onSyncRequested = {},
            onToggleThemeUi = {},
            onTogglePrivacyUi = {},
            onOpenAuthDialogUi = {},
            onShowToast = { msg, err -> if (!err) toastMsg = msg },
            onRefreshQueueUi = {},
            onStageUndoTx = { _, _ -> },
            onRequestHapticTick = {},
            onRequestHapticConfirm = {},
            onLaunchCsvSave = { _, _ -> }
        )

        actions.onSaveTransaction(
            TxDraft(
                date = FinanceCoreMath.todayIstString(),
                type = "Expense",
                subCategory = "Coffee",
                account = "HDFC",
                loans = "",
                credit = 0.0,
                debitWithoutSign = 180.0,
                debit = -180.0,
                net = -180.0,
                description = "Espresso",
                year = 2026,
                month = 11,
                taggedCreditCard = "",
                isEffectingUnbilled = true,
                ccOffsetTarget = "unbilled"
            )
        )
        val deadline = System.currentTimeMillis() + 5000L
        while (toastMsg == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(25)
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        }

        val snap = AndroidUiMapper.toSnapshot(repo.database, emptyList(), repo.databaseVersion, "5.0")
        assertTrue(snap.transactions.any { it.subCategory == "Coffee" && it.description == "Espresso" })
        assertTrue(snap.allSubCategories.isEmpty())
        OfflineSyncBridge.clearAllQueued(ctx)
    }
}
