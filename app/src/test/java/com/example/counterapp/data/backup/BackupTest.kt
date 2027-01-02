package com.example.counterapp.data.backup

import com.example.counterapp.data.CounterSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTest {
    private val pages = listOf(BackupPage(4, "KH", CounterSound.BELL), BackupPage(9, "Autre"))
    private val group = BackupGroup(id = 3, name = "Santé \"été\"", collapsed = true, pageId = 4, CounterSound.WOOD)
    private val counter = BackupCounter(
        "Pompes", color = -123, value = Long.MIN_VALUE, step = 5, pageId = 4, groupId = 3, CounterSound.NONE,
        history = "1000,0,5 2000,5,0,R",
    )
    private val sound = BackupSound(id = 2, name = "Chat", data = "AQID")
    private val backup = Backup(version = 4, pages, listOf(group), listOf(counter), listOf(sound))

    private fun parse(text: String) = Backup.parse(text, defaultPageName = "Principal")

    private fun rejected(text: String): InvalidBackupException =
        assertThrows(InvalidBackupException::class.java) { parse(text) }

    @Test
    fun json_round_trip_keeps_everything() {
        assertEquals(backup, parse(backup.toJson()))
    }

    @Test
    fun files_made_before_pages_go_to_one_page() {
        val text = """{"version":1,"groups":[{"id":3,"name":"G","collapsed":false}],
            "counters":[{"name":"A","color":-1,"value":7,"step":1,"groupId":3},
            {"name":"B","color":-1,"value":-2,"step":4,"groupId":null}]}"""
        assertEquals(
            Backup(
                version = 4,
                pages = listOf(BackupPage(1, "Principal")),
                groups = listOf(BackupGroup(3, "G", false, pageId = 1)),
                counters = listOf(
                    BackupCounter("A", -1, 7, 1, pageId = 1, groupId = 3),
                    BackupCounter("B", -1, -2, 4, pageId = 1, groupId = null),
                ),
            ),
            parse(text),
        )
    }

    @Test
    fun files_made_before_sounds_are_silent() {
        val text = """{"version":2,"pages":[{"id":4,"name":"KH"}],
            "groups":[{"id":3,"name":"G","collapsed":true,"pageId":4}],
            "counters":[{"name":"A","color":-1,"value":7,"step":1,"pageId":4,"groupId":3}]}"""
        assertEquals(
            Backup(
                version = 4,
                pages = listOf(BackupPage(4, "KH")),
                groups = listOf(BackupGroup(3, "G", true, pageId = 4)),
                counters = listOf(BackupCounter("A", -1, 7, 1, pageId = 4, groupId = 3)),
            ),
            parse(text),
        )
    }

    @Test
    fun files_made_before_history_can_still_be_read() {
        val text = """{"version":3,"pages":[{"id":4,"name":"KH","sound":"BELL"}],
            "groups":[{"id":3,"name":"G","collapsed":true,"pageId":4,"sound":"WOOD"}],
            "counters":[{"name":"A","color":-1,"value":7,"step":1,"pageId":4,"groupId":3,"sound":"NONE"}]}"""
        assertEquals(
            Backup(
                version = 4,
                pages = listOf(BackupPage(4, "KH", CounterSound.BELL)),
                groups = listOf(BackupGroup(3, "G", true, 4, CounterSound.WOOD)),
                counters = listOf(BackupCounter("A", -1, 7, 1, 4, 3, CounterSound.NONE)),
            ),
            parse(text),
        )
    }

    @Test
    fun current_format_can_still_be_read() {
        val text = """{"version":4,"pages":[{"id":4,"name":"KH"}],"groups":[],
            "counters":[{"name":"A","color":-1,"value":7,"step":1,"pageId":4,"groupId":null,
            "history":"1000,6,7"}]}"""
        assertEquals(
            Backup(
                version = 4,
                pages = listOf(BackupPage(4, "KH")),
                groups = emptyList(),
                counters = listOf(BackupCounter("A", -1, 7, 1, 4, null, history = "1000,6,7")),
            ),
            parse(text),
        )
    }

    @Test
    fun damaged_files_are_rejected() {
        listOf(
            "", "hello", "[]", "{}", """{"version":1}""", """{"version":2}""", """{"version":3}""", """{"version":4}""",
            backup.toJson().dropLast(5),
        ).forEach { assertFalse(it, rejected(it).isTooRecent) }
    }

    @Test
    fun other_versions_are_rejected() {
        assertTrue(rejected("""{"version":5,"items":[]}""").isTooRecent)
        assertFalse(rejected(backup.copy(version = 0).toJson()).isTooRecent)
    }

    @Test
    fun inconsistent_content_is_rejected() {
        listOf(
            backup.copy(pages = emptyList(), groups = emptyList(), counters = emptyList()),
            backup.copy(pages = pages + pages.first()),
            backup.copy(pages = listOf(BackupPage(4, " "))),
            backup.copy(groups = emptyList()),
            backup.copy(groups = listOf(group, group)),
            backup.copy(groups = listOf(group.copy(name = " "))),
            backup.copy(groups = listOf(group.copy(pageId = 99)), counters = emptyList()),
            backup.copy(counters = listOf(counter.copy(step = 0))),
            backup.copy(counters = listOf(counter.copy(name = ""))),
            backup.copy(counters = listOf(counter.copy(pageId = 99, groupId = null))),
            backup.copy(counters = listOf(counter.copy(pageId = 9))),
            backup.copy(counters = listOf(counter.copy(history = "1000,0"))),
            backup.copy(counters = listOf(counter.copy(history = "1000,0,x"))),
            backup.copy(counters = listOf(counter.copy(history = "1000,0,5,Z"))),
            backup.copy(sounds = listOf(sound, sound)),
            backup.copy(sounds = listOf(sound.copy(data = "!"))),
            backup.copy(pages = listOf(pages[0].copy(sound = CounterSound.custom(99)), pages[1])),
            backup.copy(groups = listOf(group.copy(sound = CounterSound("OTHER")))),
        ).forEach { rejected(it.toJson()) }
    }
}
