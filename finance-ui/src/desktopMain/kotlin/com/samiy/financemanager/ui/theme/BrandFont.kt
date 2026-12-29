package com.samiy.financemanager.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font

@OptIn(ExperimentalTextApi::class)
private val cachedPlusJakartaSans: FontFamily by lazy {
    runCatching {
        val stream = object {}.javaClass.getResourceAsStream("/fonts/plus_jakarta_sans.ttf")
            ?: Thread.currentThread().contextClassLoader?.getResourceAsStream("fonts/plus_jakarta_sans.ttf")
        val bytes = stream?.use { it.readBytes() } ?: return@runCatching FontFamily.SansSerif
        FontFamily(
            Font("pjs_400", bytes, FontWeight.Normal, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(400))),
            Font("pjs_500", bytes, FontWeight.Medium, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(500))),
            Font("pjs_600", bytes, FontWeight.SemiBold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(600))),
            Font("pjs_700", bytes, FontWeight.Bold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(700))),
            Font("pjs_800", bytes, FontWeight.ExtraBold, FontStyle.Normal, FontVariation.Settings(FontVariation.weight(800)))
        )
    }.getOrDefault(FontFamily.SansSerif)
}

actual fun defaultBrandFontFamily(): FontFamily = cachedPlusJakartaSans
