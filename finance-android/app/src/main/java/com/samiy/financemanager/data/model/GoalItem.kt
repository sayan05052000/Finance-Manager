package com.samiy.financemanager.data.model

import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreGoalLike
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.round
import java.io.Serializable as JavaSerializable

@Serializable
class GoalItem() : JavaSerializable, CoreGoalLike {
    @JvmField
    @SerialName("name")
    @SerializedName("name")
    var name: SafeString = ""

    @JvmField
    @SerialName("targetAmount")
    @SerializedName("targetAmount")
    var targetAmount: SafeDouble = 0.0

    @JvmField
    @SerialName("currentAmount")
    @SerializedName("currentAmount")
    var currentAmount: SafeDouble = 0.0

    @JvmField
    @SerialName("achievedPercent")
    @SerializedName("achievedPercent")
    var achievedPercent: SafeDouble = 0.0

    @JvmField
    @SerialName("savingAllocationPercent")
    @SerializedName("savingAllocationPercent")
    var savingAllocationPercent: SafeDouble = 0.0

    @JvmField
    @SerialName("contributionJson")
    @SerializedName("contributionJson")
    var contributionJson: SafeString = "{}"

    @JvmField
    @SerialName("syncId")
    @SerializedName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
    @SerializedName("syncUpdatedAt")
    var syncUpdatedAt: SafeString = ""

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
