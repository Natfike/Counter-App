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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.ui.theme.CounterColors
import com.example.counterapp.ui.theme.readableContentColor

/** What the user can choose about a counter. */
data class CounterForm(val name: String, val color: Int, val step: Long, val groupId: Long?)

/** Creates a counter when [counter] is null, edits it otherwise. */
@Composable
fun CounterFormDialog(
    counter: CounterEntity?,
    groups: List<GroupEntity>,
    onSave: (CounterForm) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(counter?.name.orEmpty()) }
    var stepText by rememberSaveable { mutableStateOf((counter?.step ?: 1L).toString()) }
    var color by rememberSaveable {
        mutableIntStateOf(counter?.color ?: CounterColors.first().color.toArgb())
    }
    var groupId by rememberSaveable { mutableStateOf(counter?.groupId) }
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
                if (groups.isNotEmpty()) {
                    GroupPicker(groups, selectedId = groupId, onSelect = { groupId = it })
                }
                Text(stringResource(R.string.color), style = MaterialTheme.typography.labelLarge)
                ColorPicker(selected = color, onSelect = { color = it })
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && step != null,
                onClick = { if (step != null) onSave(CounterForm(name, color, step, groupId)) },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupPicker(groups: List<GroupEntity>, selectedId: Long?, onSelect: (Long?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val noGroup = stringResource(R.string.no_group)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = groups.find { it.id == selectedId }?.name ?: noGroup,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.group)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val choices = listOf<Pair<Long?, String>>(null to noGroup) + groups.map { it.id to it.name }
            choices.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}
