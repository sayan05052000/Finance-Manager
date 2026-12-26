package com.samiy.financemanager.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class FinMngrPalette(
    val isDark: Boolean,
    val bgCanvas: Color,
    val bgSidebar: Color,
    val bgCard: Color,
    val bgCardSecondary: Color,
    val bgPill: Color,
    val border: Color,
    val borderLuminous: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentCyan: Color,
    val accentBg: Color,
    val onAccent: Color,
    val emerald: Color,
    val mint: Color,
    val greenBg: Color,
    val rose: Color,
    val redBg: Color,
    val amber: Color,
    val amberBg: Color,
    val sky: Color,
    val blueBg: Color,
    val violet: Color,
    val purpleBg: Color,
    val headerStart: Color,
    val headerEnd: Color
) {
    /** Returns a high-contrast foreground color (dark ink or pure white) for any button/badge fill. */
    fun onColor(fill: Color): Color = if (fill.luminance() > 0.42f) Color(0xFF0A0F14) else Color.White
}

enum class FinMngrThemePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val isDark: Boolean
) {
    OBSIDIAN_EMERALD("obsidian_emerald", "Midnight Slate", "Velvet obsidian-slate with refined emerald", isDark = true),
    MIDNIGHT_SAPPHIRE("midnight_sapphire", "Deep Indigo", "Editorial navy-slate with steel blue", isDark = true),
    CARBON_AMETHYST("carbon_amethyst", "Warm Graphite", "Muted charcoal with soft lavender", isDark = true),
    MIST_LIGHT("mist_light", "Pure Alabaster", "Airy daylight canvas with crisp white cards", isDark = false),
    WARM_LINEN("warm_linen", "Soft Linen", "Warm editorial paper with deep mineral teal", isDark = false);

    companion object {
        fun fromId(id: String?): FinMngrThemePreset? =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) }

        fun resolve(presetId: String?, darkTheme: Boolean): FinMngrThemePreset {
            val matched = fromId(presetId)
            return if (matched != null && matched.isDark == darkTheme) matched
            else if (darkTheme) OBSIDIAN_EMERALD else MIST_LIGHT
        }
    }
}

val MidnightSapphirePalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF0A0E16),
    bgSidebar = Color(0xFF0E131E),
    bgCard = Color(0xFF131926),
    bgCardSecondary = Color(0xFF1B2334),
    bgPill = Color(0xFF222C40),
    border = Color(0xFF253046),
    borderLuminous = Color(0xFF34435F),
    textPrimary = Color(0xFFF1F5FB),
    textSecondary = Color(0xFF9EAAC0),
    textMuted = Color(0xFF6B7890),
    accentCyan = Color(0xFF56B4F2),
    accentBg = Color(0xFF14273A),
    onAccent = Color(0xFF081421),
    emerald = Color(0xFF2CC592),
    mint = Color(0xFF4CD1A4),
    greenBg = Color(0xFF122823),
    rose = Color(0xFFE57487),
    redBg = Color(0xFF2A181D),
    amber = Color(0xFFE3B65B),
    amberBg = Color(0xFF282115),
    sky = Color(0xFF6DB5EC),
    blueBg = Color(0xFF142437),
    violet = Color(0xFF9C9BF2),
    purpleBg = Color(0xFF1D1D33),
    headerStart = Color(0xFF0A0E16),
    headerEnd = Color(0xFF0A0E16)
)

val CarbonAmethystPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF0E0D11),
    bgSidebar = Color(0xFF131117),
    bgCard = Color(0xFF18161E),
    bgCardSecondary = Color(0xFF211E29),
    bgPill = Color(0xFF2A2634),
    border = Color(0xFF2E2A3A),
    borderLuminous = Color(0xFF423C52),
    textPrimary = Color(0xFFF4F2F8),
    textSecondary = Color(0xFFA7A1B5),
    textMuted = Color(0xFF756E84),
    accentCyan = Color(0xFFA994F6),
    accentBg = Color(0xFF241E38),
    onAccent = Color(0xFF140E26),
    emerald = Color(0xFF2DBFA8),
    mint = Color(0xFF50CEBA),
    greenBg = Color(0xFF132724),
    rose = Color(0xFFE27AA0),
    redBg = Color(0xFF2B1922),
    amber = Color(0xFFE2B359),
    amberBg = Color(0xFF282114),
    sky = Color(0xFF68B2E8),
    blueBg = Color(0xFF142434),
    violet = Color(0xFFBA9BF5),
    purpleBg = Color(0xFF231D36),
    headerStart = Color(0xFF0E0D11),
    headerEnd = Color(0xFF0E0D11)
)

val WarmLinenPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF6F2EA),
    bgSidebar = Color(0xFFFAF7F0),
    bgCard = Color(0xFFFFFDF9),
    bgCardSecondary = Color(0xFFEEE9DE),
    bgPill = Color(0xFFE5DFD2),
    border = Color(0xFFDFD8CA),
    borderLuminous = Color(0xFFCBC2B1),
    textPrimary = Color(0xFF1F1D19),
    textSecondary = Color(0xFF5C574F),
    textMuted = Color(0xFF837D73),
    accentCyan = Color(0xFF0E6E67),
    accentBg = Color(0xFFE2F0EE),
    onAccent = Color.White,
    emerald = Color(0xFF0E7A5F),
    mint = Color(0xFF0F6B56),
    greenBg = Color(0xFFE2F1EC),
    rose = Color(0xFFC23D54),
    redBg = Color(0xFFF8E8EB),
    amber = Color(0xFFA86A14),
    amberBg = Color(0xFFF7EEDB),
    sky = Color(0xFF1D6DA5),
    blueBg = Color(0xFFE4EFF7),
    violet = Color(0xFF6754B8),
    purpleBg = Color(0xFFECE9F7),
    headerStart = Color(0xFFF6F2EA),
    headerEnd = Color(0xFFF6F2EA)
)

val ObsidianDarkPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF0B0D10),
    bgSidebar = Color(0xFF0F1216),
    bgCard = Color(0xFF13171C),
    bgCardSecondary = Color(0xFF1B2027),
    bgPill = Color(0xFF232933),
    border = Color(0xFF252B35),
    borderLuminous = Color(0xFF353D4B),
    textPrimary = Color(0xFFF2F4F7),
    textSecondary = Color(0xFF9BA3B0),
    textMuted = Color(0xFF69717F),
    accentCyan = Color(0xFF2FD49D),
    accentBg = Color(0xFF142721),
    onAccent = Color(0xFF081A14),
    emerald = Color(0xFF26B888),
    mint = Color(0xFF42CE9F),
    greenBg = Color(0xFF132620),
    rose = Color(0xFFE86F82),
    redBg = Color(0xFF2A181C),
    amber = Color(0xFFE4B356),
    amberBg = Color(0xFF292114),
    sky = Color(0xFF5DA9E9),
    blueBg = Color(0xFF142333),
    violet = Color(0xFF9E8DF2),
    purpleBg = Color(0xFF1E1B30),
    headerStart = Color(0xFF0B0D10),
    headerEnd = Color(0xFF0B0D10)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF5F6F8),
    bgSidebar = Color(0xFFFAFAFB),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFEFF1F4),
    bgPill = Color(0xFFE6E9EE),
    border = Color(0xFFE1E5EC),
    borderLuminous = Color(0xFFCBD2DD),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF525E70),
    textMuted = Color(0xFF7B8596),
    accentCyan = Color(0xFF0B7A5C),
    accentBg = Color(0xFFE5F2ED),
    onAccent = Color.White,
    emerald = Color(0xFF0E7D5E),
    mint = Color(0xFF0B6E52),
    greenBg = Color(0xFFE5F2ED),
    rose = Color(0xFFC93B52),
    redBg = Color(0xFFFBE9EC),
    amber = Color(0xFFB4740E),
    amberBg = Color(0xFFFAF1DE),
    sky = Color(0xFF1B72B8),
    blueBg = Color(0xFFE6F0F9),
    violet = Color(0xFF6350C8),
    purpleBg = Color(0xFFEEEBF8),
    headerStart = Color(0xFFF5F6F8),
    headerEnd = Color(0xFFF5F6F8)
)

val LocalFinMngrPalette = staticCompositionLocalOf { ObsidianDarkPalette }

@Immutable
data class FinMngrCardStyle(
    val brush: Brush,
    val border: BorderStroke
)

@Immutable
data class FinMngrCardStyles(
    val neutral: FinMngrCardStyle,
    val emerald: FinMngrCardStyle,
    val violet: FinMngrCardStyle,
    val sky: FinMngrCardStyle,
    val rose: FinMngrCardStyle,
    val amber: FinMngrCardStyle
)

private fun buildCardStyles(p: FinMngrPalette): FinMngrCardStyles {
    val tintAlpha = if (p.isDark) 0.16f else 0.42f
    val accentBorderAlpha = if (p.isDark) 0.24f else 0.20f
    fun calmBorder(accent: Color) = BorderStroke(
        width = 0.6.dp,
        color = accent.copy(alpha = accentBorderAlpha)
    )
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.verticalGradient(listOf(p.bgCard, p.bgCard)),
            border = BorderStroke(
                width = 0.6.dp,
                color = p.border.copy(alpha = if (p.isDark) 0.62f else 0.85f)
            )
        ),
        emerald = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.greenBg.copy(alpha = tintAlpha), p.bgCard)),
            border = calmBorder(p.emerald)
        ),
        violet = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.purpleBg.copy(alpha = tintAlpha), p.bgCard)),
            border = calmBorder(p.violet)
        ),
        sky = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.blueBg.copy(alpha = tintAlpha), p.bgCard)),
            border = calmBorder(p.sky)
        ),
        rose = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.redBg.copy(alpha = tintAlpha), p.bgCard)),
            border = calmBorder(p.rose)
        ),
        amber = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.amberBg.copy(alpha = tintAlpha), p.bgCard)),
            border = calmBorder(p.amber)
        )
    )
}

private val PresetPalettes: Map<FinMngrThemePreset, FinMngrPalette> = mapOf(
    FinMngrThemePreset.OBSIDIAN_EMERALD to ObsidianDarkPalette,
    FinMngrThemePreset.MIDNIGHT_SAPPHIRE to MidnightSapphirePalette,
    FinMngrThemePreset.CARBON_AMETHYST to CarbonAmethystPalette,
    FinMngrThemePreset.MIST_LIGHT to MistLightPalette,
    FinMngrThemePreset.WARM_LINEN to WarmLinenPalette
)

private val PresetCardStyles: Map<FinMngrThemePreset, FinMngrCardStyles> =
    PresetPalettes.mapValues { (_, palette) -> buildCardStyles(palette) }

fun paletteForPreset(preset: FinMngrThemePreset): FinMngrPalette =
    PresetPalettes[preset] ?: ObsidianDarkPalette

val LocalFinMngrCardStyles = staticCompositionLocalOf { PresetCardStyles.getValue(FinMngrThemePreset.OBSIDIAN_EMERALD) }
val LocalFinMngrThemePreset = staticCompositionLocalOf { FinMngrThemePreset.OBSIDIAN_EMERALD }

object FinMngrThemeTokens {
    val palette: FinMngrPalette
        @Composable get() = LocalFinMngrPalette.current

    val cardStyles: FinMngrCardStyles
        @Composable get() = LocalFinMngrCardStyles.current

    val preset: FinMngrThemePreset
        @Composable get() = LocalFinMngrThemePreset.current

    val tabularNumStyle = TextStyle(
        fontFeatureSettings = "tnum",
        fontFamily = FontFamily.SansSerif
    )
}

private val FinMngrShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

private val FinMngrTypography = Typography(
    displaySmall = TextStyle(fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 36.sp, letterSpacing = (-0.85).sp),
    headlineMedium = TextStyle(fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 31.sp, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp, letterSpacing = (-0.25).sp),
    titleMedium = TextStyle(fontSize = 15.5.sp, fontWeight = FontWeight.Bold, lineHeight = 21.sp, letterSpacing = (-0.1).sp),
    titleSmall = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp, letterSpacing = 0.15.sp),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp, letterSpacing = 0.1.sp)
)

@Composable
fun FinMngrTheme(
    darkTheme: Boolean = true,
    themePresetId: String? = null,
    content: @Composable () -> Unit
) {
    val resolvedPreset = FinMngrThemePreset.resolve(themePresetId, darkTheme)
    val target = paletteForPreset(resolvedPreset)
    val animSpec = tween<Color>(durationMillis = 220)
    val p = target.copy(
        bgCanvas = animateColorAsState(target.bgCanvas, animSpec, label = "bgCanvas").value,
        bgSidebar = animateColorAsState(target.bgSidebar, animSpec, label = "bgSidebar").value,
        bgCard = animateColorAsState(target.bgCard, animSpec, label = "bgCard").value,
        bgCardSecondary = animateColorAsState(target.bgCardSecondary, animSpec, label = "bgCardSecondary").value,
        bgPill = animateColorAsState(target.bgPill, animSpec, label = "bgPill").value,
        accentCyan = animateColorAsState(target.accentCyan, animSpec, label = "accentCyan").value,
        textPrimary = animateColorAsState(target.textPrimary, animSpec, label = "textPrimary").value,
        textSecondary = animateColorAsState(target.textSecondary, animSpec, label = "textSecondary").value
    )
    val colorScheme = if (resolvedPreset.isDark) {
        darkColorScheme(
            primary = p.accentCyan,
            onPrimary = p.onAccent,
            primaryContainer = p.accentBg,
            onPrimaryContainer = p.accentCyan,
            secondary = p.mint,
            onSecondary = p.onColor(p.mint),
            secondaryContainer = p.greenBg,
            onSecondaryContainer = p.mint,
            tertiary = p.violet,
            background = p.bgCanvas,
            onBackground = p.textPrimary,
            surface = p.bgCard,
            onSurface = p.textPrimary,
            surfaceVariant = p.bgCardSecondary,
            onSurfaceVariant = p.textSecondary,
            outline = p.border,
            error = p.rose
        )
    } else {
        lightColorScheme(
            primary = p.accentCyan,
            onPrimary = p.onAccent,
            primaryContainer = p.accentBg,
            onPrimaryContainer = p.accentCyan,
            secondary = p.mint,
            onSecondary = p.onColor(p.mint),
            secondaryContainer = p.greenBg,
            onSecondaryContainer = p.mint,
            tertiary = p.violet,
            background = p.bgCanvas,
            onBackground = p.textPrimary,
            surface = p.bgCard,
            onSurface = p.textPrimary,
            surfaceVariant = p.bgCardSecondary,
            onSurfaceVariant = p.textSecondary,
            outline = p.border,
            error = p.rose
        )
    }
    val cardStyles = PresetCardStyles[resolvedPreset] ?: PresetCardStyles.getValue(FinMngrThemePreset.OBSIDIAN_EMERALD)
    CompositionLocalProvider(
        LocalFinMngrPalette provides p,
        LocalFinMngrCardStyles provides cardStyles,
        LocalFinMngrThemePreset provides resolvedPreset
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinMngrTypography,
            shapes = FinMngrShapes,
            content = content
        )
    }
}
