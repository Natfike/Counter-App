package com.example.counterapp.ui.counters

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.counterapp.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Menu of the top bar: [pageOptions], then export to, or import from, a file chosen with the system
 * file picker.
 */
@Composable
fun TopMenu(viewModel: CountersViewModel, pageOptions: List<MenuOption>) {
    val exporter = rememberLauncherForActivityResult(CreateLocalJson()) { uri ->
        if (uri != null) viewModel.exportTo(uri)
    }
    val importer = rememberLauncherForActivityResult(OpenLocalDocument()) { uri ->
        if (uri != null) viewModel.prepareImport(uri)
    }

    fun pickFile(launch: () -> Unit) {
        try {
            launch()
        } catch (_: ActivityNotFoundException) {
            viewModel.reportNoFilePicker()
        }
    }

    OptionsMenu(
        description = stringResource(R.string.more_options),
        options = pageOptions + listOf(
            MenuOption(R.string.export_backup) { pickFile { exporter.launch(backupFileName()) } },
            // Some file managers do not recognize JSON, so every file is offered and then checked.
            MenuOption(R.string.import_backup) { pickFile { importer.launch(arrayOf("*/*")) } },
        ),
    )
}

/** Asks before replacing everything with a backup that has already been checked. */
@Composable
fun ImportConfirmation(viewModel: CountersViewModel) {
    val pending by viewModel.pendingImport.collectAsStateWithLifecycle()
    val backup = pending ?: return
    val count = backup.counters.size
    ConfirmDialog(
        title = stringResource(R.string.import_title),
        message = pluralStringResource(R.plurals.import_message, count, count),
        confirmLabel = stringResource(R.string.replace),
        onConfirm = viewModel::confirmImport,
        onDismiss = viewModel::cancelImport,
    )
}

private fun backupFileName(): String =
    "compteurs-${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}.json"

// EXTRA_LOCAL_ONLY asks the picker to leave out cloud storage.
private class CreateLocalJson : ActivityResultContracts.CreateDocument("application/json") {
    override fun createIntent(context: Context, input: String): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

internal class OpenLocalDocument : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}
