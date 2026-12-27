package com.example.cinescope.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.local.ExportedFileInfo
import com.example.cinescope.data.local.FileResult
import com.example.cinescope.data.local.WatchlistFileStorage
import com.example.cinescope.model.WatchlistExport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OpenedFile(val title: String, val data: WatchlistExport)

data class ExportedFilesUiState(
    val files: List<ExportedFileInfo> = emptyList(),
    val loading: Boolean = true,
    val opening: Boolean = false,
    /** Isi file yang sedang dibaca (hanya untuk dilihat). */
    val opened: OpenedFile? = null,
    val message: String? = null
)

/**
 * Membaca file ekspor secara read-only (REQ-FILE-3). ViewModel ini sengaja tidak memegang
 * repository API: file yang dibuka tidak pernah mengubah watchlist di server.
 */
class ExportedFilesViewModel(private val storage: WatchlistFileStorage) : ViewModel() {

    private val _state = MutableStateFlow(ExportedFilesUiState())
    val state: StateFlow<ExportedFilesUiState> = _state.asStateFlow()

    init {
        loadFiles()
    }

    fun loadFiles() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val files = storage.listInternal()
            _state.update { it.copy(files = files, loading = false) }
        }
    }

    fun openInternal(name: String) {
        if (_state.value.opening) return
        viewModelScope.launch {
            _state.update { it.copy(opening = true) }
            show(name, storage.readInternal(name))
        }
    }

    /** Hasil OpenDocument: uri null berarti pengguna membatalkan. */
    fun openUri(uri: Uri?) {
        if (uri == null || _state.value.opening) return
        viewModelScope.launch {
            _state.update { it.copy(opening = true) }
            val name = storage.displayName(uri) ?: "File dari perangkat"
            show(name, storage.readUri(uri))
        }
    }

    fun closeViewer() {
        _state.update { it.copy(opened = null) }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    private fun show(title: String, result: FileResult<WatchlistExport>) {
        when (result) {
            is FileResult.Success -> _state.update {
                it.copy(opening = false, opened = OpenedFile(title, result.value))
            }
            // File rusak atau bukan file ekspor: pesan jelas, aplikasi tetap berjalan.
            is FileResult.Failure -> _state.update {
                it.copy(opening = false, message = "File tidak valid: ${result.message}")
            }
        }
    }
}
