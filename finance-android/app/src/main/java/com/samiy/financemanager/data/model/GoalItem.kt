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
            return try {
                val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: return "Custom Linked"
                val parts = ArrayList<String>()
                FinanceCoreJson.obj(obj, "accounts")?.let { accs ->
                    for ((acc, pctEl) in accs) {
                        val pct = (pctEl as? JsonPrimitive)?.contentOrNull?.trim()?.toDoubleOrNull() ?: 1.0
                        parts.add(if (pct >= 0.99) acc else "$acc (${round(pct * 100).toInt()}%)")
                    }
                }
                (FinanceCoreJson.arr(obj, "mutual_funds") ?: FinanceCoreJson.arr(obj, "mutualFunds"))?.let { mfs ->
                    for (e in mfs) {
                        val mf = e as? JsonObject ?: continue
                        val value = FinanceCoreJson.str(mf, "value")
                        val pct = FinanceCoreJson.num(mf, "percentage", 1.0)
                        parts.add(if (pct >= 0.99) value else "$value (${round(pct * 100).toInt()}%)")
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
