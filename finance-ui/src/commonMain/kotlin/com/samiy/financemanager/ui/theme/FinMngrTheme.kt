package com.samiy.financemanager.ui.theme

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
    bgCanvas = Color(0xFF05070B),
    bgSidebar = Color(0xFF070A10),
    bgCard = Color(0xFF0B0F17),
    bgCardSecondary = Color(0xFF111724),
    bgPill = Color(0xFF121826),
    border = Color(0xFF1E273B),
    borderLuminous = Color(0xFF26314A),
    textPrimary = Color(0xFFECF0F8),
    textSecondary = Color(0xFF99A6C4),
    textMuted = Color(0xFF6B7896),
    accentCyan = Color(0xFF22D3EE),
    emerald = Color(0xFF22B58A),
    mint = Color(0xFF4CC9A4),
    greenBg = Color(0xFF0B1F1B),
    rose = Color(0xFFE57A8C),
    redBg = Color(0xFF241019),
    amber = Color(0xFFE0AC48),
    amberBg = Color(0xFF21180D),
    sky = Color(0xFF5AB4E8),
    blueBg = Color(0xFF0D1B2E),
    violet = Color(0xFFAE8AEF),
    purpleBg = Color(0xFF18102D),
    headerStart = Color(0xFF060910),
    headerEnd = Color(0xFF0C0F1A)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF2F4F8),
    bgSidebar = Color(0xFFFAFBFD),
    bgCard = Color(0xFFFAFBFD),
    bgCardSecondary = Color(0xFFF3F6FA),
    bgPill = Color(0xFFE7ECF7),
    border = Color(0xFFCBD5E1),
    borderLuminous = Color(0xFFC4CEE6),
    textPrimary = Color(0xFF1E293B),
    textSecondary = Color(0xFF546278),
    textMuted = Color(0xFF7A879C),
    accentCyan = Color(0xFF4F46E5),
    emerald = Color(0xFF129A70),
    mint = Color(0xFF0E8460),
    greenBg = Color(0xFFE2F5ED),
    rose = Color(0xFFC8435E),
    redBg = Color(0xFFFCE8EC),
    amber = Color(0xFFC47B1E),
    amberBg = Color(0xFFFBF1DA),
    sky = Color(0xFF1B7EB5),
    blueBg = Color(0xFFE4F1FA),
    violet = Color(0xFF6E4FD6),
    purpleBg = Color(0xFFEFEAFC),
    headerStart = Color(0xFFE8ECFA),
    headerEnd = Color(0xFFE6F2FA)
)

val LocalFinMngrPalette = staticCompositionLocalOf { ObsidianDarkPalette }

object FinMngrThemeTokens {
    val palette: FinMngrPalette
        @Composable get() = LocalFinMngrPalette.current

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
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium)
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
            onPrimary = Color.Black,
            secondary = p.mint,
            onSecondary = Color.Black,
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
            onPrimary = Color.White,
            secondary = p.mint,
            onSecondary = Color.White,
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
    CompositionLocalProvider(LocalFinMngrPalette provides p) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinMngrTypography,
            shapes = FinMngrShapes,
            content = content
        )
    }
}
