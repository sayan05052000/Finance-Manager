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
    OBSIDIAN_EMERALD("obsidian_emerald", "Aurora Emerald", "Lush midnight canvas with glowing mint, sky & coral", isDark = true),
    MIDNIGHT_SAPPHIRE("midnight_sapphire", "Midnight Sapphire", "Velvet indigo-navy with electric sky & aurora teal", isDark = true),
    CARBON_AMETHYST("carbon_amethyst", "Berry Amethyst", "Deep plum velvet with lavender, berry & teal", isDark = true),
    MIST_LIGHT("mist_light", "Daylight Pop", "Airy sky-mint light with crisp jewel accents", isDark = false),
    WARM_LINEN("warm_linen", "Sunlit Paper", "Cozy warm cream with botanical teal & honey", isDark = false);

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
    bgCanvas = Color(0xFF080E1C),
    bgSidebar = Color(0xFF0D1528),
    bgCard = Color(0xFF15213B),
    bgCardSecondary = Color(0xFF1E2E4F),
    bgPill = Color(0xFF273960),
    border = Color(0x1EFFFFFF),
    borderLuminous = Color(0x36FFFFFF),
    textPrimary = Color(0xFFF5F8FF),
    textSecondary = Color(0xFFA8B9D8),
    textMuted = Color(0xFF778CAF),
    accentCyan = Color(0xFF4CC9FF),
    accentBg = Color(0xFF102A45),
    onAccent = Color(0xFF041729),
    emerald = Color(0xFF1CE09A),
    mint = Color(0xFF34E8C7),
    greenBg = Color(0xFF0F2D2B),
    rose = Color(0xFFFF758F),
    redBg = Color(0xFF331826),
    amber = Color(0xFFFFC145),
    amberBg = Color(0xFF2E2312),
    sky = Color(0xFF66B3FF),
    blueBg = Color(0xFF142A48),
    violet = Color(0xFFA29BFF),
    purpleBg = Color(0xFF212247),
    headerStart = Color(0xFF0B1224),
    headerEnd = Color(0xFF0D1730)
)

val CarbonAmethystPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF0E0A18),
    bgSidebar = Color(0xFF140F22),
    bgCard = Color(0xFF1E1731),
    bgCardSecondary = Color(0xFF292041),
    bgPill = Color(0xFF352A52),
    border = Color(0x1EFFFFFF),
    borderLuminous = Color(0x36FFFFFF),
    textPrimary = Color(0xFFF9F6FF),
    textSecondary = Color(0xFFBCB0D4),
    textMuted = Color(0xFF8A7FA3),
    accentCyan = Color(0xFFB794FF),
    accentBg = Color(0xFF2A1E47),
    onAccent = Color(0xFF120B24),
    emerald = Color(0xFF22D3BB),
    mint = Color(0xFF43E8D3),
    greenBg = Color(0xFF102D2B),
    rose = Color(0xFFFF75B5),
    redBg = Color(0xFF35172A),
    amber = Color(0xFFFFC24D),
    amberBg = Color(0xFF2E2212),
    sky = Color(0xFF63B3FF),
    blueBg = Color(0xFF142744),
    violet = Color(0xFFC99BFF),
    purpleBg = Color(0xFF2A1C46),
    headerStart = Color(0xFF120D1F),
    headerEnd = Color(0xFF17102A)
)

val WarmLinenPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFFAF5EC),
    bgSidebar = Color(0xFFFFFBF4),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFF4EDE0),
    bgPill = Color(0xFFEBE1D0),
    border = Color(0x16000000),
    borderLuminous = Color(0x28000000),
    textPrimary = Color(0xFF1C1917),
    textSecondary = Color(0xFF575047),
    textMuted = Color(0xFF7D7468),
    accentCyan = Color(0xFF0D9488),
    accentBg = Color(0xFFDDF5F0),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF0F766E),
    greenBg = Color(0xFFDDF4EC),
    rose = Color(0xFFE11D48),
    redBg = Color(0xFFFFE7EE),
    amber = Color(0xFFD97706),
    amberBg = Color(0xFFFFF1D6),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFDFEFFC),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFEDE6FF),
    headerStart = Color(0xFFFFFCF6),
    headerEnd = Color(0xFFFFF7EC)
)

val ObsidianDarkPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF090E13),
    bgSidebar = Color(0xFF0E151C),
    bgCard = Color(0xFF152029),
    bgCardSecondary = Color(0xFF1D2B36),
    bgPill = Color(0xFF263846),
    border = Color(0x1EFFFFFF),
    borderLuminous = Color(0x34FFFFFF),
    textPrimary = Color(0xFFF5F8FA),
    textSecondary = Color(0xFFA4B3C2),
    textMuted = Color(0xFF768799),
    accentCyan = Color(0xFF14E59F),
    accentBg = Color(0xFF0E2F26),
    onAccent = Color(0xFF041C14),
    emerald = Color(0xFF10D090),
    mint = Color(0xFF3BE8AC),
    greenBg = Color(0xFF0F2D24),
    rose = Color(0xFFFF6B8A),
    redBg = Color(0xFF331823),
    amber = Color(0xFFFFBE3D),
    amberBg = Color(0xFF302411),
    sky = Color(0xFF4BB8FF),
    blueBg = Color(0xFF12283F),
    violet = Color(0xFFA78BFA),
    purpleBg = Color(0xFF221B3D),
    headerStart = Color(0xFF0C1319),
    headerEnd = Color(0xFF0E171F)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF2F6FA),
    bgSidebar = Color(0xFFFFFFFF),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFEDF3F8),
    bgPill = Color(0xFFE3ECF5),
    border = Color(0x140F172A),
    borderLuminous = Color(0x240F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF6B798C),
    accentCyan = Color(0xFF059669),
    accentBg = Color(0xFFDCF7EC),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF047857),
    greenBg = Color(0xFFD9F5EA),
    rose = Color(0xFFE11D48),
    redBg = Color(0xFFFFE6EE),
    amber = Color(0xFFD97706),
    amberBg = Color(0xFFFFF0D4),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFDDF0FD),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFEDE6FF),
    headerStart = Color(0xFFFFFFFF),
    headerEnd = Color(0xFFF6FAFF)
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
    // Rich, tactile tonal surfaces with soft top-edge luminous sheen for depth and warmth.
    val tintWeight = if (p.isDark) 0.44f else 0.32f
    val borderAlpha = if (p.isDark) 0.36f else 0.24f
    fun playfulTinted(bg: Color, accent: Color) = FinMngrCardStyle(
        brush = Brush.linearGradient(listOf(lerp(p.bgCard, bg, tintWeight), p.bgCard)),
        border = BorderStroke(
            0.9.dp,
            Brush.verticalGradient(
                listOf(
                    accent.copy(alpha = (borderAlpha + 0.14f).coerceAtMost(0.60f)),
                    accent.copy(alpha = borderAlpha * 0.55f)
                )
            )
        )
    )
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.linearGradient(
                listOf(
                    if (p.isDark) lerp(p.bgCard, p.bgCardSecondary, 0.36f) else p.bgCard,
                    p.bgCard
                )
            ),
            border = BorderStroke(
                0.85.dp,
                Brush.verticalGradient(
                    listOf(
                        if (p.isDark) Color.White.copy(alpha = 0.14f) else p.borderLuminous,
                        p.border.copy(alpha = if (p.isDark) 0.45f else 0.85f)
                    )
                )
            )
        ),
        emerald = playfulTinted(p.greenBg, p.emerald),
        violet = playfulTinted(p.purpleBg, p.violet),
        sky = playfulTinted(p.blueBg, p.sky),
        rose = playfulTinted(p.redBg, p.rose),
        amber = playfulTinted(p.amberBg, p.amber)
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
    val well = 14.dp
    val card = 20.dp
    val hero = 26.dp
    val sheet = 28.dp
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
