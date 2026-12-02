package com.samiy.financemanager.desktop

import java.awt.*
import java.awt.geom.Arc2D
import java.awt.geom.Ellipse2D
import java.awt.geom.GeneralPath
import java.awt.geom.Line2D
import javax.swing.Icon

enum class IconKind {
    SUN, MOON, EYE, EYE_OFF, HELP, REFRESH, SORT, DOWNLOAD, PLUS, EDIT, TRASH, CHECK,
    NAV_OVERVIEW, NAV_LEDGER, NAV_CYCLE, NAV_ACCOUNTS, NAV_HOLDINGS, NAV_GOALS
}

/**
 * Crisp Graphics2D vector icon that never depends on OS font glyph coverage.
 */
class VectorIcon(
    private val kind: IconKind,
    private val size: Int = 15,
    private val colorProvider: () -> Color
) : Icon {
    override fun getIconWidth(): Int = size
    override fun getIconHeight(): Int = size

    override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        g2.translate(x, y)
        g2.color = colorProvider()
        g2.stroke = BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)

        val s = size.toFloat()
        val m = s / 2f

        when (kind) {
            IconKind.SUN -> {
                val r = s * 0.22f
                g2.draw(Ellipse2D.Float(m - r, m - r, r * 2, r * 2))
                for (i in 0 until 8) {
                    val ang = Math.toRadians(i * 45.0)
                    val x1 = (m + kotlin.math.cos(ang) * (s * 0.32f)).toFloat()
                    val y1 = (m + kotlin.math.sin(ang) * (s * 0.32f)).toFloat()
                    val x2 = (m + kotlin.math.cos(ang) * (s * 0.44f)).toFloat()
                    val y2 = (m + kotlin.math.sin(ang) * (s * 0.44f)).toFloat()
                    g2.draw(Line2D.Float(x1, y1, x2, y2))
                }
            }
            IconKind.MOON -> {
                g2.draw(Arc2D.Float(s * 0.18f, s * 0.16f, s * 0.66f, s * 0.66f, 55f, 240f, Arc2D.OPEN))
                g2.draw(Arc2D.Float(s * 0.36f, s * 0.12f, s * 0.52f, s * 0.52f, 95f, 165f, Arc2D.OPEN))
            }
            IconKind.EYE -> {
                val p = GeneralPath().apply {
                    moveTo(s * 0.12f, m)
                    quadTo(m, s * 0.16f, s * 0.88f, m)
                    quadTo(m, s * 0.84f, s * 0.12f, m)
                }
                g2.draw(p)
                g2.draw(Ellipse2D.Float(m - s * 0.13f, m - s * 0.13f, s * 0.26f, s * 0.26f))
            }
            IconKind.EYE_OFF -> {
                val p = GeneralPath().apply {
                    moveTo(s * 0.12f, m)
                    quadTo(m, s * 0.18f, s * 0.88f, m)
                    quadTo(m, s * 0.82f, s * 0.12f, m)
                }
                g2.draw(p)
                g2.draw(Line2D.Float(s * 0.18f, s * 0.18f, s * 0.82f, s * 0.82f))
            }
            IconKind.HELP -> {
                g2.draw(Ellipse2D.Float(s * 0.14f, s * 0.14f, s * 0.72f, s * 0.72f))
                g2.draw(Arc2D.Float(s * 0.34f, s * 0.26f, s * 0.32f, s * 0.28f, 180f, -225f, Arc2D.OPEN))
                g2.draw(Line2D.Float(m, s * 0.54f, m, s * 0.60f))
                g2.fillOval((m - 1.2f).toInt(), (s * 0.70f).toInt(), 3, 3)
            }
            IconKind.REFRESH -> {
                g2.draw(Arc2D.Float(s * 0.18f, s * 0.18f, s * 0.64f, s * 0.64f, 35f, 285f, Arc2D.OPEN))
                val p = GeneralPath().apply {
                    moveTo(s * 0.66f, s * 0.16f)
                    lineTo(s * 0.84f, s * 0.28f)
                    lineTo(s * 0.68f, s * 0.38f)
                }
                g2.draw(p)
            }
            IconKind.SORT -> {
                g2.draw(Line2D.Float(s * 0.32f, s * 0.2f, s * 0.32f, s * 0.8f))
                g2.draw(Line2D.Float(s * 0.18f, s * 0.34f, s * 0.32f, s * 0.2f))
                g2.draw(Line2D.Float(s * 0.46f, s * 0.34f, s * 0.32f, s * 0.2f))
                g2.draw(Line2D.Float(s * 0.68f, s * 0.2f, s * 0.68f, s * 0.8f))
                g2.draw(Line2D.Float(s * 0.54f, s * 0.66f, s * 0.68f, s * 0.8f))
                g2.draw(Line2D.Float(s * 0.82f, s * 0.66f, s * 0.68f, s * 0.8f))
            }
            IconKind.DOWNLOAD -> {
                g2.draw(Line2D.Float(m, s * 0.16f, m, s * 0.64f))
                g2.draw(Line2D.Float(s * 0.30f, s * 0.48f, m, s * 0.66f))
                g2.draw(Line2D.Float(s * 0.70f, s * 0.48f, m, s * 0.66f))
                g2.draw(Line2D.Float(s * 0.20f, s * 0.82f, s * 0.80f, s * 0.82f))
            }
            IconKind.PLUS -> {
                g2.draw(Line2D.Float(m, s * 0.22f, m, s * 0.78f))
                g2.draw(Line2D.Float(s * 0.22f, m, s * 0.78f, m))
            }
            IconKind.EDIT -> {
                val p = GeneralPath().apply {
                    moveTo(s * 0.2f, s * 0.8f)
                    lineTo(s * 0.25f, s * 0.58f)
                    lineTo(s * 0.68f, s * 0.16f)
                    lineTo(s * 0.84f, s * 0.32f)
                    lineTo(s * 0.42f, s * 0.75f)
                    closePath()
                }
                g2.draw(p)
            }
            IconKind.TRASH -> {
                g2.draw(Line2D.Float(s * 0.20f, s * 0.28f, s * 0.80f, s * 0.28f))
                g2.draw(Line2D.Float(s * 0.38f, s * 0.18f, s * 0.62f, s * 0.18f))
                g2.drawRect((s * 0.28f).toInt(), (s * 0.28f).toInt(), (s * 0.44f).toInt(), (s * 0.54f).toInt())
            }
            IconKind.CHECK -> {
                val p = GeneralPath().apply {
                    moveTo(s * 0.20f, s * 0.52f)
                    lineTo(s * 0.42f, s * 0.74f)
                    lineTo(s * 0.82f, s * 0.28f)
                }
                g2.draw(p)
            }
            IconKind.NAV_OVERVIEW -> {
                val r = (s * 0.26f).toInt()
                g2.drawRoundRect((s * 0.16f).toInt(), (s * 0.16f).toInt(), r, r, 3, 3)
                g2.drawRoundRect((s * 0.56f).toInt(), (s * 0.16f).toInt(), r, r, 3, 3)
                g2.drawRoundRect((s * 0.16f).toInt(), (s * 0.56f).toInt(), r, r, 3, 3)
                g2.drawRoundRect((s * 0.56f).toInt(), (s * 0.56f).toInt(), r, r, 3, 3)
            }
            IconKind.NAV_LEDGER -> {
                g2.draw(Line2D.Float(s * 0.2f, s * 0.28f, s * 0.8f, s * 0.28f))
                g2.draw(Line2D.Float(s * 0.2f, s * 0.50f, s * 0.8f, s * 0.50f))
                g2.draw(Line2D.Float(s * 0.2f, s * 0.72f, s * 0.62f, s * 0.72f))
            }
            IconKind.NAV_CYCLE -> {
                g2.draw(Ellipse2D.Float(s * 0.16f, s * 0.16f, s * 0.68f, s * 0.68f))
                g2.draw(Line2D.Float(m, m, m, s * 0.28f))
                g2.draw(Line2D.Float(m, m, s * 0.68f, s * 0.58f))
            }
            IconKind.NAV_ACCOUNTS -> {
                g2.drawRoundRect((s * 0.14f).toInt(), (s * 0.24f).toInt(), (s * 0.72f).toInt(), (s * 0.52f).toInt(), 4, 4)
                g2.draw(Line2D.Float(s * 0.14f, s * 0.42f, s * 0.86f, s * 0.42f))
            }
            IconKind.NAV_HOLDINGS -> {
                val p = GeneralPath().apply {
                    moveTo(s * 0.16f, s * 0.72f)
                    lineTo(s * 0.40f, s * 0.48f)
                    lineTo(s * 0.56f, s * 0.58f)
                    lineTo(s * 0.84f, s * 0.26f)
                }
                g2.draw(p)
            }
            IconKind.NAV_GOALS -> {
                g2.draw(Ellipse2D.Float(s * 0.16f, s * 0.16f, s * 0.68f, s * 0.68f))
                g2.draw(Ellipse2D.Float(s * 0.34f, s * 0.34f, s * 0.32f, s * 0.32f))
            }
        }
        g2.dispose()
    }
}
