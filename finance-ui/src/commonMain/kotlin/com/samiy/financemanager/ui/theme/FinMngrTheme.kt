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
    bgCanvas = Color(0xFF0A0E16),
    bgSidebar = Color(0xFF0D121D),
    bgCard = Color(0xFF131926),
    bgCardSecondary = Color(0xFF192132),
    bgPill = Color(0xFF1D2638),
    border = Color(0xFF232F46),
    borderLuminous = Color(0xFF30405E),
    textPrimary = Color(0xFFEAF0F9),
    textSecondary = Color(0xFF99A5BE),
    textMuted = Color(0xFF6B7894),
    accentCyan = Color(0xFF3AD5ED),
    accentBg = Color(0xFF112C39),
    onAccent = Color(0xFF04141A),
    emerald = Color(0xFF29B88B),
    mint = Color(0xFF52D6AA),
    greenBg = Color(0xFF112924),
    rose = Color(0xFFEC748C),
    redBg = Color(0xFF2D1620),
    amber = Color(0xFFE9B352),
    amberBg = Color(0xFF2B2112),
    sky = Color(0xFF66B5F4),
    blueBg = Color(0xFF132539),
    violet = Color(0xFFB093F0),
    purpleBg = Color(0xFF211838),
    headerStart = Color(0xFF0D121C),
    headerEnd = Color(0xFF131B29)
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
    val tintAlpha = if (p.isDark) 0.72f else 0.78f
    val borderAlpha = if (p.isDark) 0.36f else 0.28f
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.verticalGradient(listOf(p.bgCard, p.bgCardSecondary.copy(alpha = if (p.isDark) 0.56f else 0.70f))),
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
