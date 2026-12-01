package com.samiy.financemanager.desktop.panels

import com.samiy.financemanager.desktop.DesktopUiHelpers
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapComponent
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapPageScroll
import com.samiy.financemanager.desktop.DesktopUiHelpers.wrapTable
import com.samiy.financemanager.desktop.FluidPillButton
import com.samiy.financemanager.desktop.HoldingsGrowthChartPanel
import com.samiy.financemanager.desktop.IconKind
import com.samiy.financemanager.desktop.PillTone
import com.samiy.financemanager.desktop.SelectOption
import com.samiy.financemanager.desktop.ThemeColors
import com.samiy.financemanager.desktop.VectorIcon
import com.samiy.financemanager.desktop.WrapLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.JTextField
import javax.swing.border.EmptyBorder
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.table.DefaultTableModel

object HoldingsPanel {
    fun build(
        txtHoldingsSearch: JTextField,
        cmbHoldingsCatFilter: JComboBox<SelectOption>,
        cmbHoldingsSubCatFilter: JComboBox<SelectOption>,
        holdingsGrowthChart: HoldingsGrowthChartPanel,
        holdingsSummaryTable: JTable,
        holdingsTable: JTable,
        holdingsModel: DefaultTableModel,
        sipsTable: JTable,
        onHoldingsChanged: () -> Unit,
        onViewMfTx: () -> Unit,
        onAddMfTx: () -> Unit,
        onToggleSipStatus: (String) -> Unit,
        onEditSip: () -> Unit,
        onDeleteSip: () -> Unit,
        onAddSip: () -> Unit,
        onHoldingRowClick: (scheme: String, subCategory: String) -> Unit
    ): JComponent {
        val stack = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }

        val holdingsToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { isOpaque = false }
        txtHoldingsSearch.columns = 16
        txtHoldingsSearch.putClientProperty("JTextField.placeholderText", "Search scheme, savings type...")
        val holdingsSearchTimer = javax.swing.Timer(120) { onHoldingsChanged() }.apply { isRepeats = false }
        txtHoldingsSearch.document.addDocumentListener(object : DocumentListener {
            private fun schedule() = holdingsSearchTimer.restart()
            override fun insertUpdate(e: DocumentEvent?) = schedule()
            override fun removeUpdate(e: DocumentEvent?) = schedule()
            override fun changedUpdate(e: DocumentEvent?) = schedule()
        })
        cmbHoldingsCatFilter.addActionListener { onHoldingsChanged() }
        cmbHoldingsSubCatFilter.addActionListener { onHoldingsChanged() }
        holdingsToolbar.add(txtHoldingsSearch)
        holdingsToolbar.add(cmbHoldingsCatFilter)
        holdingsToolbar.add(cmbHoldingsSubCatFilter)
        holdingsToolbar.add(
            FluidPillButton("Reset", PillTone.AMBER_ORANGE, VectorIcon(IconKind.REFRESH, 13) { Color.WHITE }).apply {
                addActionListener {
                    txtHoldingsSearch.text = ""
                    DesktopUiHelpers.selectOptionByKey(cmbHoldingsCatFilter, "All Categories")
                    DesktopUiHelpers.selectOptionByKey(cmbHoldingsSubCatFilter, "All Sub-Categories")
                    onHoldingsChanged()
                }
            }
        )
        holdingsToolbar.add(FluidPillButton("View MF Tx", PillTone.SKY_BLUE).apply { addActionListener { onViewMfTx() } })
        holdingsToolbar.add(
            FluidPillButton("Add MF Tx", PillTone.EMERALD_TEAL, VectorIcon(IconKind.PLUS, 13) { Color.WHITE })
                .apply { addActionListener { onAddMfTx() } }
        )

        val sipToolbar = JPanel(WrapLayout(FlowLayout.LEFT, 6, 4)).apply { isOpaque = false }
        sipToolbar.add(
            FluidPillButton("Toggle Current", PillTone.EMERALD_TEAL, VectorIcon(IconKind.CHECK, 13) { Color.WHITE })
                .apply { addActionListener { onToggleSipStatus("current") } }
        )
        sipToolbar.add(
            FluidPillButton("Toggle Next", PillTone.SKY_BLUE, VectorIcon(IconKind.CHECK, 13) { Color.WHITE })
                .apply { addActionListener { onToggleSipStatus("next") } }
        )
        sipToolbar.add(
            FluidPillButton("Edit SIP", PillTone.AMBER_ORANGE, VectorIcon(IconKind.EDIT, 13) { Color.WHITE })
                .apply { addActionListener { onEditSip() } }
        )
        sipToolbar.add(
            FluidPillButton("Delete SIP", PillTone.ROSE_PINK, VectorIcon(IconKind.TRASH, 13) { Color.WHITE })
                .apply { addActionListener { onDeleteSip() } }
        )
        sipToolbar.add(
            FluidPillButton("Add SIP", PillTone.PRIMARY_VIOLET, VectorIcon(IconKind.PLUS, 13) { Color.WHITE })
                .apply { addActionListener { onAddSip() } }
        )

        holdingsTable.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (holdingsTable.selectedRow >= 0 && e.clickCount == 1) {
                    val modelRow = holdingsTable.convertRowIndexToModel(holdingsTable.selectedRow)
                    val scheme = holdingsModel.getValueAt(modelRow, 0)?.toString() ?: return
                    val subCat = holdingsModel.getValueAt(modelRow, 2)?.toString() ?: ""
                    onHoldingRowClick(scheme, subCat)
                }
            }
        })

        stack.add(wrapComponent("Portfolio Growth Over Time", holdingsGrowthChart, ThemeColors.MINT).apply {
            preferredSize = Dimension(0, 300)
            maximumSize = Dimension(Int.MAX_VALUE, 310)
        })
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Category & Sub-Category Summary", holdingsSummaryTable, minHeight = 250, accentColor = ThemeColors.CYAN))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Mutual Fund Holdings (Click row for transactions)", holdingsTable, holdingsToolbar, minHeight = 300, accentColor = ThemeColors.SKY))
        stack.add(Box.createVerticalStrut(12))
        stack.add(wrapTable("Systematic Investment Plans (SIPs)", sipsTable, sipToolbar, minHeight = 250, accentColor = ThemeColors.VIOLET))

        return wrapPageScroll(stack)
    }
}
