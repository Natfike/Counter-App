package com.example.counterapp.ui.counters

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.counterapp.R
import com.example.counterapp.data.local.GroupEntity
import java.text.NumberFormat

/** Title of a group with its total; tapping it folds or unfolds the group. */
@Composable
fun GroupHeader(
    group: GroupEntity,
    total: Long,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    /** When set, arrows to move the item replace its usual actions. */
    reordering: Reordering? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onToggle)
                .heightIn(min = 48.dp)
                .semantics { heading() },
        ) {
            Icon(
                painterResource(if (group.collapsed) R.drawable.ic_expand else R.drawable.ic_collapse),
                stringResource(
                    if (group.collapsed) R.string.expand_group else R.string.collapse_group,
                    group.name,
                ),
            )
            Column(Modifier.padding(start = 8.dp)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.group_total,
                        NumberFormat.getIntegerInstance().format(total),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (reordering != null) {
            MoveButtons(group.name, reordering)
        } else {
            OptionsMenu(
                description = stringResource(R.string.group_options, group.name),
                options = listOf(
                    MenuOption(R.string.rename, onRename),
                    MenuOption(R.string.delete, onDelete),
                ),
            )
        }
    }
}
