package com.samiy.financemanager.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.samiy.financemanager.ui.icons.CategoryIcons
import com.samiy.financemanager.ui.icons.FinMngrIcons

@Immutable
data class CategoryIconOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Immutable
data class CategoryAccentSwatch(
    val key: String,
    val label: String,
    val darkColor: Color,
    val lightColor: Color,
    val baseBg: (FinMngrPalette) -> Color
) {
    fun colorFor(p: FinMngrPalette): Color = if (p.isDark) darkColor else lightColor
}

/** Scoped, testable category icon & accent override controller backed by Compose SnapshotStateMap. */
@Stable
class CategoryIconController {
    val overrides = mutableStateMapOf<String, Pair<String, String>>()

    @Volatile
    var activeScopeKey: String = "default"
        private set

    @Volatile
    var onPersist: ((String) -> Unit)? = null

    fun getOverride(subCategory: String): Pair<CategoryIconOption, CategoryAccentSwatch>? {
        val raw = overrides[CategoryIconStore.normalizeKey(subCategory)] ?: return null
        val iconOpt = CategoryIconStore.iconById(raw.first) ?: return null
        val swatch = CategoryIconStore.swatchByKey(raw.second)
        return iconOpt to swatch
    }

    fun setOverride(subCategory: String, iconId: String, colorKey: String) {
        val key = CategoryIconStore.normalizeKey(subCategory)
        if (key.isEmpty() || !CategoryIconStore.hasIcon(iconId) || !CategoryIconStore.hasSwatch(colorKey)) return
        overrides[key] = iconId to colorKey
        onPersist?.invoke(encode())
    }

    fun clearOverride(subCategory: String) {
        val key = CategoryIconStore.normalizeKey(subCategory)
        if (overrides.remove(key) != null) {
            onPersist?.invoke(encode())
        }
    }

    fun encode(): String = overrides.entries
        .sortedBy { it.key }
        .joinToString("\n") { (sub, pair) -> "$sub\t${pair.first}\t${pair.second}" }

    fun loadEncoded(raw: String?, scopeKey: String = "default") {
        activeScopeKey = scopeKey.trim().lowercase().ifEmpty { "default" }
        overrides.clear()
        if (raw.isNullOrBlank()) return
        raw.lineSequence().forEach { line ->
            val parts = line.split('\t')
            if (parts.size == 3) {
                val sub = parts[0].trim().lowercase()
                val iconId = parts[1].trim()
                val colorKey = parts[2].trim()
                if (sub.isNotEmpty() && CategoryIconStore.hasIcon(iconId) && CategoryIconStore.hasSwatch(colorKey)) {
                    overrides[sub] = iconId to colorKey
                }
            }
        }
    }
}

/** Curated icon & accent registry plus default global override controller (zero Sheet schema changes). */
object CategoryIconStore {
    val icons: List<CategoryIconOption> = listOf(
        CategoryIconOption("restaurant", "Dining", CategoryIcons.Restaurant),
        CategoryIconOption("cafe", "Coffee", CategoryIcons.LocalCafe),
        CategoryIconOption("cart", "Groceries", CategoryIcons.ShoppingCart),
        CategoryIconOption("bag", "Shopping", CategoryIcons.ShoppingBag),
        CategoryIconOption("home", "Home / Rent", CategoryIcons.Home),
        CategoryIconOption("bolt", "Electricity", CategoryIcons.Bolt),
        CategoryIconOption("wifi", "WiFi", CategoryIcons.Wifi),
        CategoryIconOption("phone", "Mobile", CategoryIcons.Smartphone),
        CategoryIconOption("car", "Car / Cab", CategoryIcons.DirectionsCar),
        CategoryIconOption("fuel", "Fuel", CategoryIcons.LocalGasStation),
        CategoryIconOption("flight", "Flight / Trip", CategoryIcons.Flight),
        CategoryIconOption("train", "Metro / Train", CategoryIcons.Train),
        CategoryIconOption("medical", "Medical", CategoryIcons.MedicalServices),
        CategoryIconOption("gym", "Fitness", CategoryIcons.FitnessCenter),
        CategoryIconOption("movie", "Movies / OTT", CategoryIcons.Movie),
        CategoryIconOption("gift", "Gift / Family", CategoryIcons.CardGiftcard),
        CategoryIconOption("salon", "Grooming", CategoryIcons.ContentCut),
        CategoryIconOption("devices", "Tech / AI", FinMngrIcons.Devices),
        CategoryIconOption("book", "Education", FinMngrIcons.MenuBook),
        CategoryIconOption("work", "Work / Office", CategoryIcons.Work),
        CategoryIconOption("wallet", "Salary / Wallet", CategoryIcons.AccountBalanceWallet),
        CategoryIconOption("payments", "Cash / Fees", CategoryIcons.Payments),
        CategoryIconOption("card", "Card / EMI", FinMngrIcons.CreditCard),
        CategoryIconOption("shield", "Insurance", FinMngrIcons.Shield),
        CategoryIconOption("chart", "Investments", FinMngrIcons.ShowChart),
        CategoryIconOption("trending", "Returns", FinMngrIcons.TrendingUp),
        CategoryIconOption("flag", "Goal", FinMngrIcons.Flag),
        CategoryIconOption("swap", "Transfer", FinMngrIcons.SwapHoriz)
    )

    val swatches: List<CategoryAccentSwatch> = listOf(
        CategoryAccentSwatch("emerald", "Emerald", Color(0xFF34E8AC), Color(0xFF059669)) { it.greenBg },
        CategoryAccentSwatch("sky", "Sky", Color(0xFF4BB8FF), Color(0xFF0284C7)) { it.blueBg },
        CategoryAccentSwatch("violet", "Violet", Color(0xFFA78BFA), Color(0xFF7C3AED)) { it.purpleBg },
        CategoryAccentSwatch("indigo", "Indigo", Color(0xFF93A5FF), Color(0xFF4F46E5)) { it.purpleBg },
        CategoryAccentSwatch("amber", "Amber", Color(0xFFFFC145), Color(0xFFD97706)) { it.amberBg },
        CategoryAccentSwatch("orange", "Coral", Color(0xFFFF9248), Color(0xFFEA580C)) { it.amberBg },
        CategoryAccentSwatch("berry", "Berry", Color(0xFFFF7AB6), Color(0xFFDB2777)) { it.redBg },
        CategoryAccentSwatch("rose", "Rose", Color(0xFFFB7185), Color(0xFFE11D48)) { it.redBg }
    )

    private val iconsById: Map<String, CategoryIconOption> = icons.associateBy { it.id }
    private val swatchesByKey: Map<String, CategoryAccentSwatch> = swatches.associateBy { it.key }

    internal fun iconById(id: String): CategoryIconOption? = iconsById[id]
    internal fun swatchByKey(key: String): CategoryAccentSwatch = swatchesByKey[key] ?: swatches.first()
    internal fun hasIcon(id: String): Boolean = id in iconsById
    internal fun hasSwatch(key: String): Boolean = key in swatchesByKey

    val defaultController = CategoryIconController()

    val overrides get() = defaultController.overrides

    var onPersist: ((String) -> Unit)?
        get() = defaultController.onPersist
        set(value) { defaultController.onPersist = value }

    fun normalizeKey(subCategory: String): String = subCategory.trim().lowercase()

    fun getOverride(subCategory: String): Pair<CategoryIconOption, CategoryAccentSwatch>? =
        defaultController.getOverride(subCategory)

    fun setOverride(subCategory: String, iconId: String, colorKey: String) =
        defaultController.setOverride(subCategory, iconId, colorKey)

    fun clearOverride(subCategory: String) =
        defaultController.clearOverride(subCategory)

    fun encode(): String = defaultController.encode()

    fun loadEncoded(raw: String?, scopeKey: String = "default") =
        defaultController.loadEncoded(raw, scopeKey)
}

val LocalCategoryIconStore = staticCompositionLocalOf { CategoryIconStore.defaultController }
