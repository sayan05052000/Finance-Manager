package com.samiy.financemanager.desktop.panels

import com.samiy.financemanager.desktop.DesktopUiHelpers.styledTable
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapPageScroll
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapTable
import com.samiy.financemanager.desktop.FluidPillButton
import com.samiy.financemanager.desktop.IconKind
import com.samiy.financemanager.desktop.PillTone
import com.samiy.financemanager.desktop.ThemeColors
import com.samiy.financemanager.desktop.VectorIcon
import com.samiy.financemanager.desktop.WrapLayout
import java.awt.Color
import java.awt.FlowLayout
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.border.EmptyBorder
import javax.swing.table.DefaultTableModel

object AccountsPanel {
    fun build(
        cardsTable: JTable,
        accountsModel: DefaultTableModel,
        loansModel: DefaultTableModel,
        onAddCard: () -> Unit,
        onEditCard: () -> Unit,
        onMarkBillGenerated: () -> Unit,
        onMarkPaid: () -> Unit
    ): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }
        val cardToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { isOpaque = false }
        cardToolbar.add(
            FluidPillButton("Add Card", PillTone.EMERALD_TEAL, VectorIcon(IconKind.PLUS, 13) { Color.WHITE })
                .apply { addActionListener { onAddCard() } }
        )
        cardToolbar.add(
            FluidPillButton("Edit Card", PillTone.AMBER_ORANGE, VectorIcon(IconKind.EDIT, 13) { Color.WHITE })
                .apply { addActionListener { onEditCard() } }
        )
        cardToolbar.add(
            FluidPillButton("Bill Gen", PillTone.SKY_BLUE).apply { addActionListener { onMarkBillGenerated() } }
        )
        cardToolbar.add(
            FluidPillButton("Mark Paid", PillTone.PRIMARY_VIOLET, VectorIcon(IconKind.CHECK, 13) { Color.WHITE })
                .apply { addActionListener { onMarkPaid() } }
        )

        stack.add(wrapTable("Credit Cards", cardsTable, cardToolbar, minHeight = 220, accentColor = ThemeColors.VIOLET))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Bank Accounts", styledTable(accountsModel, signedAmountCol = 1), minHeight = 250, accentColor = ThemeColors.MINT))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Loans / Receivables / Ledgers", styledTable(loansModel, signedAmountCol = 2), minHeight = 280, accentColor = ThemeColors.ROSE))
        return wrapPageScroll(stack)
    }
}
