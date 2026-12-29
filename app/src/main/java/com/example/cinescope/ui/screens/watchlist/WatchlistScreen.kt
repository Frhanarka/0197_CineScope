package com.example.cinescope.ui.screens.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.cinescope.model.WatchlistItem
import com.example.cinescope.model.WatchlistStatus
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.components.ConfirmDialog
import com.example.cinescope.ui.components.EmptyState
import com.example.cinescope.ui.components.ErrorState
import com.example.cinescope.ui.components.SearchField
import com.example.cinescope.util.formatRating
import com.example.cinescope.viewmodel.WatchlistViewModel

@Composable
fun WatchlistScreen(
    factory: ViewModelProvider.Factory,
    onMovieClick: (Int) -> Unit
) {
    val viewModel: WatchlistViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<WatchlistItem?>(null) }
    var deleting by remember { mutableStateOf<WatchlistItem?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Setiap layar ini tampil lagi (mis. setelah menambah film dari halaman detail), data dimuat ulang.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                "Watchlist",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)
            )
            SearchField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.onQueryChange(it)
                },
                placeholder = "Cari judul di watchlist",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Box(Modifier.weight(1f)) {
                when {
                    state.loading -> CenteredLoading()
                    state.error != null && state.items.isEmpty() ->
                        ErrorState(message = state.error.orEmpty(), onRetry = viewModel::refresh)
                    state.items.isEmpty() -> EmptyState(
                        if (query.isBlank()) {
                            "Watchlist masih kosong. Tambahkan film dari halaman detail."
                        } else {
                            "Film tidak ditemukan di watchlist"
                        }
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.items, key = { it.watchlistId }) { item ->
                            WatchlistCard(
                                item = item,
                                onClick = { onMovieClick(item.movieId) },
                                onEdit = { editing = item },
                                onDelete = { deleting = item }
                            )
                        }
                    }
                }
            }
        }
    }

    editing?.let { item ->
        EditWatchlistDialog(
            item = item,
            saving = state.saving,
            onDismiss = { editing = null },
            onSave = { status, catatan ->
                viewModel.updateItem(item.watchlistId, status, catatan) { editing = null }
            }
        )
    }

    deleting?.let { item ->
        ConfirmDialog(
            title = "Hapus dari watchlist?",
            message = "\"${item.judul}\" akan dihapus dari watchlist Anda.",
            onConfirm = {
                viewModel.deleteItem(item.watchlistId)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun WatchlistCard(
    item: WatchlistItem,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp)) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = "Poster ${item.judul}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    item.judul,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${item.tahunRilis}  •  ★ ${formatRating(item.rating)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                StatusPill(item.status)
                if (!item.catatan.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        item.catatan,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Ubah status dan catatan")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus dari watchlist")
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val watched = status == WatchlistStatus.WATCHED
    Surface(
        shape = RoundedCornerShape(50),
        color = if (watched) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            status,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (watched) MaterialTheme.colorScheme.onTertiaryContainer
            else MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun EditWatchlistDialog(
    item: WatchlistItem,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (status: String, catatan: String) -> Unit
) {
    var status by rememberSaveable { mutableStateOf(item.status) }
    var catatan by rememberSaveable { mutableStateOf(item.catatan.orEmpty()) }
    val tooLong = catatan.length > 1000

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(item.judul, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                Text("Status", style = MaterialTheme.typography.labelLarge)
                listOf(WatchlistStatus.WANT, WatchlistStatus.WATCHED).forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { status = option },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = status == option, onClick = { status = option })
                        Text(option)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = catatan,
                    onValueChange = { catatan = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan (opsional)") },
                    minLines = 3,
                    isError = tooLong,
                    supportingText = {
                        Text(if (tooLong) "Catatan maksimal 1000 karakter" else "${catatan.length}/1000")
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(status, catatan) },
                enabled = !saving && !tooLong
            ) {
                Text(if (saving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Batal") }
        }
    )
}
