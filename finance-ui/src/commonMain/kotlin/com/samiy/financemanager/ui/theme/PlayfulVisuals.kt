package com.samiy.financemanager.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.icons.FinMngrIcons
import com.samiy.financemanager.ui.model.FinMngrTab
import kotlin.math.abs

/** Per-tab semantic accent hue so every destination feels distinct yet harmonious. */
fun tabAccent(tab: FinMngrTab, p: FinMngrPalette): Color = when (tab) {
    FinMngrTab.OVERVIEW -> p.accentCyan
    FinMngrTab.CYCLE -> p.amber
    FinMngrTab.HOLDINGS -> p.violet
    FinMngrTab.LEDGER -> p.sky
    FinMngrTab.ACCOUNTS -> p.mint
}

fun tabAccentBg(tab: FinMngrTab, p: FinMngrPalette): Color = when (tab) {
    FinMngrTab.OVERVIEW -> p.accentBg
    FinMngrTab.CYCLE -> p.amberBg
    FinMngrTab.HOLDINGS -> p.purpleBg
    FinMngrTab.LEDGER -> p.blueBg
    FinMngrTab.ACCOUNTS -> p.greenBg
}

@Immutable
data class CategoryVisual(
    val icon: ImageVector,
    val tint: Color,
    val bgStart: Color,
    val bgEnd: Color
)

/** Maps transaction categories & types to lively, scannable color-coded badges. */
fun resolveCategoryVisual(
    subCategory: String,
    type: String,
    isBalancingOut: Boolean,
    effectiveAmount: Double,
    p: FinMngrPalette
): CategoryVisual {
    val sc = subCategory.trim().lowercase()
    val t = type.trim().lowercase()

    fun softPair(accent: Color, base: Color): Pair<Color, Color> =
        if (p.isDark) lerp(base, accent, 0.20f) to lerp(base, accent, 0.06f)
        else lerp(base, accent, 0.14f) to lerp(Color.White, accent, 0.05f)

    if (isBalancingOut || t.contains("do not consider") || t == "transfer") {
        val (s, e) = softPair(p.sky, p.blueBg)
        return CategoryVisual(FinMngrIcons.SwapHoriz, p.sky, s, e)
    }

    if (effectiveAmount > 0 || t == "income" || sc.containsAny("salary", "bonus", "cashback", "refund", "dividend", "income")) {
        val (s, e) = softPair(p.mint, p.greenBg)
        return CategoryVisual(
            icon = if (sc.containsAny("interest", "dividend", "cashback")) FinMngrIcons.TrendingUp else FinMngrIcons.ArrowDownward,
            tint = p.mint,
            bgStart = s,
            bgEnd = e
        )
    }

    return when {
        sc.containsAny("sip", "mutual", "fund", "stock", "equity", "invest", "gold", "ppf", "nps", "etf") -> {
            val (s, e) = softPair(p.violet, p.purpleBg)
            CategoryVisual(FinMngrIcons.ShowChart, p.violet, s, e)
        }
        sc.containsAny("card", "credit", "emi", "loan", "debt", "repay", "lic", "installment") -> {
            val (s, e) = softPair(p.amber, p.amberBg)
            CategoryVisual(FinMngrIcons.CreditCard, p.amber, s, e)
        }
        sc.containsAny("insur", "health", "medic", "doctor", "hosp", "pharm", "wellness", "gym") -> {
            val (s, e) = softPair(p.mint, p.greenBg)
            CategoryVisual(FinMngrIcons.Shield, p.mint, s, e)
        }
        sc.containsAny("food", "coffee", "tea", "cafe", "dining", "swiggy", "zomato", "lunch", "dinner", "breakfast", "snack", "grocer", "blinkit", "zepto", "bakery", "restaurant") -> {
            val warmCoral = if (p.isDark) Color(0xFFFF9B54) else Color(0xFFEA580C)
            val (s, e) = softPair(warmCoral, p.amberBg)
            CategoryVisual(FinMngrIcons.Category, warmCoral, s, e)
        }
        sc.containsAny("travel", "cab", "uber", "ola", "metro", "train", "flight", "fuel", "petrol", "diesel", "bus", "auto", "trip", "hotel") -> {
            val (s, e) = softPair(p.sky, p.blueBg)
            CategoryVisual(FinMngrIcons.Explore, p.sky, s, e)
        }
        sc.containsAny("bill", "rent", "wifi", "broadband", "electric", "water", "gas", "mobile", "recharge", "utility", "subscription", "netflix", "spotify", "prime") -> {
            val indigo = if (p.isDark) Color(0xFF93A5FF) else Color(0xFF4F46E5)
            val (s, e) = softPair(indigo, p.purpleBg)
            CategoryVisual(FinMngrIcons.Repeat, indigo, s, e)
        }
        sc.containsAny("shop", "amazon", "flipkart", "myntra", "cloth", "fashion", "shoe", "gift", "electronics", "gadget", "order") -> {
            val berry = if (p.isDark) Color(0xFFFF7AB6) else Color(0xFFDB2777)
            val (s, e) = softPair(berry, p.redBg)
            CategoryVisual(FinMngrIcons.ReceiptLong, berry, s, e)
        }
        sc.containsAny("edu", "book", "course", "tuition", "fee", "school", "college") -> {
            val (s, e) = softPair(p.accentCyan, p.accentBg)
            CategoryVisual(FinMngrIcons.MenuBook, p.accentCyan, s, e)
        }
        sc.containsAny("goal", "save", "saving", "emergency", "vacation") -> {
            val (s, e) = softPair(p.violet, p.purpleBg)
            CategoryVisual(FinMngrIcons.Flag, p.violet, s, e)
        }
        else -> {
            val (s, e) = softPair(p.rose, p.redBg)
            CategoryVisual(FinMngrIcons.ArrowUpward, p.rose, s, e)
        }
    }
}

private fun String.containsAny(vararg tokens: String): Boolean =
    tokens.any { this.contains(it) }

/** Smart 2-letter uppercase monogram so banks/funds stand out at a glance without repeating icons. */
fun entityMonogram(name: String): String {
    val clean = name.trim().replace(Regex("[^A-Za-z0-9\\s]"), " ").trim()
    if (clean.isEmpty()) return "₹"
    val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    val upper = clean.uppercase()
    return when {
        upper.startsWith("HDFC") -> "HD"
        upper.startsWith("ICICI") -> "IC"
        upper.startsWith("AXIS") -> "AX"
        upper.startsWith("KOTAK") -> "KT"
        upper.startsWith("PNB") -> "PN"
        upper.startsWith("SBI") -> "SB"
        upper.startsWith("SLICE") -> "SL"
        upper.startsWith("JIO") -> "JI"
        upper.startsWith("PURSE") -> "PU"
        upper.startsWith("CASH") -> "₹"
        words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
        clean.length >= 2 -> clean.take(2).uppercase()
        else -> clean.uppercase()
    }
}

/** Deterministic vibrant 2-color gradient swatch per bank/loan/SIP/goal name. */
fun entitySwatchColors(name: String, p: FinMngrPalette): Pair<Color, Color> {
    val palettePairs = if (p.isDark) {
        listOf(
            Color(0xFF0E9F7E) to Color(0xFF0A665E),
            Color(0xFF2563EB) to Color(0xFF1E3A8A),
            Color(0xFF7C3AED) to Color(0xFF4C1D95),
            Color(0xFFD97706) to Color(0xFF92400E),
            Color(0xFFE11D48) to Color(0xFF881337),
            Color(0xFF0891B2) to Color(0xFF155E75),
            Color(0xFFDB2777) to Color(0xFF831843)
        )
    } else {
        listOf(
            Color(0xFF10B981) to Color(0xFF047857),
            Color(0xFF3B82F6) to Color(0xFF1D4ED8),
            Color(0xFF8B5CF6) to Color(0xFF6D28D9),
            Color(0xFFF59E0B) to Color(0xFFB45309),
            Color(0xFFF43F5E) to Color(0xFFBE123C),
            Color(0xFF06B6D4) to Color(0xFF0E7490),
            Color(0xFFEC4899) to Color(0xFFBE185D)
        )
    }
    val upper = name.trim().uppercase()
    val fixed = when {
        upper.startsWith("HDFC") -> palettePairs[1]
        upper.startsWith("PNB") -> palettePairs[3]
        upper.startsWith("SBI") -> palettePairs[5]
        upper.startsWith("SLICE") -> palettePairs[2]
        upper.startsWith("CASH") || upper.startsWith("PURSE") -> palettePairs[0]
        upper.startsWith("JIO") -> palettePairs[4]
        else -> null
    }
    return fixed ?: palettePairs[abs(name.trim().lowercase().hashCode()) % palettePairs.size]
}

/** Authentic wallet gradient colors per credit card name. */
fun creditCardGradient(cardName: String): Pair<Color, Color> {
    val decks = listOf(
        Color(0xFF1E3A5F) to Color(0xFF0E1D33), // Sapphire
        Color(0xFF134E4A) to Color(0xFF0A2625), // Emerald Noir
        Color(0xFF4C1D5A) to Color(0xFF1E0D29), // Royal Plum
        Color(0xFF5C2B29) to Color(0xFF281214), // Sunset Burgundy
        Color(0xFF334155) to Color(0xFF0F172A), // Titanium Slate
        Color(0xFF1E2952) to Color(0xFF0E142D)  // Indigo Luxe
    )
    return decks[abs(cardName.trim().lowercase().hashCode()) % decks.size]
}

/** Friendly gradient monogram squircle for Banks, Funds, and SIPs. */
@Composable
fun EntityMonogramBadge(
    name: String,
    size: Dp = 34.dp,
    cornerRadius: Dp = 11.dp,
    overrideColors: Pair<Color, Color>? = null,
    modifier: Modifier = Modifier
) {
    val p = FinMngrThemeTokens.palette
    val (c1, c2) = overrideColors ?: entitySwatchColors(name, p)
    val mono = entityMonogram(name)
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(c1, c2)))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = mono,
            color = Color.White,
            fontSize = (size.value * (if (mono.length > 1) 0.36f else 0.44f)).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            maxLines = 1
        )
    }
}

/** Soft gradient icon squircle for transactions and category rows. */
@Composable
fun CategoryBadgeSquircle(
    visual: CategoryVisual,
    size: Dp = 36.dp,
    cornerRadius: Dp = 11.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(visual.bgStart, visual.bgEnd)))
            .border(0.6.dp, visual.tint.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = visual.tint,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

@Immutable
data class CycleMoodInfo(
    val pillLabel: String,
    val icon: ImageVector,
    val color: Color,
    val bg: Color
)

/** Turns cycle spend vs elapsed time into an instantly understandable status cue. */
fun resolveCycleMood(
    hasBudget: Boolean,
    isOverBudget: Boolean,
    spendFrac: Float,
    elapsedFrac: Float,
    p: FinMngrPalette
): CycleMoodInfo = when {
    !hasBudget -> CycleMoodInfo("Set a budget", FinMngrIcons.Lightbulb, p.sky, p.blueBg)
    isOverBudget -> CycleMoodInfo("Over pace", FinMngrIcons.ErrorOutline, p.rose, p.redBg)
    spendFrac > elapsedFrac + 0.12f -> CycleMoodInfo("Ease up a bit", FinMngrIcons.TrendingUp, p.amber, p.amberBg)
    spendFrac + 0.10f < elapsedFrac -> CycleMoodInfo("Cruising nicely", FinMngrIcons.CheckCircle, p.mint, p.greenBg)
    else -> CycleMoodInfo("Right on pace", FinMngrIcons.EventAvailable, p.mint, p.greenBg)
}

/** Harmonious vibrant palette for charts, goal rings, and allocation bars. */
fun playfulSeriesColors(p: FinMngrPalette): List<Color> =
    if (p.isDark) {
        listOf(p.accentCyan, p.sky, p.violet, Color(0xFFFFB84D), p.rose, Color(0xFFFF7EB6))
    } else {
        listOf(p.emerald, p.sky, p.violet, Color(0xFFF59E0B), p.rose, Color(0xFFDB2777))
    }
