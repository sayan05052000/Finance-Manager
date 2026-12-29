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
import androidx.compose.ui.graphics.lerp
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
    OBSIDIAN_EMERALD("obsidian_emerald", "AMOLED Obsidian", "True pitch black with Aurora emerald glow", isDark = true),
    MIDNIGHT_SAPPHIRE("midnight_sapphire", "Midnight Sapphire", "Deep space navy with luminous cyan & indigo", isDark = true),
    CARBON_AMETHYST("carbon_amethyst", "Carbon Amethyst", "Velvet graphite with royal amethyst & teal", isDark = true),
    MIST_LIGHT("mist_light", "Frosted Mist", "Crisp daylight slate with emerald accents", isDark = false),
    WARM_LINEN("warm_linen", "Warm Paper", "Low-glare warm parchment with deep teal", isDark = false);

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
    bgCanvas = Color(0xFF070A12),
    bgSidebar = Color(0xFF0B0F1A),
    bgCard = Color(0xFF111726),
    bgCardSecondary = Color(0xFF172033),
    bgPill = Color(0xFF1E2940),
    border = Color(0x14FFFFFF),
    borderLuminous = Color(0x24FFFFFF),
    textPrimary = Color(0xFFF3F6FC),
    textSecondary = Color(0xFF9FB0CC),
    textMuted = Color(0xFF7083A3),
    accentCyan = Color(0xFF38BDF8),
    accentBg = Color(0xFF102438),
    onAccent = Color(0xFF041729),
    emerald = Color(0xFF10B981),
    mint = Color(0xFF2DD4BF),
    greenBg = Color(0xFF0F2625),
    rose = Color(0xFFF46B84),
    redBg = Color(0xFF2B151D),
    amber = Color(0xFFF0B429),
    amberBg = Color(0xFF261F12),
    sky = Color(0xFF60A5FA),
    blueBg = Color(0xFF12233B),
    violet = Color(0xFF818CF8),
    purpleBg = Color(0xFF1A1E36),
    headerStart = Color(0xFF090C15),
    headerEnd = Color(0xFF090C15)
)

val CarbonAmethystPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF09080D),
    bgSidebar = Color(0xFF0E0C14),
    bgCard = Color(0xFF15121D),
    bgCardSecondary = Color(0xFF1C1826),
    bgPill = Color(0xFF252033),
    border = Color(0x14FFFFFF),
    borderLuminous = Color(0x24FFFFFF),
    textPrimary = Color(0xFFF7F5FC),
    textSecondary = Color(0xFFB1A8C4),
    textMuted = Color(0xFF7F7694),
    accentCyan = Color(0xFFA78BFA),
    accentBg = Color(0xFF221A36),
    onAccent = Color(0xFF120B24),
    emerald = Color(0xFF14B8A6),
    mint = Color(0xFF2DD4BF),
    greenBg = Color(0xFF0E2523),
    rose = Color(0xFFF472B6),
    redBg = Color(0xFF2B1522),
    amber = Color(0xFFF0B429),
    amberBg = Color(0xFF261F12),
    sky = Color(0xFF4CA8FF),
    blueBg = Color(0xFF102234),
    violet = Color(0xFFC084FC),
    purpleBg = Color(0xFF231836),
    headerStart = Color(0xFF0B0910),
    headerEnd = Color(0xFF0B0910)
)

val WarmLinenPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF6F3EC),
    bgSidebar = Color(0xFFFCF9F3),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFF1ECE2),
    bgPill = Color(0xFFEAE3D5),
    border = Color(0x14000000),
    borderLuminous = Color(0x24000000),
    textPrimary = Color(0xFF1A1815),
    textSecondary = Color(0xFF5A544B),
    textMuted = Color(0xFF7B7368),
    accentCyan = Color(0xFF0B8A7E),
    accentBg = Color(0xFFE2F2EF),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF0B7A6F),
    greenBg = Color(0xFFE0F2ED),
    rose = Color(0xFFD6284F),
    redBg = Color(0xFFFBE9EE),
    amber = Color(0xFFB45309),
    amberBg = Color(0xFFFDF0DA),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFE2F0FB),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFEDE8FC),
    headerStart = Color(0xFFFCF9F3),
    headerEnd = Color(0xFFFCF9F3)
)

val ObsidianDarkPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF08090C),
    bgSidebar = Color(0xFF0C0E13),
    bgCard = Color(0xFF12151C),
    bgCardSecondary = Color(0xFF181C25),
    bgPill = Color(0xFF1F2430),
    border = Color(0x14FFFFFF),
    borderLuminous = Color(0x24FFFFFF),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFF9EA6B7),
    textMuted = Color(0xFF737C8F),
    accentCyan = Color(0xFF10D990),
    accentBg = Color(0xFF102720),
    onAccent = Color(0xFF041A12),
    emerald = Color(0xFF10B981),
    mint = Color(0xFF34D399),
    greenBg = Color(0xFF10251F),
    rose = Color(0xFFF46B84),
    redBg = Color(0xFF28161C),
    amber = Color(0xFFF0B429),
    amberBg = Color(0xFF262012),
    sky = Color(0xFF4CA8FF),
    blueBg = Color(0xFF132030),
    violet = Color(0xFFA78BFA),
    purpleBg = Color(0xFF1E1A2E),
    headerStart = Color(0xFF0A0C10),
    headerEnd = Color(0xFF0A0C10)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF4F6F9),
    bgSidebar = Color(0xFFFFFFFF),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFF1F4F8),
    bgPill = Color(0xFFE9EEF5),
    border = Color(0x120F172A),
    borderLuminous = Color(0x200F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF4B5565),
    textMuted = Color(0xFF6B7485),
    accentCyan = Color(0xFF059669),
    accentBg = Color(0xFFE5F6EF),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF047857),
    greenBg = Color(0xFFE0F4EC),
    rose = Color(0xFFE11D48),
    redBg = Color(0xFFFCE9EE),
    amber = Color(0xFFD97706),
    amberBg = Color(0xFFFEF2DE),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFE3F1FC),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFEDE8FC),
    headerStart = Color(0xFFFFFFFF),
    headerEnd = Color(0xFFFFFFFF)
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
    // 100% opaque tonal fills prevent glossy alpha bleed and eliminate harsh 2018-style glass sheen.
    val tintWeight = if (p.isDark) 0.24f else 0.14f
    val borderAlpha = if (p.isDark) 0.22f else 0.18f
    fun matteTinted(bg: Color, accent: Color) = FinMngrCardStyle(
        brush = Brush.verticalGradient(listOf(lerp(p.bgCard, bg, tintWeight), p.bgCard)),
        border = BorderStroke(0.75.dp, accent.copy(alpha = borderAlpha))
    )
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.verticalGradient(listOf(p.bgCard, p.bgCard)),
            border = BorderStroke(0.75.dp, p.border)
        ),
        emerald = matteTinted(p.greenBg, p.emerald),
        violet = matteTinted(p.purpleBg, p.violet),
        sky = matteTinted(p.blueBg, p.sky),
        rose = matteTinted(p.redBg, p.rose),
        amber = matteTinted(p.amberBg, p.amber)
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
val LocalFinMngrFontFamily = staticCompositionLocalOf<FontFamily> { defaultBrandFontFamily() }

object FinMngrSpace {
    val screenPad = 18.dp
    val sectionGap = 14.dp
    val cardPad = 18.dp
    val heroPad = 20.dp
    val itemGap = 8.dp
}

object FinMngrRadius {
    val well = 12.dp
    val card = 16.dp
    val hero = 20.dp
    val sheet = 24.dp
    val pill = 100.dp
}

object FinMngrThemeTokens {
    val palette: FinMngrPalette
        @Composable get() = LocalFinMngrPalette.current

    val cardStyles: FinMngrCardStyles
        @Composable get() = LocalFinMngrCardStyles.current

    val preset: FinMngrThemePreset
        @Composable get() = LocalFinMngrThemePreset.current

    val fontFamily: FontFamily
        @Composable get() = LocalFinMngrFontFamily.current

    val tabularNumStyle: TextStyle
        @Composable get() = TextStyle(
            fontFeatureSettings = "tnum",
            fontFamily = LocalFinMngrFontFamily.current
        )
}

private val FinMngrShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

private fun buildTypography(font: FontFamily) = Typography(
    displaySmall = TextStyle(fontFamily = font, fontSize = 35.sp, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp, letterSpacing = (-1.15).sp),
    headlineMedium = TextStyle(fontFamily = font, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, lineHeight = 30.sp, letterSpacing = (-0.6).sp),
    titleLarge = TextStyle(fontFamily = font, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp, letterSpacing = (-0.35).sp),
    titleMedium = TextStyle(fontFamily = font, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, letterSpacing = (-0.15).sp),
    titleSmall = TextStyle(fontFamily = font, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontFamily = font, fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = font, fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    bodySmall = TextStyle(fontFamily = font, fontSize = 11.5.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = font, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp),
    labelMedium = TextStyle(fontFamily = font, fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp, letterSpacing = 0.1.sp),
    labelSmall = TextStyle(fontFamily = font, fontSize = 10.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp, letterSpacing = 0.15.sp)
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
    val fontFamily = LocalFinMngrFontFamily.current
    val typography = androidx.compose.runtime.remember(fontFamily) { buildTypography(fontFamily) }
    CompositionLocalProvider(
        LocalFinMngrPalette provides p,
        LocalFinMngrCardStyles provides cardStyles,
        LocalFinMngrThemePreset provides resolvedPreset
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = FinMngrShapes,
            content = content
        )
    }
}
