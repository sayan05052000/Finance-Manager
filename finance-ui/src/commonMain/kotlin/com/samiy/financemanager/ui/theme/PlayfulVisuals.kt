package com.samiy.financemanager.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samiy.financemanager.ui.icons.CategoryIcons
import com.samiy.financemanager.ui.icons.FinMngrIcons
import com.samiy.financemanager.ui.model.FinMngrTab
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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

private val NON_WORD_REGEX = Regex("[^a-z0-9]+")

/** Maps transaction subcategories & types to accurate, context-aware icons and vibrant colors. */
fun resolveCategoryVisual(
    subCategory: String,
    type: String,
    isBalancingOut: Boolean,
    effectiveAmount: Double,
    p: FinMngrPalette,
    iconStore: CategoryIconController = CategoryIconStore.defaultController
): CategoryVisual {
    val sc = subCategory.trim().lowercase()
    val t = type.trim().lowercase()
    val tokens = sc.split(NON_WORD_REGEX).filterTo(HashSet()) { it.isNotEmpty() }

    fun hasWord(vararg words: String): Boolean = words.any { it in tokens }
    fun hasPrefix(vararg prefixes: String): Boolean = prefixes.any { pre -> tokens.any { it.startsWith(pre) } }

    fun softPair(accent: Color, base: Color): Pair<Color, Color> =
        if (p.isDark) lerp(base, accent, 0.22f) to lerp(base, accent, 0.07f)
        else lerp(base, accent, 0.14f) to lerp(Color.White, accent, 0.05f)

    fun badge(icon: ImageVector, accent: Color, base: Color): CategoryVisual {
        val (s, e) = softPair(accent, base)
        return CategoryVisual(icon, accent, s, e)
    }

    // Check user's manual per-subcategory icon override first (reactive across all screens & dialogs).
    iconStore.getOverride(subCategory)?.let { (opt, swatch) ->
        return badge(opt.icon, swatch.colorFor(p), swatch.baseBg(p))
    }

    if (isBalancingOut || t.contains("do not consider") || t == "transfer") {
        return badge(FinMngrIcons.SwapHoriz, p.sky, p.blueBg)
    }

    val isIncome = effectiveAmount > 0 || t == "income" ||
        hasWord("salary", "payroll", "bonus", "stipend", "cashback", "dividend", "income", "allowance", "reward", "rewards")
    if (isIncome) {
        val incomeIcon = when {
            hasWord("interest", "dividend", "cashback", "reward", "rewards", "profit", "return", "returns") -> FinMngrIcons.TrendingUp
            hasWord("refund", "reimbursement", "reversal") -> CategoryIcons.Payments
            else -> CategoryIcons.AccountBalanceWallet
        }
        return badge(incomeIcon, p.mint, p.greenBg)
    }

    val warmOrange = if (p.isDark) Color(0xFFFF9248) else Color(0xFFEA580C)
    val warmAmber = if (p.isDark) Color(0xFFFFC145) else Color(0xFFD97706)
    val freshLime = if (p.isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val berry = if (p.isDark) Color(0xFFFF7AB6) else Color(0xFFDB2777)
    val indigo = if (p.isDark) Color(0xFF93A5FF) else Color(0xFF4F46E5)
    val teal = if (p.isDark) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    val electricYellow = if (p.isDark) Color(0xFFFACC15) else Color(0xFFCA8A04)
    val orchid = if (p.isDark) Color(0xFFC084FC) else Color(0xFF9333EA)
    val coralRed = if (p.isDark) Color(0xFFFB7185) else Color(0xFFE11D48)

    return when {
        // Investments & SIPs
        hasWord("sip", "mutual", "mf", "fund", "funds", "stock", "stocks", "equity", "gold", "etf", "fd", "rd", "ppf", "nps", "crypto", "nifty", "sensex") ||
            hasPrefix("invest") -> badge(FinMngrIcons.ShowChart, p.violet, p.purpleBg)

        // Insurance & policies
        hasWord("lic", "policy", "policies", "mediclaim", "term") ||
            hasPrefix("insur") -> badge(FinMngrIcons.Shield, p.mint, p.greenBg)

        // Credit cards, EMIs & loans
        hasWord("card", "cards", "credit", "emi", "loan", "loans", "debt", "repay", "repayment", "installment", "installments") ->
            badge(FinMngrIcons.CreditCard, p.amber, p.amberBg)

        // Coffee, tea, cafe & beverages
        hasWord("coffee", "tea", "chai", "cafe", "starbucks", "cappuccino", "latte", "espresso", "juice", "drink", "drinks", "beverage", "beverages") ->
            badge(CategoryIcons.LocalCafe, warmAmber, p.amberBg)

        // Groceries & essentials
        hasWord("veg", "veggies", "vegetable", "vegetables", "fruit", "fruits", "milk", "dairy", "ration", "supermarket", "blinkit", "zepto", "instamart", "bigbasket", "dmart", "kirana", "mart") ||
            hasPrefix("grocer") -> badge(CategoryIcons.ShoppingCart, freshLime, p.greenBg)

        // Food, dining & delivery
        hasWord("food", "dining", "dine", "lunch", "dinner", "breakfast", "meal", "meals", "snack", "snacks", "swiggy", "zomato", "biryani", "pizza", "burger", "canteen", "tiffin", "bakery", "eat", "eats") ||
            hasPrefix("restaur") -> badge(CategoryIcons.Restaurant, warmOrange, p.amberBg)

        // Fuel & gas station
        hasWord("fuel", "petrol", "diesel", "cng", "hpcl", "bpcl", "iocl", "refuel") ->
            badge(CategoryIcons.LocalGasStation, warmOrange, p.amberBg)

        // Flight, trips & hotels
        hasWord("flight", "flights", "air", "airline", "indigo", "travel", "trip", "trips", "vacation", "holiday", "tour", "hotel", "airbnb", "resort", "booking") ->
            badge(CategoryIcons.Flight, p.sky, p.blueBg)

        // Train, metro & bus
        hasWord("train", "metro", "irctc", "rail", "railway", "bus", "ticket", "tickets", "pass") ->
            badge(CategoryIcons.Train, p.sky, p.blueBg)

        // Cab, car, bike & commute
        hasWord("cab", "cabs", "uber", "ola", "rapido", "taxi", "auto", "car", "bike", "scooty", "parking", "toll", "fastag", "commute", "transport", "vehicle", "servicing", "drive") ->
            badge(CategoryIcons.DirectionsCar, p.sky, p.blueBg)

        // WiFi & broadband
        hasWord("wifi", "broadband", "fiber", "fibre", "jiofiber", "internet", "lan", "net") ->
            badge(CategoryIcons.Wifi, indigo, p.purpleBg)

        // Mobile recharge & telecom
        hasWord("mobile", "recharge", "sim", "airtel", "jio", "vi", "telecom", "postpaid", "prepaid", "phone", "call", "sms") ->
            badge(CategoryIcons.Smartphone, indigo, p.purpleBg)

        // Electronics, gadgets, software & AI (check before hasPrefix("electr") so "electronics" doesn't match Electricity)
        hasWord("laptop", "electronics", "electronic", "gadget", "gadgets", "headphone", "headphones", "earbuds", "charger", "monitor", "keyboard", "mouse", "software", "app", "apps", "cloud", "domain", "hosting", "chatgpt", "claude", "ai", "subscription", "subscriptions", "tech") ->
            badge(FinMngrIcons.Devices, p.sky, p.blueBg)

        // Electricity, gas, water & bills
        hasWord("electricity", "power", "bill", "bills", "utility", "utilities", "water", "lpg", "gas", "cylinder", "current", "bescom", "tata", "msedcl", "eb") ||
            hasPrefix("electr") -> badge(CategoryIcons.Bolt, electricYellow, p.amberBg)

        // Home, rent & household
        hasWord("rent", "pg", "flat", "house", "home", "society", "maintenance", "brokerage", "furniture", "appliance", "maid", "cook", "domestic", "kitchen") ->
            badge(CategoryIcons.Home, teal, p.greenBg)

        // Gym, fitness & sports
        hasWord("gym", "fitness", "workout", "protein", "supplement", "supplements", "yoga", "sport", "sports", "badminton", "cricket", "football", "swim", "swimming") ->
            badge(CategoryIcons.FitnessCenter, teal, p.greenBg)

        // Medical, pharmacy & healthcare
        hasWord("doctor", "clinic", "health", "healthcare", "dental", "dentist", "eye", "optical", "lab", "checkup", "wellness", "apollo", "1mg", "pharmeasy", "hospital") ||
            hasPrefix("medic", "pharm", "hospit") -> badge(CategoryIcons.MedicalServices, coralRed, p.redBg)

        // Entertainment, movies & OTT
        hasWord("movie", "movies", "cinema", "pvr", "inox", "bookmyshow", "netflix", "prime", "hotstar", "spotify", "youtube", "ott", "game", "games", "gaming", "steam", "party", "club", "concert", "outing", "fun", "entertainment") ->
            badge(CategoryIcons.Movie, orchid, p.purpleBg)

        // Gifts, festivals, family & donations
        hasWord("gift", "gifts", "birthday", "anniversary", "wedding", "festival", "diwali", "puja", "pooja", "charity", "donation", "donate", "present", "parents", "parent", "mom", "dad", "mother", "father", "family", "sister", "brother", "wife", "husband", "friend", "friends", "celebration") ->
            badge(CategoryIcons.CardGiftcard, berry, p.redBg)

        // Grooming, salon & laundry
        hasWord("salon", "haircut", "barber", "grooming", "spa", "laundry", "dryclean", "ironing", "tailor", "hair", "beard", "personal", "care") ->
            badge(CategoryIcons.ContentCut, p.violet, p.purpleBg)

        // Shopping, apparel & marketplaces
        hasWord("shop", "shopping", "amazon", "flipkart", "myntra", "meesho", "ajio", "nykaa", "clothes", "clothing", "shirt", "pants", "apparel", "fashion", "shoe", "shoes", "watch", "accessories", "cosmetic", "cosmetics", "skincare", "order", "orders", "purchase") ->
            badge(CategoryIcons.ShoppingBag, berry, p.redBg)

        // Education, courses & books
        hasWord("edu", "education", "course", "courses", "udemy", "coursera", "book", "books", "college", "school", "tuition", "exam", "exams", "stationery", "study", "fees", "fee") ->
            badge(FinMngrIcons.MenuBook, p.accentCyan, p.accentBg)

        // Work, office & business
        hasWord("office", "work", "business", "client", "courier", "delivery", "post", "print", "printing", "xerox", "tools") ->
            badge(CategoryIcons.Work, p.textSecondary, p.bgPill)

        // Goals & savings
        hasWord("goal", "goals", "save", "saving", "savings", "emergency", "buffer", "corpus") ->
            badge(FinMngrIcons.Flag, p.violet, p.purpleBg)

        // Taxes, bank charges & misc payments
        hasWord("tax", "taxes", "gst", "tds", "itr", "penalty", "fine", "charge", "charges", "stamp", "govt") ->
            badge(CategoryIcons.Payments, p.amber, p.amberBg)

        // Generic fallback: crisp outgoing payment note instead of boring arrow
        else -> badge(CategoryIcons.Payments, p.rose, p.redBg)
    }
}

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

/** Authentic vivid wallet gradient colors per credit card name. */
fun creditCardGradient(cardName: String): Pair<Color, Color> {
    val decks = listOf(
        Color(0xFF2563EB) to Color(0xFF1E1B4B), // Electric Sapphire
        Color(0xFF0D9488) to Color(0xFF064E3B), // Jewel Emerald
        Color(0xFF7C3AED) to Color(0xFF3B0764), // Royal Amethyst
        Color(0xFFE11D48) to Color(0xFF581C87), // Berry Sunset
        Color(0xFFEA580C) to Color(0xFF7C2D12), // Hot Coral Amber
        Color(0xFF0284C7) to Color(0xFF312E81)  // Aurora Indigo
    )
    return decks[abs(cardName.trim().lowercase().hashCode()) % decks.size]
}

/** Rich, full-color Aurora gradient for the Overview Net Worth hero card. */
fun heroNetWorthGradient(preset: FinMngrThemePreset): List<Color> = when (preset) {
    FinMngrThemePreset.OBSIDIAN_EMERALD -> listOf(Color(0xFF0A7F6E), Color(0xFF115E8F), Color(0xFF2E2A7A))
    FinMngrThemePreset.MIDNIGHT_SAPPHIRE -> listOf(Color(0xFF1D4ED8), Color(0xFF3730A3), Color(0xFF0F766E))
    FinMngrThemePreset.CARBON_AMETHYST -> listOf(Color(0xFF7E22CE), Color(0xFFBE185D), Color(0xFF312E81))
    FinMngrThemePreset.MIST_LIGHT -> listOf(Color(0xFF059669), Color(0xFF0284C7), Color(0xFF4F46E5))
    FinMngrThemePreset.WARM_LINEN -> listOf(Color(0xFF0F766E), Color(0xFF0284C7), Color(0xFF7C3AED))
    FinMngrThemePreset.CORAL_POP -> listOf(Color(0xFFE11D48), Color(0xFFF97316), Color(0xFF7E22CE))
}

/** Rich, full-color gradient for the Holdings portfolio hero card. */
fun heroPortfolioGradient(preset: FinMngrThemePreset): List<Color> = when (preset) {
    FinMngrThemePreset.CARBON_AMETHYST -> listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFF0F766E))
    FinMngrThemePreset.WARM_LINEN -> listOf(Color(0xFF5B21B6), Color(0xFF0284C7), Color(0xFF059669))
    FinMngrThemePreset.CORAL_POP -> listOf(Color(0xFFBE185D), Color(0xFF7E22CE), Color(0xFF0D9488))
    else -> listOf(Color(0xFF4338CA), Color(0xFF7C3AED), Color(0xFF0D9488))
}

/** Expressive full-color mood gradient so Cycle Pace cards communicate status emotionally in 0.2s. */
fun cycleMoodGradient(
    hasBudget: Boolean,
    isOverBudget: Boolean,
    spendFrac: Float,
    elapsedFrac: Float
): List<Color> = when {
    !hasBudget -> listOf(Color(0xFF0284C7), Color(0xFF4F46E5))
    isOverBudget -> listOf(Color(0xFFE11D48), Color(0xFF9F1239))
    spendFrac > elapsedFrac + 0.12f -> listOf(Color(0xFFD97706), Color(0xFFEA580C))
    else -> listOf(Color(0xFF0D9488), Color(0xFF059669), Color(0xFF0284C7))
}

/** Zero-bloat decorative floating glass orbs & sheen waves drawn inside colorful hero & card faces. */
@Composable
fun DecorativeCardOrbs(
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    showWaves: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        drawCircle(
            color = Color.White.copy(alpha = 0.10f * alpha),
            radius = h * 0.65f,
            center = Offset(w * 0.92f, h * 0.08f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.07f * alpha),
            radius = h * 0.42f,
            center = Offset(w * 0.06f, h * 0.96f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.14f * alpha),
            radius = h * 0.34f,
            center = Offset(w * 0.90f, h * 0.16f),
            style = Stroke(width = 1.5.dp.toPx())
        )
        if (showWaves) {
            val cx = w * 0.88f
            val cy = h * 0.34f
            for (i in 1..3) {
                drawArc(
                    color = Color.White.copy(alpha = 0.32f * alpha),
                    startAngle = -55f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - i * 8.dp.toPx(), cy - i * 8.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(i * 16.dp.toPx(), i * 16.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

/** Crisp 4-point vector sparkle accent for completed goals & joyful celebrations. */
@Composable
fun VectorSparkles(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        fun star(cx: Float, cy: Float, r: Float, starColor: Color) {
            val inner = r * 0.30f
            val path = Path().apply {
                moveTo(cx, cy - r)
                quadraticTo(cx + inner, cy - inner, cx + r, cy)
                quadraticTo(cx + inner, cy + inner, cx, cy + r)
                quadraticTo(cx - inner, cy + inner, cx - r, cy)
                quadraticTo(cx - inner, cy - inner, cx, cy - r)
                close()
            }
            drawPath(path, color = starColor)
        }
        val w = size.width
        val h = size.height
        star(w * 0.82f, h * 0.20f, minOf(w, h) * 0.18f, color)
        star(w * 0.18f, h * 0.24f, minOf(w, h) * 0.11f, color.copy(alpha = 0.72f))
        drawCircle(color.copy(alpha = 0.65f), radius = minOf(w, h) * 0.055f, center = Offset(w * 0.88f, h * 0.76f))
    }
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

/** Zero-bloat vector confetti burst celebrating paid bills & 100% funded goals (non-blocking). */
@Composable
fun ConfettiBurstOverlay(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    val p = FinMngrThemeTokens.palette
    val colors = remember(p) {
        listOf(p.accentCyan, p.mint, p.violet, p.amber, p.rose, p.sky, Color(0xFFFFD166))
    }
    val reducedMotion = LocalFinMngrReducedMotion.current
    LaunchedEffect(trigger, reducedMotion) {
        if (trigger > 0 && !reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
            )
        }
    }
    val t = progress.value
    if (reducedMotion || trigger <= 0 || t >= 0.999f) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        val originX = w * 0.50f
        val originY = h * 0.24f
        val alpha = (1f - (t * t)).coerceIn(0f, 1f)
        val count = 28
        for (i in 0 until count) {
            val angle = (-PI * 0.95 + (i.toDouble() / (count - 1)) * PI * 0.90) + ((i % 3 - 1) * 0.08)
            val speed = (0.28f + ((i * 37) % 100) / 145f) * minOf(w, h) * 0.65f
            val gravity = h * 0.42f
            val px = originX + (cos(angle) * speed * t).toFloat()
            val py = originY + (sin(angle) * speed * t).toFloat() + gravity * t * t
            val spin = (i * 41f) + (if (i % 2 == 0) 1f else -1f) * t * 380f
            val col = colors[i % colors.size].copy(alpha = alpha)
            if (i % 3 == 0) {
                drawCircle(color = col, radius = 4.2.dp.toPx(), center = Offset(px, py))
            } else {
                val rw = if (i % 2 == 0) 9.dp.toPx() else 6.dp.toPx()
                val rh = if (i % 2 == 0) 4.dp.toPx() else 7.dp.toPx()
                rotate(degrees = spin, pivot = Offset(px, py)) {
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(px - rw / 2f, py - rh / 2f),
                        size = Size(rw, rh),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
    }
}
