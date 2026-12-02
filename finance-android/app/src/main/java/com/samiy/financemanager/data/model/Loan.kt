package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreLoanLike
import com.samiy.financemanager.core.SafeBool
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class Loan : JavaSerializable, CoreLoanLike {
    @JvmField
    @SerialName("name")
    @SerializedName("name")
    var name: SafeString = ""

    @JvmField
    @SerialName("outstanding")
    @SerializedName("outstanding")
    var outstanding: SafeDouble = 0.0

    @JvmField
    @SerialName("interestRate")
    @SerializedName("interestRate")
    var interestRate: SafeDouble = 0.0

    @JvmField
    @SerialName("isDebt")
    @SerializedName("isDebt")
    var isDebt: SafeBool = true

    override val loanName: String
        get() = name.orEmpty()

    override val loanOutstanding: Double
        get() = outstanding

    override val loanIsDebt: Boolean
        get() = isDebt
}
