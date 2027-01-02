package com.example.counterapp.ui.counters

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.counterapp.R
import com.example.counterapp.data.local.ChangeEntity
import com.example.counterapp.data.local.CounterEntity
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date

private enum class HistoryView(@param:StringRes val labelRes: Int) {
    DETAILS(R.string.history_details),
    DAYS(R.string.history_days),
    WEEKS(R.string.history_weeks),
}

/** Shows every change of a counter, or its totals by day or week, and can undo the last change. */
@Composable
fun HistoryDialog(counter: CounterEntity, viewModel: CountersViewModel, onDismiss: () -> Unit) {
    // Null until loaded, to not announce an empty history too early.
    val loaded by remember(viewModel, counter.id) { viewModel.history(counter.id) }
        .collectAsStateWithLifecycle(null)
    val changes = loaded.orEmpty()
    var view by rememberSaveable { mutableStateOf(HistoryView.DETAILS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.history_title, counter.name)) },
        text = {
            Column {
                if (loaded?.isEmpty() == true) Text(stringResource(R.string.history_empty))
                if (changes.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HistoryView.entries.forEach {
                            FilterChip(
                                selected = it == view,
                                onClick = { view = it },
                                label = { Text(stringResource(it.labelRes)) },
                            )
                        }
                    }
                    when (view) {
                        HistoryView.DETAILS -> ChangeList(changes)
                        HistoryView.DAYS -> TotalList(Period.DAY, changes)
                        HistoryView.WEEKS -> TotalList(Period.WEEK, changes)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
        dismissButton = {
            TextButton(enabled = changes.isNotEmpty(), onClick = { viewModel.undo(counter.id) }) {
                Text(stringResource(R.string.undo_last_change))
            }
        },
    )
}

@Composable
private fun ChangeList(changes: List<ChangeEntity>) {
    val dates = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val numbers = remember { NumberFormat.getIntegerInstance() }
    LazyColumn {
        items(changes, key = { it.id }) { change ->
            val difference = if (change.isReset) {
                stringResource(R.string.history_reset)
            } else {
                numbers.signed(change.difference)
            }
            HistoryRow(
                label = dates.format(Date(change.time)),
                value = stringResource(
                    R.string.history_change, difference, numbers.format(change.newValue),
                ),
            )
        }
    }
}

@Composable
private fun TotalList(period: Period, changes: List<ChangeEntity>) {
    val dates = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val numbers = remember { NumberFormat.getIntegerInstance() }
    val totals = remember(period, changes) { totalsBy(period, changes) }
    LazyColumn {
        items(totals, key = { it.start }) {
            val date = dates.format(Date(it.start))
            HistoryRow(
                label = if (period == Period.WEEK) stringResource(R.string.week_of, date) else date,
                value = numbers.signed(it.total),
            )
        }
    }
}

@Composable
private fun HistoryRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            // Screen readers announce the date and the value together.
            .semantics(mergeDescendants = true) {},
    ) {
        Text(label, Modifier.weight(1f))
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun NumberFormat.signed(value: Long) = if (value > 0) "+${format(value)}" else format(value)
