package com.example.counterapp.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.backup.Backup
import com.example.counterapp.data.backup.BackupCounter
import com.example.counterapp.data.backup.BackupPage
import com.example.counterapp.data.local.CounterEntity
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CounterRepositoryTest {
    private val database = inMemoryDatabase()
    private val repository = CounterRepository(database)

    @After
    fun tearDown() = database.close()

    private suspend fun counter(id: Long): CounterEntity =
        repository.counters.first().single { it.id == id }

    private suspend fun namesIn(groupId: Long?): List<String> =
        repository.counters.first().filter { it.groupId == groupId }.map { it.name }

    private suspend fun groupNames(): List<String> = repository.groups.first().map { it.name }

    @Test
    fun new_counter_starts_at_zero_with_a_trimmed_name() = runBlocking {
        val id = repository.addCounter(PAGE, "  Cafés ", color = 7)
        assertEquals(CounterEntity(id, "Cafés", 7, value = 0, step = 1, position = 0, pageId = PAGE), counter(id))
    }

    @Test
    fun blank_names_and_invalid_steps_are_rejected() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addCounter(PAGE, "  ", 0) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addCounter(PAGE, "A", 0, step = 0) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addGroup(PAGE, "") }
        }
        runBlocking {
            assertTrue(repository.counters.first().isEmpty())
            assertTrue(repository.groups.first().isEmpty())
        }
    }

    @Test
    fun counting_uses_the_step_and_can_go_below_zero() = runBlocking {
        val id = repository.addCounter(PAGE, "A", 0, step = 5)
        repository.increment(id)
        assertEquals(5, counter(id).value)
        repeat(3) { repository.decrement(id) }
        assertEquals(-10, counter(id).value)
    }

    @Test
    fun simultaneous_taps_are_all_counted() = runBlocking {
        val id = repository.addCounter(PAGE, "A", 0)
        List(50) { async { repository.increment(id) } }.awaitAll()
        assertEquals(50, counter(id).value)
    }

    @Test
    fun value_stops_at_the_limits_of_long() = runBlocking {
        val id = repository.addCounter(PAGE, "A", 0, step = Long.MAX_VALUE)
        repeat(2) { repository.increment(id) }
        assertEquals(Long.MAX_VALUE, counter(id).value)
        repeat(3) { repository.decrement(id) }
        assertEquals(Long.MIN_VALUE, counter(id).value)
    }

    @Test
    fun reset_only_affects_one_counter() = runBlocking {
        val a = repository.addCounter(PAGE, "A", 0)
        val b = repository.addCounter(PAGE, "B", 0)
        repository.increment(a)
        repository.increment(b)
        repository.reset(a)
        assertEquals(0, counter(a).value)
        assertEquals(1, counter(b).value)
    }

    @Test
    fun editing_keeps_the_value_and_moves_to_the_end_of_the_new_group() = runBlocking {
        val group = repository.addGroup(PAGE, "G")
        repository.addCounter(PAGE, "Existing", 0, groupId = group)
        val id = repository.addCounter(PAGE, "A", 0)
        repository.increment(id)

        repository.updateCounter(id, "B", color = 9, step = 3, pageId = PAGE, groupId = group, sound = null)

        assertEquals(CounterEntity(id, "B", 9, value = 1, step = 3, position = 1, pageId = PAGE, groupId = group), counter(id))
        assertEquals(listOf("Existing", "B"), namesIn(group))
    }

    @Test
    fun deleting_removes_only_that_counter() = runBlocking {
        val a = repository.addCounter(PAGE, "A", 0)
        repository.addCounter(PAGE, "B", 0)
        repository.deleteCounter(a)
        assertEquals(listOf("B"), namesIn(null))
    }

    @Test
    fun counters_move_within_their_group_and_stop_at_the_ends() = runBlocking {
        val group = repository.addGroup(PAGE, "G")
        val a = repository.addCounter(PAGE, "A", 0)
        repository.addCounter(PAGE, "Other", 0, groupId = group)
        repository.addCounter(PAGE, "B", 0)
        val c = repository.addCounter(PAGE, "C", 0)

        repository.moveCounter(c, MoveDirection.UP)
        assertEquals(listOf("A", "C", "B"), namesIn(null))
        repository.moveCounter(a, MoveDirection.UP)
        assertEquals(listOf("A", "C", "B"), namesIn(null))
        repository.moveCounter(a, MoveDirection.DOWN)
        assertEquals(listOf("C", "A", "B"), namesIn(null))
        assertEquals(listOf("Other"), namesIn(group))
    }

    @Test
    fun groups_can_be_renamed_collapsed_and_moved() = runBlocking {
        val a = repository.addGroup(PAGE, "A")
        val b = repository.addGroup(PAGE, "B")
        repository.updateGroup(a, " Z ", PAGE, null)
        repository.setGroupCollapsed(a, true)
        repository.moveGroup(b, MoveDirection.UP)
        repository.moveGroup(b, MoveDirection.UP)
        assertEquals(listOf("B", "Z"), groupNames())
        assertTrue(repository.groups.first().single { it.id == a }.collapsed)
    }

    @Test
    fun deleting_a_group_keeps_its_counters_in_order_after_ungrouped_ones() = runBlocking {
        val group = repository.addGroup(PAGE, "G")
        repository.addCounter(PAGE, "G1", 0, groupId = group)
        repository.addCounter(PAGE, "G2", 0, groupId = group)
        repository.addCounter(PAGE, "A", 0)
        repository.addCounter(PAGE, "B", 0)

        repository.deleteGroup(group)

        assertEquals(emptyList<String>(), groupNames())
        assertEquals(listOf("A", "B", "G1", "G2"), namesIn(null))
    }

    @Test
    fun importing_an_export_restores_everything_and_drops_the_rest() = runBlocking {
        val sport = repository.addGroup(PAGE, "Sport")
        val home = repository.addGroup(PAGE, "Maison")
        repository.moveGroup(home, MoveDirection.UP)
        repository.setGroupCollapsed(sport, true)
        repository.decrement(repository.addCounter(PAGE, "Pompes", 7, step = 5, groupId = sport))
        val second = repository.addCounter(PAGE, "Abdos", 8, groupId = sport)
        repository.moveCounter(second, MoveDirection.UP)
        repository.addCounter(PAGE, "Seul", 9)
        val exported = repository.exportBackup()

        repository.deleteGroup(sport)
        repository.addCounter(PAGE, "À perdre", 0)
        repository.importBackup(exported)

        assertEquals(listOf("Maison", "Sport"), groupNames())
        val restored = repository.groups.first().last()
        assertTrue(restored.collapsed)
        assertEquals(listOf("Abdos", "Pompes"), namesIn(restored.id))
        assertEquals(listOf("Seul"), namesIn(null))
        val pompes = repository.counters.first().single { it.name == "Pompes" }
        assertEquals(listOf(-5L, 5L, 7L), listOf(pompes.value, pompes.step, pompes.color.toLong()))
    }

    @Test
    fun failed_import_changes_nothing() = runBlocking {
        repository.addCounter(PAGE, "A", 0, groupId = repository.addGroup(PAGE, "G"))
        val before = repository.exportBackup()
        val pages = listOf(BackupPage(1, "P"))
        val broken = Backup(4, pages, emptyList(), listOf(BackupCounter("B", 0, 0, 1, 1, groupId = 99)))

        assertThrows(NoSuchElementException::class.java) {
            runBlocking { repository.importBackup(broken) }
        }
        assertEquals(before, repository.exportBackup())
    }
}
