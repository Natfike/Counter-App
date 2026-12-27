package com.example.counterapp.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CounterDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var database = CounterDatabase.create(context)

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(CounterDatabase.FILE_NAME)
    }

    @Test
    fun data_survives_closing_and_reopening_the_app() = runBlocking {
        val groupId = database.groupDao()
            .insert(GroupEntity(name = "Sport", position = 0, collapsed = true))
        val counter = CounterEntity(
            name = "Pompes", color = 0xFF112233.toInt(), value = -42, step = 5, position = 0,
            groupId = groupId,
        )
        val id = database.counterDao().insert(counter)

        database.close()
        database = CounterDatabase.create(context)

        assertEquals(listOf(counter.copy(id = id)), database.counterDao().observeAll().first())
        assertEquals(
            listOf(GroupEntity(groupId, "Sport", position = 0, collapsed = true)),
            database.groupDao().findAll(),
        )
    }

    @Test
    fun foreign_key_clears_the_group_of_its_counters() = runBlocking {
        val groupId = database.groupDao().insert(GroupEntity(name = "Sport", position = 0))
        val id = database.counterDao()
            .insert(CounterEntity(name = "Pompes", color = 0, position = 0, groupId = groupId))

        database.groupDao().delete(groupId)

        assertNull(database.counterDao().find(id)!!.groupId)
    }
}
