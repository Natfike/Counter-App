package com.example.counterapp.ui.counters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.counterapp.R
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity

@Composable
fun NameDialog(
    title: String,
    initialName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    otherFields: @Composable () -> Unit = {},
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NameField(name, onNameChange = { name = it })
                otherFields()
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Renames a group or moves it, with its counters, to another page. */
@Composable
fun EditGroupDialog(
    group: GroupEntity,
    pages: List<PageEntity>,
    onSave: (name: String, pageId: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var pageId by rememberSaveable { mutableLongStateOf(group.pageId) }
    NameDialog(
        title = stringResource(R.string.edit_group),
        initialName = group.name,
        onSave = { onSave(it, pageId) },
        onDismiss = onDismiss,
    ) {
        if (pages.size > 1) PageField(pages, selectedId = pageId, onSelect = { pageId = it })
    }
}
