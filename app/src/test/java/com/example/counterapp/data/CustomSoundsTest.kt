package com.example.counterapp.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.backup.Backup
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class CustomSoundsTest {
    private val database = inMemoryDatabase()
    private val repository = CounterRepository(database)
    private val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver

    @After
    fun tearDown() = database.close()

    /** A sound used by the page, a group and a counter. */
    private fun soundUsedEverywhere(): CounterSound = runBlocking {
        val sound = CounterSound.custom(repository.addSound(SoundFile("Chat", byteArrayOf(1, 2, 3))))
        repository.setPageSound(PAGE, sound)
        val group = repository.addGroup(PAGE, "Sport")
        repository.updateGroup(group, "Sport", PAGE, sound)
        repository.addCounter(PAGE, "A", 0, groupId = group, sound = sound)
        sound
    }

    @Test
    fun deleting_a_sound_removes_it_from_everything_that_uses_it() = runBlocking {
        val sound = soundUsedEverywhere()
        repository.addCounter(PAGE, "B", 0, sound = CounterSound.BELL)
        repository.deleteSound(sound.customId!!)
        assertEquals(CounterSound.NONE, repository.pages.first().single().sound)
        assertNull(repository.groups.first().single().sound)
        assertEquals(
            mapOf("A" to null, "B" to CounterSound.BELL),
            repository.counters.first().associate { it.name to it.sound },
        )
        assertEquals(0, repository.sounds.first().size)
    }

    @Test
    fun a_backup_restores_sounds_and_their_uses() = runBlocking {
        val old = soundUsedEverywhere()
        val text = repository.exportBackup().toJson()
        repository.importBackup(Backup.parse(text, "Principal"))

        val restored = repository.sounds.first().single()
        assertEquals("Chat", restored.name)
        assertNotEquals(old.customId, restored.id)
        assertArrayEquals(byteArrayOf(1, 2, 3), repository.soundData(restored.id))
        val sound = CounterSound.custom(restored.id)
        assertEquals(sound, repository.pages.first().single().sound)
        assertEquals(sound, repository.groups.first().single().sound)
        assertEquals(sound, repository.counters.first().single().sound)
    }

    @Test
    fun the_total_size_is_limited() = runBlocking {
        val large = SoundFile("Long", ByteArray(SoundFiles.MAX_SOUND_SIZE))
        repeat(10) { repository.addSound(large) }
        val error = assertThrows(InvalidSoundException::class.java) {
            runBlocking { repository.addSound(SoundFile("Petit", byteArrayOf(1))) }
        }
        assertEquals(SoundProblem.NO_SPACE_LEFT, error.problem)
        assertEquals(SoundFiles.MAX_SOUND_SIZE, repository.soundData(1)!!.size)
    }

    private fun problemOf(file: File, isAudio: Boolean) =
        assertThrows(InvalidSoundException::class.java) {
            runBlocking { SoundFiles(resolver) { isAudio }.read(file.toUri()) }
        }.problem

    @Test
    fun only_small_audio_files_are_accepted() {
        val file = File.createTempFile("Mon son", ".mp3")
        try {
            file.writeBytes(byteArrayOf(1, 2))
            val read = runBlocking { SoundFiles(resolver) { true }.read(file.toUri()) }
            assertEquals(file.nameWithoutExtension, read.name)
            assertArrayEquals(byteArrayOf(1, 2), read.data)

            assertEquals(SoundProblem.NOT_AUDIO, problemOf(file, isAudio = false))
            file.writeBytes(ByteArray(SoundFiles.MAX_SOUND_SIZE + 1))
            assertEquals(SoundProblem.TOO_LARGE, problemOf(file, isAudio = true))
        } finally {
            file.delete()
        }
        assertEquals(SoundProblem.UNREADABLE, problemOf(file, isAudio = true))
    }
}
