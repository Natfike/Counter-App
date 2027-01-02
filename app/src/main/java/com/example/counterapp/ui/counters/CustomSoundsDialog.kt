package com.example.counterapp.ui.counters

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.counterapp.R
import com.example.counterapp.data.CounterSound
import com.example.counterapp.data.local.SoundInfo

/** Lists the sounds added by the user, to listen to, add, rename or delete them. */
@Composable
fun CustomSoundsDialog(
    sounds: List<SoundInfo>,
    viewModel: CountersViewModel,
    onDismiss: () -> Unit,
) {
    val error by viewModel.soundError.collectAsStateWithLifecycle()
    var renamedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletedId by rememberSaveable { mutableStateOf<Long?>(null) }
    val picker = rememberLauncherForActivityResult(OpenLocalDocument()) { uri ->
        if (uri != null) viewModel.addSound(uri)
    }

    fun close() {
        viewModel.clearSoundError()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::close,
        title = { Text(stringResource(R.string.my_sounds)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.my_sounds_help))
                sounds.forEach { sound ->
                    SoundRow(
                        sound = sound,
                        onPlay = { viewModel.previewSound(CounterSound.custom(sound.id)) },
                        onRename = { renamedId = sound.id },
                        onDelete = { deletedId = sound.id },
                    )
                }
                error?.let {
                    // Shown here because a message at the bottom of the screen would be hidden.
                    Text(
                        text = stringResource(it),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                TextButton(
                    onClick = {
                        try {
                            picker.launch(arrayOf("audio/*", "application/ogg"))
                        } catch (_: ActivityNotFoundException) {
                            viewModel.reportNoSoundPicker()
                        }
                    },
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                    Text(stringResource(R.string.add_sound), Modifier.padding(start = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = ::close) { Text(stringResource(R.string.close)) }
        },
    )

    sounds.find { it.id == renamedId }?.let { sound ->
        NameDialog(
            title = stringResource(R.string.rename_sound),
            initialName = sound.name,
            onSave = {
                viewModel.renameSound(sound.id, it)
                renamedId = null
            },
            onDismiss = { renamedId = null },
        )
    }
    sounds.find { it.id == deletedId }?.let { sound ->
        ConfirmDialog(
            title = stringResource(R.string.delete_sound_title),
            message = stringResource(R.string.delete_sound_message, sound.name),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                viewModel.deleteSound(sound.id)
                deletedId = null
            },
            onDismiss = { deletedId = null },
        )
    }
}

@Composable
private fun SoundRow(
    sound: SoundInfo,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = sound.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = stringResource(R.string.listen), onClick = onPlay)
                .padding(vertical = 12.dp),
        )
        OptionsMenu(
            description = stringResource(R.string.sound_options, sound.name),
            options = listOf(
                MenuOption(R.string.rename, onRename),
                MenuOption(R.string.delete, onDelete),
            ),
        )
    }
}
