package com.example.counterapp.data.backup

import com.example.counterapp.data.CounterSound
import com.example.counterapp.data.SoundFiles
import com.example.counterapp.data.local.ChangeEntity
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity
import com.example.counterapp.data.local.SoundInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

/** Content of a backup file. The order of each list is the display order. */
@Serializable
data class Backup(
    val version: Int,
    val pages: List<BackupPage>,
    val groups: List<BackupGroup>,
    val counters: List<BackupCounter>,
    val sounds: List<BackupSound> = emptyList(),
) {
    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        const val CURRENT_VERSION = 4

        private val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

        fun of(
            pages: List<PageEntity>,
            groups: List<GroupEntity>,
            counters: List<CounterEntity>,
            sounds: List<BackupSound>,
            changes: List<ChangeEntity>,
        ): Backup {
            val changesByCounter = changes.groupBy { it.counterId }
            return Backup(
                version = CURRENT_VERSION,
                pages = pages.map { BackupPage(it.id, it.name, it.sound) },
                groups = groups.map {
                    BackupGroup(it.id, it.name, it.collapsed, it.pageId, it.sound)
                },
                counters = counters.map {
                    BackupCounter(
                        it.name, it.color, it.value, it.step, it.pageId, it.groupId, it.sound,
                        encodeHistory(changesByCounter[it.id].orEmpty()),
                    )
                },
                sounds = sounds,
            )
        }

        /**
         * Reads and fully checks a backup, so that a returned value is always safe to import.
         * Files made before pages existed are placed in one page named [defaultPageName].
         * @throws InvalidBackupException if anything is wrong with the file.
         */
        fun parse(text: String, defaultPageName: String): Backup {
            try {
                // The version comes first, because the layout depends on it.
                val version = json.decodeFromString(BackupVersion.serializer(), text).version
                val backup = when {
                    version > CURRENT_VERSION -> throw InvalidBackupException(isTooRecent = true)
                    version == 1 -> json.decodeFromString(BackupV1.serializer(), text)
                        .withPage(defaultPageName)
                    // Version 2 lacks the sounds and version 3 the history, which are optional.
                    version == 2 || version == 3 -> json.decodeFromString(serializer(), text)
                        .copy(version = CURRENT_VERSION)
                    else -> json.decodeFromString(serializer(), text)
                }
                return backup.also { it.validate() }
            } catch (e: IllegalArgumentException) {
                throw InvalidBackupException(isTooRecent = false, cause = e)
            }
        }
    }

    private fun validate() {
        require(version == CURRENT_VERSION) { "Unknown version" }
        val pageIds = pages.map { it.id }.toSet()
        require(pages.isNotEmpty() && pageIds.size == pages.size) { "Missing or duplicate page" }
        require(pages.all { it.id > 0 && it.name.isNotBlank() }) { "Invalid page" }

        val pageOfGroup = groups.associate { it.id to it.pageId }
        require(pageOfGroup.size == groups.size) { "Duplicate group" }
        require(groups.all { it.id > 0 && it.name.isNotBlank() && it.pageId in pageIds }) {
            "Invalid group"
        }

        require(counters.all { it.name.isNotBlank() && it.step > 0 && it.pageId in pageIds }) {
            "Invalid counter"
        }
        require(counters.all { it.groupId == null || pageOfGroup[it.groupId] == it.pageId }) {
            "Counter outside the page of its group"
        }
        counters.forEach { decodeHistory(it.history, counterId = 0) }

        val soundIds = sounds.map { it.id }.toSet()
        require(soundIds.size == sounds.size) { "Duplicate sound" }
        require(
            sounds.all {
                it.id > 0 && it.name.isNotBlank() && it.decode().size <= SoundFiles.MAX_SOUND_SIZE
            },
        ) { "Invalid sound" }
        val usedSounds = pages.map { it.sound } + groups.mapNotNull { it.sound } +
            counters.mapNotNull { it.sound }
        require(usedSounds.all { it in CounterSound.builtIn || it.customId in soundIds }) {
            "Unknown sound"
        }
    }
}

@Serializable
private data class BackupVersion(val version: Int)

@Serializable
data class BackupPage(
    val id: Long,
    val name: String,
    val sound: CounterSound = CounterSound.NONE,
)

@Serializable
data class BackupGroup(
    val id: Long,
    val name: String,
    val collapsed: Boolean,
    val pageId: Long,
    val sound: CounterSound? = null,
)

@Serializable
data class BackupCounter(
    val name: String,
    val color: Int,
    val value: Long,
    val step: Long,
    val pageId: Long,
    val groupId: Long?,
    val sound: CounterSound? = null,
    /** See [encodeHistory]. */
    val history: String = "",
)

/** A sound added by the user; [data] is the audio file in Base64. */
@Serializable
data class BackupSound(val id: Long, val name: String, val data: String) {
    /** @throws IllegalArgumentException if [data] is damaged. */
    fun decode(): ByteArray = Base64.decode(data)

    companion object {
        fun of(sound: SoundInfo, data: ByteArray) =
            BackupSound(sound.id, sound.name, Base64.encode(data))
    }
}

/** The file is not a usable backup; [isTooRecent] when a newer app version made it. */
class InvalidBackupException(val isTooRecent: Boolean, cause: Throwable? = null) :
    Exception("Invalid backup", cause)
