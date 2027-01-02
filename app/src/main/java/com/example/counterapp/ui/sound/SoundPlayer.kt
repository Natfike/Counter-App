package com.example.counterapp.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.counterapp.R
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.CounterSound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun interface SoundPlayer {
    /** A [lowered] sound has a deeper pitch, to tell a decrease from an increase. */
    fun play(sound: CounterSound, lowered: Boolean)
}

/** Loads sounds in advance, so that they then play without delay. Use on the main thread only. */
class SoundPoolPlayer(
    private val context: Context,
    private val repository: CounterRepository,
) : SoundPlayer {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                // Follows the media volume, whatever the ringer mode.
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val loaded = builtInFiles
        .mapValues { (_, file) -> pool.load(context, file, 1) }
        .toMutableMap()

    /** Loads the sounds added by the user and follows their changes, until cancelled. */
    suspend fun keepCustomSoundsLoaded() = repository.sounds.collect { sounds ->
        val wanted = sounds.map { CounterSound.custom(it.id) }.toSet()
        loaded.keys.filter { it.customId != null && it !in wanted }
            .forEach { sound -> loaded.remove(sound)?.let(pool::unload) }
        sounds.forEach { if (CounterSound.custom(it.id) !in loaded) load(it.id) }
    }

    private suspend fun load(id: Long) {
        val data = repository.soundData(id) ?: return
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("sound", null, context.cacheDir).apply { writeBytes(data) }
        }
        loaded[CounterSound.custom(id)] = pool.load(file.path, 1)
        // The pool has already opened the file, which stays readable until it closes it.
        file.delete()
    }

    override fun play(sound: CounterSound, lowered: Boolean) {
        val id = loaded[sound] ?: return
        pool.play(id, 1f, 1f, 0, 0, if (lowered) LOWERED_RATE else 1f)
    }

    private companion object {
        const val LOWERED_RATE = 0.7f

        val builtInFiles = mapOf(
            CounterSound.CLICK to R.raw.sound_click,
            CounterSound.POP to R.raw.sound_pop,
            CounterSound.WOOD to R.raw.sound_wood,
            CounterSound.BELL to R.raw.sound_bell,
            CounterSound.COIN to R.raw.sound_coin,
            CounterSound.DROP to R.raw.sound_drop,
        )
    }
}
