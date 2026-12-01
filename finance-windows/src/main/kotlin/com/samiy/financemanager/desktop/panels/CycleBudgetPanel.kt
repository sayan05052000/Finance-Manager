package com.samiy.financemanager.desktop.panels

import com.samiy.financemanager.desktop.CycleBarChartPanel
import com.samiy.financemanager.desktop.DailyExpenseTrajectoryPanel
import com.samiy.financemanager.desktop.DesktopUiHelpers.styledTable
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapComponent
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapPageScroll
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapTable
import com.samiy.financemanager.desktop.ThemeColors
import java.awt.Dimension
import java.awt.GridLayout
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.border.EmptyBorder
import javax.swing.table.DefaultTableModel

object CycleBudgetPanel {
    fun build(
        cycleBarChart: CycleBarChartPanel,
        dailyTrajectoryChart: DailyExpenseTrajectoryPanel,
        budgetTable: JTable,
        cycleSubCatModel: DefaultTableModel
    ): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }
        val chartsRow = JPanel(GridLayout(1, 2, 12, 12)).apply {
            background = ThemeColors.BG_CANVAS
            maximumSize = Dimension(Int.MAX_VALUE, 280)
        }
        chartsRow.add(wrapComponent("Cycle Analytics (Budget vs Spent vs Invested)", cycleBarChart, ThemeColors.SKY))
        chartsRow.add(wrapComponent("Active Cycle Cumulative Spend Trajectory", dailyTrajectoryChart, ThemeColors.MINT))

        stack.add(chartsRow)
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Monthly Budget Cycles (6th to 5th)", budgetTable, minHeight = 260, accentColor = ThemeColors.AMBER))
        stack.add(Box.createVerticalStrut(12))
        stack.add(
            wrapTable(
                "Active Cycle Spending by Sub-Category",
                styledTable(cycleSubCatModel),
                minHeight = 240,
                accentColor = ThemeColors.VIOLET
            )
        )
        return wrapPageScroll(stack)
    }
}
