package com.example.counterapp.ui.counters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.local.CounterEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CountersUiState(
    val counters: List<CounterEntity> = emptyList(),
    val isLoading: Boolean = true,
)

class CountersViewModel(private val repository: CounterRepository) : ViewModel() {
    val uiState: StateFlow<CountersUiState> = repository.counters
        .map { CountersUiState(counters = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CountersUiState())

    fun increment(id: Long) {
        viewModelScope.launch { repository.increment(id) }
    }

    fun decrement(id: Long) {
        viewModelScope.launch { repository.decrement(id) }
    }

    fun addCounter(name: String, color: Int, step: Long) {
        viewModelScope.launch { repository.addCounter(name, color, step) }
    }

    fun updateCounter(counter: CounterEntity, name: String, color: Int, step: Long) {
        viewModelScope.launch {
            repository.updateCounter(counter.id, name, color, step, counter.groupId)
        }
    }

    fun reset(id: Long) {
        viewModelScope.launch { repository.reset(id) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteCounter(id) }
    }

    companion object {
        fun factory(repository: CounterRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CountersViewModel(repository) }
        }
    }
}
