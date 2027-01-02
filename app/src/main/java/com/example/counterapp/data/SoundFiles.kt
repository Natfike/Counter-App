package com.example.counterapp.data

import android.content.ContentResolver
import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Content of an audio file chosen by the user. */
class SoundFile(val name: String, val data: ByteArray)

/** Why a file cannot become a sound. */
enum class SoundProblem { UNREADABLE, NOT_AUDIO, TOO_LARGE, NO_SPACE_LEFT }

class InvalidSoundException(val problem: SoundProblem, cause: Throwable? = null) :
    Exception("Invalid sound: $problem", cause)

/** Reads audio files chosen by the user; [isAudio] checks their content. */
class SoundFiles(
    private val contentResolver: ContentResolver,
    private val isAudio: (ByteArray) -> Boolean = ::hasAudioTrack,
) {
    /** @throws InvalidSoundException if the file cannot be used. */
    suspend fun read(uri: Uri): SoundFile = withContext(Dispatchers.IO) {
        try {
            val data = contentResolver.readAtMost(uri, MAX_SOUND_SIZE)
                ?: throw InvalidSoundException(SoundProblem.TOO_LARGE)
            if (!isAudio(data)) throw InvalidSoundException(SoundProblem.NOT_AUDIO)
            SoundFile(nameOf(uri), data)
        } catch (e: IOException) {
            throw InvalidSoundException(SoundProblem.UNREADABLE, e)
        }
    }

    /** The name of the file without its extension. */
    private fun nameOf(uri: Uri): String {
        val fileName = contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?: uri.lastPathSegment.orEmpty()
        return fileName.substringBeforeLast('.').trim().take(MAX_NAME_LENGTH).ifEmpty { "Audio" }
    }

    companion object {
        /** Keeps backups, which contain the sounds, at a reasonable size. */
        const val MAX_SOUND_SIZE = 1024 * 1024
        const val MAX_TOTAL_SIZE = 10 * MAX_SOUND_SIZE
        private const val MAX_NAME_LENGTH = 50
    }
}

/**
 * Content of a file, or null when it is larger than [maxSize]: picking a video by mistake must not
 * fill the memory.
 * @throws IOException if the file cannot be read.
 */
internal fun ContentResolver.readAtMost(uri: Uri, maxSize: Int): ByteArray? {
    try {
        val input = openInputStream(uri) ?: throw IOException("No input")
        val content = ByteArrayOutputStream()
        input.use {
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = it.read(buffer)
                if (count < 0) return content.toByteArray()
                content.write(buffer, 0, count)
                if (content.size() > maxSize) return null
            }
        }
    } catch (e: SecurityException) {
        throw IOException(e)
    }
}

private fun hasAudioTrack(data: ByteArray): Boolean {
    val extractor = MediaExtractor()
    return try {
        extractor.setDataSource(ByteArraySource(data))
        (0 until extractor.trackCount).any {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        }
    } catch (_: IOException) {
        // The format is not recognized.
        false
    } finally {
        extractor.release()
    }
}

private class ByteArraySource(private val data: ByteArray) : MediaDataSource() {
    override fun getSize() = data.size.toLong()

    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (position >= data.size) return -1
        val count = minOf(size, data.size - position.toInt())
        data.copyInto(buffer, offset, position.toInt(), position.toInt() + count)
        return count
    }

    override fun close() = Unit
}
