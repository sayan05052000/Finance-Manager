package com.samiy.financemanager.core

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encodeToString
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Reflection-free kotlinx.serialization JSON engine tailored for Google Sheets / Apps Script payloads,
 * tolerating empty strings, comma-formatted numbers, stringified booleans, and numeric strings.
 */
object FinanceCoreJson {

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    val LENIENT_JSON: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        allowTrailingComma = true
        allowComments = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
    }

    inline fun <reified T> decodeOrNull(raw: String?): T? {
        if (raw.isNullOrBlank()) return null
        return runCatching { LENIENT_JSON.decodeFromString<T>(raw) }.getOrNull()
    }

    inline fun <reified T> encode(value: T): String = LENIENT_JSON.encodeToString(value)

    fun parseElementOrNull(raw: String?): JsonElement? {
        if (raw.isNullOrBlank()) return null
        return runCatching { LENIENT_JSON.parseToJsonElement(raw) }.getOrNull()
    }

    fun parseObjectOrNull(raw: String?): JsonObject? {
        val cleaned = raw?.trim()?.removePrefix("\uFEFF")?.takeIf { it.isNotEmpty() } ?: return null
        val parsed = parseElementOrNull(cleaned) ?: return null
        if (parsed is JsonObject) return parsed
        if (parsed is JsonPrimitive && parsed.isString) {
            return parseElementOrNull(parsed.contentOrNull?.trim()) as? JsonObject
        }
        return null
    }

    fun str(obj: JsonObject?, key: String, default: String = ""): String {
        val el = obj?.get(key) ?: return default
        if (el is JsonNull) return default
        return (el as? JsonPrimitive)?.contentOrNull ?: default
    }

    fun num(obj: JsonObject?, key: String, default: Double = 0.0): Double {
        val el = obj?.get(key) ?: return default
        if (el is JsonNull) return default
        val raw = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return default
        return raw.replace(",", "").replace("₹", "").trim().toDoubleOrNull() ?: default
    }

    fun longVal(obj: JsonObject?, key: String, default: Long = 0L): Long {
        val el = obj?.get(key) ?: return default
        if (el is JsonNull) return default
        val raw = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return default
        return raw.replace(",", "").trim().toDoubleOrNull()?.toLong() ?: default
    }

    fun bool(obj: JsonObject?, key: String, default: Boolean = false): Boolean {
        val el = obj?.get(key) ?: return default
        if (el is JsonNull) return default
        val prim = el as? JsonPrimitive ?: return default
        prim.booleanOrNull?.let { return it }
        val s = prim.contentOrNull?.trim()?.lowercase().orEmpty()
        if (s.isEmpty() || s == "null") return default
        return s == "true" || s == "1" || s == "yes"
    }

    fun obj(obj: JsonObject?, key: String): JsonObject? =
        obj?.get(key) as? JsonObject

    fun arr(obj: JsonObject?, key: String): JsonArray? =
        obj?.get(key) as? JsonArray

    fun toJsonElement(value: Any?): JsonElement = when (value) {
        null -> JsonNull
        is JsonElement -> value
        is Boolean -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is String -> JsonPrimitive(value)
        is Map<*, *> -> buildJsonObject {
            for ((k, v) in value) {
                if (k != null) put(k.toString(), toJsonElement(v))
            }
        }
        is Iterable<*> -> buildJsonArray {
            for (item in value) add(toJsonElement(item))
        }
        is Array<*> -> buildJsonArray {
            for (item in value) add(toJsonElement(item))
        }
        else -> JsonPrimitive(value.toString())
    }

    fun toJsonObject(map: Map<*, *>): JsonObject = toJsonElement(map) as JsonObject

    fun encodeMap(map: Map<*, *>): String = toJsonObject(map).toString()
}

object LenientDoubleSerializer : KSerializer<Double> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FinMngrLenientDouble", PrimitiveKind.DOUBLE)

    override fun serialize(encoder: Encoder, value: Double) = encoder.encodeDouble(value)

    override fun deserialize(decoder: Decoder): Double {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return decoder.decodeDouble()
        val raw = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return 0.0
        return raw.replace(",", "").replace("₹", "").trim().toDoubleOrNull() ?: 0.0
    }
}

object LenientIntSerializer : KSerializer<Int> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FinMngrLenientInt", PrimitiveKind.INT)

    override fun serialize(encoder: Encoder, value: Int) = encoder.encodeInt(value)

    override fun deserialize(decoder: Decoder): Int {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return decoder.decodeInt()
        val raw = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return 0
        return raw.replace(",", "").trim().toDoubleOrNull()?.toInt() ?: 0
    }
}

object LenientLongSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FinMngrLenientLong", PrimitiveKind.LONG)

    override fun serialize(encoder: Encoder, value: Long) = encoder.encodeLong(value)

    override fun deserialize(decoder: Decoder): Long {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return decoder.decodeLong()
        val raw = (el as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("null", ignoreCase = true)) return 0L
        return raw.replace(",", "").trim().toDoubleOrNull()?.toLong() ?: 0L
    }
}

object LenientBooleanSerializer : KSerializer<Boolean> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FinMngrLenientBool", PrimitiveKind.BOOLEAN)

    override fun serialize(encoder: Encoder, value: Boolean) = encoder.encodeBoolean(value)

    override fun deserialize(decoder: Decoder): Boolean {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return decoder.decodeBoolean()
        val prim = el as? JsonPrimitive ?: return false
        prim.booleanOrNull?.let { return it }
        val s = prim.contentOrNull?.trim()?.lowercase().orEmpty()
        return s == "true" || s == "1" || s == "yes"
    }
}

object LenientNullableBooleanSerializer : KSerializer<Boolean?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FinMngrLenientNullableBool", PrimitiveKind.STRING)

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: Boolean?) {
        if (value == null) encoder.encodeNull() else encoder.encodeBoolean(value)
    }

    override fun deserialize(decoder: Decoder): Boolean? {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return null
        if (el is JsonNull) return null
        val prim = el as? JsonPrimitive ?: return null
        prim.booleanOrNull?.let { return it }
        val s = prim.contentOrNull?.trim()?.lowercase().orEmpty()
        if (s.isEmpty() || s == "null") return null
        return s == "true" || s == "1" || s == "yes"
    }
}

object LenientStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FinMngrLenientString", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)

    override fun deserialize(decoder: Decoder): String {
        val el = (decoder as? JsonDecoder)?.decodeJsonElement() ?: return decoder.decodeString()
        return when (el) {
            is JsonNull -> ""
            is JsonPrimitive -> el.contentOrNull ?: ""
            is JsonObject, is JsonArray -> el.toString()
        }
    }
}

typealias SafeDouble = @Serializable(with = LenientDoubleSerializer::class) Double
typealias SafeInt = @Serializable(with = LenientIntSerializer::class) Int
typealias SafeLong = @Serializable(with = LenientLongSerializer::class) Long
typealias SafeBool = @Serializable(with = LenientBooleanSerializer::class) Boolean
typealias SafeNullableBool = @Serializable(with = LenientNullableBooleanSerializer::class) Boolean?
typealias SafeString = @Serializable(with = LenientStringSerializer::class) String
