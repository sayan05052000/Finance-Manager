package com.samiy.financemanager.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateMapOf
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

/** Curated icon & accent registry plus reactive local-only override store (zero Sheet schema changes). */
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

    // Reactive Compose SnapshotStateMap: updating an entry immediately refreshes every screen/dialog.
    val overrides = mutableStateMapOf<String, Pair<String, String>>()

    @Volatile
    var onPersist: ((String) -> Unit)? = null

    fun normalizeKey(subCategory: String): String = subCategory.trim().lowercase()

    fun getOverride(subCategory: String): Pair<CategoryIconOption, CategoryAccentSwatch>? {
        val raw = overrides[normalizeKey(subCategory)] ?: return null
        val iconOpt = iconsById[raw.first] ?: return null
        val swatch = swatchesByKey[raw.second] ?: swatches.first()
        return iconOpt to swatch
    }

    fun setOverride(subCategory: String, iconId: String, colorKey: String) {
        val key = normalizeKey(subCategory)
        if (key.isEmpty() || iconId !in iconsById || colorKey !in swatchesByKey) return
        overrides[key] = iconId to colorKey
        onPersist?.invoke(encode())
    }

    fun clearOverride(subCategory: String) {
        val key = normalizeKey(subCategory)
        if (overrides.remove(key) != null) {
            onPersist?.invoke(encode())
        }
    }

    fun encode(): String = overrides.entries
        .sortedBy { it.key }
        .joinToString("\n") { (sub, pair) -> "$sub\t${pair.first}\t${pair.second}" }

    fun loadEncoded(raw: String?) {
        overrides.clear()
        if (raw.isNullOrBlank()) return
        raw.lineSequence().forEach { line ->
            val parts = line.split('\t')
            if (parts.size == 3) {
                val sub = parts[0].trim().lowercase()
                val iconId = parts[1].trim()
                val colorKey = parts[2].trim()
                if (sub.isNotEmpty() && iconId in iconsById && colorKey in swatchesByKey) {
                    overrides[sub] = iconId to colorKey
                }
            }
        }
    }
}
