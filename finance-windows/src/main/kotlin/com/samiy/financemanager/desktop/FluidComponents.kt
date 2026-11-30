package com.samiy.financemanager.desktop

import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.geom.RoundRectangle2D
import javax.swing.BorderFactory
import javax.swing.Icon
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.JProgressBar
import javax.swing.border.EmptyBorder

enum class PillTone {
    NEUTRAL,
    PRIMARY_VIOLET,
    EMERALD_TEAL,
    SKY_BLUE,
    AMBER_ORANGE,
    ROSE_PINK
}

/**
 * Vibrant glassmorphic squircle card with dual-tone vertical gradient,
 * optional colored top accent glow, and luminous border outline.
 */
open class FluidCardPanel(
    layout: LayoutManager = BorderLayout(8, 8),
    private val arc: Int = 20,
    var accentColor: Color? = null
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
        val topColor = if (ThemeColors.isDark) Color(0x18, 0x20, 0x38) else Color(0xFF, 0xFF, 0xFF)
        val bottomColor = if (ThemeColors.isDark) Color(0x11, 0x16, 0x28) else Color(0xF8, 0xFA, 0xFF)
        g2.paint = GradientPaint(0f, 0f, topColor, 0f, h, bottomColor)
        g2.fill(shape)

        val ac = accentColor
        if (ac != null) {
            val glowAlpha = if (ThemeColors.isDark) 42 else 24
            g2.clip = shape
            g2.paint = GradientPaint(
                0f, 0f, Color(ac.red, ac.green, ac.blue, glowAlpha),
                w * 0.6f, h * 0.6f, Color(ac.red, ac.green, ac.blue, 0)
            )
            g2.fillRect(0, 0, width, height)
            // Top 3px gradient accent bar
            g2.paint = GradientPaint(
                0f, 0f, ac,
                w, 0f, Color((ac.red + 60).coerceAtMost(255), (ac.green + 40).coerceAtMost(255), ac.blue, 190)
            )
            g2.fillRect(0, 0, width, 4)
            g2.clip = null
        }

        val borderColor = if (ac != null) {
            Color(ac.red, ac.green, ac.blue, if (ThemeColors.isDark) 130 else 110)
        } else if (ThemeColors.isDark) {
            Color(0x33, 0x41, 0x65, 190)
        } else {
            Color(0xCB, 0xD5, 0xE1, 220)
        }
        g2.color = borderColor
        g2.stroke = BasicStroke(1.2f)
        g2.draw(shape)
        g2.dispose()
        super.paintComponent(g)
    }
}

/**
 * Vibrant multi-tone pill button with gradient fills, hover brightening, and crisp contrast.
 */
class FluidPillButton(
    text: String,
    private val tone: PillTone = PillTone.NEUTRAL,
    icon: Icon? = null
) : JButton(text, icon) {
    private var hovered = false

    constructor(text: String, primaryAccent: Boolean = false, dangerAccent: Boolean = false, icon: Icon? = null) :
        this(
            text,
            when {
                primaryAccent -> PillTone.PRIMARY_VIOLET
                dangerAccent -> PillTone.ROSE_PINK
                else -> PillTone.NEUTRAL
            },
            icon
        )

    init {
        isContentAreaFilled = false
        isFocusPainted = false
        isBorderPainted = false
        isOpaque = false
        iconTextGap = 7
        font = Font("Segoe UI", Font.BOLD, 12)
        foreground = if (tone == PillTone.NEUTRAL) ThemeColors.TEXT_PRIMARY else Color.WHITE
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        border = BorderFactory.createEmptyBorder(7, 15, 7, 15)

        addMouseListener(object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) { hovered = true; repaint() }
            override fun mouseExited(e: MouseEvent) { hovered = false; repaint() }
        })
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        if (!isEnabled) {
            g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f)
        }
        val w = width.toFloat()
        val h = height.toFloat()
        val pill = RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, h, h)

        val (c1, c2) = when (tone) {
            PillTone.PRIMARY_VIOLET -> Color(0x8B, 0x5C, 0xF6) to Color(0x4F, 0x46, 0xE5)
            PillTone.EMERALD_TEAL -> Color(0x10, 0xB9, 0x81) to Color(0x06, 0xB6, 0xD4)
            PillTone.SKY_BLUE -> Color(0x0E, 0xA5, 0xE9) to Color(0x25, 0x63, 0xEB)
            PillTone.AMBER_ORANGE -> Color(0xF5, 0x9E, 0x0B) to Color(0xEA, 0x58, 0x0C)
            PillTone.ROSE_PINK -> Color(0xF4, 0x3F, 0x5E) to Color(0xDB, 0x27, 0x77)
            PillTone.NEUTRAL -> {
                val bg = if (ThemeColors.isDark) {
                    if (hovered && isEnabled) Color(0x2A, 0x36, 0x55) else Color(0x1C, 0x25, 0x3D)
                } else {
                    if (hovered && isEnabled) Color(0xE0, 0xE7, 0xFF) else Color(0xFF, 0xFF, 0xFF)
                }
                bg to bg
            }
        }

        if (tone != PillTone.NEUTRAL) {
            val start = if (hovered && isEnabled) c1.brighter() else c1
            val end = if (hovered && isEnabled) c2.brighter() else c2
            g2.paint = GradientPaint(0f, 0f, start, w, h, end)
            g2.fill(pill)
            foreground = Color.WHITE
        } else {
            g2.color = c1
            g2.fill(pill)
            g2.color = if (ThemeColors.isDark) Color(0x47, 0x55, 0x79, 170) else Color(0xC7, 0xD2, 0xFE, 220)
            g2.stroke = BasicStroke(1f)
            g2.draw(pill)
            foreground = ThemeColors.TEXT_PRIMARY
        }
        g2.dispose()

        val prevFg = foreground
        if (tone != PillTone.NEUTRAL) foreground = Color.WHITE
        super.paintComponent(g)
        foreground = prevFg
    }
}

/**
 * Pill-shaped high-contrast progress bar that keeps label text legible over both
 * vibrant filled segments and dark/light unfilled tracks.
 */
class FluidProgressBar : JProgressBar(0, 100) {
    init {
        isOpaque = false
        isBorderPainted = false
        isStringPainted = true
        font = Font("Segoe UI", Font.BOLD, 12)
        preferredSize = Dimension(240, 26)
        minimumSize = Dimension(120, 24)
    }

    override fun paintComponent(g: Graphics) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)

        val w = width
        val h = height
        val arc = h.toFloat()
        val trackShape = RoundRectangle2D.Float(0f, 0f, w - 1f, h - 1f, arc, arc)

        // Track background + subtle border
        g2.color = if (ThemeColors.isDark) Color(0x11, 0x18, 0x2C) else Color(0xE2, 0xE8, 0xF0)
        g2.fill(trackShape)
        g2.color = if (ThemeColors.isDark) Color(0x2F, 0x3D, 0x5E) else Color(0xCB, 0xD5, 0xE1)
        g2.stroke = BasicStroke(1f)
        g2.draw(trackShape)

        val span = (maximum - minimum).coerceAtLeast(1)
        val fraction = ((value - minimum).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val fillW = (w * fraction).toInt()
        val fillBase = foreground ?: ThemeColors.MINT

        if (fillW > 2) {
            g2.clip = trackShape
            val fillEnd = Color(
                (fillBase.red + 24).coerceAtMost(255),
                (fillBase.green + 20).coerceAtMost(255),
                (fillBase.blue + 24).coerceAtMost(255)
            )
            g2.paint = GradientPaint(0f, 0f, fillBase, fillW.toFloat(), h.toFloat(), fillEnd)
            g2.fillRect(0, 0, fillW, h)
            g2.clip = null
        }

        val label = if (isStringPainted) (string ?: "${(fraction * 100).toInt()}%") else ""
        if (label.isNotEmpty()) {
            g2.font = font
            val fm = g2.fontMetrics
            val textX = (w - fm.stringWidth(label)) / 2
            val textY = (h + fm.ascent - fm.descent) / 2

            // Unfilled portion text
            if (fillW < w) {
                g2.setClip(fillW, 0, w - fillW, h)
                g2.color = ThemeColors.TEXT_PRIMARY
                g2.drawString(label, textX, textY)
            }

            // Filled portion text with automatic luminance contrast
            if (fillW > 0) {
                g2.setClip(0, 0, fillW, h)
                val lum = 0.299 * fillBase.red + 0.587 * fillBase.green + 0.114 * fillBase.blue
                g2.color = if (lum > 142.0) Color(0x09, 0x0E, 0x1D) else Color.WHITE
                g2.drawString(label, textX, textY)
            }
            g2.clip = null
        }
        g2.dispose()
    }
}
