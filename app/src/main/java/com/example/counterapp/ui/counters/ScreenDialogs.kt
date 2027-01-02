package com.example.counterapp.ui.counters

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.counterapp.R
import com.example.counterapp.data.local.SoundInfo

enum class ScreenDialog {
    CREATE_COUNTER, EDIT_COUNTER, COUNTER_HISTORY, RESET_COUNTER, DELETE_COUNTER,
    CREATE_GROUP, EDIT_GROUP, DELETE_GROUP,
    CREATE_PAGE, RENAME_PAGE, PAGE_SOUND, DELETE_PAGE,
    CUSTOM_SOUNDS,
}

/** Shows [dialog]; [targetId] is the counter, group or page it applies to, if any. */
@Composable
fun ScreenDialogs(
    dialog: ScreenDialog,
    targetId: Long?,
    pages: List<PageContent>,
    currentPage: PageContent,
    customSounds: List<SoundInfo>,
    viewModel: CountersViewModel,
    onDismiss: () -> Unit,
) {
    val counter = pages.firstNotNullOfOrNull { page -> page.counters.find { it.id == targetId } }
    val group = pages.firstNotNullOfOrNull { page -> page.groups.find { it.id == targetId } }
    val page = pages.find { it.page.id == targetId }

    /** Closes the dialog once the chosen action has started. */
    fun closing(action: () -> Unit) {
        action()
        onDismiss()
    }

    when (dialog) {
        ScreenDialog.CREATE_COUNTER -> CounterFormDialog(
            counter = null,
            pages = pages,
            initialPageId = currentPage.page.id,
            customSounds = customSounds,
            onSave = { closing { viewModel.addCounter(it) } },
            onPreviewSound = viewModel::previewSound,
            onDismiss = onDismiss,
        )
        ScreenDialog.EDIT_COUNTER -> if (counter != null) {
            CounterFormDialog(
                counter = counter,
                pages = pages,
                initialPageId = counter.pageId,
                customSounds = customSounds,
                onSave = { closing { viewModel.updateCounter(counter.id, it) } },
                onPreviewSound = viewModel::previewSound,
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.COUNTER_HISTORY -> if (counter != null) {
            HistoryDialog(counter, viewModel, onDismiss)
        }
        ScreenDialog.RESET_COUNTER -> if (counter != null) {
            ConfirmDialog(
                title = stringResource(R.string.reset_title),
                message = stringResource(R.string.reset_message, counter.name),
                confirmLabel = stringResource(R.string.reset),
                onConfirm = { closing { viewModel.reset(counter.id) } },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.DELETE_COUNTER -> if (counter != null) {
            ConfirmDialog(
                title = stringResource(R.string.delete_title),
                message = stringResource(R.string.delete_message, counter.name),
                confirmLabel = stringResource(R.string.delete),
                onConfirm = { closing { viewModel.delete(counter.id) } },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.CREATE_GROUP -> NameDialog(
            title = stringResource(R.string.new_group),
            initialName = "",
            onSave = { closing { viewModel.addGroup(currentPage.page.id, it) } },
            onDismiss = onDismiss,
        )
        ScreenDialog.EDIT_GROUP -> if (group != null) {
            EditGroupDialog(
                group = group,
                pages = pages.map { it.page },
                customSounds = customSounds,
                onSave = { name, pageId, sound ->
                    closing { viewModel.updateGroup(group.id, name, pageId, sound) }
                },
                onPreviewSound = viewModel::previewSound,
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.DELETE_GROUP -> if (group != null) {
            ConfirmDialog(
                title = stringResource(R.string.delete_group_title),
                message = stringResource(R.string.delete_group_message, group.name),
                confirmLabel = stringResource(R.string.delete),
                onConfirm = { closing { viewModel.deleteGroup(group.id) } },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.CREATE_PAGE -> NameDialog(
            title = stringResource(R.string.new_page),
            initialName = "",
            onSave = { closing { viewModel.addPage(it) } },
            onDismiss = onDismiss,
        )
        ScreenDialog.RENAME_PAGE -> if (page != null) {
            NameDialog(
                title = stringResource(R.string.rename_page),
                initialName = page.page.name,
                onSave = { closing { viewModel.renamePage(page.page.id, it) } },
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.PAGE_SOUND -> if (page != null) {
            PageSoundDialog(
                page = page.page,
                customSounds = customSounds,
                onSave = { closing { viewModel.setPageSound(page.page.id, it) } },
                onPreview = viewModel::previewSound,
                onDismiss = onDismiss,
            )
        }
        ScreenDialog.CUSTOM_SOUNDS -> CustomSoundsDialog(customSounds, viewModel, onDismiss)
        ScreenDialog.DELETE_PAGE -> if (page != null) {
            val count = page.counters.size
            ConfirmDialog(
                title = stringResource(R.string.delete_page_title, page.page.name),
                message = if (count == 0) {
                    stringResource(R.string.delete_empty_page_message)
                } else {
                    pluralStringResource(R.plurals.delete_page_message, count, count)
                },
                confirmLabel = stringResource(R.string.delete),
                onConfirm = { closing { viewModel.deletePage(page.page.id) } },
                onDismiss = onDismiss,
            )
        }
    }
}
