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
    bgCanvas = Color(0xFF060913),
    bgSidebar = Color(0xFF0A1020),
    bgCard = Color(0xFF0E1528),
    bgCardSecondary = Color(0xFF15203B),
    bgPill = Color(0xFF1C2947),
    border = Color(0xFF1E2D4D),
    borderLuminous = Color(0xFF2E4470),
    textPrimary = Color(0xFFF3F7FF),
    textSecondary = Color(0xFFA7B8D9),
    textMuted = Color(0xFF6B7FA6),
    accentCyan = Color(0xFF38BDF8),
    accentBg = Color(0xFF0B2740),
    onAccent = Color(0xFF041729),
    emerald = Color(0xFF10B981),
    mint = Color(0xFF2DD4BF),
    greenBg = Color(0xFF092524),
    rose = Color(0xFFFB7185),
    redBg = Color(0xFF2E121D),
    amber = Color(0xFFFBBF24),
    amberBg = Color(0xFF291F0C),
    sky = Color(0xFF60A5FA),
    blueBg = Color(0xFF0F2442),
    violet = Color(0xFF818CF8),
    purpleBg = Color(0xFF1A1D3D),
    headerStart = Color(0xFF080D1B),
    headerEnd = Color(0xFF0F1830)
)

val CarbonAmethystPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF08070C),
    bgSidebar = Color(0xFF0F0D16),
    bgCard = Color(0xFF14111E),
    bgCardSecondary = Color(0xFF1D192B),
    bgPill = Color(0xFF272238),
    border = Color(0xFF29243C),
    borderLuminous = Color(0xFF40385E),
    textPrimary = Color(0xFFF7F5FC),
    textSecondary = Color(0xFFB5AECB),
    textMuted = Color(0xFF7B7394),
    accentCyan = Color(0xFFA78BFA),
    accentBg = Color(0xFF22183E),
    onAccent = Color(0xFF120B24),
    emerald = Color(0xFF14B8A6),
    mint = Color(0xFF2DD4BF),
    greenBg = Color(0xFF0A2623),
    rose = Color(0xFFF472B6),
    redBg = Color(0xFF2E1324),
    amber = Color(0xFFFBBF24),
    amberBg = Color(0xFF291E0B),
    sky = Color(0xFF38BDF8),
    blueBg = Color(0xFF0D2236),
    violet = Color(0xFFC084FC),
    purpleBg = Color(0xFF23173B),
    headerStart = Color(0xFF0B0912),
    headerEnd = Color(0xFF151224)
)

val WarmLinenPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF7F4EC),
    bgSidebar = Color(0xFFFCF9F2),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFF1ECE0),
    bgPill = Color(0xFFE7E0D0),
    border = Color(0xFFE1D9C8),
    borderLuminous = Color(0xFFC8BDA8),
    textPrimary = Color(0xFF1C1917),
    textSecondary = Color(0xFF57534E),
    textMuted = Color(0xFF78716C),
    accentCyan = Color(0xFF0D9488),
    accentBg = Color(0xFFE0F4F1),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF0F766E),
    greenBg = Color(0xFFDBF3EE),
    rose = Color(0xFFE11D48),
    redBg = Color(0xFFFDE8EC),
    amber = Color(0xFFB45309),
    amberBg = Color(0xFFFEF0D4),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFE0F1FC),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFEEE8FD),
    headerStart = Color(0xFFFCF9F2),
    headerEnd = Color(0xFFF1ECE0)
)

val ObsidianDarkPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF050508),
    bgSidebar = Color(0xFF0A0A0F),
    bgCard = Color(0xFF0E0F14),
    bgCardSecondary = Color(0xFF161822),
    bgPill = Color(0xFF202331),
    border = Color(0xFF232635),
    borderLuminous = Color(0xFF353A50),
    textPrimary = Color(0xFFF6F7FB),
    textSecondary = Color(0xFFAAB0C4),
    textMuted = Color(0xFF71768A),
    accentCyan = Color(0xFF00E6A8),
    accentBg = Color(0xFF0A2B22),
    onAccent = Color(0xFF031A13),
    emerald = Color(0xFF10B981),
    mint = Color(0xFF34D399),
    greenBg = Color(0xFF0B241B),
    rose = Color(0xFFFB7185),
    redBg = Color(0xFF2D121A),
    amber = Color(0xFFFBBF24),
    amberBg = Color(0xFF291E0B),
    sky = Color(0xFF38BDF8),
    blueBg = Color(0xFF0D2234),
    violet = Color(0xFFA78BFA),
    purpleBg = Color(0xFF1D1732),
    headerStart = Color(0xFF08090D),
    headerEnd = Color(0xFF10121B)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF3F7FC),
    bgSidebar = Color(0xFFFAFBFD),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFEEF3F9),
    bgPill = Color(0xFFE3EAF3),
    border = Color(0xFFDCE3EE),
    borderLuminous = Color(0xFFC2CFE2),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    accentCyan = Color(0xFF059669),
    accentBg = Color(0xFFE5F7F0),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF047857),
    greenBg = Color(0xFFDCF5EB),
    rose = Color(0xFFE11D48),
    redBg = Color(0xFFFDE8EE),
    amber = Color(0xFFD97706),
    amberBg = Color(0xFFFEF3DC),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFE2F2FC),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFEEE8FD),
    headerStart = Color(0xFFFAFBFD),
    headerEnd = Color(0xFFEFF4FA)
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
    val tintAlpha = if (p.isDark) 0.34f else 0.70f
    val borderAlphaTop = if (p.isDark) 0.42f else 0.30f
    val borderAlphaBot = if (p.isDark) 0.18f else 0.14f
    fun sheenBorder(accent: Color) = BorderStroke(
        width = 0.85.dp,
        brush = Brush.verticalGradient(
            colors = listOf(accent.copy(alpha = borderAlphaTop), accent.copy(alpha = borderAlphaBot))
        )
    )
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.verticalGradient(listOf(p.bgCardSecondary.copy(alpha = if (p.isDark) 0.60f else 0.84f), p.bgCard)),
            border = BorderStroke(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        p.borderLuminous.copy(alpha = if (p.isDark) 0.76f else 0.68f),
                        p.border.copy(alpha = if (p.isDark) 0.58f else 0.72f)
                    )
                )
            )
        ),
        emerald = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.greenBg.copy(alpha = tintAlpha), p.bgCard)),
            border = sheenBorder(p.emerald)
        ),
        violet = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.purpleBg.copy(alpha = tintAlpha), p.bgCard)),
            border = sheenBorder(p.violet)
        ),
        sky = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.blueBg.copy(alpha = tintAlpha), p.bgCard)),
            border = sheenBorder(p.sky)
        ),
        rose = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.redBg.copy(alpha = tintAlpha), p.bgCard)),
            border = sheenBorder(p.rose)
        ),
        amber = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.amberBg.copy(alpha = tintAlpha), p.bgCard)),
            border = sheenBorder(p.amber)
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

object FinMngrSpace {
    val screenPad = 16.dp
    val sectionGap = 12.dp
    val cardPad = 16.dp
    val heroPad = 18.dp
    val itemGap = 8.dp
}

object FinMngrRadius {
    val well = 12.dp
    val card = 16.dp
    val hero = 20.dp
    val sheet = 22.dp
    val pill = 100.dp
}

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
