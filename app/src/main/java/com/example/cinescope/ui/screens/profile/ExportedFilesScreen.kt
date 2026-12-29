package com.example.cinescope.ui.screens.profile

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cinescope.ui.components.cineTopBarColors
import com.example.cinescope.data.local.ExportedFileInfo
import com.example.cinescope.model.WatchlistExport
import com.example.cinescope.model.WatchlistExportItem
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.util.formatDateTime
import com.example.cinescope.util.formatFileSize
import com.example.cinescope.viewmodel.ExportedFilesViewModel

/**
 * Daftar file ekspor di penyimpanan aplikasi + pilihan file dari perangkat (OpenDocument).
 * File yang dibuka hanya ditampilkan (read-only); watchlist di server tidak berubah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportedFilesScreen(
    factory: ViewModelProvider.Factory,
    onBack: () -> Unit
) {
    val viewModel: ExportedFilesViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val opened = state.opened

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> viewModel.openUri(uri) }

    // Tombol Back dari tampilan isi file kembali ke daftar, bukan keluar layar.
    BackHandler(enabled = opened != null) { viewModel.closeViewer() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = cineTopBarColors(),
                title = {
                    Text(
                        opened?.title ?: "File Ekspor",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (opened != null) viewModel.closeViewer() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (opened != null) {
                FileViewer(opened.data)
            } else {
                Column(Modifier.fillMaxSize()) {
                    if (state.opening) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Button(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        enabled = !state.opening,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text("Pilih file dari perangkat")
                    }
                    when {
                        state.loading -> CenteredLoading()
                        state.files.isEmpty() -> Box(
                            Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                        ) {
                            Text(
                                "Belum ada file ekspor di penyimpanan aplikasi. " +
                                    "Anda tetap bisa memilih file .json atau .txt dari perangkat.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.files, key = { it.name }) { file ->
                                FileCard(file = file, onClick = { viewModel.openInternal(file.name) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileCard(file: ExportedFileInfo, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(
                file.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${file.format.label}  •  ${formatFileSize(file.sizeBytes)}  •  ${formatDateTime(file.lastModified)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FileViewer(data: WatchlistExport) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Pengguna: ${data.user.ifBlank { "-" }}")
                    Text("Diekspor: ${data.exportedAt.ifBlank { "-" }}")
                    Text("Jumlah film: ${data.items.size}")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Hanya baca. Membuka file ini tidak mengubah watchlist Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (data.items.isEmpty()) {
            item { Text("File ini tidak berisi film.") }
        } else {
            items(data.items) { item -> ExportedItemCard(item) }
        }
    }
}

@Composable
private fun ExportedItemCard(item: WatchlistExportItem) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "${item.judul} (${item.tahunRilis})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                item.status,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (!item.catatan.isNullOrBlank()) {
                Text(item.catatan, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
