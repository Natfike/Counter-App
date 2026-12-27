package com.example.counterapp.ui.counters

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.counterapp.R

enum class ScreenDialog {
    CREATE_COUNTER, EDIT_COUNTER, RESET_COUNTER, DELETE_COUNTER,
    CREATE_GROUP, RENAME_GROUP, DELETE_GROUP,
}

/** Shows [dialog]; [targetId] is the counter or group it applies to, if any. */
@Composable
fun ScreenDialogs(
    dialog: ScreenDialog,
    targetId: Long?,
    state: CountersUiState,
    viewModel: CountersViewModel,
    onDismiss: () -> Unit,
) {
    // Null while the list reloads after a rotation: the dialog then appears a moment later.
    val counter = state.sections.firstNotNullOfOrNull { section ->
        section.counters.find { it.id == targetId }
    }
    val group = state.groups.find { it.id == targetId }

    when (dialog) {
        ScreenDialog.CREATE_COUNTER -> if (!state.isLoading) {
            CounterFormDialog(
                counter = null,
                groups = state.groups,
                onSave = {
                    viewModel.addCounter(it)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.EDIT_COUNTER -> if (counter != null) {
            CounterFormDialog(
                counter = counter,
                groups = state.groups,
                onSave = {
                    viewModel.updateCounter(counter.id, it)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.RESET_COUNTER -> if (counter != null) {
            ConfirmDialog(
                title = stringResource(R.string.reset_title),
                message = stringResource(R.string.reset_message, counter.name),
                confirmLabel = stringResource(R.string.reset),
                onConfirm = {
                    viewModel.reset(counter.id)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.DELETE_COUNTER -> if (counter != null) {
            ConfirmDialog(
                title = stringResource(R.string.delete_title),
                message = stringResource(R.string.delete_message, counter.name),
                confirmLabel = stringResource(R.string.delete),
                onConfirm = {
                    viewModel.delete(counter.id)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.CREATE_GROUP -> GroupNameDialog(
            group = null,
            onSave = {
                viewModel.addGroup(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )
        ScreenDialog.RENAME_GROUP -> if (group != null) {
            GroupNameDialog(
                group = group,
                onSave = {
                    viewModel.renameGroup(group.id, it)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.DELETE_GROUP -> if (group != null) {
            ConfirmDialog(
                title = stringResource(R.string.delete_group_title),
                message = stringResource(R.string.delete_group_message, group.name),
                confirmLabel = stringResource(R.string.delete),
                onConfirm = {
                    viewModel.deleteGroup(group.id)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
    }
}
