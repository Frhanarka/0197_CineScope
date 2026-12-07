package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.AuthRepository
import com.example.cinescope.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val loading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    /** Pesan umum (mis. "Email atau password salah", gagal koneksi) untuk Snackbar. */
    val message: String? = null
)

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        if (_state.value.loading) return

        val emailError = Validators.email(email)
        val passwordError = if (password.isEmpty()) "Password wajib diisi" else null
        if (emailError != null || passwordError != null) {
            _state.value = LoginUiState(emailError = emailError, passwordError = passwordError)
            return
        }

        viewModelScope.launch {
            _state.value = LoginUiState(loading = true)
            _state.value = when (val result = repository.login(email, password)) {
                // Berhasil: sesi tersimpan, navigasi ke Beranda dilakukan otomatis oleh perubahan sesi.
                is ApiResult.Success -> LoginUiState()
                is ApiResult.Error -> LoginUiState(
                    emailError = result.fieldErrors["email"],
                    passwordError = result.fieldErrors["password"],
                    message = result.message
                )
            }
        }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }
}
