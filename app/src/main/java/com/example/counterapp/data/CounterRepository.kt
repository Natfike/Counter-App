package com.example.counterapp.data

import androidx.room.withTransaction
import com.example.counterapp.data.backup.Backup
import com.example.counterapp.data.backup.BackupSound
import com.example.counterapp.data.backup.decodeHistory
import com.example.counterapp.data.local.ChangeEntity
import com.example.counterapp.data.local.CounterDatabase
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity
import com.example.counterapp.data.local.SoundEntity
import com.example.counterapp.data.local.SoundInfo
import kotlinx.coroutines.flow.Flow

/** Toward the start of the list ([UP], or left for pages) or toward its end. */
enum class MoveDirection(val offset: Int) { UP(-1), DOWN(1) }

/** Single entry point to the pages, groups and counters stored on the device. */
class CounterRepository(
    private val database: CounterDatabase,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val pageDao = database.pageDao()
    private val groupDao = database.groupDao()
    private val counterDao = database.counterDao()
    private val soundDao = database.soundDao()
    private val changeDao = database.changeDao()

    val pages: Flow<List<PageEntity>> = pageDao.observeAll()
    val groups: Flow<List<GroupEntity>> = groupDao.observeAll()
    val counters: Flow<List<CounterEntity>> = counterDao.observeAll()

    /** The sounds added by the user. */
    val sounds: Flow<List<SoundInfo>> = soundDao.observeAll()

    suspend fun addPage(name: String): Long {
        val validName = validName(name)
        return database.withTransaction {
            pageDao.insert(PageEntity(name = validName, position = pageDao.nextPosition()))
        }
    }

    suspend fun renamePage(id: Long, name: String) = pageDao.rename(id, validName(name))

    suspend fun setPageSound(id: Long, sound: CounterSound) = pageDao.setSound(id, sound)

    /** Deletes a page with all its groups and counters, unless it is the last page. */
    suspend fun deletePage(id: Long) = database.withTransaction {
        if (pageDao.findAll().size > 1) pageDao.delete(id)
    }

    suspend fun movePage(id: Long, direction: MoveDirection) = database.withTransaction {
        val pages = pageDao.findAll()
        val moved = pages.moved(pages.indexOfFirst { it.id == id }, direction)
        pageDao.updateAll(moved.mapIndexed { index, item -> item.copy(position = index) })
    }

    suspend fun addCounter(
        pageId: Long,
        name: String,
        color: Int,
        step: Long = 1,
        groupId: Long? = null,
        sound: CounterSound? = null,
    ): Long {
        val validName = validName(name)
        requireValidStep(step)
        return database.withTransaction {
            requireSamePage(groupId, pageId)
            counterDao.insert(
                CounterEntity(
                    name = validName,
                    color = color,
                    step = step,
                    pageId = pageId,
                    groupId = groupId,
                    position = counterDao.nextPosition(pageId, groupId),
                    sound = sound,
                ),
            )
        }
    }

    /** Edits a counter without touching its value. Changing place puts it last in the new one. */
    suspend fun updateCounter(
        id: Long,
        name: String,
        color: Int,
        step: Long,
        pageId: Long,
        groupId: Long?,
        sound: CounterSound?,
    ) {
        val validName = validName(name)
        requireValidStep(step)
        database.withTransaction {
            val counter = counterDao.find(id) ?: return@withTransaction
            requireSamePage(groupId, pageId)
            val staysInPlace = counter.pageId == pageId && counter.groupId == groupId
            counterDao.update(
                counter.copy(
                    name = validName,
                    color = color,
                    step = step,
                    pageId = pageId,
                    groupId = groupId,
                    position = if (staysInPlace) {
                        counter.position
                    } else {
                        counterDao.nextPosition(pageId, groupId)
                    },
                    sound = sound,
                ),
            )
        }
    }

    suspend fun deleteCounter(id: Long) = counterDao.delete(id)

    suspend fun increment(id: Long) = changeValue(id) { saturatedAdd(it.value, it.step) }

    suspend fun decrement(id: Long) = changeValue(id) { saturatedAdd(it.value, -it.step) }

    suspend fun reset(id: Long) = changeValue(id, isReset = true) { 0 }

    /** Changes of the value of a counter, latest first. */
    fun history(counterId: Long): Flow<List<ChangeEntity>> = changeDao.observe(counterId)

    /** Gives a counter its previous value back and forgets its last change, if there is one. */
    suspend fun undoLastChange(counterId: Long) = database.withTransaction {
        val last = changeDao.findLast(counterId) ?: return@withTransaction
        counterDao.setValue(counterId, last.oldValue)
        changeDao.delete(last.id)
    }

    /** Swaps a counter with its neighbor in the same group; does nothing at either end. */
    suspend fun moveCounter(id: Long, direction: MoveDirection) = database.withTransaction {
        val counter = counterDao.find(id) ?: return@withTransaction
        val siblings = counterDao.findSiblings(counter.pageId, counter.groupId)
        val moved = siblings.moved(siblings.indexOfFirst { it.id == id }, direction)
        counterDao.updateAll(moved.mapIndexed { index, item -> item.copy(position = index) })
    }

    suspend fun addGroup(pageId: Long, name: String): Long {
        val validName = validName(name)
        return database.withTransaction {
            groupDao.insert(
                GroupEntity(
                    name = validName,
                    pageId = pageId,
                    position = groupDao.nextPosition(pageId),
                ),
            )
        }
    }

    /** Edits a group. Changing page takes its counters along and puts it last in the new page. */
    suspend fun updateGroup(id: Long, name: String, pageId: Long, sound: CounterSound?) {
        val validName = validName(name)
        database.withTransaction {
            val group = groupDao.find(id) ?: return@withTransaction
            if (group.pageId == pageId) {
                groupDao.update(group.copy(name = validName, sound = sound))
            } else {
                groupDao.update(
                    group.copy(
                        name = validName,
                        pageId = pageId,
                        position = groupDao.nextPosition(pageId),
                        sound = sound,
                    ),
                )
                counterDao.moveGroupToPage(groupId = id, pageId = pageId)
            }
        }
    }

    suspend fun setGroupCollapsed(id: Long, collapsed: Boolean) =
        groupDao.setCollapsed(id, collapsed)

    /** Deletes a group but keeps its counters, after the ungrouped ones of the same page. */
    suspend fun deleteGroup(id: Long) = database.withTransaction {
        val group = groupDao.find(id) ?: return@withTransaction
        val first = counterDao.nextPosition(group.pageId, null)
        val released = counterDao.findSiblings(group.pageId, id)
            .mapIndexed { index, item -> item.copy(groupId = null, position = first + index) }
        counterDao.updateAll(released)
        groupDao.delete(id)
    }

    /** Swaps a group with its neighbor in the same page; does nothing at either end. */
    suspend fun moveGroup(id: Long, direction: MoveDirection) = database.withTransaction {
        val group = groupDao.find(id) ?: return@withTransaction
        val siblings = groupDao.findByPage(group.pageId)
        val moved = siblings.moved(siblings.indexOfFirst { it.id == id }, direction)
        groupDao.updateAll(moved.mapIndexed { index, item -> item.copy(position = index) })
    }

    /** @throws InvalidSoundException if the sounds would take too much space. */
    suspend fun addSound(file: SoundFile): Long {
        val validName = validName(file.name)
        return database.withTransaction {
            if (soundDao.totalSize() + file.data.size > SoundFiles.MAX_TOTAL_SIZE) {
                throw InvalidSoundException(SoundProblem.NO_SPACE_LEFT)
            }
            soundDao.insert(SoundEntity(name = validName, data = file.data))
        }
    }

    suspend fun soundData(id: Long): ByteArray? = soundDao.findData(id)

    suspend fun renameSound(id: Long, name: String) = soundDao.rename(id, validName(name))

    /** Pages using the sound become silent; groups and counters go back to the inherited one. */
    suspend fun deleteSound(id: Long) = database.withTransaction {
        val sound = CounterSound.custom(id)
        soundDao.silencePagesUsing(sound)
        soundDao.clearFromGroups(sound)
        soundDao.clearFromCounters(sound)
        soundDao.delete(id)
    }

    suspend fun exportBackup(): Backup = database.withTransaction {
        val sounds = soundDao.findAll().mapNotNull { sound ->
            soundDao.findData(sound.id)?.let { BackupSound.of(sound, it) }
        }
        Backup.of(
            pageDao.findAll(), groupDao.findAll(), counterDao.findAll(), sounds, changeDao.findAll(),
        )
    }

    /** Replaces everything with [backup]; if anything fails, the current data is kept. */
    suspend fun importBackup(backup: Backup) = database.withTransaction {
        pageDao.deleteAll()
        soundDao.deleteAll()
        val newSounds = backup.sounds.associate { sound ->
            val newId = soundDao.insert(SoundEntity(name = sound.name, data = sound.decode()))
            CounterSound.custom(sound.id) to CounterSound.custom(newId)
        }
        // Built-in sounds stay the same.
        fun restored(sound: CounterSound) = newSounds[sound] ?: sound
        val newPageIds = backup.pages.mapIndexed { index, page ->
            page.id to pageDao.insert(
                PageEntity(name = page.name, position = index, sound = restored(page.sound)),
            )
        }.toMap()
        val newGroupIds = backup.groups.mapIndexed { index, group ->
            group.id to groupDao.insert(
                GroupEntity(
                    name = group.name,
                    position = index,
                    collapsed = group.collapsed,
                    pageId = newPageIds.getValue(group.pageId),
                    sound = group.sound?.let(::restored),
                ),
            )
        }.toMap()
        backup.counters.forEachIndexed { index, counter ->
            val newId = counterDao.insert(
                CounterEntity(
                    name = counter.name,
                    color = counter.color,
                    value = counter.value,
                    step = counter.step,
                    position = index,
                    pageId = newPageIds.getValue(counter.pageId),
                    groupId = counter.groupId?.let(newGroupIds::getValue),
                    sound = counter.sound?.let(::restored),
                ),
            )
            changeDao.insertAll(decodeHistory(counter.history, newId))
        }
    }

    // Read and write in one transaction so that quick successive taps are all counted.
    private suspend fun changeValue(
        id: Long,
        isReset: Boolean = false,
        newValue: (CounterEntity) -> Long,
    ) = database.withTransaction {
        val counter = counterDao.find(id) ?: return@withTransaction
        val value = newValue(counter)
        if (value == counter.value) return@withTransaction
        counterDao.setValue(id, value)
        changeDao.insert(
            ChangeEntity(
                counterId = id,
                time = now(),
                oldValue = counter.value,
                newValue = value,
                isReset = isReset,
            ),
        )
    }

    private suspend fun requireSamePage(groupId: Long?, pageId: Long) =
        require(groupId == null || groupDao.find(groupId)?.pageId == pageId) {
            "The group must be in the same page"
        }

    private fun validName(name: String): String =
        name.trim().also { require(it.isNotEmpty()) { "Name must not be blank" } }

    private fun requireValidStep(step: Long) = require(step > 0) { "Step must be positive" }
}

private fun <T> List<T>.moved(from: Int, direction: MoveDirection): List<T> {
    val to = from + direction.offset
    if (from !in indices || to !in indices) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

/** Adds without overflowing: the result stops at the limits of [Long]. */
internal fun saturatedAdd(a: Long, b: Long): Long {
    val sum = a + b
    val overflowed = (a xor sum) and (b xor sum) < 0
    return if (!overflowed) sum else if (a > 0) Long.MAX_VALUE else Long.MIN_VALUE
}
