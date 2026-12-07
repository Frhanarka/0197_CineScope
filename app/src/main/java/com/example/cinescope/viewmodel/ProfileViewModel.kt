package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.repository.AuthRepository
import com.example.cinescope.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepository: AuthRepository,
    tokenStore: TokenStore
) : ViewModel() {

    val user: StateFlow<User?> = tokenStore.user
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _loggingOut = MutableStateFlow(false)
    val loggingOut: StateFlow<Boolean> = _loggingOut.asStateFlow()

    fun logout() {
        if (_loggingOut.value) return
        viewModelScope.launch {
            _loggingOut.value = true
            authRepository.logout()
            _loggingOut.value = false
        }
    }
}
