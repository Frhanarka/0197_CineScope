package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.UserRepository
import com.example.cinescope.model.User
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

data class AdminUsersUiState(
    val items: List<User> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val saving: Boolean = false,
    /** Kunci: nama, email, password, role (sama dengan nama field di server). */
    val fieldErrors: Map<String, String> = emptyMap(),
    /** Untuk menyembunyikan tombol hapus pada akun sendiri (REQ-USR-4). */
    val currentUserId: Int? = null,
    val message: String? = null
)

/** Kelola Pengguna (REQ-USR-1..6), khusus Admin. */
@OptIn(FlowPreview::class)
class AdminUsersViewModel(
    private val repository: UserRepository,
    private val tokenStore: TokenStore
) : ViewModel() {

    private val _state = MutableStateFlow(AdminUsersUiState())
    val state: StateFlow<AdminUsersUiState> = _state.asStateFlow()

    private val queryInput = MutableStateFlow("")

    init {
        viewModelScope.launch {
            tokenStore.user.collect { user -> _state.update { it.copy(currentUserId = user?.userId) } }
        }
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

    /** id null = pengguna baru (password wajib); id terisi = ubah (password opsional). */
    fun save(id: Int?, nama: String, email: String, role: String, password: String, onSuccess: () -> Unit) {
        if (_state.value.saving) return

        val errors = buildMap<String, String> {
            Validators.nama(nama)?.let { put("nama", it) }
            Validators.email(email)?.let { put("email", it) }
            Validators.passwordUser(password, required = id == null)?.let { put("password", it) }
        }
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, fieldErrors = emptyMap()) }
            val result = if (id == null) {
                repository.create(nama.trim(), email.trim(), password, role)
            } else {
                repository.update(id, nama.trim(), email.trim(), role, password.ifEmpty { null })
            }
            when (result) {
                is ApiResult.Success -> {
                    // Jika Admin mengubah akunnya sendiri, data sesi di perangkat ikut diperbarui.
                    if (result.data.userId == _state.value.currentUserId) tokenStore.updateUser(result.data)
                    _state.update {
                        it.copy(saving = false, message = if (id == null) "Pengguna ditambahkan" else "Pengguna diperbarui")
                    }
                    onSuccess()
                    load(queryInput.value.trim())
                }
                is ApiResult.Error -> _state.update {
                    val errs = result.fieldErrors.toMutableMap()
                    if (result.httpCode == 409 && "email" !in errs) errs["email"] = result.message
                    it.copy(saving = false, fieldErrors = errs, message = if (errs.isEmpty()) result.message else null)
                }
            }
        }
    }

    /** Konfirmasi hapus ditangani UI. Server menolak penghapusan akun sendiri. */
    fun delete(id: Int) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            when (val result = repository.delete(id)) {
                is ApiResult.Success -> _state.update { s ->
                    s.copy(saving = false, items = s.items.filter { it.userId != id }, message = "Pengguna dihapus")
                }
                is ApiResult.Error -> _state.update { it.copy(saving = false, message = result.message) }
            }
        }
    }

    fun clearFieldErrors() {
        _state.update { it.copy(fieldErrors = emptyMap()) }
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
