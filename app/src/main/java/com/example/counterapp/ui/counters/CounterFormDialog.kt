package com.example.counterapp.ui.counters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.counterapp.R
import com.example.counterapp.data.CounterSound
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.SoundInfo
import com.example.counterapp.ui.theme.CounterColors
import com.example.counterapp.ui.theme.readableContentColor

/** What the user can choose about a counter. */
data class CounterForm(
    val name: String,
    val color: Int,
    val step: Long,
    val pageId: Long,
    val groupId: Long?,
    val sound: CounterSound?,
)

/** Creates a counter in the page [initialPageId] when [counter] is null, edits it otherwise. */
@Composable
fun CounterFormDialog(
    counter: CounterEntity?,
    pages: List<PageContent>,
    initialPageId: Long,
    customSounds: List<SoundInfo>,
    onSave: (CounterForm) -> Unit,
    onPreviewSound: (CounterSound) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(counter?.name.orEmpty()) }
    var stepText by rememberSaveable { mutableStateOf((counter?.step ?: 1L).toString()) }
    var color by rememberSaveable {
        mutableIntStateOf(counter?.color ?: CounterColors.first().color.toArgb())
    }
    var pageId by rememberSaveable { mutableLongStateOf(counter?.pageId ?: initialPageId) }
    var groupId by rememberSaveable { mutableStateOf(counter?.groupId) }
    var sound by rememberSaveable { mutableStateOf(counter?.sound) }
    val page = pages.find { it.page.id == pageId }
    val groups = page?.groups.orEmpty()
    val group = groups.find { it.id == groupId }
    val step = stepText.toLongOrNull()?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (counter == null) R.string.new_counter else R.string.edit_counter))
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                NameField(name, onNameChange = { name = it })
                OutlinedTextField(
                    value = stepText,
                    onValueChange = { text -> stepText = text.filter { it in '0'..'9' } },
                    label = { Text(stringResource(R.string.step)) },
                    supportingText = {
                        Text(stringResource(if (step == null) R.string.step_error else R.string.step_help))
                    },
                    isError = step == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                // A new counter goes to the page being displayed.
                if (counter != null && pages.size > 1) {
                    PageField(
                        pages = pages.map { it.page },
                        selectedId = pageId,
                        onSelect = {
                            // Groups belong to one page, so the choice no longer applies.
                            if (it != pageId) groupId = null
                            pageId = it
                        },
                    )
                }
                if (groups.isNotEmpty()) {
                    val noGroup = stringResource(R.string.no_group)
                    DropdownField(
                        label = stringResource(R.string.group),
                        choices = listOf<Pair<Long?, String>>(null to noGroup) +
                            groups.map { it.id to it.name },
                        selected = groupId,
                        onSelect = { groupId = it },
                    )
                }
                InheritedSoundField(
                    selected = sound,
                    inherited = group?.sound ?: page?.page?.sound ?: CounterSound.NONE,
                    customSounds = customSounds,
                    inheritedLabelRes = if (group != null) R.string.sound_of_group else R.string.sound_of_page,
                    onSelect = { sound = it },
                    onPreview = onPreviewSound,
                )
                Text(stringResource(R.string.color), style = MaterialTheme.typography.labelLarge)
                ColorPicker(selected = color, onSelect = { color = it })
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && step != null,
                onClick = {
                    if (step != null) onSave(CounterForm(name, color, step, pageId, groupId, sound))
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.selectableGroup(),
    ) {
        CounterColors.forEach { (color, nameRes) ->
            val colorName = stringResource(nameRes)
            val isSelected = color.toArgb() == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(color.toArgb()) },
                    )
                    .semantics { contentDescription = colorName },
            ) {
                if (isSelected) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = readableContentColor(color),
                    )
                }
            }
        }
    }
}
