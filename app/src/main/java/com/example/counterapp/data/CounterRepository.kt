package com.example.counterapp.data

import androidx.room.withTransaction
import com.example.counterapp.data.backup.Backup
import com.example.counterapp.data.local.CounterDatabase
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import kotlinx.coroutines.flow.Flow

enum class MoveDirection(val offset: Int) { UP(-1), DOWN(1) }

/** Single entry point to the counters and groups stored on the device. */
class CounterRepository(private val database: CounterDatabase) {
    private val counterDao = database.counterDao()
    private val groupDao = database.groupDao()

    val counters: Flow<List<CounterEntity>> = counterDao.observeAll()
    val groups: Flow<List<GroupEntity>> = groupDao.observeAll()

    suspend fun addCounter(name: String, color: Int, step: Long = 1, groupId: Long? = null): Long {
        val validName = validName(name)
        requireValidStep(step)
        return database.withTransaction {
            counterDao.insert(
                CounterEntity(
                    name = validName,
                    color = color,
                    step = step,
                    groupId = groupId,
                    position = counterDao.nextPosition(groupId),
                ),
            )
        }
    }

    /** Edits a counter without touching its value. Changing group puts it last in the new one. */
    suspend fun updateCounter(id: Long, name: String, color: Int, step: Long, groupId: Long?) {
        val validName = validName(name)
        requireValidStep(step)
        database.withTransaction {
            val counter = counterDao.find(id) ?: return@withTransaction
            val position =
                if (counter.groupId == groupId) counter.position else counterDao.nextPosition(groupId)
            counterDao.update(
                counter.copy(
                    name = validName,
                    color = color,
                    step = step,
                    groupId = groupId,
                    position = position,
                ),
            )
        }
    }

    suspend fun deleteCounter(id: Long) = counterDao.delete(id)

    suspend fun increment(id: Long) = changeValue(id) { saturatedAdd(it.value, it.step) }

    suspend fun decrement(id: Long) = changeValue(id) { saturatedAdd(it.value, -it.step) }

    suspend fun reset(id: Long) = counterDao.setValue(id, 0)

    /** Swaps a counter with its neighbor in the same group; does nothing at either end. */
    suspend fun moveCounter(id: Long, direction: MoveDirection) = database.withTransaction {
        val counter = counterDao.find(id) ?: return@withTransaction
        val siblings = counterDao.findByGroup(counter.groupId)
        val moved = siblings.moved(siblings.indexOfFirst { it.id == id }, direction)
        counterDao.updateAll(moved.mapIndexed { index, item -> item.copy(position = index) })
    }

    suspend fun addGroup(name: String): Long {
        val validName = validName(name)
        return database.withTransaction {
            groupDao.insert(GroupEntity(name = validName, position = groupDao.nextPosition()))
        }
    }

    suspend fun renameGroup(id: Long, name: String) = groupDao.rename(id, validName(name))

    suspend fun setGroupCollapsed(id: Long, collapsed: Boolean) =
        groupDao.setCollapsed(id, collapsed)

    /** Deletes a group but keeps its counters, appended in order to the ungrouped ones. */
    suspend fun deleteGroup(id: Long) = database.withTransaction {
        val first = counterDao.nextPosition(null)
        val released = counterDao.findByGroup(id)
            .mapIndexed { index, item -> item.copy(groupId = null, position = first + index) }
        counterDao.updateAll(released)
        groupDao.delete(id)
    }

    suspend fun moveGroup(id: Long, direction: MoveDirection) = database.withTransaction {
        val groups = groupDao.findAll()
        val moved = groups.moved(groups.indexOfFirst { it.id == id }, direction)
        groupDao.updateAll(moved.mapIndexed { index, item -> item.copy(position = index) })
    }

    suspend fun exportBackup(): Backup = database.withTransaction {
        Backup.of(groupDao.findAll(), counterDao.findAll())
    }

    /** Replaces everything with [backup]; if anything fails, the current data is kept. */
    suspend fun importBackup(backup: Backup) = database.withTransaction {
        counterDao.deleteAll()
        groupDao.deleteAll()
        val newGroupIds = backup.groups.mapIndexed { index, group ->
            group.id to groupDao.insert(
                GroupEntity(name = group.name, position = index, collapsed = group.collapsed),
            )
        }.toMap()
        backup.counters.forEachIndexed { index, counter ->
            counterDao.insert(
                CounterEntity(
                    name = counter.name,
                    color = counter.color,
                    value = counter.value,
                    step = counter.step,
                    position = index,
                    groupId = counter.groupId?.let(newGroupIds::getValue),
                ),
            )
        }
    }

    // Read and write in one transaction so that quick successive taps are all counted.
    private suspend fun changeValue(id: Long, newValue: (CounterEntity) -> Long) =
        database.withTransaction {
            val counter = counterDao.find(id) ?: return@withTransaction
            counterDao.setValue(id, newValue(counter))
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
