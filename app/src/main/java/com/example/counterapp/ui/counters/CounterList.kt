package com.example.counterapp.ui.counters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.counterapp.R
import com.example.counterapp.data.local.GroupEntity
import java.text.NumberFormat

/** The groups and counters of one page. */
@Composable
fun CounterList(
    content: PageContent,
    isReordering: Boolean,
    viewModel: CountersViewModel,
    openDialog: (ScreenDialog, Long) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        // Outside the list, so that it stays visible while scrolling.
        if (content.counters.isNotEmpty()) {
            Text(
                text = stringResource(
                    R.string.page_total,
                    NumberFormat.getIntegerInstance().format(content.total),
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        Box(Modifier.fillMaxSize()) {
            if (content.sections.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_counters),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                )
            }
            val groups = content.groups
            LazyColumn(
                // The bottom space keeps the last card clear of the add button.
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                content.sections.forEach { section(it, groups, isReordering, viewModel, openDialog) }
            }
        }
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
                onEdit = { openDialog(ScreenDialog.EDIT_GROUP, group.id) },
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
            onShowHistory = { openDialog(ScreenDialog.COUNTER_HISTORY, counter.id) },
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
