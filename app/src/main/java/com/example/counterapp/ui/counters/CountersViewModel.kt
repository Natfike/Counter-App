package com.example.counterapp.ui.counters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.MoveDirection
import com.example.counterapp.data.local.GroupEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CountersUiState(
    val sections: List<CounterSection> = emptyList(),
    val isLoading: Boolean = true,
) {
    val groups: List<GroupEntity> get() = sections.mapNotNull { it.group }
}

class CountersViewModel(private val repository: CounterRepository) : ViewModel() {
    val uiState: StateFlow<CountersUiState> =
        combine(repository.groups, repository.counters) { groups, counters ->
            CountersUiState(sections = buildSections(groups, counters), isLoading = false)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CountersUiState())

    fun increment(id: Long) = launch { repository.increment(id) }

    fun decrement(id: Long) = launch { repository.decrement(id) }

    fun addCounter(form: CounterForm) =
        launch { repository.addCounter(form.name, form.color, form.step, form.groupId) }

    fun updateCounter(id: Long, form: CounterForm) =
        launch { repository.updateCounter(id, form.name, form.color, form.step, form.groupId) }

    fun reset(id: Long) = launch { repository.reset(id) }

    fun delete(id: Long) = launch { repository.deleteCounter(id) }

    fun moveCounter(id: Long, direction: MoveDirection) =
        launch { repository.moveCounter(id, direction) }

    fun addGroup(name: String) = launch { repository.addGroup(name) }

    fun renameGroup(id: Long, name: String) = launch { repository.renameGroup(id, name) }

    fun setGroupCollapsed(id: Long, collapsed: Boolean) =
        launch { repository.setGroupCollapsed(id, collapsed) }

    fun moveGroup(id: Long, direction: MoveDirection) =
        launch { repository.moveGroup(id, direction) }

    fun deleteGroup(id: Long) = launch { repository.deleteGroup(id) }

    private fun launch(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }

    companion object {
        fun factory(repository: CounterRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CountersViewModel(repository) }
        }
    }
}
