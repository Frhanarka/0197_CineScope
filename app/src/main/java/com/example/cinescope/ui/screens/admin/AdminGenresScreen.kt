package com.example.cinescope.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cinescope.model.Genre
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.components.ConfirmDialog
import com.example.cinescope.ui.components.EmptyState
import com.example.cinescope.ui.components.ErrorState
import com.example.cinescope.ui.components.SearchField
import com.example.cinescope.viewmodel.AdminGenresViewModel

/** Kelola Genre: tambah, lihat, ubah, hapus (dengan konfirmasi), dan cari (REQ-GEN-1..5). */
@Composable
fun AdminGenresScreen(
    factory: ViewModelProvider.Factory,
    onBack: () -> Unit
) {
    val viewModel: AdminGenresViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Genre?>(null) }
    var deleting by remember { mutableStateOf<Genre?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = { AdminTopBar("Kelola Genre", onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                viewModel.clearNamaError()
                showAdd = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah genre")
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
                placeholder = "Cari genre",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Box(Modifier.weight(1f)) {
                when {
                    state.loading -> CenteredLoading()
                    state.error != null && state.items.isEmpty() ->
                        ErrorState(message = state.error.orEmpty(), onRetry = viewModel::retry)
                    state.items.isEmpty() -> EmptyState(
                        if (query.isBlank()) "Belum ada genre" else "Genre tidak ditemukan"
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.items, key = { it.genreId }) { genre ->
                            Card(Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        genre.nama,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        viewModel.clearNamaError()
                                        editing = genre
                                    }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Ubah genre")
                                    }
                                    IconButton(onClick = { deleting = genre }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Hapus genre")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        GenreDialog(
            initial = null,
            saving = state.saving,
            error = state.namaError,
            onNamaChange = viewModel::clearNamaError,
            onDismiss = { showAdd = false },
            onSave = { nama -> viewModel.save(null, nama) { showAdd = false } }
        )
    }
    editing?.let { genre ->
        GenreDialog(
            initial = genre,
            saving = state.saving,
            error = state.namaError,
            onNamaChange = viewModel::clearNamaError,
            onDismiss = { editing = null },
            onSave = { nama -> viewModel.save(genre.genreId, nama) { editing = null } }
        )
    }
    deleting?.let { genre ->
        ConfirmDialog(
            title = "Hapus genre?",
            message = "Genre \"${genre.nama}\" akan dihapus. Genre yang masih dipakai film tidak dapat dihapus.",
            onConfirm = {
                viewModel.delete(genre.genreId)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun GenreDialog(
    initial: Genre?,
    saving: Boolean,
    error: String?,
    onNamaChange: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var nama by rememberSaveable { mutableStateOf(initial?.nama.orEmpty()) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (initial == null) "Tambah Genre" else "Ubah Genre") },
        text = {
            OutlinedTextField(
                value = nama,
                onValueChange = {
                    nama = it
                    onNamaChange()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nama genre") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } }
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(nama) }, enabled = !saving) {
                Text(if (saving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Batal") } }
    )
}
