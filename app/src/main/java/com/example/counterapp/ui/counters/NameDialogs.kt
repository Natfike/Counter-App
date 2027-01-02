package com.example.counterapp.ui.counters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.counterapp.R
import com.example.counterapp.data.CounterSound
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity
import com.example.counterapp.data.local.SoundInfo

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
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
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

/** Renames a group, chooses its sound, or moves it with its counters to another page. */
@Composable
fun EditGroupDialog(
    group: GroupEntity,
    pages: List<PageEntity>,
    customSounds: List<SoundInfo>,
    onSave: (name: String, pageId: Long, sound: CounterSound?) -> Unit,
    onPreviewSound: (CounterSound) -> Unit,
    onDismiss: () -> Unit,
) {
    var pageId by rememberSaveable { mutableLongStateOf(group.pageId) }
    var sound by rememberSaveable { mutableStateOf(group.sound) }
    NameDialog(
        title = stringResource(R.string.edit_group),
        initialName = group.name,
        onSave = { onSave(it, pageId, sound) },
        onDismiss = onDismiss,
    ) {
        if (pages.size > 1) PageField(pages, selectedId = pageId, onSelect = { pageId = it })
        InheritedSoundField(
            selected = sound,
            inherited = pages.find { it.id == pageId }?.sound ?: CounterSound.NONE,
            customSounds = customSounds,
            inheritedLabelRes = R.string.sound_of_page,
            onSelect = { sound = it },
            onPreview = onPreviewSound,
        )
    }
}
