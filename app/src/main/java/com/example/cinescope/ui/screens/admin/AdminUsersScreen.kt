package com.example.cinescope.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cinescope.model.User
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.components.ConfirmDialog
import com.example.cinescope.ui.components.EmptyState
import com.example.cinescope.ui.components.ErrorState
import com.example.cinescope.ui.components.FormTextField
import com.example.cinescope.ui.components.PasswordField
import com.example.cinescope.ui.components.SearchField
import com.example.cinescope.viewmodel.AdminUsersViewModel

private val ROLES = listOf("User", "Admin")

/** Kelola Pengguna: tambah, lihat, ubah (termasuk role), hapus, dan cari (REQ-USR-1..6). */
@Composable
fun AdminUsersScreen(
    factory: ViewModelProvider.Factory,
    onBack: () -> Unit
) {
    val viewModel: AdminUsersViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<User?>(null) }
    var deleting by remember { mutableStateOf<User?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = { AdminTopBar("Kelola Pengguna", onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                viewModel.clearFieldErrors()
                showAdd = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah pengguna")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            SearchField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.onQueryChange(it)
                },
                placeholder = "Cari nama atau email",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Box(Modifier.weight(1f)) {
                when {
                    state.loading -> CenteredLoading()
                    state.error != null && state.items.isEmpty() ->
                        ErrorState(message = state.error.orEmpty(), onRetry = viewModel::retry)
                    state.items.isEmpty() -> EmptyState("Pengguna tidak ditemukan")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.items, key = { it.userId }) { user ->
                            UserCard(
                                user = user,
                                isSelf = user.userId == state.currentUserId,
                                onEdit = {
                                    viewModel.clearFieldErrors()
                                    editing = user
                                },
                                onDelete = { deleting = user }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        UserDialog(
            initial = null,
            saving = state.saving,
            errors = state.fieldErrors,
            onChange = viewModel::clearFieldErrors,
            onDismiss = { showAdd = false },
            onSave = { nama, email, role, password ->
                viewModel.save(null, nama, email, role, password) { showAdd = false }
            }
        )
    }
    editing?.let { user ->
        UserDialog(
            initial = user,
            saving = state.saving,
            errors = state.fieldErrors,
            onChange = viewModel::clearFieldErrors,
            onDismiss = { editing = null },
            onSave = { nama, email, role, password ->
                viewModel.save(user.userId, nama, email, role, password) { editing = null }
            }
        )
    }
    deleting?.let { user ->
        ConfirmDialog(
            title = "Hapus pengguna?",
            message = "Akun \"${user.nama}\" beserta watchlist dan ulasannya akan dihapus.",
            onConfirm = {
                viewModel.delete(user.userId)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun UserCard(user: User, isSelf: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    user.nama + if (isSelf) " (Anda)" else "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    user.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                RolePill(user.role)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Ubah pengguna")
            }
            // Admin tidak dapat menghapus akunnya sendiri (REQ-USR-4).
            if (!isSelf) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus pengguna")
                }
            }
        }
    }
}

@Composable
private fun RolePill(role: String) {
    val admin = role == "Admin"
    Surface(
        shape = RoundedCornerShape(50),
        color = if (admin) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            role,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (admin) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun UserDialog(
    initial: User?,
    saving: Boolean,
    errors: Map<String, String>,
    onChange: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (nama: String, email: String, role: String, password: String) -> Unit
) {
    var nama by rememberSaveable { mutableStateOf(initial?.nama.orEmpty()) }
    var email by rememberSaveable { mutableStateOf(initial?.email.orEmpty()) }
    var role by rememberSaveable { mutableStateOf(initial?.role ?: "User") }
    var password by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (initial == null) "Tambah Pengguna" else "Ubah Pengguna") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FormTextField(
                    value = nama,
                    onValueChange = { nama = it; onChange() },
                    label = "Nama",
                    error = errors["nama"]
                )
                FormTextField(
                    value = email,
                    onValueChange = { email = it; onChange() },
                    label = "Email",
                    error = errors["email"],
                    keyboardType = KeyboardType.Email
                )
                PasswordField(
                    value = password,
                    onValueChange = { password = it; onChange() },
                    label = if (initial == null) "Password (minimal 6 karakter)" else "Password baru (kosong = tidak diubah)",
                    error = errors["password"]
                )
                Text("Role", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                ROLES.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { role = option },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = role == option, onClick = { role = option })
                        Text(option)
                    }
                }
                errors["role"]?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(nama, email, role, password) }, enabled = !saving) {
                Text(if (saving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Batal") } }
    )
}
