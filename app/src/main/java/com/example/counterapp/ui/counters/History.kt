package com.example.counterapp.ui.counters

import com.example.counterapp.data.local.ChangeEntity
import com.example.counterapp.data.saturatedAdd
import java.util.Calendar

/** What was added and removed during a day or week beginning at [start]. */
data class PeriodTotal(val start: Long, val total: Long)

enum class Period { DAY, WEEK }

/** The difference made by a change, without overflowing. */
val ChangeEntity.difference: Long
    get() {
        val difference = newValue - oldValue
        val overflowed = (newValue xor oldValue) and (newValue xor difference) < 0
        return if (!overflowed) difference else if (newValue > 0) Long.MAX_VALUE else Long.MIN_VALUE
    }

/** Totals of each [period] with at least one change, latest first. Resets are left out. */
fun totalsBy(period: Period, changes: List<ChangeEntity>): List<PeriodTotal> {
    val calendar = Calendar.getInstance()
    return changes.filterNot { it.isReset }
        .groupBy { calendar.startOf(period, it.time) }
        .map { (start, group) ->
            PeriodTotal(start, group.fold(0L) { sum, change -> saturatedAdd(sum, change.difference) })
        }
        .sortedByDescending { it.start }
}

private fun Calendar.startOf(period: Period, time: Long): Long {
    timeInMillis = time
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    if (period == Period.WEEK) {
        // Weeks begin on Monday or Sunday depending on the country.
        add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7))
    }
    return timeInMillis
}
