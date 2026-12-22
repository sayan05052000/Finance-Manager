package com.samiy.financemanager.desktop

import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import java.awt.Color
import java.awt.Window

/**
 * Applies native Windows 10/11 DWM dark/light title bar, caption color,
 * title text color, and border color to the Compose Desktop AWT window.
 */
object WindowsTitleBarTheme {
    private const val DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1 = 19
    private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
    private const val DWMWA_BORDER_COLOR = 34
    private const val DWMWA_CAPTION_COLOR = 35
    private const val DWMWA_TEXT_COLOR = 36

    private interface DwmApi : StdCallLibrary {
        fun DwmSetWindowAttribute(
            hwnd: Pointer,
            dwAttribute: Int,
            pvAttribute: IntByReference,
            cbAttribute: Int
        ): Int

        companion object {
            val INSTANCE: DwmApi by lazy {
                Native.load("dwmapi", DwmApi::class.java)
            }
        }
    }

    private fun rgbToColorRef(r: Int, g: Int, b: Int): Int =
        ((b and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (r and 0xFF)

    fun apply(
        awtWindow: Window,
        darkTheme: Boolean,
        canvasRgb: Int? = null,
        captionRgb: Int? = null,
        textRgb: Int? = null,
        borderRgb: Int? = null
    ) {
        val bgRgb = canvasRgb ?: if (darkTheme) 0x09090B else 0xEEF2F8
        awtWindow.background = Color((bgRgb shr 16) and 0xFF, (bgRgb shr 8) and 0xFF, bgRgb and 0xFF)
        try {
            if (!System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)) return
            val hwnd = Native.getWindowPointer(awtWindow)
            if (hwnd == Pointer.NULL) return
            val dwm = DwmApi.INSTANCE
            val darkVal = IntByReference(if (darkTheme) 1 else 0)
            val hr = dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, darkVal, 4)
            if (hr != 0) {
                dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1, darkVal, 4)
            }
            val cap = captionRgb ?: if (darkTheme) 0x0D0D10 else 0xF7F9FD
            val txt = textRgb ?: if (darkTheme) 0xD4D4D8 else 0x162033
            val brd = borderRgb ?: if (darkTheme) 0x24242B else 0xD4DCEB
            val captionColor = rgbToColorRef((cap shr 16) and 0xFF, (cap shr 8) and 0xFF, cap and 0xFF)
            val textColor = rgbToColorRef((txt shr 16) and 0xFF, (txt shr 8) and 0xFF, txt and 0xFF)
            val borderColor = rgbToColorRef((brd shr 16) and 0xFF, (brd shr 8) and 0xFF, brd and 0xFF)
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_CAPTION_COLOR, IntByReference(captionColor), 4)
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_TEXT_COLOR, IntByReference(textColor), 4)
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_BORDER_COLOR, IntByReference(borderColor), 4)
            awtWindow.repaint()
        } catch (_: Exception) {}
    }
}
