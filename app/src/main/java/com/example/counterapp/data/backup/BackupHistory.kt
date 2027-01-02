package com.example.counterapp.data.backup

import com.example.counterapp.data.local.ChangeEntity

private const val RESET_MARK = "R"

/**
 * Writes changes, oldest first, as "time,old,new" separated by spaces, with ",R" after a reset.
 * A history can be very long, so this is much more compact than one JSON object per change.
 */
internal fun encodeHistory(changes: List<ChangeEntity>): String =
    changes.joinToString(" ") {
        "${it.time},${it.oldValue},${it.newValue}" + if (it.isReset) ",$RESET_MARK" else ""
    }

/** @throws IllegalArgumentException if [text] is damaged. */
internal fun decodeHistory(text: String, counterId: Long): List<ChangeEntity> {
    if (text.isEmpty()) return emptyList()
    return text.split(' ').map { change ->
        val parts = change.split(',')
        val isReset = parts.size == 4 && parts[3] == RESET_MARK
        require(parts.size == 3 || isReset) { "Invalid change" }
        ChangeEntity(
            counterId = counterId,
            time = parts[0].toLong(),
            oldValue = parts[1].toLong(),
            newValue = parts[2].toLong(),
            isReset = isReset,
        )
    }
}
