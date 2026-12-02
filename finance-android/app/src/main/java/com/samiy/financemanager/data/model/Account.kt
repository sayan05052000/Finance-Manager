package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreAccountLike
import java.io.Serializable

class Account : Serializable, CoreAccountLike {
    @JvmField
    @SerializedName("name")
    var name: String = ""

    @JvmField
    @SerializedName("currentBalance")
    var currentBalance: Double = 0.0

    override val accountName: String
        get() = name.orEmpty()

    override val accountBalance: Double
        get() = currentBalance
}
