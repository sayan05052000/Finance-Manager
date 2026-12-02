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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/**
 * Reflection-free kotlinx.serialization JSON engine tailored for Google Sheets / Apps Script payloads,
 * tolerating empty strings, comma-formatted numbers, stringified booleans, and numeric strings.
 */
object FinanceCoreJson {

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    val LENIENT_JSON: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
    }

    inline fun <reified T> decodeOrNull(raw: String?): T? {
        if (raw.isNullOrBlank()) return null
        return runCatching { LENIENT_JSON.decodeFromString<T>(raw) }.getOrNull()
    }

    inline fun <reified T> encode(value: T): String = LENIENT_JSON.encodeToString(value)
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
