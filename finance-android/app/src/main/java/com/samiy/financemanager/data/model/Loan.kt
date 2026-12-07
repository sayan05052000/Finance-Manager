package com.samiy.financemanager.data.model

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
    var name: SafeString = ""

    @JvmField
    @SerialName("outstanding")
    var outstanding: SafeDouble = 0.0

    @JvmField
    @SerialName("interestRate")
    var interestRate: SafeDouble = 0.0

    @JvmField
    @SerialName("isDebt")
    var isDebt: SafeBool = true

    override val loanName: String
        get() = name.orEmpty()

    override val loanOutstanding: Double
        get() = outstanding

    override val loanIsDebt: Boolean
        get() = isDebt
}
