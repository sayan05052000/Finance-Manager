package com.samiy.financemanager.data.model

import com.google.gson.annotations.SerializedName
import com.samiy.financemanager.core.SafeString
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.Serializable as JavaSerializable

object CategoryItemSerializer : KSerializer<CategoryItem> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("CategoryItem")

    override fun serialize(encoder: Encoder, value: CategoryItem) {
        val je = encoder as? JsonEncoder ?: return
        val obj = buildJsonObject {
            put("name", value.name)
            put("subCategories", JsonArray(value.subCategories.map { JsonPrimitive(it) }))
        }
        je.encodeJsonElement(obj)
    }

    override fun deserialize(decoder: Decoder): CategoryItem {
        val jd = decoder as? JsonDecoder ?: return CategoryItem()
        val item = CategoryItem()
        when (val el = jd.decodeJsonElement()) {
            is JsonPrimitive -> item.name = el.contentOrNull.orEmpty()
            is JsonObject -> {
                item.name = el["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                (el["subCategories"] as? JsonArray)?.forEach { child ->
                    child.jsonPrimitive.contentOrNull?.let { item.subCategories.add(it) }
                }
            }
            else -> {}
        }
        return item
    }
}

@Serializable(with = CategoryItemSerializer::class)
class CategoryItem() : JavaSerializable {
    @JvmField
    @SerialName("name")
    @SerializedName("name")
    var name: SafeString = ""

    @JvmField
    @SerialName("subCategories")
    @SerializedName("subCategories")
    var subCategories: MutableList<String> = ArrayList()

    constructor(name: String?) : this() {
        this.name = name ?: ""
    }
}
