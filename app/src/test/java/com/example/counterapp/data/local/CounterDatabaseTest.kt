package com.example.counterapp.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.CounterSound
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class CounterDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var opened: CounterDatabase? = null

    private fun open() = CounterDatabase.create(context).also { opened = it }

    @After
    fun tearDown() {
        opened?.close()
        context.deleteDatabase(CounterDatabase.FILE_NAME)
    }

    @Test
    fun data_survives_closing_and_reopening_the_app() = runBlocking {
        val first = open()
        val pageId = first.pageDao().insert(PageEntity(name = "KH", position = 1))
        val group = GroupEntity(name = "Sport", position = 0, collapsed = true, pageId = pageId)
        val groupId = first.groupDao().insert(group)
        val counter = CounterEntity(
            name = "Pompes", color = 0xFF112233.toInt(), value = -42, step = 5, position = 0,
            pageId = pageId, groupId = groupId,
        )
        val id = first.counterDao().insert(counter)
        first.close()

        val second = open()
        assertEquals(listOf("Principal", "KH"), second.pageDao().findAll().map { it.name })
        assertEquals(listOf(group.copy(id = groupId)), second.groupDao().findAll())
        assertEquals(listOf(counter.copy(id = id)), second.counterDao().observeAll().first())
    }

    @Test
    fun foreign_key_clears_the_group_of_its_counters() = runBlocking {
        val database = open()
        val groupId = database.groupDao()
            .insert(GroupEntity(name = "Sport", position = 0, pageId = 1))
        val id = database.counterDao().insert(
            CounterEntity(name = "Pompes", color = 0, position = 0, pageId = 1, groupId = groupId),
        )
        database.groupDao().delete(groupId)
        assertNull(database.counterDao().find(id)!!.groupId)
    }

    @Test
    fun updating_from_version_1_keeps_everything_in_a_first_page() = runBlocking {
        createOldVersion(1) { db ->
            db.execSQL("INSERT INTO groups VALUES (5, 'Sport', 0, 1)")
            db.execSQL("INSERT INTO counters VALUES (7, 'Pompes', -9, -42, 5, 0, 5)")
            db.execSQL("INSERT INTO counters VALUES (8, 'Cafés', -9, 3, 1, 0, NULL)")
        }

        // Room also checks here that the updated tables have exactly the expected structure.
        val database = open()

        assertEquals(listOf(PageEntity(1, "Principal", 0)), database.pageDao().findAll())
        assertEquals(
            listOf(GroupEntity(5, "Sport", 0, collapsed = true, pageId = 1)),
            database.groupDao().findAll(),
        )
        assertEquals(
            listOf(
                CounterEntity(7, "Pompes", -9, -42, 5, 0, pageId = 1, groupId = 5),
                CounterEntity(8, "Cafés", -9, 3, 1, 0, pageId = 1, groupId = null),
            ),
            database.counterDao().findAll(),
        )
        // Deleting a page must also work on tables that were updated rather than created.
        database.pageDao().delete(1)
        assertTrue(database.groupDao().findAll().isEmpty())
        assertTrue(database.counterDao().findAll().isEmpty())
    }

    @Test
    fun updating_from_version_2_keeps_everything_and_stays_silent() = runBlocking {
        createOldVersion(2) { db ->
            db.execSQL("INSERT INTO pages (id, name, position) VALUES (1, 'KH', 0)")
            db.execSQL(
                "INSERT INTO groups (id, name, position, collapsed, pageId) VALUES (5, 'Sport', 0, 1, 1)",
            )
            db.execSQL(
                "INSERT INTO counters (id, name, color, value, step, position, pageId, groupId) " +
                    "VALUES (7, 'Pompes', -9, -42, 5, 0, 1, 5)",
            )
        }

        val database = open()

        assertEquals(listOf(PageEntity(1, "KH", 0, CounterSound.NONE)), database.pageDao().findAll())
        assertEquals(
            listOf(GroupEntity(5, "Sport", 0, collapsed = true, pageId = 1, sound = null)),
            database.groupDao().findAll(),
        )
        assertEquals(
            listOf(CounterEntity(7, "Pompes", -9, -42, 5, 0, pageId = 1, groupId = 5, sound = null)),
            database.counterDao().findAll(),
        )
    }

    @Test
    fun updating_from_version_3_keeps_everything_and_starts_an_empty_history() = runBlocking {
        createOldVersion(3) { db ->
            db.execSQL("INSERT INTO pages (id, name, position, sound) VALUES (1, 'KH', 0, 'BELL')")
            db.execSQL("INSERT INTO sounds (id, name, data) VALUES (2, 'Chat', x'0102')")
            db.execSQL(
                "INSERT INTO counters (id, name, color, value, step, position, pageId, sound) " +
                    "VALUES (7, 'Pompes', -9, -42, 5, 0, 1, 'CUSTOM:2')",
            )
        }

        val database = open()

        assertEquals(listOf(PageEntity(1, "KH", 0, CounterSound.BELL)), database.pageDao().findAll())
        assertEquals(
            listOf(CounterEntity(7, "Pompes", -9, -42, 5, 0, pageId = 1, sound = CounterSound.custom(2))),
            database.counterDao().findAll(),
        )
        assertEquals(listOf(SoundInfo(2, "Chat")), database.soundDao().findAll())
        assertTrue(database.changeDao().findAll().isEmpty())
        // The history must follow its counter on updated tables too.
        database.changeDao().insert(ChangeEntity(counterId = 7, time = 1, oldValue = 0, newValue = 1))
        database.counterDao().delete(7)
        assertTrue(database.changeDao().findAll().isEmpty())
    }

    /** Builds an old database from the schema file that was published with it. */
    private fun createOldVersion(version: Int, fill: (SQLiteDatabase) -> Unit) {
        val schema = JSONObject(
            File("schemas/com.example.counterapp.data.local.CounterDatabase/$version.json").readText(),
        ).getJSONObject("database")
        val file = context.getDatabasePath(CounterDatabase.FILE_NAME)
        file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    val sql = indices.getJSONObject(j).getString("createSql")
                    db.execSQL(sql.replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.version = version
            fill(db)
        }
    }
}
