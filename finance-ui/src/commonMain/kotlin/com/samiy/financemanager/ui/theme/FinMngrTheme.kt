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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    WARM_LINEN("warm_linen", "Sunlit Paper", "Cozy warm cream with botanical teal & honey", isDark = false),
    CORAL_POP("coral_pop", "Coral Pop", "Bright pastel peach-coral light with plum & teal", isDark = false);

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
    bgCanvas = Color(0xFF0A1128),
    bgSidebar = Color(0xFF101936),
    bgCard = Color(0xFF162348),
    bgCardSecondary = Color(0xFF20315E),
    bgPill = Color(0xFF2A3E73),
    border = Color(0x22FFFFFF),
    borderLuminous = Color(0x3DFFFFFF),
    textPrimary = Color(0xFFF6F9FF),
    textSecondary = Color(0xFFB3C4E5),
    textMuted = Color(0xFF7F95BF),
    accentCyan = Color(0xFF4CC9FF),
    accentBg = Color(0xFF113157),
    onAccent = Color(0xFF041729),
    emerald = Color(0xFF20E8A4),
    mint = Color(0xFF3DF2CC),
    greenBg = Color(0xFF0E3533),
    rose = Color(0xFFFF7597),
    redBg = Color(0xFF3B1A2E),
    amber = Color(0xFFFFC94D),
    amberBg = Color(0xFF362712),
    sky = Color(0xFF6BB8FF),
    blueBg = Color(0xFF163259),
    violet = Color(0xFFAA9BFF),
    purpleBg = Color(0xFF282459),
    headerStart = Color(0xFF0E1633),
    headerEnd = Color(0xFF132047)
)

val CarbonAmethystPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF140B24),
    bgSidebar = Color(0xFF1C1030),
    bgCard = Color(0xFF24163D),
    bgCardSecondary = Color(0xFF312052),
    bgPill = Color(0xFF3E2A64),
    border = Color(0x22FFFFFF),
    borderLuminous = Color(0x3DFFFFFF),
    textPrimary = Color(0xFFFBF7FF),
    textSecondary = Color(0xFFC9B8E3),
    textMuted = Color(0xFF9483B5),
    accentCyan = Color(0xFFC09BFF),
    accentBg = Color(0xFF33215C),
    onAccent = Color(0xFF140B29),
    emerald = Color(0xFF28E0C8),
    mint = Color(0xFF4FF2DE),
    greenBg = Color(0xFF103635),
    rose = Color(0xFFFF78BC),
    redBg = Color(0xFF3E1932),
    amber = Color(0xFFFFC857),
    amberBg = Color(0xFF362614),
    sky = Color(0xFF6DC0FF),
    blueBg = Color(0xFF183056),
    violet = Color(0xFFD1A1FF),
    purpleBg = Color(0xFF331F59),
    headerStart = Color(0xFF190E2B),
    headerEnd = Color(0xFF22143B)
)

val WarmLinenPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFFFF4E6),
    bgSidebar = Color(0xFFFFFBF5),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFFBECDB),
    bgPill = Color(0xFFF2DFCA),
    border = Color(0x16000000),
    borderLuminous = Color(0x28000000),
    textPrimary = Color(0xFF1F1914),
    textSecondary = Color(0xFF5E5245),
    textMuted = Color(0xFF867867),
    accentCyan = Color(0xFF0D9488),
    accentBg = Color(0xFFD6F7F2),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF0F766E),
    greenBg = Color(0xFFD6F5E8),
    rose = Color(0xFFE11D48),
    redBg = Color(0xFFFFE4EC),
    amber = Color(0xFFD97706),
    amberBg = Color(0xFFFFECC7),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFDBF0FF),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFEDE3FF),
    headerStart = Color(0xFFFFFCF7),
    headerEnd = Color(0xFFFFF2E2)
)

val ObsidianDarkPalette = FinMngrPalette(
    isDark = true,
    bgCanvas = Color(0xFF0B1220),
    bgSidebar = Color(0xFF111B30),
    bgCard = Color(0xFF18253E),
    bgCardSecondary = Color(0xFF223352),
    bgPill = Color(0xFF2B4063),
    border = Color(0x22FFFFFF),
    borderLuminous = Color(0x3BFFFFFF),
    textPrimary = Color(0xFFF7FAFF),
    textSecondary = Color(0xFFB4C3DC),
    textMuted = Color(0xFF8093B2),
    accentCyan = Color(0xFF1EEBB0),
    accentBg = Color(0xFF0D3833),
    onAccent = Color(0xFF041F1A),
    emerald = Color(0xFF18DF9E),
    mint = Color(0xFF42F2BC),
    greenBg = Color(0xFF0F362E),
    rose = Color(0xFFFF6F91),
    redBg = Color(0xFF3A1B2E),
    amber = Color(0xFFFFCC4D),
    amberBg = Color(0xFF362813),
    sky = Color(0xFF54C2FF),
    blueBg = Color(0xFF133152),
    violet = Color(0xFFB496FF),
    purpleBg = Color(0xFF292154),
    headerStart = Color(0xFF0F182B),
    headerEnd = Color(0xFF14213B)
)

val MistLightPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFF2F5FD),
    bgSidebar = Color(0xFFFFFFFF),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFECF1FC),
    bgPill = Color(0xFFE0E8FA),
    border = Color(0x140F172A),
    borderLuminous = Color(0x260F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF6B7B93),
    accentCyan = Color(0xFF059669),
    accentBg = Color(0xFFD5F7EB),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF047857),
    greenBg = Color(0xFFD5F5E7),
    rose = Color(0xFFE11D48),
    redBg = Color(0xFFFFE3EC),
    amber = Color(0xFFD97706),
    amberBg = Color(0xFFFFECC9),
    sky = Color(0xFF0284C7),
    blueBg = Color(0xFFD8EFFF),
    violet = Color(0xFF7C3AED),
    purpleBg = Color(0xFFECE2FF),
    headerStart = Color(0xFFFFFFFF),
    headerEnd = Color(0xFFF3F6FF)
)

val CoralPopPalette = FinMngrPalette(
    isDark = false,
    bgCanvas = Color(0xFFFFF2EF),
    bgSidebar = Color(0xFFFFFAF9),
    bgCard = Color(0xFFFFFFFF),
    bgCardSecondary = Color(0xFFFFE5DF),
    bgPill = Color(0xFFFCD6CF),
    border = Color(0x16521B28),
    borderLuminous = Color(0x2B521B28),
    textPrimary = Color(0xFF26121A),
    textSecondary = Color(0xFF633B49),
    textMuted = Color(0xFF8C6270),
    accentCyan = Color(0xFFD63864),
    accentBg = Color(0xFFFFDCE5),
    onAccent = Color.White,
    emerald = Color(0xFF059669),
    mint = Color(0xFF0F766E),
    greenBg = Color(0xFFD6F5EC),
    rose = Color(0xFFBE123C),
    redBg = Color(0xFFFFDDE6),
    amber = Color(0xFFC2410C),
    amberBg = Color(0xFFFFE8D6),
    sky = Color(0xFF0369A1),
    blueBg = Color(0xFFDAF0FF),
    violet = Color(0xFF7E22CE),
    purpleBg = Color(0xFFF1E1FF),
    headerStart = Color(0xFFFFFAF8),
    headerEnd = Color(0xFFFFEAE4)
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
    FinMngrThemePreset.WARM_LINEN to WarmLinenPalette,
    FinMngrThemePreset.CORAL_POP to CoralPopPalette
)

private val PresetCardStyles: Map<FinMngrThemePreset, FinMngrCardStyles> =
    PresetPalettes.mapValues { (_, palette) -> buildCardStyles(palette) }

fun paletteForPreset(preset: FinMngrThemePreset): FinMngrPalette =
    PresetPalettes[preset] ?: ObsidianDarkPalette

val LocalFinMngrCardStyles = staticCompositionLocalOf { PresetCardStyles.getValue(FinMngrThemePreset.OBSIDIAN_EMERALD) }
val LocalFinMngrThemePreset = staticCompositionLocalOf { FinMngrThemePreset.OBSIDIAN_EMERALD }
val LocalFinMngrFontFamily = staticCompositionLocalOf<FontFamily> { defaultBrandFontFamily() }

enum class FinMngrFontVibe(val id: String, val label: String, val subtitle: String) {
    CLEAN("clean", "Modern Clean", "Crisp tight fintech headings"),
    ROUNDED("rounded", "Soft Friendly", "Airy spacing & warmer weights");

    companion object {
        fun fromId(id: String?): FinMngrFontVibe =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: CLEAN
    }
}

val LocalFinMngrFontVibe = staticCompositionLocalOf { FinMngrFontVibe.CLEAN }
val LocalFinMngrReducedMotion = staticCompositionLocalOf { false }
val LocalFinMngrHighContrast = staticCompositionLocalOf { false }

/** Scoped, testable UI preference controller backed by Compose state (supports per-account scopes). */
@androidx.compose.runtime.Stable
class FinMngrUiPrefsController(
    initialFontVibe: FinMngrFontVibe = FinMngrFontVibe.CLEAN,
    initialSwipeHintDismissed: Boolean = false,
    initialReducedMotion: Boolean = false,
    initialHighContrast: Boolean = false
) {
    var fontVibe by mutableStateOf(initialFontVibe)
        private set
    var ledgerSwipeHintDismissed by mutableStateOf(initialSwipeHintDismissed)
        private set
    var reducedMotion by mutableStateOf(initialReducedMotion)
        private set
    var highContrast by mutableStateOf(initialHighContrast)
        private set

    @Volatile
    var activeScopeKey: String = "default"
        private set

    @Volatile
    var onPersistFontVibe: ((String) -> Unit)? = null

    @Volatile
    var onPersistLedgerSwipeHintDismissed: ((Boolean) -> Unit)? = null

    @Volatile
    var onPersistReducedMotion: ((Boolean) -> Unit)? = null

    @Volatile
    var onPersistHighContrast: ((Boolean) -> Unit)? = null

    fun load(
        fontVibeId: String?,
        swipeHintDismissed: Boolean,
        reducedMotionEnabled: Boolean = false,
        highContrastEnabled: Boolean = false,
        scopeKey: String = "default"
    ) {
        activeScopeKey = scopeKey.trim().lowercase().ifEmpty { "default" }
        fontVibe = FinMngrFontVibe.fromId(fontVibeId)
        ledgerSwipeHintDismissed = swipeHintDismissed
        reducedMotion = reducedMotionEnabled
        highContrast = highContrastEnabled
    }

    fun updateFontVibe(next: FinMngrFontVibe) {
        fontVibe = next
        onPersistFontVibe?.invoke(next.id)
    }

    fun dismissLedgerSwipeHint() {
        if (!ledgerSwipeHintDismissed) {
            ledgerSwipeHintDismissed = true
            onPersistLedgerSwipeHintDismissed?.invoke(true)
        }
    }

    fun updateReducedMotion(enabled: Boolean) {
        reducedMotion = enabled
        onPersistReducedMotion?.invoke(enabled)
    }

    fun updateHighContrast(enabled: Boolean) {
        highContrast = enabled
        onPersistHighContrast?.invoke(enabled)
    }
}

/** Global default backing controller; composables read [LocalFinMngrUiPrefs] for clean DI/test isolation. */
object FinMngrUiPrefsStore {
    val defaultController = FinMngrUiPrefsController()

    val fontVibe: FinMngrFontVibe get() = defaultController.fontVibe
    val ledgerSwipeHintDismissed: Boolean get() = defaultController.ledgerSwipeHintDismissed
    val reducedMotion: Boolean get() = defaultController.reducedMotion
    val highContrast: Boolean get() = defaultController.highContrast

    var onPersistFontVibe: ((String) -> Unit)?
        get() = defaultController.onPersistFontVibe
        set(value) { defaultController.onPersistFontVibe = value }

    var onPersistLedgerSwipeHintDismissed: ((Boolean) -> Unit)?
        get() = defaultController.onPersistLedgerSwipeHintDismissed
        set(value) { defaultController.onPersistLedgerSwipeHintDismissed = value }

    var onPersistReducedMotion: ((Boolean) -> Unit)?
        get() = defaultController.onPersistReducedMotion
        set(value) { defaultController.onPersistReducedMotion = value }

    var onPersistHighContrast: ((Boolean) -> Unit)?
        get() = defaultController.onPersistHighContrast
        set(value) { defaultController.onPersistHighContrast = value }

    fun load(
        fontVibeId: String?,
        swipeHintDismissed: Boolean,
        reducedMotionEnabled: Boolean = false,
        highContrastEnabled: Boolean = false,
        scopeKey: String = "default"
    ) = defaultController.load(fontVibeId, swipeHintDismissed, reducedMotionEnabled, highContrastEnabled, scopeKey)

    fun updateFontVibe(next: FinMngrFontVibe) = defaultController.updateFontVibe(next)
    fun dismissLedgerSwipeHint() = defaultController.dismissLedgerSwipeHint()
    fun updateReducedMotion(enabled: Boolean) = defaultController.updateReducedMotion(enabled)
    fun updateHighContrast(enabled: Boolean) = defaultController.updateHighContrast(enabled)
}

val LocalFinMngrUiPrefs = staticCompositionLocalOf { FinMngrUiPrefsStore.defaultController }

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

private fun buildTypography(font: FontFamily, vibe: FinMngrFontVibe): Typography {
    val isRounded = vibe == FinMngrFontVibe.ROUNDED
    val hWeight = if (isRounded) FontWeight.Bold else FontWeight.SemiBold
    val bWeight = if (isRounded) FontWeight.Medium else FontWeight.Normal
    val lBoost = if (isRounded) 0.18.sp else 0.sp
    return Typography(
        displaySmall = TextStyle(fontFamily = font, fontSize = 35.sp, fontWeight = hWeight, lineHeight = 40.sp, letterSpacing = if (isRounded) (-0.35).sp else (-1.15).sp),
        headlineMedium = TextStyle(fontFamily = font, fontSize = 24.sp, fontWeight = hWeight, lineHeight = 30.sp, letterSpacing = if (isRounded) (-0.15).sp else (-0.6).sp),
        titleLarge = TextStyle(fontFamily = font, fontSize = 20.sp, fontWeight = hWeight, lineHeight = 26.sp, letterSpacing = if (isRounded) 0.sp else (-0.35).sp),
        titleMedium = TextStyle(fontFamily = font, fontSize = 15.sp, fontWeight = hWeight, lineHeight = 21.sp, letterSpacing = if (isRounded) 0.1.sp else (-0.15).sp),
        titleSmall = TextStyle(fontFamily = font, fontSize = 13.5.sp, fontWeight = if (isRounded) FontWeight.SemiBold else FontWeight.Medium, lineHeight = 18.sp, letterSpacing = lBoost),
        bodyLarge = TextStyle(fontFamily = font, fontSize = 14.sp, fontWeight = bWeight, lineHeight = 20.sp, letterSpacing = lBoost),
        bodyMedium = TextStyle(fontFamily = font, fontSize = 13.sp, fontWeight = bWeight, lineHeight = 18.sp, letterSpacing = lBoost),
        bodySmall = TextStyle(fontFamily = font, fontSize = 11.5.sp, fontWeight = bWeight, lineHeight = 16.sp, letterSpacing = lBoost),
        labelLarge = TextStyle(fontFamily = font, fontSize = 12.sp, fontWeight = if (isRounded) FontWeight.Bold else FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = lBoost),
        labelMedium = TextStyle(fontFamily = font, fontSize = 11.sp, fontWeight = if (isRounded) FontWeight.SemiBold else FontWeight.Medium, lineHeight = 14.sp, letterSpacing = if (isRounded) 0.25.sp else 0.1.sp),
        labelSmall = TextStyle(fontFamily = font, fontSize = 10.sp, fontWeight = if (isRounded) FontWeight.SemiBold else FontWeight.Medium, lineHeight = 14.sp, letterSpacing = if (isRounded) 0.3.sp else 0.15.sp)
    )
}

@Composable
fun FinMngrTheme(
    darkTheme: Boolean = true,
    themePresetId: String? = null,
    uiPrefs: FinMngrUiPrefsController = LocalFinMngrUiPrefs.current,
    categoryIcons: CategoryIconController = LocalCategoryIconStore.current,
    content: @Composable () -> Unit
) {
    val resolvedPreset = FinMngrThemePreset.resolve(themePresetId, darkTheme)
    val baseTarget = paletteForPreset(resolvedPreset)
    val reducedMotion = uiPrefs.reducedMotion
    val highContrast = uiPrefs.highContrast
    val target = if (highContrast) {
        baseTarget.copy(
            border = if (baseTarget.isDark) Color(0x55FFFFFF) else Color(0x450F172A),
            borderLuminous = if (baseTarget.isDark) Color(0x88FFFFFF) else Color(0x6E0F172A),
            textMuted = lerp(baseTarget.textMuted, baseTarget.textPrimary, 0.36f),
            textSecondary = lerp(baseTarget.textSecondary, baseTarget.textPrimary, 0.25f)
        )
    } else baseTarget
    val animSpec = tween<Color>(durationMillis = if (reducedMotion) 0 else 220)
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
    val baseCardStyles = PresetCardStyles[resolvedPreset] ?: PresetCardStyles.getValue(FinMngrThemePreset.OBSIDIAN_EMERALD)
    val cardStyles = androidx.compose.runtime.remember(baseCardStyles, highContrast, target.borderLuminous) {
        if (!highContrast) baseCardStyles
        else {
            val strong = BorderStroke(1.3.dp, target.borderLuminous)
            FinMngrCardStyles(
                neutral = baseCardStyles.neutral.copy(border = strong),
                emerald = baseCardStyles.emerald.copy(border = BorderStroke(1.3.dp, target.emerald.copy(alpha = 0.72f))),
                violet = baseCardStyles.violet.copy(border = BorderStroke(1.3.dp, target.violet.copy(alpha = 0.72f))),
                sky = baseCardStyles.sky.copy(border = BorderStroke(1.3.dp, target.sky.copy(alpha = 0.72f))),
                rose = baseCardStyles.rose.copy(border = BorderStroke(1.3.dp, target.rose.copy(alpha = 0.72f))),
                amber = baseCardStyles.amber.copy(border = BorderStroke(1.3.dp, target.amber.copy(alpha = 0.72f)))
            )
        }
    }
    val fontFamily = LocalFinMngrFontFamily.current
    val fontVibe = uiPrefs.fontVibe
    val typography = androidx.compose.runtime.remember(fontFamily, fontVibe) { buildTypography(fontFamily, fontVibe) }
    CompositionLocalProvider(
        LocalFinMngrPalette provides p,
        LocalFinMngrCardStyles provides cardStyles,
        LocalFinMngrThemePreset provides resolvedPreset,
        LocalFinMngrFontVibe provides fontVibe,
        LocalFinMngrReducedMotion provides reducedMotion,
        LocalFinMngrHighContrast provides highContrast,
        LocalFinMngrUiPrefs provides uiPrefs,
        LocalCategoryIconStore provides categoryIcons
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = FinMngrShapes,
            content = content
        )
    }
}
