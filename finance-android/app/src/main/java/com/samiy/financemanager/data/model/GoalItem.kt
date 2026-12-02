package com.samiy.financemanager.data.model

import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreGoalLike
import java.io.Serializable
import java.util.Locale
import kotlin.math.round

class GoalItem() : Serializable, CoreGoalLike {
    @JvmField
    @SerializedName("name")
    var name: String = ""

    @JvmField
    @SerializedName("targetAmount")
    var targetAmount: Double = 0.0

    @JvmField
    @SerializedName("currentAmount")
    var currentAmount: Double = 0.0

    @JvmField
    @SerializedName("achievedPercent")
    var achievedPercent: Double = 0.0

    @JvmField
    @SerializedName("savingAllocationPercent")
    var savingAllocationPercent: Double = 0.0

    @JvmField
    @SerializedName("contributionJson")
    var contributionJson: String = "{}"

    @JvmField
    @SerializedName("syncId")
    var syncId: String = ""

    @JvmField
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: String = ""

    constructor(
        name: String?,
        targetAmount: Double,
        currentAmount: Double,
        achievedPercent: Double,
        savingAllocationPercent: Double
    ) : this(name, targetAmount, currentAmount, achievedPercent, savingAllocationPercent, "{}")

    constructor(
        name: String?,
        targetAmount: Double,
        currentAmount: Double,
        achievedPercent: Double,
        savingAllocationPercent: Double,
        contributionJson: String?
    ) : this() {
        this.name = name ?: ""
        this.targetAmount = targetAmount
        this.currentAmount = currentAmount
        this.achievedPercent = achievedPercent
        this.savingAllocationPercent = savingAllocationPercent
        this.contributionJson = contributionJson ?: "{}"
    }

    val contributionSummary: String
        get() {
            val raw = contributionJson.orEmpty().trim()
            if (raw.isEmpty() || raw == "{}") {
                return if (savingAllocationPercent > 0) {
                    String.format(Locale.US, "Allocation: %.0f%%", savingAllocationPercent)
                } else {
                    "Manual Tracking"
                }
            }
            return try {
                val obj = JsonParser.parseString(raw).asJsonObject
                val parts = ArrayList<String>()
                if (obj.has("accounts") && obj.get("accounts").isJsonObject) {
                    val accs = obj.getAsJsonObject("accounts")
                    for (acc in accs.keySet()) {
                        val pct = runCatching { accs.get(acc).asDouble }.getOrDefault(1.0)
                        parts.add(if (pct >= 0.99) acc else "$acc (${round(pct * 100).toInt()}%)")
                    }
                }
                if (obj.has("mutual_funds") && obj.get("mutual_funds").isJsonArray) {
                    val mfs = obj.getAsJsonArray("mutual_funds")
                    for (e in mfs) {
                        if (e.isJsonObject) {
                            val mf = e.asJsonObject
                            val value = if (mf.has("value")) mf.get("value").asString else ""
                            val pct = if (mf.has("percentage")) {
                                runCatching { mf.get("percentage").asDouble }.getOrDefault(1.0)
                            } else {
                                1.0
                            }
                            parts.add(if (pct >= 0.99) value else "$value (${round(pct * 100).toInt()}%)")
                        }
                    }
                }
                if (parts.isEmpty()) "Manual Tracking" else "Linked: ${parts.joinToString(", ")}"
            } catch (_: Exception) {
                "Custom Linked"
            }
        }

    override val goalName: String
        get() = name.orEmpty()

    override val goalTargetAmount: Double
        get() = targetAmount

    override val goalCurrentAmount: Double
        get() = currentAmount

    override val goalSavingAllocationPercent: Double
        get() = savingAllocationPercent

    override val goalContributionJson: String
        get() = contributionJson.orEmpty().ifEmpty { "{}" }
}
