package com.samiy.financemanager.desktop.panels

import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapPageScroll
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapTable
import com.samiy.financemanager.desktop.FluidCardPanel
import com.samiy.financemanager.desktop.FluidPillButton
import com.samiy.financemanager.desktop.FluidProgressBar
import com.samiy.financemanager.desktop.IconKind
import com.samiy.financemanager.desktop.PillTone
import com.samiy.financemanager.desktop.ThemeColors
import com.samiy.financemanager.desktop.VectorIcon
import com.samiy.financemanager.desktop.WrapLayout
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridLayout
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JComponent
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.border.EmptyBorder

object GoalsInsurancePanel {
    fun build(
        goalsTable: JTable,
        insuranceTable: JTable,
        lblInsAnnualPremium: JLabel,
        lblInsGoalFunded: JLabel,
        lblInsGoalTarget: JLabel,
        lblInsPctBadge: JLabel,
        lblInsRemainingNote: JLabel,
        insProgressBar: FluidProgressBar,
        onEditGoal: () -> Unit,
        onDeleteGoal: () -> Unit,
        onAddGoal: () -> Unit,
        onMarkPolicyPaid: () -> Unit,
        onEditPolicy: () -> Unit,
        onAddPolicy: () -> Unit
    ): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }

        val goalToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { isOpaque = false }
        goalToolbar.add(
            FluidPillButton("Edit Goal", PillTone.AMBER_ORANGE, VectorIcon(IconKind.EDIT, 13) { Color.WHITE })
                .apply { addActionListener { onEditGoal() } }
        )
        goalToolbar.add(
            FluidPillButton("Delete Goal", PillTone.ROSE_PINK, VectorIcon(IconKind.TRASH, 13) { Color.WHITE })
                .apply { addActionListener { onDeleteGoal() } }
        )
        goalToolbar.add(
            FluidPillButton("Add Goal", PillTone.EMERALD_TEAL, VectorIcon(IconKind.PLUS, 13) { Color.WHITE })
                .apply { addActionListener { onAddGoal() } }
        )

        val insToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { isOpaque = false }
        insToolbar.add(
            FluidPillButton("Mark Paid", PillTone.EMERALD_TEAL, VectorIcon(IconKind.CHECK, 13) { Color.WHITE })
                .apply { addActionListener { onMarkPolicyPaid() } }
        )
        insToolbar.add(
            FluidPillButton("Edit Policy", PillTone.AMBER_ORANGE, VectorIcon(IconKind.EDIT, 13) { Color.WHITE })
                .apply { addActionListener { onEditPolicy() } }
        )
        insToolbar.add(
            FluidPillButton("Add Policy", PillTone.PRIMARY_VIOLET, VectorIcon(IconKind.PLUS, 13) { Color.WHITE })
                .apply { addActionListener { onAddPolicy() } }
        )

        val insFinCard = FluidCardPanel(BorderLayout(10, 10), accentColor = ThemeColors.MINT).apply {
            maximumSize = Dimension(Int.MAX_VALUE, 155)
            val topBar = JPanel(BorderLayout()).apply { isOpaque = false }
            val titleLbl = JLabel("Health & Life Insurance Goal Financing").apply {
                font = Font("Segoe UI", Font.BOLD, 14)
                foreground = ThemeColors.TEXT_PRIMARY
            }
            lblInsPctBadge.font = Font("Segoe UI", Font.BOLD, 12)
            lblInsPctBadge.foreground = ThemeColors.AMBER
            topBar.add(titleLbl, BorderLayout.WEST)
            topBar.add(lblInsPctBadge, BorderLayout.EAST)

            val metricsRow = JPanel(GridLayout(1, 3, 14, 0)).apply { isOpaque = false }
            fun metricBox(label: String, valueLbl: JLabel, color: Color): JPanel = JPanel(BorderLayout(2, 2)).apply {
                isOpaque = false
                add(JLabel(label).apply {
                    font = Font("Segoe UI", Font.PLAIN, 11)
                    foreground = ThemeColors.TEXT_SECONDARY
                }, BorderLayout.NORTH)
                valueLbl.font = Font("Segoe UI", Font.BOLD, 16)
                valueLbl.foreground = color
                add(valueLbl, BorderLayout.CENTER)
            }
            metricsRow.add(metricBox("Total Annual Premiums", lblInsAnnualPremium, ThemeColors.AMBER))
            metricsRow.add(metricBox("Goal Funded (Health & Life)", lblInsGoalFunded, ThemeColors.MINT))
            metricsRow.add(metricBox("Goal Target", lblInsGoalTarget, ThemeColors.CYAN))

            val bottomBox = JPanel(BorderLayout(4, 6)).apply { isOpaque = false }
            insProgressBar.foreground = ThemeColors.MINT
            lblInsRemainingNote.font = Font("Segoe UI", Font.PLAIN, 11)
            lblInsRemainingNote.foreground = ThemeColors.TEXT_SECONDARY
            bottomBox.add(insProgressBar, BorderLayout.NORTH)
            bottomBox.add(lblInsRemainingNote, BorderLayout.SOUTH)

            add(topBar, BorderLayout.NORTH)
            add(metricsRow, BorderLayout.CENTER)
            add(bottomBox, BorderLayout.SOUTH)
        }

        stack.add(insFinCard)
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Financial Goals", goalsTable, goalToolbar, minHeight = 240, accentColor = ThemeColors.PINK))
        stack.add(Box.createVerticalStrut(12))
        stack.add(
            wrapTable(
                "Insurance Policies (LIC / Tata AIA) — Double-click row to update",
                insuranceTable,
                insToolbar,
                minHeight = 270,
                accentColor = ThemeColors.CYAN
            )
        )
        return wrapPageScroll(stack)
    }
}
