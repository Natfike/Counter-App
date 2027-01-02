package com.example.counterapp.ui.counters

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.counterapp.R
import com.example.counterapp.data.CounterSound
import com.example.counterapp.data.local.PageEntity
import com.example.counterapp.data.local.SoundInfo

/** Every sound that can be chosen, with its name: the built-in ones, then those of the user. */
@Composable
private fun soundChoices(customSounds: List<SoundInfo>): List<Pair<CounterSound, String>> = listOf(
    CounterSound.NONE to stringResource(R.string.sound_none),
    CounterSound.CLICK to stringResource(R.string.sound_click),
    CounterSound.POP to stringResource(R.string.sound_pop),
    CounterSound.WOOD to stringResource(R.string.sound_wood),
    CounterSound.BELL to stringResource(R.string.sound_bell),
    CounterSound.COIN to stringResource(R.string.sound_coin),
    CounterSound.DROP to stringResource(R.string.sound_drop),
) + customSounds.map { CounterSound.custom(it.id) to it.name }

/**
 * Chooses a sound, or null to follow [inherited], the sound of what contains the item.
 * [inheritedLabelRes] names that choice and receives the name of the inherited sound.
 */
@Composable
fun InheritedSoundField(
    selected: CounterSound?,
    inherited: CounterSound,
    customSounds: List<SoundInfo>,
    @StringRes inheritedLabelRes: Int,
    onSelect: (CounterSound?) -> Unit,
    onPreview: (CounterSound) -> Unit,
) {
    val sounds = soundChoices(customSounds)
    val inheritedName = sounds.find { it.first == inherited }?.second.orEmpty()
    DropdownField(
        label = stringResource(R.string.sound),
        choices = listOf<Pair<CounterSound?, String>>(
            null to stringResource(inheritedLabelRes, inheritedName),
        ) + sounds,
        selected = selected,
        onSelect = {
            onSelect(it)
            onPreview(it ?: inherited)
        },
    )
}

/** Chooses the sound of every counter of a page, except where a group or counter has its own. */
@Composable
fun PageSoundDialog(
    page: PageEntity,
    customSounds: List<SoundInfo>,
    onSave: (CounterSound) -> Unit,
    onPreview: (CounterSound) -> Unit,
    onDismiss: () -> Unit,
) {
    var sound by rememberSaveable { mutableStateOf(page.sound) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.page_sound_title, page.name)) },
        text = {
            DropdownField(
                label = stringResource(R.string.sound),
                choices = soundChoices(customSounds),
                selected = sound,
                onSelect = {
                    sound = it
                    onPreview(it)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(sound) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
