package com.samiy.financemanager.core

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class AmfiNavQuote(
    val schemeCode: String,
    val isin: String = "",
    val schemeName: String,
    val nav: Double,
    val date: String
)

data class HoldingValuationUpdate(
    val units: Double,
    val oldNav: Double,
    val newNav: Double,
    val newNavDate: String,
    val investedValue: Double,
    val previousValue: Double,
    val currentValue: Double,
    val returns: Double,
    val absReturn: Double,
    val oneDayChange: Double,
    val oneDayChangePercent: Double,
    val resolvedSchemeCode: String
)

/**
 * Pure-JVM public AMFI / mfapi.in mutual fund NAV parser & holding valuation engine.
 * Works completely client-side without requiring Google Sheets or Google Apps Script access.
 */
object AmfiNavEngine {
    const val AMFI_NAV_OPEN_URL = "https://www.amfiindia.com/spages/NAVOpen.txt"
    const val AMFI_NAV_ALL_URL = "https://www.amfiindia.com/spages/NAVAll.txt"
    const val MFAPI_BASE_URL = "https://api.mfapi.in/mf"

    fun parseAmfiText(rawText: String): Map<String, AmfiNavQuote> {
        if (rawText.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, AmfiNavQuote>(4096)
        val lines = rawText.lineSequence()
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || !line.contains(';')) continue
            val cols = line.split(';')
            if (cols.size < 6) continue
            val code = cols[0].trim()
            if (code.isEmpty() || !code.all { it.isDigit() }) continue

            val isin = cols.getOrNull(1)?.trim().orEmpty().ifBlank { cols.getOrNull(2)?.trim().orEmpty() }
            val name = cols.getOrNull(3)?.trim().orEmpty()
            if (name.isEmpty()) continue

            val nav = cols.getOrNull(4)?.trim()?.toDoubleOrNull()
                ?: cols.getOrNull(6)?.trim()?.toDoubleOrNull()
                ?: continue
            if (nav <= 0.0 || !nav.isFinite()) continue

            val date = cols.lastOrNull()?.trim().orEmpty()
            out[code] = AmfiNavQuote(
                schemeCode = code,
                isin = isin,
                schemeName = name,
                nav = nav,
                date = date
            )
        }
        return out
    }

    fun buildNameIndex(quotesByCode: Map<String, AmfiNavQuote>): Map<String, AmfiNavQuote> {
        if (quotesByCode.isEmpty()) return emptyMap()
        val index = LinkedHashMap<String, AmfiNavQuote>(quotesByCode.size * 2)
        for (q in quotesByCode.values) {
            val exact = normalizeSchemeKey(q.schemeName, relaxed = false)
            if (exact.isNotEmpty() && !index.containsKey(exact)) {
                index[exact] = q
            }
            val relaxed = normalizeSchemeKey(q.schemeName, relaxed = true)
            if (relaxed.isNotEmpty() && !index.containsKey(relaxed)) {
                index[relaxed] = q
            }
        }
        return index
    }

    fun findQuote(
        quotesByCode: Map<String, AmfiNavQuote>,
        nameIndex: Map<String, AmfiNavQuote>,
        schemeCode: String,
        schemeName: String
    ): AmfiNavQuote? {
        val cleanCode = schemeCode.trim()
        if (cleanCode.isNotEmpty()) {
            quotesByCode[cleanCode]?.let { return it }
        }
        val exactKey = normalizeSchemeKey(schemeName, relaxed = false)
        if (exactKey.isNotEmpty()) {
            nameIndex[exactKey]?.let { return it }
        }
        val relaxedKey = normalizeSchemeKey(schemeName, relaxed = true)
        if (relaxedKey.isNotEmpty()) {
            nameIndex[relaxedKey]?.let { return it }
        }
        return null
    }

    fun fetchLiveQuotes(httpGet: (String) -> String?): Map<String, AmfiNavQuote> {
        for (url in listOf(AMFI_NAV_OPEN_URL, AMFI_NAV_ALL_URL)) {
            val body = runCatching { httpGet(url) }.getOrNull()
            if (!body.isNullOrBlank() && body.length > 50_000) {
                val parsed = parseAmfiText(body)
                if (parsed.isNotEmpty()) return parsed
            }
        }
        return emptyMap()
    }

    fun fetchMfApiFallbackQuote(
        schemeCode: String,
        schemeName: String,
        httpGet: (String) -> String?
    ): AmfiNavQuote? {
        var resolvedCode = schemeCode.trim().takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        if (resolvedCode == null && schemeName.isNotBlank()) {
            val encoded = URLEncoder.encode(schemeName.trim(), StandardCharsets.UTF_8.name())
            val searchBody = runCatching { httpGet("$MFAPI_BASE_URL/search?q=$encoded") }.getOrNull()
            if (!searchBody.isNullOrBlank()) {
                resolvedCode = parseMfApiSearchBestCode(searchBody, schemeName)
            }
        }
        val code = resolvedCode ?: return null
        val latestBody = runCatching { httpGet("$MFAPI_BASE_URL/$code/latest") }.getOrNull() ?: return null
        return parseMfApiLatestJson(latestBody)
    }

    fun parseMfApiLatestJson(jsonText: String): AmfiNavQuote? {
        val root = FinanceCoreJson.parseObjectOrNull(jsonText) ?: return null
        val meta = FinanceCoreJson.obj(root, "meta") ?: return null
        val code = FinanceCoreJson.str(meta, "scheme_code").trim()
        val name = FinanceCoreJson.str(meta, "scheme_name").trim()
        val dataArr = root["data"] as? JsonArray ?: return null
        val first = dataArr.firstOrNull() as? JsonObject ?: return null
        val nav = FinanceCoreJson.num(first, "nav")
        val date = FinanceCoreJson.str(first, "date").trim()
        if (code.isBlank() || nav <= 0.0) return null
        return AmfiNavQuote(schemeCode = code, isin = "", schemeName = name, nav = nav, date = date)
    }

    fun parseMfApiSearchBestCode(jsonText: String, targetSchemeName: String): String? {
        val arr = FinanceCoreJson.parseElementOrNull(jsonText) as? JsonArray ?: return null
        val targetExact = normalizeSchemeKey(targetSchemeName, relaxed = false)
        val targetRelaxed = normalizeSchemeKey(targetSchemeName, relaxed = true)
        var fallbackCode: String? = null
        var fallbackRelaxed: String? = null
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val code = FinanceCoreJson.str(obj, "schemeCode").trim()
            val name = FinanceCoreJson.str(obj, "schemeName").trim()
            if (code.isBlank() || name.isBlank()) continue
            if (fallbackCode == null) fallbackCode = code
            if (normalizeSchemeKey(name, relaxed = false) == targetExact) return code
            if (fallbackRelaxed == null && normalizeSchemeKey(name, relaxed = true) == targetRelaxed) {
                fallbackRelaxed = code
            }
        }
        return fallbackRelaxed ?: fallbackCode
    }

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0

    fun recomputeValuation(
        units: Double,
        oldNav: Double,
        newNav: Double,
        newNavDate: String,
        investedValue: Double,
        existingPreviousValue: Double,
        resolvedSchemeCode: String
    ): HoldingValuationUpdate {
        val safeUnits = if (units > 0.0) units else 0.0
        val currentValFromOld = if (oldNav > 0.0) round2(safeUnits * oldNav) else 0.0
        val previousVal = when {
            oldNav > 0.0 && abs(newNav - oldNav) > 0.0001 -> currentValFromOld
            existingPreviousValue > 0.0 -> round2(existingPreviousValue)
            else -> currentValFromOld
        }
        val currentValue = if (safeUnits > 0.0) round2(safeUnits * newNav) else 0.0
        val returns = round2(currentValue - investedValue)
        val absReturn = if (investedValue > 0.0) round2((returns / investedValue) * 100.0) else 0.0
        val oneDayChange = if (previousVal > 0.0) round2(currentValue - previousVal) else 0.0
        val oneDayPct = if (previousVal > 0.0) round2((oneDayChange / previousVal) * 100.0) else 0.0
        return HoldingValuationUpdate(
            units = safeUnits,
            oldNav = oldNav,
            newNav = newNav,
            newNavDate = newNavDate,
            investedValue = round2(investedValue),
            previousValue = previousVal,
            currentValue = currentValue,
            returns = returns,
            absReturn = absReturn,
            oneDayChange = oneDayChange,
            oneDayChangePercent = oneDayPct,
            resolvedSchemeCode = resolvedSchemeCode
        )
    }

    internal fun normalizeSchemeKey(name: String, relaxed: Boolean): String {
        val base = name.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        if (!relaxed) return base
        return base
            .replace(Regex("\\b(growth|option|plan)\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
