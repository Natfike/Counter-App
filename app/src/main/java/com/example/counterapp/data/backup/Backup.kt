package com.example.counterapp.data.backup

import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Content of a backup file. The order of both lists is the display order. */
@Serializable
data class Backup(
    val version: Int,
    val groups: List<BackupGroup>,
    val counters: List<BackupCounter>,
) {
    fun toJson(): String = json.encodeToString(this)

    companion object {
        const val CURRENT_VERSION = 1

        private val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

        fun of(groups: List<GroupEntity>, counters: List<CounterEntity>) = Backup(
            version = CURRENT_VERSION,
            groups = groups.map { BackupGroup(it.id, it.name, it.collapsed) },
            counters = counters.map { BackupCounter(it.name, it.color, it.value, it.step, it.groupId) },
        )

        /**
         * Reads and fully checks a backup, so that a returned value is always safe to import.
         * @throws InvalidBackupException if anything is wrong with the file.
         */
        fun parse(text: String): Backup {
            try {
                // The version comes first: another one may have a completely different layout.
                val version = json.decodeFromString<BackupVersion>(text).version
                if (version > CURRENT_VERSION) throw InvalidBackupException(isTooRecent = true)
                return json.decodeFromString<Backup>(text).also { it.validate() }
            } catch (e: IllegalArgumentException) {
                throw InvalidBackupException(isTooRecent = false, cause = e)
            }
        }
    }

    private fun validate() {
        require(version == CURRENT_VERSION) { "Unknown version" }
        val groupIds = groups.map { it.id }.toSet()
        require(groupIds.size == groups.size) { "Duplicate group" }
        require(groups.all { it.id > 0 && it.name.isNotBlank() }) { "Invalid group" }
        require(counters.all { it.name.isNotBlank() && it.step > 0 }) { "Invalid counter" }
        require(counters.all { it.groupId == null || it.groupId in groupIds }) { "Missing group" }
    }
}

@Serializable
private data class BackupVersion(val version: Int)

@Serializable
data class BackupGroup(val id: Long, val name: String, val collapsed: Boolean)

@Serializable
data class BackupCounter(
    val name: String,
    val color: Int,
    val value: Long,
    val step: Long,
    val groupId: Long?,
)

/** The file is not a usable backup; [isTooRecent] when a newer app version made it. */
class InvalidBackupException(val isTooRecent: Boolean, cause: Throwable? = null) :
    Exception("Invalid backup", cause)
