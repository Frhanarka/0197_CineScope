package com.example.cinescope.ui.screens.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cinescope.viewmodel.ProfileViewModel

/** Versi awal: nama, email, role (REQ-FILE-1) dan logout. Foto dan file lokal ditambah di langkah 5. */
@Composable
fun ProfileScreen(factory: ViewModelProvider.Factory) {
    val viewModel: ProfileViewModel = viewModel(factory = factory)
    val user by viewModel.user.collectAsStateWithLifecycle()
    val loggingOut by viewModel.loggingOut.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
        ) {
            Text("Profil", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    ProfileRow("Nama", user?.nama ?: "-")
                    Spacer(Modifier.height(12.dp))
                    ProfileRow("Email", user?.email ?: "-")
                    Spacer(Modifier.height(12.dp))
                    ProfileRow("Role", user?.role ?: "-")
                }
            }

            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = { viewModel.logout() },
                enabled = !loggingOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (loggingOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text("Keluar")
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
