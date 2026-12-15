package com.samiy.financemanager.ui.theme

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
    val tintAlpha = if (p.isDark) 0.42f else 0.78f
    val borderAlpha = if (p.isDark) 0.42f else 0.30f
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.verticalGradient(listOf(p.bgCardSecondary.copy(alpha = if (p.isDark) 0.70f else 0.82f), p.bgCard)),
            border = BorderStroke(1.dp, p.borderLuminous)
        ),
        emerald = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.greenBg.copy(alpha = tintAlpha), p.bgCard)),
            border = BorderStroke(1.dp, p.emerald.copy(alpha = borderAlpha))
        ),
        violet = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.purpleBg.copy(alpha = tintAlpha), p.bgCard)),
            border = BorderStroke(1.dp, p.violet.copy(alpha = borderAlpha))
        ),
        sky = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.blueBg.copy(alpha = tintAlpha), p.bgCard)),
            border = BorderStroke(1.dp, p.sky.copy(alpha = borderAlpha))
        ),
        rose = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.redBg.copy(alpha = tintAlpha), p.bgCard)),
            border = BorderStroke(1.dp, p.rose.copy(alpha = borderAlpha))
        ),
        amber = FinMngrCardStyle(
            brush = Brush.linearGradient(listOf(p.amberBg.copy(alpha = tintAlpha), p.bgCard)),
            border = BorderStroke(1.dp, p.amber.copy(alpha = borderAlpha))
        )
    )
}

private val ObsidianDarkCardStyles = buildCardStyles(ObsidianDarkPalette)
private val MistLightCardStyles = buildCardStyles(MistLightPalette)
val LocalFinMngrCardStyles = staticCompositionLocalOf { ObsidianDarkCardStyles }

object FinMngrThemeTokens {
    val palette: FinMngrPalette
        @Composable get() = LocalFinMngrPalette.current

    val cardStyles: FinMngrCardStyles
        @Composable get() = LocalFinMngrCardStyles.current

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
    headlineMedium = TextStyle(fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 31.sp, letterSpacing = (-0.45).sp),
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
    content: @Composable () -> Unit
) {
    val p = if (darkTheme) ObsidianDarkPalette else MistLightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = p.accentCyan,
            onPrimary = p.onAccent,
            primaryContainer = p.accentBg,
            onPrimaryContainer = p.accentCyan,
            secondary = p.mint,
            onSecondary = Color.Black,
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
            onSecondary = Color.White,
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
    val cardStyles = if (darkTheme) ObsidianDarkCardStyles else MistLightCardStyles
    CompositionLocalProvider(
        LocalFinMngrPalette provides p,
        LocalFinMngrCardStyles provides cardStyles
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinMngrTypography,
            shapes = FinMngrShapes,
            content = content
        )
    }
}
