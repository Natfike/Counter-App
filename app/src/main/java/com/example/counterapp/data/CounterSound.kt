package com.example.counterapp.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

private const val CUSTOM_PREFIX = "CUSTOM:"

/**
 * Sound played when a counter changes: one of [builtIn], or one added by the user. The keys are
 * stored in the database and in backups, so they must never change.
 */
@Serializable(with = CounterSoundSerializer::class)
data class CounterSound(val key: String) : java.io.Serializable {
    /** Id of a sound added by the user, null for the others. */
    val customId: Long?
        get() = if (key.startsWith(CUSTOM_PREFIX)) {
            key.removePrefix(CUSTOM_PREFIX).toLongOrNull()
        } else {
            null
        }

    companion object {
        val NONE = CounterSound("NONE")
        val CLICK = CounterSound("CLICK")
        val POP = CounterSound("POP")
        val WOOD = CounterSound("WOOD")
        val BELL = CounterSound("BELL")
        val COIN = CounterSound("COIN")
        val DROP = CounterSound("DROP")

        val builtIn = listOf(NONE, CLICK, POP, WOOD, BELL, COIN, DROP)

        fun custom(id: Long) = CounterSound("$CUSTOM_PREFIX$id")
    }
}

/** Written as its key alone. */
internal object CounterSoundSerializer : KSerializer<CounterSound> {
    override val descriptor = PrimitiveSerialDescriptor("CounterSound", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: CounterSound) = encoder.encodeString(value.key)

    override fun deserialize(decoder: Decoder) = CounterSound(decoder.decodeString())
}
