package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreLoanLike
import java.io.Serializable

class Loan : Serializable, CoreLoanLike {
    @JvmField
    @SerializedName("name")
    var name: String = ""

    @JvmField
    @SerializedName("outstanding")
    var outstanding: Double = 0.0

    @JvmField
    @SerializedName("interestRate")
    var interestRate: Double = 0.0

    @JvmField
    @SerializedName("isDebt")
    var isDebt: Boolean = true

    override val loanName: String
        get() = name.orEmpty()

    override val loanOutstanding: Double
        get() = outstanding

    override val loanIsDebt: Boolean
        get() = isDebt
}
