package app.grapheneos.camera.data.settings.store

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = StoredZoomControlStyleSerializer::class)
internal enum class StoredZoomControlStyle {
    UNKNOWN,
    SLIDER,
    DIAL,
}

internal object StoredZoomControlStyleSerializer : KSerializer<StoredZoomControlStyle> {

    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor(
        serialName = "StoredZoomControlStyle",
        kind = PrimitiveKind.STRING,
    )

    override fun serialize(encoder: Encoder, value: StoredZoomControlStyle) {
        encoder.encodeString(wireName(value))
    }

    override fun deserialize(decoder: Decoder): StoredZoomControlStyle {
        val stored = decoder.decodeString()

        return StoredZoomControlStyle.entries.firstOrNull { wireName(it) == stored }
            ?: StoredZoomControlStyle.UNKNOWN
    }

    private fun wireName(style: StoredZoomControlStyle): String {
        return when (style) {
            StoredZoomControlStyle.UNKNOWN -> "UNKNOWN"
            StoredZoomControlStyle.SLIDER -> "SLIDER"
            StoredZoomControlStyle.DIAL -> "DIAL"
        }
    }
}
