package com.samiy.financemanager;

import com.samiy.financemanager.data.CalculationEngine;
import com.samiy.financemanager.data.model.Account;
import com.samiy.financemanager.data.model.FinanceDatabase;
import com.samiy.financemanager.data.model.GoalItem;
import com.samiy.financemanager.data.model.Holding;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CalculationEngineGoalTest {

    @Test
    public void calculateGoalBalance_sumsLinkedAccountsAndMutualFunds() {
        FinanceDatabase db = new FinanceDatabase();

        Account hdfc = new Account();
        hdfc.name = "HDFC SAVINGS";
        hdfc.currentBalance = 10000.0;
        db.accounts.add(hdfc);

        Holding liquid = new Holding();
        liquid.schemeName = "ICICI Pru Liquid";
        liquid.savingsType = "Kuvera Surplus(Family)";
        liquid.currentValue = 50000.0;
        db.holdings.add(liquid);

        GoalItem goal = new GoalItem();
        goal.name = "Emergency Fund";
        goal.targetAmount = 100000.0;
        goal.contributionJson = "{\"accounts\":{\"HDFC SAVINGS\":0.5},\"mutual_funds\":[{\"column\":\"catgory\",\"value\":\"Kuvera Surplus(Family)\",\"percentage\":0.4}]}";

        double bal = CalculationEngine.calculateGoalBalance(goal, db);
        // 10000 * 0.5 + 50000 * 0.4 = 5000 + 20000 = 25000
        assertEquals(25000.0, bal, 0.01);
    }

    @Test
    public void calculateGoalBalance_manualTrackingUsesCurrentAmount() {
        FinanceDatabase db = new FinanceDatabase();
        GoalItem goal = new GoalItem();
        goal.name = "Manual Goal";
        goal.currentAmount = 12345.67;
        goal.contributionJson = "{}";

        assertEquals(12345.67, CalculationEngine.calculateGoalBalance(goal, db), 0.01);
    }

    @Test
    public void recalculate_updatesManualGoalPercentAndEmptyHoldings() {
        FinanceDatabase db = new FinanceDatabase();
        db.portfolioSummary.currentValuation = 9999.0;
        GoalItem manual = new GoalItem("Trip", 10000.0, 2500.0, 0.0, 0.0, "{}");
        db.goals.add(manual);

        CalculationEngine.recalculate(db);

        assertEquals(0.0, db.portfolioSummary.currentValuation, 0.01);
        assertEquals(25.0, db.goals.get(0).achievedPercent, 0.01);
    }
}
