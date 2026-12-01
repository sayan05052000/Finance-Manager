package com.samiy.financemanager.desktop.panels

import com.samiy.financemanager.desktop.DesktopUiHelpers.makeKpiCard
import com.samiy.financemanager.desktop.DesktopUiHelpers.styledTable
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapPageScroll
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapTable
import com.samiy.financemanager.desktop.FluidCardPanel
import com.samiy.financemanager.desktop.FluidProgressBar
import com.samiy.financemanager.desktop.ThemeColors
import java.awt.BorderLayout
import java.awt.Font
import java.awt.GridLayout
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.border.EmptyBorder
import javax.swing.table.DefaultTableModel

object OverviewPanel {
    fun build(
        kpiNetWorth: JLabel,
        kpiBank: JLabel,
        kpiHoldings: JLabel,
        kpiHoldingsGain: JLabel,
        kpiDebt: JLabel,
        kpiReceivables: JLabel,
        kpiCycleSpent: JLabel,
        kpiMonthlySip: JLabel,
        cycleProgressBar: FluidProgressBar,
        remindersModel: DefaultTableModel
    ): JComponent {
        val outer = JPanel(BorderLayout(14, 14)).apply {
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(18, 20, 18, 20)
        }

        val topSection = JPanel(BorderLayout(12, 12)).apply { background = ThemeColors.BG_CANVAS }
        val grid = JPanel(GridLayout(2, 4, 14, 14)).apply { background = ThemeColors.BG_CANVAS }
        grid.add(makeKpiCard("Estimated Net Worth", kpiNetWorth, ThemeColors.VIOLET))
        grid.add(makeKpiCard("Bank Balance", kpiBank, ThemeColors.MINT))
        grid.add(makeKpiCard("Holdings Market Value", kpiHoldings, ThemeColors.CYAN))
        grid.add(makeKpiCard("Holdings Total Returns", kpiHoldingsGain, ThemeColors.MINT))
        grid.add(makeKpiCard("Total Loan Debt", kpiDebt, ThemeColors.ROSE))
        grid.add(makeKpiCard("Receivables", kpiReceivables, ThemeColors.SKY))
        grid.add(makeKpiCard("Active Cycle Spent (6th-5th)", kpiCycleSpent, ThemeColors.AMBER))
        grid.add(makeKpiCard("Monthly SIP Commitment", kpiMonthlySip, ThemeColors.PINK))

        val card = FluidCardPanel(BorderLayout(8, 8), accentColor = ThemeColors.SKY).apply {
            add(JLabel("Active Cycle Budget Utilization").apply {
                font = Font("Segoe UI", Font.BOLD, 13)
                foreground = ThemeColors.TEXT_PRIMARY
            }, BorderLayout.NORTH)
            cycleProgressBar.foreground = ThemeColors.MINT
            add(cycleProgressBar, BorderLayout.CENTER)
        }
        topSection.add(grid, BorderLayout.CENTER)
        topSection.add(card, BorderLayout.SOUTH)

        outer.add(topSection, BorderLayout.NORTH)
        outer.add(
            wrapTable(
                "Upcoming Due Reminders (Cards & Insurance)",
                styledTable(remindersModel),
                minHeight = 240,
                accentColor = ThemeColors.AMBER
            ),
            BorderLayout.CENTER
        )
        return wrapPageScroll(outer)
    }
}
