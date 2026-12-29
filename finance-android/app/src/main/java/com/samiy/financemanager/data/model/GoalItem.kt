package com.samiy.financemanager.data.model

import com.samiy.financemanager.core.CoreGoalLike
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale
import kotlin.math.round
import java.io.Serializable as JavaSerializable

@Serializable
class GoalItem() : JavaSerializable, CoreGoalLike {
    @JvmField
    @SerialName("name")
    var name: SafeString = ""

    @JvmField
    @SerialName("targetAmount")
    var targetAmount: SafeDouble = 0.0

    @JvmField
    @SerialName("currentAmount")
    var currentAmount: SafeDouble = 0.0

    @JvmField
    @SerialName("achievedPercent")
    var achievedPercent: SafeDouble = 0.0

    @JvmField
    @SerialName("savingAllocationPercent")
    var savingAllocationPercent: SafeDouble = 0.0

    @JvmField
    @SerialName("contributionJson")
    var contributionJson: SafeString = "{}"

    @JvmField
    @SerialName("syncId")
    var syncId: SafeString = ""

    @JvmField
    @SerialName("syncUpdatedAt")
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
            val parsed = com.samiy.financemanager.core.FinanceCoreRollup.parseGoalContributions(raw)
            if (parsed.isEmpty) {
                return if (FinanceCoreJson.parseObjectOrNull(raw) == null) "Custom Linked" else "Manual Tracking"
            }
            val parts = ArrayList<String>()
            for ((acc, pct) in parsed.accounts) {
                parts.add(if (pct >= 99.0) acc else "$acc (${round(pct).toInt()}%)")
            }
            for (mf in parsed.mutualFunds) {
                parts.add(if (mf.percent >= 99.0) mf.value else "${mf.value} (${round(mf.percent).toInt()}%)")
            }
            return if (parts.isEmpty()) "Manual Tracking" else "Linked: ${parts.joinToString(", ")}"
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
