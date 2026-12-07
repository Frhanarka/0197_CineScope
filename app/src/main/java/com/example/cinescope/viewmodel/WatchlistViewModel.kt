package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.WatchlistRepository
import com.example.cinescope.model.WatchlistItem
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WatchlistUiState(
    val items: List<WatchlistItem> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val saving: Boolean = false,
    /** Pesan sesaat untuk Snackbar. */
    val message: String? = null
)

@OptIn(FlowPreview::class)
class WatchlistViewModel(private val repository: WatchlistRepository) : ViewModel() {

    private val _state = MutableStateFlow(WatchlistUiState())
    val state: StateFlow<WatchlistUiState> = _state.asStateFlow()

    private val queryInput = MutableStateFlow("")

    init {
        // Pemuatan awal dilakukan lewat refresh() saat layar tampil; di sini hanya perubahan pencarian.
        viewModelScope.launch {
            queryInput
                .debounce { if (it.isBlank()) 0L else 400L }
                .map { it.trim() }
                .distinctUntilChanged()
                .drop(1)
                .collectLatest { load(it) }
        }
    }

    fun onQueryChange(text: String) {
        queryInput.value = text
    }

    /** Dipanggil setiap layar Watchlist tampil, agar film yang baru ditambahkan langsung terlihat. */
    fun refresh() {
        viewModelScope.launch { load(queryInput.value.trim()) }
    }

    fun updateItem(id: Int, status: String, catatan: String, onSuccess: () -> Unit) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            when (val result = repository.update(id, status, catatan.trim())) {
                is ApiResult.Success -> {
                    _state.update { s ->
                        s.copy(
                            saving = false,
                            items = s.items.map { if (it.watchlistId == id) result.data else it },
                            message = "Watchlist diperbarui"
                        )
                    }
                    onSuccess()
                }
                is ApiResult.Error -> _state.update { it.copy(saving = false, message = result.message) }
            }
        }
    }

    fun deleteItem(id: Int) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            when (val result = repository.delete(id)) {
                is ApiResult.Success -> _state.update { s ->
                    s.copy(
                        saving = false,
                        items = s.items.filter { it.watchlistId != id },
                        message = "Film dihapus dari watchlist"
                    )
                }
                is ApiResult.Error -> _state.update { it.copy(saving = false, message = result.message) }
            }
        }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    private suspend fun load(query: String) {
        val hadItems = _state.value.items.isNotEmpty()
        if (!hadItems) _state.update { it.copy(loading = true, error = null) }

        when (val result = repository.list(query.ifEmpty { null })) {
            is ApiResult.Success -> _state.update {
                it.copy(items = result.data, loading = false, error = null)
            }
            // Daftar lama tetap tampil; kegagalan dilaporkan lewat Snackbar.
            is ApiResult.Error -> _state.update {
                if (hadItems) it.copy(loading = false, message = result.message)
                else it.copy(loading = false, error = result.message)
            }
        }
    }
}
