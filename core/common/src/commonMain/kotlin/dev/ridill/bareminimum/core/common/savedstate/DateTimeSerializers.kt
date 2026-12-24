package dev.ridill.bareminimum.core.common.savedstate

import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual

/**
 * The configuration [savedStateFlow] uses unless a caller passes its own. It registers
 * serializers for the `kotlinx-datetime` enums, which are not `@Serializable`: Android finds a
 * serializer for any enum by reflection, but Kotlin/Native does not, so a bare `DayOfWeek` or
 * `Set<DayOfWeek>` fails on iOS without them.
 */
@PublishedApi
internal val AppSavedStateConfiguration: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        contextual(DayOfWeekSerializer)
        contextual(MonthSerializer)
    }
}

/** Saved by name, so reordering or adding entries never changes what an old save means. */
internal object DayOfWeekSerializer : KSerializer<DayOfWeek> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("kotlinx.datetime.DayOfWeek", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: DayOfWeek) = encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): DayOfWeek = DayOfWeek.valueOf(decoder.decodeString())
}

/** Saved by name, for the same reason as [DayOfWeekSerializer]. */
internal object MonthSerializer : KSerializer<Month> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("kotlinx.datetime.Month", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Month) = encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): Month = Month.valueOf(decoder.decodeString())
}
