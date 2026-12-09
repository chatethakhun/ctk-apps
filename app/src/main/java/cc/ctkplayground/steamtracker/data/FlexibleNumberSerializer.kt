package cc.ctkplayground.steamtracker.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * A number that the API sends as a JSON string or number (numeric DB column) and
 * as a protobuf `double`. JSON keeps the original element; protobuf carries it as
 * a Double wrapped in a [JsonPrimitive], so `doubleOrNull` keeps working.
 */
object FlexibleNumberSerializer : KSerializer<JsonElement> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleNumber", PrimitiveKind.DOUBLE)

    override fun deserialize(decoder: Decoder): JsonElement =
        if (decoder is JsonDecoder) {
            decoder.decodeJsonElement()
        } else {
            JsonPrimitive(decoder.decodeDouble())
        }

    override fun serialize(encoder: Encoder, value: JsonElement) {
        if (encoder is JsonEncoder) {
            encoder.encodeJsonElement(value)
        } else {
            val number = (value as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
            encoder.encodeDouble(number ?: 0.0)
        }
    }
}
