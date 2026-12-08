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
    bgCanvas = Color(0xFF0E1219),
    bgSidebar = Color(0xFF111620),
    bgCard = Color(0xFF151B26),
    bgCardSecondary = Color(0xFF1B2331),
    bgPill = Color(0xFF1D2636),
    border = Color(0xFF253044),
    borderLuminous = Color(0xFF2C3850),
    textPrimary = Color(0xFFBFC7D6),
    textSecondary = Color(0xFF8C97B0),
    textMuted = Color(0xFF68748F),
    accentCyan = Color(0xFF47C5DB),
    accentBg = Color(0xFF132A36),
    onAccent = Color(0xFF061318),
    emerald = Color(0xFF33AD89),
    mint = Color(0xFF56C2A1),
    greenBg = Color(0xFF142724),
    rose = Color(0xFFD97D8E),
    redBg = Color(0xFF2B1821),
    amber = Color(0xFFD6A856),
    amberBg = Color(0xFF292114),
    sky = Color(0xFF68B0DC),
    blueBg = Color(0xFF152436),
    violet = Color(0xFFA78CE0),
    purpleBg = Color(0xFF211936),
    headerStart = Color(0xFF10151F),
    headerEnd = Color(0xFF151B27)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFECEFF5),
    bgSidebar = Color(0xFFF3F6FA),
    bgCard = Color(0xFFF6F8FC),
    bgCardSecondary = Color(0xFFEEF2F8),
    bgPill = Color(0xFFE3E8F2),
    border = Color(0xFFD0D8E6),
    borderLuminous = Color(0xFFC5CFE0),
    textPrimary = Color(0xFF2A3447),
    textSecondary = Color(0xFF5C6980),
    textMuted = Color(0xFF7F8CA3),
    accentCyan = Color(0xFF5856D6),
    accentBg = Color(0xFFE7E8FB),
    onAccent = Color.White,
    emerald = Color(0xFF269373),
    mint = Color(0xFF1D8265),
    greenBg = Color(0xFFE3F2EC),
    rose = Color(0xFFC2576D),
    redBg = Color(0xFFF7E9EC),
    amber = Color(0xFFBC8034),
    amberBg = Color(0xFFF6EEDF),
    sky = Color(0xFF3380AF),
    blueBg = Color(0xFFE5EFF7),
    violet = Color(0xFF755DC9),
    purpleBg = Color(0xFFEEEAF7),
    headerStart = Color(0xFFE6EBF5),
    headerEnd = Color(0xFFE8EFF6)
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
    val tintAlpha = if (p.isDark) 0.62f else 0.65f
    val borderAlpha = if (p.isDark) 0.30f else 0.26f
    return FinMngrCardStyles(
        neutral = FinMngrCardStyle(
            brush = Brush.verticalGradient(listOf(p.bgCard, p.bgCardSecondary.copy(alpha = if (p.isDark) 0.45f else 0.58f))),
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
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 30.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp),
    titleSmall = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 14.sp, letterSpacing = 0.1.sp),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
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
