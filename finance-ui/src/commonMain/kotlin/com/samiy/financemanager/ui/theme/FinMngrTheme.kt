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
    bgCanvas = Color(0xFF09090B),
    bgSidebar = Color(0xFF0E0E11),
    bgCard = Color(0xFF141418),
    bgCardSecondary = Color(0xFF1B1B21),
    bgPill = Color(0xFF222229),
    border = Color(0xFF24242B),
    borderLuminous = Color(0xFF32323C),
    textPrimary = Color(0xFFF4F4F6),
    textSecondary = Color(0xFFA1A1AA),
    textMuted = Color(0xFF71717A),
    accentCyan = Color(0xFF38D4F5),
    accentBg = Color(0xFF12232A),
    onAccent = Color(0xFF040E12),
    emerald = Color(0xFF22C55E),
    mint = Color(0xFF4ADE80),
    greenBg = Color(0xFF10221A),
    rose = Color(0xFFF47286),
    redBg = Color(0xFF281319),
    amber = Color(0xFFFBBF24),
    amberBg = Color(0xFF261D0E),
    sky = Color(0xFF60A5FA),
    blueBg = Color(0xFF131F2E),
    violet = Color(0xFFA78BFA),
    purpleBg = Color(0xFF1E172E),
    headerStart = Color(0xFF0D0D10),
    headerEnd = Color(0xFF111115)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFEEF2F8),
    bgSidebar = Color(0xFFF6F8FC),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFF2F5FA),
    bgPill = Color(0xFFE5EAF3),
    border = Color(0xFFD4DCEB),
    borderLuminous = Color(0xFFC3CEE0),
    textPrimary = Color(0xFF162033),
    textSecondary = Color(0xFF4F5D75),
    textMuted = Color(0xFF7B89A1),
    accentCyan = Color(0xFF4F46E5),
    accentBg = Color(0xFFE8E8FC),
    onAccent = Color.White,
    emerald = Color(0xFF17926E),
    mint = Color(0xFF137D5E),
    greenBg = Color(0xFFE1F4EC),
    rose = Color(0xFFC94A65),
    redBg = Color(0xFFFBE9EE),
    amber = Color(0xFFC07D26),
    amberBg = Color(0xFFFAF0DF),
    sky = Color(0xFF2777B0),
    blueBg = Color(0xFFE5F0FA),
    violet = Color(0xFF6F53CC),
    purpleBg = Color(0xFFEEEAFC),
    headerStart = Color(0xFFF7F9FD),
    headerEnd = Color(0xFFEDF2FA)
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
    val borderAlpha = if (p.isDark) 0.34f else 0.28f
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.verticalGradient(listOf(p.bgCardSecondary.copy(alpha = if (p.isDark) 0.58f else 0.72f), p.bgCard)),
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
