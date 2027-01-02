package com.example.counterapp.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.backup.Backup
import com.example.counterapp.data.local.ChangeEntity
import com.example.counterapp.ui.counters.Period
import com.example.counterapp.ui.counters.PeriodTotal
import com.example.counterapp.ui.counters.difference
import com.example.counterapp.ui.counters.totalsBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class HistoryTest {
    private val database = inMemoryDatabase()
    private var now = 1000L
    private val repository = CounterRepository(database) { now++ }

    @After
    fun tearDown() = database.close()

    private suspend fun value() = repository.counters.first().single().value

    /** Time, old value, new value and reset of each change, latest first. */
    private suspend fun history(id: Long) =
        repository.history(id).first().map { listOf(it.time, it.oldValue, it.newValue, it.isReset) }

    @Test
    fun each_change_is_recorded_and_can_be_undone() = runBlocking {
        val id = repository.addCounter(PAGE, "A", 0, step = 5)
        repository.increment(id)
        repository.increment(id)
        repository.decrement(id)
        repository.reset(id)
        assertEquals(
            listOf(
                listOf(1003L, 5L, 0L, true),
                listOf(1002L, 10L, 5L, false),
                listOf(1001L, 5L, 10L, false),
                listOf(1000L, 0L, 5L, false),
            ),
            history(id),
        )
        listOf(5L, 10L, 5L, 0L, 0L).forEach {
            repository.undoLastChange(id)
            assertEquals(it, value())
        }
        assertEquals(0, history(id).size)
    }

    @Test
    fun nothing_is_recorded_when_the_value_stays_the_same() = runBlocking {
        val id = repository.addCounter(PAGE, "A", 0, step = Long.MAX_VALUE)
        repository.reset(id)
        repository.increment(id)
        repository.increment(id)
        assertEquals(1, history(id).size)
    }

    @Test
    fun each_counter_has_its_own_history_deleted_with_it() = runBlocking {
        val a = repository.addCounter(PAGE, "A", 0)
        val b = repository.addCounter(PAGE, "B", 0)
        repository.increment(a)
        repository.increment(b)
        repository.undoLastChange(a)
        assertEquals(1, history(b).size)
        repository.deleteCounter(b)
        assertEquals(0, database.changeDao().findAll().size)
    }

    @Test
    fun a_backup_restores_the_history() = runBlocking {
        val id = repository.addCounter(PAGE, "A", 0)
        repository.addCounter(PAGE, "B", 0)
        repository.increment(id)
        repository.decrement(id)
        repository.decrement(id)
        repository.reset(id)
        val before = history(id)
        repository.importBackup(Backup.parse(repository.exportBackup().toJson(), "Principal"))
        val (a, b) = repository.counters.first().sortedBy { it.name }
        assertEquals(before, history(a.id))
        assertEquals(0, history(b.id).size)
    }

    @Test
    fun totals_are_grouped_by_day_and_week_without_resets() {
        val locale = Locale.getDefault()
        Locale.setDefault(Locale.FRANCE)
        try {
            fun time(day: Int, hour: Int = 0) =
                Calendar.getInstance().apply { clear(); set(2027, Calendar.JANUARY, day, hour, 0) }.timeInMillis

            fun change(day: Int, hour: Int, old: Long, new: Long, isReset: Boolean = false) =
                ChangeEntity(counterId = 1, time = time(day, hour), oldValue = old, newValue = new, isReset = isReset)

            // January 3rd, 2027 is a Sunday, the last day of a French week.
            val changes = listOf(
                change(4, 0, 3, 4),
                change(3, 23, 0, 3),
                change(3, 12, 7, 0, isReset = true),
                change(3, 8, 5, 7),
                change(2, 9, 0, 5),
            )
            assertEquals(
                listOf(PeriodTotal(time(4), 1), PeriodTotal(time(3), 5), PeriodTotal(time(2), 5)),
                totalsBy(Period.DAY, changes),
            )
            assertEquals(
                listOf(PeriodTotal(time(4), 1), PeriodTotal(time(-3), 10)),
                totalsBy(Period.WEEK, changes),
            )
        } finally {
            Locale.setDefault(locale)
        }
    }

    @Test
    fun differences_never_overflow() {
        fun difference(old: Long, new: Long) =
            ChangeEntity(counterId = 1, time = 0, oldValue = old, newValue = new).difference
        assertEquals(-3, difference(5, 2))
        assertEquals(Long.MAX_VALUE, difference(-2, Long.MAX_VALUE))
        assertEquals(Long.MIN_VALUE, difference(2, Long.MIN_VALUE))
    }
}
