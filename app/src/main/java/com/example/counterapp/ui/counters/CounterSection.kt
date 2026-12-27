package com.example.counterapp.ui.counters

import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.saturatedAdd

/** Counters shown together. [group] is null for the ungrouped ones. */
data class CounterSection(val group: GroupEntity?, val counters: List<CounterEntity>) {
    val total: Long = counters.fold(0L) { sum, counter -> saturatedAdd(sum, counter.value) }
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
