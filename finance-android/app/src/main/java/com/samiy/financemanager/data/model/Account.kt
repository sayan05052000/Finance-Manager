package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.CoreAccountLike
import com.samiy.financemanager.core.SafeDouble
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.Serializable as JavaSerializable

@Serializable
class Account : JavaSerializable, CoreAccountLike {
    @JvmField
    @SerialName("name")
    @SerializedName("name")
    var name: SafeString = ""

    @JvmField
    @SerialName("currentBalance")
    @SerializedName("currentBalance")
    var currentBalance: SafeDouble = 0.0

    override val accountName: String
        get() = name.orEmpty()

    override val accountBalance: Double
        get() = currentBalance
}
