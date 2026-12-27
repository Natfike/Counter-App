package com.example.counterapp.ui.counters

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.counterapp.R
import com.example.counterapp.data.local.GroupEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountersScreen(viewModel: CountersViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Saved separately so that an open dialog survives a screen rotation.
    var dialog by rememberSaveable { mutableStateOf<ScreenDialog?>(null) }
    var dialogTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var isReordering by rememberSaveable { mutableStateOf(false) }

    fun open(newDialog: ScreenDialog, targetId: Long? = null) {
        dialogTargetId = targetId
        dialog = newDialog
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel, resources) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(resources.getString(it)) }
    }

    BackHandler(enabled = isReordering) { isReordering = false }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.counters_title)) },
                actions = {
                    if (isReordering) {
                        TextButton(onClick = { isReordering = false }) {
                            Text(stringResource(R.string.reorder_done))
                        }
                        return@TopAppBar
                    }
                    if (state.sections.isNotEmpty()) {
                        IconButton(onClick = { isReordering = true }) {
                            Icon(
                                painterResource(R.drawable.ic_reorder),
                                stringResource(R.string.reorder),
                            )
                        }
                    }
                    IconButton(onClick = { open(ScreenDialog.CREATE_GROUP) }) {
                        Icon(
                            painterResource(R.drawable.ic_new_group),
                            stringResource(R.string.new_group),
                        )
                    }
                    BackupMenu(viewModel)
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (!isReordering) {
                FloatingActionButton(onClick = { open(ScreenDialog.CREATE_COUNTER) }) {
                    Icon(painterResource(R.drawable.ic_add), stringResource(R.string.new_counter))
                }
            }
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (!state.isLoading && state.sections.isEmpty()) {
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
                state.sections.forEach { section ->
                    section(
                        section = section,
                        groups = state.groups,
                        isReordering = isReordering,
                        viewModel = viewModel,
                        openDialog = ::open,
                    )
                }
            }
        }
    }

    ImportConfirmation(viewModel)
    dialog?.let { current ->
        ScreenDialogs(
            dialog = current,
            targetId = dialogTargetId,
            state = state,
            viewModel = viewModel,
            onDismiss = { dialog = null },
        )
    }
}

private fun LazyListScope.section(
    section: CounterSection,
    groups: List<GroupEntity>,
    isReordering: Boolean,
    viewModel: CountersViewModel,
    openDialog: (ScreenDialog, Long) -> Unit,
) {
    val group = section.group
    if (group != null) {
        item(key = "group-${group.id}", contentType = "group") {
            GroupHeader(
                group = group,
                total = section.total,
                onToggle = { viewModel.setGroupCollapsed(group.id, !group.collapsed) },
                onRename = { openDialog(ScreenDialog.RENAME_GROUP, group.id) },
                onDelete = { openDialog(ScreenDialog.DELETE_GROUP, group.id) },
                modifier = Modifier.animateItem(),
                reordering = if (isReordering) {
                    Reordering(groups.indexOf(group), groups.size) { viewModel.moveGroup(group.id, it) }
                } else {
                    null
                },
            )
        }
    } else if (groups.isNotEmpty()) {
        item(key = "ungrouped", contentType = "title") {
            Text(
                text = stringResource(R.string.no_group),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .animateItem()
                    .padding(top = 8.dp)
                    .semantics { heading() },
            )
        }
    }
    if (group?.collapsed == true) return
    itemsIndexed(
        section.counters,
        key = { _, counter -> "counter-${counter.id}" },
        contentType = { _, _ -> "counter" },
    ) { index, counter ->
        CounterCard(
            counter = counter,
            onIncrement = { viewModel.increment(counter.id) },
            onDecrement = { viewModel.decrement(counter.id) },
            onEdit = { openDialog(ScreenDialog.EDIT_COUNTER, counter.id) },
            onReset = { openDialog(ScreenDialog.RESET_COUNTER, counter.id) },
            onDelete = { openDialog(ScreenDialog.DELETE_COUNTER, counter.id) },
            modifier = Modifier.animateItem(),
            reordering = if (isReordering) {
                Reordering(index, section.counters.size) { viewModel.moveCounter(counter.id, it) }
            } else {
                null
            },
        )
    }
}
