package com.samiy.financemanager.desktop

import java.awt.*
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.util.Locale
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

data class PaletteCommand(
    val title: String,
    val subtitle: String,
    val badge: String,
    val action: () -> Unit
) {
    override fun toString(): String = title
}

/**
 * Searchable Ctrl+K Quick Command Palette for FinMngr Desktop.
 * Supports instant filtering across tabs, quick actions, holdings, cards, accounts, and goals.
 */
object DesktopCommandPalette {

    fun show(owner: JFrame, commands: List<PaletteCommand>) {
        val dlg = JDialog(owner, "Quick Command Palette", true)
        dlg.isUndecorated = false
        dlg.setSize(580, 440)
        dlg.setLocationRelativeTo(owner)

        val root = JPanel(BorderLayout(0, 10)).apply {
            background = ThemeColors.BG_CANVAS
            border = EmptyBorder(14, 16, 14, 16)
        }

        val searchField = JTextField().apply {
            font = Font("Segoe UI", Font.PLAIN, 15)
            foreground = ThemeColors.TEXT_PRIMARY
            background = ThemeColors.BG_CARD
            caretColor = ThemeColors.TEAL
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ThemeColors.BORDER, 1, true),
                EmptyBorder(10, 12, 10, 12)
            )
            putClientProperty("JTextField.placeholderText", "Type a command, tab, fund, card, account, or goal…")
        }

        val listModel = DefaultListModel<PaletteCommand>()
        val resultList = JList(listModel).apply {
            background = ThemeColors.BG_CARD
            foreground = ThemeColors.TEXT_PRIMARY
            selectionBackground = Color(ThemeColors.TEAL.red, ThemeColors.TEAL.green, ThemeColors.TEAL.blue, if (ThemeColors.isDark) 70 else 45)
            selectionForeground = ThemeColors.TEXT_PRIMARY
            selectionMode = ListSelectionModel.SINGLE_SELECTION
            fixedCellHeight = 46
            cellRenderer = ListCellRenderer { list, value, index, isSelected, _ ->
                val row = JPanel(BorderLayout(10, 0)).apply {
                    isOpaque = true
                    background = if (isSelected) list.selectionBackground else if (index % 2 == 0) ThemeColors.BG_CARD else ThemeColors.BG_ROW_ALT
                    border = EmptyBorder(6, 12, 6, 12)
                }
                val textCol = JPanel(GridLayout(2, 1, 0, 2)).apply { isOpaque = false }
                textCol.add(JLabel(value.title).apply {
                    font = Font("Segoe UI", Font.BOLD, 13)
                    foreground = ThemeColors.TEXT_PRIMARY
                })
                textCol.add(JLabel(value.subtitle).apply {
                    font = Font("Segoe UI", Font.PLAIN, 11)
                    foreground = ThemeColors.TEXT_SECONDARY
                })
                val badgeLbl = JLabel(value.badge).apply {
                    font = Font("Segoe UI", Font.BOLD, 11)
                    foreground = ThemeColors.TEAL
                    border = EmptyBorder(0, 8, 0, 0)
                }
                row.add(textCol, BorderLayout.CENTER)
                row.add(badgeLbl, BorderLayout.EAST)
                row
            }
        }

        fun reload(query: String) {
            val q = query.trim().lowercase(Locale.ROOT)
            val terms = if (q.isEmpty()) emptyList() else q.split(Regex("\\s+")).filter { it.isNotEmpty() }
            listModel.clear()
            val matches = if (terms.isEmpty()) {
                commands
            } else {
                commands.filter { cmd ->
                    val hay = "${cmd.title} ${cmd.subtitle} ${cmd.badge}".lowercase(Locale.ROOT)
                    terms.all { hay.contains(it) }
                }
            }
            matches.forEach { listModel.addElement(it) }
            if (listModel.size() > 0) {
                resultList.selectedIndex = 0
                resultList.ensureIndexIsVisible(0)
            }
        }

        fun executeSelected() {
            val chosen = resultList.selectedValue ?: return
            dlg.dispose()
            SwingUtilities.invokeLater { chosen.action() }
        }

        reload("")

        searchField.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = reload(searchField.text)
            override fun removeUpdate(e: DocumentEvent?) = reload(searchField.text)
            override fun changedUpdate(e: DocumentEvent?) = reload(searchField.text)
        })

        searchField.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                when (e.keyCode) {
                    KeyEvent.VK_DOWN -> {
                        val next = (resultList.selectedIndex + 1).coerceAtMost(listModel.size() - 1)
                        if (next >= 0) {
                            resultList.selectedIndex = next
                            resultList.ensureIndexIsVisible(next)
                        }
                        e.consume()
                    }
                    KeyEvent.VK_UP -> {
                        val prev = (resultList.selectedIndex - 1).coerceAtLeast(0)
                        if (listModel.size() > 0) {
                            resultList.selectedIndex = prev
                            resultList.ensureIndexIsVisible(prev)
                        }
                        e.consume()
                    }
                    KeyEvent.VK_ENTER -> {
                        executeSelected()
                        e.consume()
                    }
                    KeyEvent.VK_ESCAPE -> {
                        dlg.dispose()
                        e.consume()
                    }
                }
            }
        })

        resultList.addKeyListener(object : KeyAdapter() {
            override fun keyPressed(e: KeyEvent) {
                if (e.keyCode == KeyEvent.VK_ENTER) {
                    executeSelected()
                } else if (e.keyCode == KeyEvent.VK_ESCAPE) {
                    dlg.dispose()
                }
            }
        })

        resultList.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount >= 1 && resultList.selectedValue != null && e.clickCount == 2) {
                    executeSelected()
                }
            }
        })

        val headerRow = JPanel(BorderLayout()).apply {
            isOpaque = false
            add(JLabel("Quick Command Palette  (Ctrl + K)").apply {
                font = Font("Segoe UI", Font.BOLD, 13)
                foreground = ThemeColors.TEXT_PRIMARY
            }, BorderLayout.WEST)
            add(JLabel("↑/↓ Navigate • Enter Run • Esc Close").apply {
                font = Font("Segoe UI", Font.PLAIN, 11)
                foreground = ThemeColors.TEXT_SECONDARY
            }, BorderLayout.EAST)
        }

        val topPanel = JPanel(BorderLayout(0, 8)).apply {
            isOpaque = false
            add(headerRow, BorderLayout.NORTH)
            add(searchField, BorderLayout.CENTER)
        }

        root.add(topPanel, BorderLayout.NORTH)
        root.add(JScrollPane(resultList).apply {
            border = BorderFactory.createLineBorder(ThemeColors.BORDER, 1, true)
        }, BorderLayout.CENTER)

        dlg.rootPane.registerKeyboardAction(
            { dlg.dispose() },
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        )
        dlg.contentPane = root
        SwingUtilities.invokeLater { searchField.requestFocusInWindow() }
        dlg.isVisible = true
    }
}
