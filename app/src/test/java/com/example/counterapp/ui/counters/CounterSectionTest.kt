package com.example.counterapp.ui.counters

import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class CounterSectionTest {
    private val sport = GroupEntity(id = 1, name = "Sport", position = 0, pageId = 1)

    private fun counter(id: Long, value: Long = 0, groupId: Long? = null) =
        CounterEntity(id = id, name = "C$id", color = 0, value = value, position = 0, pageId = 1, groupId = groupId)

    @Test
    fun empty_groups_are_kept_and_ungrouped_counters_come_last() {
        val alone = counter(1)
        assertEquals(
            listOf(CounterSection(sport, emptyList()), CounterSection(null, listOf(alone))),
            buildSections(listOf(sport), listOf(alone)),
        )
    }

    @Test
    fun no_ungrouped_section_when_every_counter_has_a_group() {
        val grouped = counter(1, groupId = sport.id)
        assertEquals(
            listOf(CounterSection(sport, listOf(grouped))),
            buildSections(listOf(sport), listOf(grouped)),
        )
    }

    @Test
    fun counter_of_an_unknown_group_stays_visible() {
        val orphan = counter(1, groupId = 99)
        assertEquals(listOf(CounterSection(null, listOf(orphan))), buildSections(emptyList(), listOf(orphan)))
    }

    @Test
    fun total_adds_negative_values_and_never_overflows() {
        assertEquals(-3, CounterSection(sport, listOf(counter(1, 2), counter(2, -5))).total)
        assertEquals(
            Long.MAX_VALUE,
            CounterSection(sport, listOf(counter(1, Long.MAX_VALUE), counter(2, 1))).total,
        )
    }

    @Test
    fun each_page_has_only_its_own_content() {
        val kh = PageEntity(id = 1, name = "KH", position = 0)
        val empty = PageEntity(id = 2, name = "Vide", position = 1)
        val grouped = counter(1, groupId = sport.id)
        assertEquals(
            listOf(
                PageContent(kh, listOf(CounterSection(sport, listOf(grouped)))),
                PageContent(empty, emptyList()),
            ),
            buildPages(listOf(kh, empty), listOf(sport), listOf(grouped)),
        )
    }
}
