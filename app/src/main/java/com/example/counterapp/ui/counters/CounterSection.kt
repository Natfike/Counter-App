package com.example.counterapp.ui.counters

import com.example.counterapp.data.CounterSound
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity
import com.example.counterapp.data.saturatedAdd

/** Everything shown in one tab. */
data class PageContent(val page: PageEntity, val sections: List<CounterSection>) {
    val groups: List<GroupEntity> get() = sections.mapNotNull { it.group }
    val counters: List<CounterEntity> get() = sections.flatMap { it.counters }
    val total: Long get() = counters.total()

    /** The sound chosen for the counter itself, else for its group, else for the page. */
    fun soundOf(counter: CounterEntity): CounterSound =
        counter.sound ?: groups.find { it.id == counter.groupId }?.sound ?: page.sound
}

/** Counters shown together. [group] is null for the ungrouped ones. */
data class CounterSection(val group: GroupEntity?, val counters: List<CounterEntity>) {
    val total: Long = counters.total()
}

private fun List<CounterEntity>.total(): Long =
    fold(0L) { sum, counter -> saturatedAdd(sum, counter.value) }

fun buildPages(
    pages: List<PageEntity>,
    groups: List<GroupEntity>,
    counters: List<CounterEntity>,
): List<PageContent> {
    val groupsByPage = groups.groupBy { it.pageId }
    val countersByPage = counters.groupBy { it.pageId }
    return pages.map { page ->
        PageContent(
            page,
            buildSections(groupsByPage[page.id].orEmpty(), countersByPage[page.id].orEmpty()),
        )
    }
}

/** One section per group, even an empty one, then the ungrouped counters if there are any. */
fun buildSections(
    groups: List<GroupEntity>,
    counters: List<CounterEntity>,
): List<CounterSection> {
    // Both lists load separately: a counter whose group is not there must stay visible.
    val groupIds = groups.map { it.id }.toSet()
    val byGroup = counters.groupBy { counter -> counter.groupId?.takeIf { it in groupIds } }
    val sections = groups.map { CounterSection(it, byGroup[it.id].orEmpty()) }
    val ungrouped = byGroup[null] ?: return sections
    return sections + CounterSection(null, ungrouped)
}
