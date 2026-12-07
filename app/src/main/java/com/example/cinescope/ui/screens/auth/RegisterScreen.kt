package com.example.cinescope.ui.screens.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cinescope.ui.components.AuthColumn
import com.example.cinescope.ui.components.FormTextField
import com.example.cinescope.ui.components.PasswordField
import com.example.cinescope.viewmodel.RegisterViewModel

@Composable
fun RegisterScreen(
    factory: ViewModelProvider.Factory,
    onBackToLogin: () -> Unit,
    onRegistered: () -> Unit
) {
    val viewModel: RegisterViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var nama by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(state.registered) {
        if (state.registered) onRegistered()
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    val submit = {
        focusManager.clearFocus()
        viewModel.register(nama, email, password)
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        AuthColumn(padding) {
            Text(
                "Buat Akun",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Daftar untuk menyimpan watchlist dan menulis ulasan",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))

            FormTextField(
                value = nama,
                onValueChange = { nama = it },
                label = "Nama",
                error = state.namaError
            )
            Spacer(Modifier.height(4.dp))
            FormTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                error = state.emailError,
                keyboardType = KeyboardType.Email
            )
            Spacer(Modifier.height(4.dp))
            PasswordField(
                value = password,
                onValueChange = { password = it },
                label = "Password (minimal 6 karakter)",
                error = state.passwordError,
                onDone = { submit() }
            )
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { submit() },
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text("Daftar")
                }
            }
            TextButton(onClick = onBackToLogin, enabled = !state.loading) {
                Text("Sudah punya akun? Masuk")
            }
        }
    }
}
