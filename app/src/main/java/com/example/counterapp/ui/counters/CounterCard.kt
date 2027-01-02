package com.example.counterapp.ui.counters

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.counterapp.R
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.ui.theme.readableContentColor
import java.text.NumberFormat

@Composable
fun CounterCard(
    counter: CounterEntity,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onShowHistory: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    /** When set, arrows to move the item replace its usual actions. */
    reordering: Reordering? = null,
) {
    val background = Color(counter.color)
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = background,
            contentColor = readableContentColor(background),
        ),
    ) {
        Column(Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = counter.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(8.dp),
                )
                if (reordering != null) {
                    MoveButtons(counter.name, reordering)
                } else {
                    OptionsMenu(
                        description = stringResource(R.string.counter_options, counter.name),
                        options = listOf(
                            MenuOption(R.string.edit, onEdit),
                            MenuOption(R.string.history, onShowHistory),
                            MenuOption(R.string.reset, onReset),
                            MenuOption(R.string.delete, onDelete),
                        ),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (reordering == null) {
                    IconButton(onClick = onDecrement, modifier = Modifier.size(56.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_remove),
                            stringResource(R.string.decrement_counter, counter.name),
                        )
                    }
                }
                Text(
                    text = NumberFormat.getIntegerInstance().format(counter.value),
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    // Very long values shrink instead of being cut off.
                    autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 36.sp),
                    // Screen readers announce the new value after a tap.
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
                if (reordering == null) {
                    IconButton(onClick = onIncrement, modifier = Modifier.size(56.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_add),
                            stringResource(R.string.increment_counter, counter.name),
                        )
                    }
                }
            }
        }
    }
}
