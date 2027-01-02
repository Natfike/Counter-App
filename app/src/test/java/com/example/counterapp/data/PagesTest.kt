package com.example.counterapp.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PagesTest {
    private val database = inMemoryDatabase()
    private val repository = CounterRepository(database)

    @After
    fun tearDown() = database.close()

    private suspend fun pageNames() = repository.pages.first().map { it.name }

    private suspend fun countersOf(pageId: Long, groupId: Long? = null) =
        repository.counters.first()
            .filter { it.pageId == pageId && it.groupId == groupId }
            .map { it.name }

    private suspend fun groupsOf(pageId: Long) =
        repository.groups.first().filter { it.pageId == pageId }.map { it.name }

    @Test
    fun a_new_database_has_one_page() = runBlocking {
        assertEquals(listOf("Principal"), pageNames())
        assertEquals(PAGE, repository.pages.first().single().id)
    }

    @Test
    fun pages_can_be_added_renamed_and_moved() = runBlocking {
        val second = repository.addPage(" DeuxiemePage ")
        repository.renamePage(PAGE, "KH")
        repository.movePage(second, MoveDirection.UP)
        repository.movePage(second, MoveDirection.UP)
        assertEquals(listOf("DeuxiemePage", "KH"), pageNames())
    }

    @Test
    fun deleting_a_page_deletes_only_its_content() = runBlocking {
        val other = repository.addPage("Autre")
        repository.addCounter(PAGE, "Gardé", 0, groupId = repository.addGroup(PAGE, "G1"))
        repository.addCounter(other, "Perdu", 0, groupId = repository.addGroup(other, "G2"))
        repository.addCounter(other, "Perdu aussi", 0)

        repository.deletePage(other)

        assertEquals(listOf("Principal"), pageNames())
        assertEquals(listOf("G1"), repository.groups.first().map { it.name })
        assertEquals(listOf("Gardé"), repository.counters.first().map { it.name })
    }

    @Test
    fun the_last_page_cannot_be_deleted() = runBlocking {
        repository.addCounter(PAGE, "A", 0)
        repository.deletePage(PAGE)
        assertEquals(listOf("Principal"), pageNames())
        assertEquals(listOf("A"), countersOf(PAGE))
    }

    @Test
    fun moving_a_group_to_another_page_takes_its_counters_in_order() = runBlocking {
        val other = repository.addPage("Autre")
        repository.addGroup(other, "Déjà là")
        val group = repository.addGroup(PAGE, "Sport")
        repository.addCounter(PAGE, "A", 0, groupId = group)
        repository.addCounter(PAGE, "B", 0, groupId = group)
        repository.addCounter(PAGE, "Seul", 0)

        repository.updateGroup(group, "Santé", other, null)

        assertEquals(listOf("Déjà là", "Santé"), groupsOf(other))
        assertEquals(emptyList<String>(), groupsOf(PAGE))
        assertEquals(listOf("A", "B"), countersOf(other, group))
        assertEquals(listOf("Seul"), countersOf(PAGE))
    }

    @Test
    fun a_counter_can_change_page_but_not_join_a_group_of_another_page() = runBlocking {
        val other = repository.addPage("Autre")
        val group = repository.addGroup(PAGE, "G")
        val id = repository.addCounter(PAGE, "A", 0, groupId = group)
        repository.addCounter(other, "Premier", 0)

        repository.updateCounter(id, "A", 0, 1, pageId = other, groupId = null, sound = null)
        assertEquals(listOf("Premier", "A"), countersOf(other))

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.updateCounter(id, "A", 0, 1, pageId = other, groupId = group, sound = null) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.addCounter(other, "B", 0, groupId = group) }
        }
        assertEquals(listOf("Premier", "A"), countersOf(other))
    }

    @Test
    fun ordering_is_independent_in_each_page() = runBlocking {
        val other = repository.addPage("Autre")
        repository.addCounter(PAGE, "A", 0)
        repository.addCounter(other, "X", 0)
        val b = repository.addCounter(PAGE, "B", 0)
        val released = repository.addGroup(other, "G")
        repository.addCounter(other, "Y", 0, groupId = released)

        repository.moveCounter(b, MoveDirection.UP)
        repository.deleteGroup(released)

        assertEquals(listOf("B", "A"), countersOf(PAGE))
        assertEquals(listOf("X", "Y"), countersOf(other))
    }

    @Test
    fun backup_restores_pages() = runBlocking {
        val other = repository.addPage("Autre")
        repository.addCounter(other, "A", 0, groupId = repository.addGroup(other, "G"))
        val exported = repository.exportBackup()
        repository.deletePage(other)
        repository.importBackup(exported)

        assertEquals(listOf("Principal", "Autre"), pageNames())
        val restored = repository.pages.first().last().id
        assertEquals(listOf("G"), groupsOf(restored))
        assertEquals(listOf("A"), countersOf(restored, repository.groups.first().single().id))
    }
}
