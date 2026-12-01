package com.samiy.financemanager.desktop.panels

import com.samiy.financemanager.desktop.FluidPillButton
import com.samiy.financemanager.desktop.IconKind
import com.samiy.financemanager.desktop.PillTone
import com.samiy.financemanager.desktop.SelectOption
import com.samiy.financemanager.desktop.ThemeColors
import com.samiy.financemanager.desktop.VectorIcon
import com.samiy.financemanager.desktop.WrapLayout
import java.awt.BorderLayout
import java.awt.Color
import java.awt.FlowLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.JComboBox
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTable
import javax.swing.JTextField
import javax.swing.border.EmptyBorder
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import javax.swing.table.DefaultTableModel

object LedgerPanel {
    fun build(
        txtSearch: JTextField,
        cmbCycleFilter: JComboBox<SelectOption>,
        cmbTypeFilter: JComboBox<SelectOption>,
        cmbSourceFilter: JComboBox<SelectOption>,
        ledgerTable: JTable,
        ledgerModel: DefaultTableModel,
        onFilterChanged: () -> Unit,
        onResetFilters: () -> Unit,
        onSortSheet: () -> Unit,
        onExportCsv: () -> Unit,
        onEditTx: () -> Unit,
        onDeleteTx: () -> Unit,
        onAddTx: () -> Unit,
        onDoubleClickTxId: (Long) -> Unit
    ): JPanel {
        val panel = JPanel(BorderLayout(10, 10)).apply {
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 18, 14, 18)
        }

        val toolbar = JPanel(WrapLayout(FlowLayout.LEFT, 8, 6)).apply { background = ThemeColors.BG_CANVAS }

        txtSearch.columns = 18
        txtSearch.putClientProperty("JTextField.placeholderText", "Search notes, sub-category, amount...")
        val ledgerSearchTimer = javax.swing.Timer(120) { onFilterChanged() }.apply { isRepeats = false }
        txtSearch.document.addDocumentListener(object : DocumentListener {
            private fun schedule() = ledgerSearchTimer.restart()
            override fun insertUpdate(e: DocumentEvent?) = schedule()
            override fun removeUpdate(e: DocumentEvent?) = schedule()
            override fun changedUpdate(e: DocumentEvent?) = schedule()
        })
        cmbTypeFilter.addActionListener { onFilterChanged() }
        cmbCycleFilter.addActionListener { onFilterChanged() }
        cmbSourceFilter.addActionListener { onFilterChanged() }

        toolbar.add(JLabel("Search:"))
        toolbar.add(txtSearch)
        toolbar.add(cmbCycleFilter)
        toolbar.add(cmbTypeFilter)
        toolbar.add(cmbSourceFilter)
        toolbar.add(
            FluidPillButton("Reset", PillTone.AMBER_ORANGE, VectorIcon(IconKind.REFRESH, 13) { Color.WHITE })
                .apply { addActionListener { onResetFilters() } }
        )
        toolbar.add(
            FluidPillButton("Sort Sheet", PillTone.AMBER_ORANGE, VectorIcon(IconKind.SORT, 14) { Color.WHITE })
                .apply { addActionListener { onSortSheet() } }
        )
        toolbar.add(
            FluidPillButton("Export CSV", PillTone.SKY_BLUE, VectorIcon(IconKind.DOWNLOAD, 14) { Color.WHITE })
                .apply { addActionListener { onExportCsv() } }
        )
        toolbar.add(
            FluidPillButton("Edit", PillTone.SKY_BLUE, VectorIcon(IconKind.EDIT, 14) { Color.WHITE })
                .apply { addActionListener { onEditTx() } }
        )
        toolbar.add(
            FluidPillButton("Delete", PillTone.ROSE_PINK, VectorIcon(IconKind.TRASH, 14) { Color.WHITE })
                .apply { addActionListener { onDeleteTx() } }
        )
        toolbar.add(
            FluidPillButton("Add Tx", PillTone.EMERALD_TEAL, VectorIcon(IconKind.PLUS, 14) { Color.WHITE })
                .apply { addActionListener { onAddTx() } }
        )

        ledgerTable.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && ledgerTable.selectedRow >= 0) {
                    val modelRow = ledgerTable.convertRowIndexToModel(ledgerTable.selectedRow)
                    val id = (ledgerModel.getValueAt(modelRow, 0) as? Number)?.toLong() ?: return
                    onDoubleClickTxId(id)
                }
            }
        })

        panel.add(toolbar, BorderLayout.NORTH)
        panel.add(JScrollPane(ledgerTable), BorderLayout.CENTER)
        return panel
    }
}
