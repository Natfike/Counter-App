package com.example.counterapp.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class BackupTest {
    private val group = BackupGroup(id = 3, name = "Santé \"été\"", collapsed = true)
    private val counter =
        BackupCounter("Pompes", color = -123, value = Long.MIN_VALUE, step = 5, groupId = 3)
    private val backup = Backup(version = 1, listOf(group), listOf(counter))

    private fun rejected(text: String): InvalidBackupException =
        assertThrows(InvalidBackupException::class.java) { Backup.parse(text) }

    @Test
    fun json_round_trip_keeps_everything() {
        assertEquals(backup, Backup.parse(backup.toJson()))
    }

    @Test
    fun published_format_can_still_be_read() {
        val text = """{"version":1,"groups":[{"id":3,"name":"G","collapsed":false}],
            "counters":[{"name":"A","color":-1,"value":7,"step":1,"groupId":3},
            {"name":"B","color":-1,"value":-2,"step":4,"groupId":null}]}"""
        assertEquals(
            Backup(
                version = 1,
                groups = listOf(BackupGroup(3, "G", false)),
                counters = listOf(
                    BackupCounter("A", -1, 7, 1, 3),
                    BackupCounter("B", -1, -2, 4, null),
                ),
            ),
            Backup.parse(text),
        )
    }

    @Test
    fun damaged_files_are_rejected() {
        listOf("", "hello", "[]", "{}", """{"version":1}""", backup.toJson().dropLast(5))
            .forEach { assertFalse(it, rejected(it).isTooRecent) }
    }

    @Test
    fun other_versions_are_rejected() {
        assertTrue(rejected("""{"version":2,"items":[]}""").isTooRecent)
        assertFalse(rejected(backup.copy(version = 0).toJson()).isTooRecent)
    }

    @Test
    fun inconsistent_content_is_rejected() {
        listOf(
            backup.copy(groups = emptyList()),
            backup.copy(groups = listOf(group, group)),
            backup.copy(groups = listOf(group.copy(name = " "))),
            backup.copy(counters = listOf(counter.copy(step = 0))),
            backup.copy(counters = listOf(counter.copy(name = ""))),
        ).forEach { rejected(it.toJson()) }
    }
}
