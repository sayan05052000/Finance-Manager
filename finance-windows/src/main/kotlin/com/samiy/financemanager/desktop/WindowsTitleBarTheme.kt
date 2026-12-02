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

    fun apply(awtWindow: Window, darkTheme: Boolean) {
        awtWindow.background = if (darkTheme) Color(0x0E, 0x12, 0x19) else Color(0xEC, 0xEF, 0xF5)
        runCatching {
            if (!System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)) return
            val hwnd = Native.getWindowPointer(awtWindow)
            if (hwnd == Pointer.NULL) return
            val dwm = DwmApi.INSTANCE
            val darkVal = IntByReference(if (darkTheme) 1 else 0)
            val hr = dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, darkVal, 4)
            if (hr != 0) {
                dwm.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE_BEFORE_20H1, darkVal, 4)
            }
            val captionColor = if (darkTheme) rgbToColorRef(0x10, 0x15, 0x1F) else rgbToColorRef(0xE6, 0xEB, 0xF5)
            val textColor = if (darkTheme) rgbToColorRef(0xBF, 0xC7, 0xD6) else rgbToColorRef(0x2A, 0x34, 0x47)
            val borderColor = if (darkTheme) rgbToColorRef(0x25, 0x30, 0x44) else rgbToColorRef(0xD0, 0xD8, 0xE6)
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_CAPTION_COLOR, IntByReference(captionColor), 4)
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_TEXT_COLOR, IntByReference(textColor), 4)
            dwm.DwmSetWindowAttribute(hwnd, DWMWA_BORDER_COLOR, IntByReference(borderColor), 4)
            awtWindow.repaint()
        }
    }
}
