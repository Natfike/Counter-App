package com.example.counterapp.ui.counters

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.counterapp.R
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.MoveDirection
import com.example.counterapp.data.backup.Backup
import com.example.counterapp.data.backup.BackupFiles
import com.example.counterapp.data.backup.InvalidBackupException
import com.example.counterapp.data.local.GroupEntity
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

data class CountersUiState(
    val sections: List<CounterSection> = emptyList(),
    val isLoading: Boolean = true,
) {
    val groups: List<GroupEntity> get() = sections.mapNotNull { it.group }
}

class CountersViewModel(
    private val repository: CounterRepository,
    private val backupFiles: BackupFiles,
) : ViewModel() {
    private val _pendingImport = MutableStateFlow<Backup?>(null)

    /** A valid backup waiting for the user to confirm that it replaces everything. */
    val pendingImport: StateFlow<Backup?> = _pendingImport.asStateFlow()

    private val _messages = Channel<Int>(Channel.BUFFERED)

    /** String resources to show once. */
    val messages: Flow<Int> = _messages.receiveAsFlow()

    val uiState: StateFlow<CountersUiState> =
        combine(repository.groups, repository.counters) { groups, counters ->
            CountersUiState(sections = buildSections(groups, counters), isLoading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CountersUiState())

    fun increment(id: Long) = launch { repository.increment(id) }

    fun decrement(id: Long) = launch { repository.decrement(id) }

    fun addCounter(form: CounterForm) =
        launch { repository.addCounter(firstPageId(), form.name, form.color, form.step, form.groupId) }

    fun updateCounter(id: Long, form: CounterForm) =
        launch { repository.updateCounter(id, form.name, form.color, form.step, firstPageId(), form.groupId) }

    fun reset(id: Long) = launch { repository.reset(id) }

    fun delete(id: Long) = launch { repository.deleteCounter(id) }

    fun moveCounter(id: Long, direction: MoveDirection) =
        launch { repository.moveCounter(id, direction) }

    fun addGroup(name: String) = launch { repository.addGroup(firstPageId(), name) }

    fun renameGroup(id: Long, name: String) = launch { repository.updateGroup(id, name, firstPageId()) }

    fun setGroupCollapsed(id: Long, collapsed: Boolean) =
        launch { repository.setGroupCollapsed(id, collapsed) }

    fun moveGroup(id: Long, direction: MoveDirection) =
        launch { repository.moveGroup(id, direction) }

    fun deleteGroup(id: Long) = launch { repository.deleteGroup(id) }

    fun exportTo(uri: Uri) = launch {
        try {
            backupFiles.write(uri, repository.exportBackup())
            _messages.send(R.string.export_done)
        } catch (_: IOException) {
            _messages.send(R.string.export_failed)
        }
    }

    /** Checks the file, then waits for [confirmImport] before changing anything. */
    fun prepareImport(uri: Uri) = launch {
        try {
            _pendingImport.value = backupFiles.read(uri)
        } catch (_: IOException) {
            _messages.send(R.string.import_unreadable)
        } catch (e: InvalidBackupException) {
            _messages.send(
                if (e.isTooRecent) R.string.import_too_recent else R.string.import_invalid,
            )
        }
    }

    fun confirmImport() {
        val backup = _pendingImport.value ?: return
        _pendingImport.value = null
        launch {
            repository.importBackup(backup)
            _messages.send(R.string.import_done)
        }
    }

    fun cancelImport() {
        _pendingImport.value = null
    }

    fun reportNoFilePicker() = launch { _messages.send(R.string.no_file_picker) }

    private suspend fun firstPageId(): Long = repository.pages.first().first().id

    private fun launch(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }

    companion object {
        fun factory(
            repository: CounterRepository,
            backupFiles: BackupFiles,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CountersViewModel(repository, backupFiles) }
        }
    }
}
