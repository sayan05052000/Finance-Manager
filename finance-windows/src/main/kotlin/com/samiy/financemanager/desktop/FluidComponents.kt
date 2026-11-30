package com.samiy.financemanager.desktop

import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.geom.RoundRectangle2D
import javax.swing.BorderFactory
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.border.EmptyBorder

/**
 * Glassmorphic squircle card with dual-tone vertical acrylic gradient
 * and luminous 1px border outline, matching Android v3.1+ Fluid Design.
 */
open class FluidCardPanel(
    layout: LayoutManager = BorderLayout(8, 8),
    private val arc: Int = 20,
    private val topColor: Color = Color(0x21, 0x2D, 0x42),
    private val bottomColor: Color = Color(0x16, 0x20, 0x32),
    private val borderColor: Color = Color(0x47, 0x55, 0x69, 130)
) : JPanel(layout) {

    init {
        isOpaque = false
        border = EmptyBorder(14, 16, 14, 16)
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val w = width.toFloat()
        val h = height.toFloat()
        val shape = RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, arc.toFloat(), arc.toFloat())
        g2.paint = GradientPaint(0f, 0f, topColor, 0f, h, bottomColor)
        g2.fill(shape)
        g2.color = borderColor
        g2.stroke = BasicStroke(1.1f)
        g2.draw(shape)
        g2.dispose()
        super.paintComponent(g)
    }
}

/**
 * Full-pill fluid button with hover highlight and optional emerald/teal accent.
 */
class FluidPillButton(
    text: String,
    private val primaryAccent: Boolean = false
) : JButton(text) {
    private var hovered = false

    init {
        isContentAreaFilled = false
        isFocusPainted = false
        isBorderPainted = false
        isOpaque = false
        font = Font("Segoe UI", Font.BOLD, 12)
        foreground = if (primaryAccent) Color(0x04, 0x2F, 0x2E) else ThemeColors.TEXT_PRIMARY
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        border = BorderFactory.createEmptyBorder(7, 16, 7, 16)

        addMouseListener(object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) { hovered = true; repaint() }
            override fun mouseExited(e: MouseEvent) { hovered = false; repaint() }
        })
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val w = width.toFloat()
        val h = height.toFloat()
        val arc = h
        val pill = RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, arc, arc)

        if (primaryAccent) {
            val c1 = if (hovered) Color(0x5E, 0xEA, 0xD4) else ThemeColors.TEAL
            val c2 = if (hovered) Color(0x2D, 0xD4, 0xBF) else ThemeColors.MINT
            g2.paint = GradientPaint(0f, 0f, c1, w, h, c2)
            g2.fill(pill)
        } else {
            g2.color = if (hovered) Color(0x33, 0x41, 0x55) else Color(0x1E, 0x29, 0x3B)
            g2.fill(pill)
            g2.color = Color(0x47, 0x55, 0x69, 150)
            g2.stroke = BasicStroke(1f)
            g2.draw(pill)
        }
        g2.dispose()
        super.paintComponent(g)
    }
}
