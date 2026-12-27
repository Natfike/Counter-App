package com.example.counterapp.ui.counters

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.example.counterapp.R
import com.example.counterapp.data.MoveDirection

/** How an item can move among [count] siblings when it is at [index]. */
class Reordering(index: Int, count: Int, val onMove: (MoveDirection) -> Unit) {
    val canMoveUp = index > 0
    val canMoveDown = index < count - 1
}

@Composable
fun MoveButtons(name: String, reordering: Reordering) {
    Row {
        IconButton(
            onClick = { reordering.onMove(MoveDirection.UP) },
            enabled = reordering.canMoveUp,
        ) {
            Icon(painterResource(R.drawable.ic_move_up), stringResource(R.string.move_up, name))
        }
        IconButton(
            onClick = { reordering.onMove(MoveDirection.DOWN) },
            enabled = reordering.canMoveDown,
        ) {
            Icon(painterResource(R.drawable.ic_move_down), stringResource(R.string.move_down, name))
        }
    }
}
