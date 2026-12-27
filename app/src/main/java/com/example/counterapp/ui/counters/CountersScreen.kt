package com.example.counterapp.ui.counters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.counterapp.R
import com.example.counterapp.data.local.CounterEntity

private enum class CounterDialog { CREATE, EDIT, RESET, DELETE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountersScreen(viewModel: CountersViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Saved separately so that an open dialog survives a screen rotation.
    var dialog by rememberSaveable { mutableStateOf<CounterDialog?>(null) }
    var dialogCounterId by rememberSaveable { mutableStateOf<Long?>(null) }

    fun open(newDialog: CounterDialog, counterId: Long? = null) {
        dialogCounterId = counterId
        dialog = newDialog
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text(stringResource(R.string.counters_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { open(CounterDialog.CREATE) }) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_counter))
            }
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!state.isLoading && state.counters.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_counters),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                )
            }
            LazyColumn(
                // The bottom space keeps the last card clear of the add button.
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.counters, key = { it.id }) { counter ->
                    CounterCard(
                        counter = counter,
                        onIncrement = { viewModel.increment(counter.id) },
                        onDecrement = { viewModel.decrement(counter.id) },
                        onEdit = { open(CounterDialog.EDIT, counter.id) },
                        onReset = { open(CounterDialog.RESET, counter.id) },
                        onDelete = { open(CounterDialog.DELETE, counter.id) },
                    )
                }
            }
        }
    }

    dialog?.let { current ->
        CounterDialogs(
            dialog = current,
            counter = state.counters.find { it.id == dialogCounterId },
            viewModel = viewModel,
            onDismiss = { dialog = null },
        )
    }
}

@Composable
private fun CounterDialogs(
    dialog: CounterDialog,
    counter: CounterEntity?,
    viewModel: CountersViewModel,
    onDismiss: () -> Unit,
) {
    if (dialog == CounterDialog.CREATE) {
        CounterFormDialog(
            counter = null,
            onSave = { name, color, step ->
                viewModel.addCounter(name, color, step)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        return
    }
    // The counter is missing for a moment while the list reloads.
    if (counter == null) return
    when (dialog) {
        CounterDialog.CREATE -> Unit
        CounterDialog.EDIT -> CounterFormDialog(
            counter = counter,
            onSave = { name, color, step ->
                viewModel.updateCounter(counter, name, color, step)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        CounterDialog.RESET -> ConfirmDialog(
            title = stringResource(R.string.reset_title),
            message = stringResource(R.string.reset_message, counter.name),
            confirmLabel = stringResource(R.string.reset),
            onConfirm = {
                viewModel.reset(counter.id)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        CounterDialog.DELETE -> ConfirmDialog(
            title = stringResource(R.string.delete_title),
            message = stringResource(R.string.delete_message, counter.name),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                viewModel.delete(counter.id)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
    }
}
