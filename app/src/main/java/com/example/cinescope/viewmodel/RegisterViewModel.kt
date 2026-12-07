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

data class RegisterUiState(
    val loading: Boolean = false,
    val namaError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val message: String? = null,
    val registered: Boolean = false
)

class RegisterViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun register(nama: String, email: String, password: String) {
        if (_state.value.loading) return

        val namaError = Validators.nama(nama)
        val emailError = Validators.email(email)
        val passwordError = Validators.password(password)
        if (namaError != null || emailError != null || passwordError != null) {
            _state.value = RegisterUiState(
                namaError = namaError,
                emailError = emailError,
                passwordError = passwordError
            )
            return
        }

        viewModelScope.launch {
            _state.value = RegisterUiState(loading = true)
            _state.value = when (val result = repository.register(nama, email, password)) {
                is ApiResult.Success -> RegisterUiState(registered = true)
                is ApiResult.Error -> RegisterUiState(
                    namaError = result.fieldErrors["nama"],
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
