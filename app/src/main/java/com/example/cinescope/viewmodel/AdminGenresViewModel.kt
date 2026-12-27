package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.GenreRepository
import com.example.cinescope.model.Genre
import com.example.cinescope.util.Validators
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

data class AdminGenresUiState(
    val items: List<Genre> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val saving: Boolean = false,
    val namaError: String? = null,
    /** Pesan sesaat untuk Snackbar. */
    val message: String? = null
)

/** Kelola Genre (REQ-GEN-1..5), khusus Admin. */
@OptIn(FlowPreview::class)
class AdminGenresViewModel(private val repository: GenreRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminGenresUiState())
    val state: StateFlow<AdminGenresUiState> = _state.asStateFlow()

    private val queryInput = MutableStateFlow("")

    init {
        viewModelScope.launch { load("") }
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

    fun retry() {
        viewModelScope.launch { load(queryInput.value.trim()) }
    }

    /** id null = genre baru. */
    fun save(id: Int?, nama: String, onSuccess: () -> Unit) {
        if (_state.value.saving) return
        val error = Validators.genreNama(nama)
        if (error != null) {
            _state.update { it.copy(namaError = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, namaError = null) }
            val result = if (id == null) repository.create(nama.trim()) else repository.update(id, nama.trim())
            when (result) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(saving = false, message = if (id == null) "Genre ditambahkan" else "Genre diperbarui")
                    }
                    onSuccess()
                    load(queryInput.value.trim())
                }
                is ApiResult.Error -> _state.update {
                    // Nama kembar (409) tampil di bawah kolom; kesalahan lain lewat Snackbar.
                    val fieldMessage = result.fieldErrors["nama"] ?: if (result.httpCode == 409) result.message else null
                    it.copy(
                        saving = false,
                        namaError = fieldMessage,
                        message = if (fieldMessage == null) result.message else null
                    )
                }
            }
        }
    }

    /** Konfirmasi hapus ditangani UI. Genre yang masih dipakai film ditolak server (409). */
    fun delete(id: Int) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            when (val result = repository.delete(id)) {
                is ApiResult.Success -> _state.update { s ->
                    s.copy(saving = false, items = s.items.filter { it.genreId != id }, message = "Genre dihapus")
                }
                is ApiResult.Error -> _state.update { it.copy(saving = false, message = result.message) }
            }
        }
    }

    fun clearNamaError() {
        _state.update { it.copy(namaError = null) }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    private suspend fun load(query: String) {
        val hadItems = _state.value.items.isNotEmpty()
        if (!hadItems) _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.list(query.ifEmpty { null })) {
            is ApiResult.Success -> _state.update { it.copy(items = result.data, loading = false, error = null) }
            is ApiResult.Error -> _state.update {
                if (hadItems) it.copy(loading = false, message = result.message)
                else it.copy(loading = false, error = result.message)
            }
        }
    }
}
