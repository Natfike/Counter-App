package com.example.counterapp.data.backup

import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Content of a backup file. The order of each list is the display order. */
@Serializable
data class Backup(
    val version: Int,
    val pages: List<BackupPage>,
    val groups: List<BackupGroup>,
    val counters: List<BackupCounter>,
) {
    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        const val CURRENT_VERSION = 2

        private val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

        fun of(pages: List<PageEntity>, groups: List<GroupEntity>, counters: List<CounterEntity>) =
            Backup(
                version = CURRENT_VERSION,
                pages = pages.map { BackupPage(it.id, it.name) },
                groups = groups.map { BackupGroup(it.id, it.name, it.collapsed, it.pageId) },
                counters = counters.map {
                    BackupCounter(it.name, it.color, it.value, it.step, it.pageId, it.groupId)
                },
            )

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
    }
}

@Serializable
private data class BackupVersion(val version: Int)

@Serializable
data class BackupPage(val id: Long, val name: String)

@Serializable
data class BackupGroup(val id: Long, val name: String, val collapsed: Boolean, val pageId: Long)

@Serializable
data class BackupCounter(
    val name: String,
    val color: Int,
    val value: Long,
    val step: Long,
    val pageId: Long,
    val groupId: Long?,
)

/** The file is not a usable backup; [isTooRecent] when a newer app version made it. */
class InvalidBackupException(val isTooRecent: Boolean, cause: Throwable? = null) :
    Exception("Invalid backup", cause)
