package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class CategoryItem() : Serializable {
    @JvmField
    @SerializedName("name")
    var name: String = ""

    @JvmField
    @SerializedName("subCategories")
    var subCategories: MutableList<String> = ArrayList()

    constructor(name: String?) : this() {
        this.name = name ?: ""
    }
}
