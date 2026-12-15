package com.example.cinescope.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.local.ExportFormat
import com.example.cinescope.data.local.FileResult
import com.example.cinescope.data.local.ProfilePhotoStorage
import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.local.WatchlistFileStorage
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.AuthRepository
import com.example.cinescope.data.repository.WatchlistRepository
import com.example.cinescope.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class ExportDestination { INTERNAL, CHOSEN }

/** Permintaan membuka pemilih lokasi (CreateDocument); isi file ditahan di ViewModel. */
data class PendingSave(val fileName: String, val format: ExportFormat)

data class ProfileUiState(
    val photoFile: File? = null,
    /** Berubah setiap foto diganti, agar gambar dimuat ulang. */
    val photoVersion: Long = 0L,
    val savingPhoto: Boolean = false,
    val exporting: Boolean = false,
    val pendingSave: PendingSave? = null,
    /** Pesan sesaat untuk Snackbar. */
    val message: String? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    tokenStore: TokenStore,
    private val watchlistRepository: WatchlistRepository,
    private val photoStorage: ProfilePhotoStorage,
    private val fileStorage: WatchlistFileStorage
) : ViewModel() {

    val user: StateFlow<User?> = tokenStore.user
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _loggingOut = MutableStateFlow(false)
    val loggingOut: StateFlow<Boolean> = _loggingOut.asStateFlow()

    private var pendingContent: String? = null

    init {
        // Foto yang tersimpan dimuat ulang setiap kali pengguna login terbaca.
        viewModelScope.launch {
            tokenStore.user.collect { current ->
                val file = current?.let { photoStorage.existing(it.userId) }
                _state.update { it.copy(photoFile = file, photoVersion = file?.lastModified() ?: 0L) }
            }
        }
    }

    /* ---------- Foto profil (REQ-FILE-2) ---------- */

    fun onPhotoPicked(uri: Uri?) {
        if (uri == null) return
        val current = user.value ?: return
        if (_state.value.savingPhoto) return
        viewModelScope.launch {
            _state.update { it.copy(savingPhoto = true) }
            when (val result = photoStorage.saveFromUri(current.userId, uri)) {
                is FileResult.Success -> _state.update {
                    it.copy(
                        savingPhoto = false,
                        photoFile = result.value,
                        photoVersion = result.value.lastModified(),
                        message = "Foto profil diperbarui"
                    )
                }
                is FileResult.Failure -> _state.update {
                    it.copy(savingPhoto = false, message = result.message)
                }
            }
        }
    }

    /* ---------- Ekspor watchlist (REQ-FILE-3) ---------- */

    fun exportWatchlist(format: ExportFormat, destination: ExportDestination) {
        val current = user.value ?: return
        if (_state.value.exporting) return
        viewModelScope.launch {
            _state.update { it.copy(exporting = true) }
            when (val result = watchlistRepository.list(null)) {
                is ApiResult.Error -> _state.update { it.copy(exporting = false, message = result.message) }
                is ApiResult.Success -> {
                    if (result.data.isEmpty()) {
                        _state.update {
                            it.copy(exporting = false, message = "Watchlist masih kosong, tidak ada yang diekspor")
                        }
                        return@launch
                    }
                    val content = fileStorage.render(fileStorage.build(current, result.data), format)
                    when (destination) {
                        ExportDestination.INTERNAL -> {
                            val message = when (val saved = fileStorage.saveInternal(current.userId, content, format)) {
                                is FileResult.Success -> "Tersimpan di aplikasi: ${saved.value.name}"
                                is FileResult.Failure -> saved.message
                            }
                            _state.update { it.copy(exporting = false, message = message) }
                        }
                        ExportDestination.CHOSEN -> {
                            pendingContent = content
                            _state.update {
                                it.copy(
                                    exporting = false,
                                    pendingSave = PendingSave(
                                        fileName = fileStorage.suggestedFileName(current.userId, format),
                                        format = format
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /** UI sudah membuka pemilih lokasi. */
    fun pendingSaveLaunched() {
        _state.update { it.copy(pendingSave = null) }
    }

    /** Hasil CreateDocument: uri null berarti pengguna membatalkan. */
    fun writePending(uri: Uri?) {
        val content = pendingContent
        pendingContent = null
        if (uri == null || content == null) return
        viewModelScope.launch {
            val message = when (val result = fileStorage.writeToUri(uri, content)) {
                is FileResult.Success -> "File berhasil disimpan"
                is FileResult.Failure -> result.message
            }
            _state.update { it.copy(message = message) }
        }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    /* ---------- Logout ---------- */

    fun logout() {
        if (_loggingOut.value) return
        viewModelScope.launch {
            _loggingOut.value = true
            authRepository.logout()
            _loggingOut.value = false
        }
    }
}
