package com.example.counterapp.data.backup

import kotlinx.serialization.Serializable

private const val FIRST_PAGE_ID = 1L

/** Layout of backup files made before pages existed. */
@Serializable
internal data class BackupV1(val groups: List<GroupV1>, val counters: List<CounterV1>) {
    fun withPage(name: String) = Backup(
        version = Backup.CURRENT_VERSION,
        pages = listOf(BackupPage(FIRST_PAGE_ID, name)),
        groups = groups.map { BackupGroup(it.id, it.name, it.collapsed, FIRST_PAGE_ID) },
        counters = counters.map {
            BackupCounter(it.name, it.color, it.value, it.step, FIRST_PAGE_ID, it.groupId)
        },
    )
}

@Serializable
internal data class GroupV1(val id: Long, val name: String, val collapsed: Boolean)

@Serializable
internal data class CounterV1(
    val name: String,
    val color: Int,
    val value: Long,
    val step: Long,
    val groupId: Long?,
)
