package com.example.cinescope.ui.screens.admin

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.cinescope.model.TmdbCandidate
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.components.EmptyState
import com.example.cinescope.ui.components.ErrorState
import com.example.cinescope.ui.components.SearchField
import com.example.cinescope.util.formatRating
import com.example.cinescope.viewmodel.TmdbImportViewModel

/**
 * Impor film dari TMDB (khusus Admin). Tanpa kata kunci = film populer; dengan kata kunci = hasil pencarian.
 * Data film tetap disimpan di PostgreSQL; aplikasi hanya berbicara dengan backend.
 */
@Composable
fun TmdbImportScreen(
    factory: ViewModelProvider.Factory,
    onBack: () -> Unit
) {
    val viewModel: TmdbImportViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        topBar = { AdminTopBar("Impor dari TMDB", onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SearchField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.onQueryChange(it)
                },
                placeholder = "Cari judul di TMDB (kosong = film populer)",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Box(Modifier.weight(1f)) {
                when {
                    state.loading -> CenteredLoading()
                    state.error != null && state.items.isEmpty() ->
                        ErrorState(message = state.error.orEmpty(), onRetry = viewModel::retry)
                    state.items.isEmpty() -> EmptyState("Film tidak ditemukan di TMDB")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.items, key = { it.tmdbId }) { candidate ->
                            CandidateCard(
                                candidate = candidate,
                                imported = candidate.tmdbId in state.importedIds,
                                importing = state.importingId == candidate.tmdbId,
                                busy = state.importingId != null,
                                onImport = { viewModel.importMovie(candidate) }
                            )
                        }
                        if (state.canLoadMore) {
                            item(key = "footer") {
                                LaunchedEffect(state.page) { viewModel.loadMore() }
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    if (state.loadingMore) {
                                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                                    } else {
                                        TextButton(onClick = viewModel::loadMore) { Text("Muat lebih banyak") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.needsGenre?.let { candidate ->
        AlertDialog(
            onDismissRequest = viewModel::dismissGenreChooser,
            title = { Text("Pilih genre") },
            text = {
                Column {
                    Text(
                        "Genre TMDB (${candidate.genreNames.joinToString(", ").ifEmpty { "tidak ada" }}) " +
                            "tidak cocok dengan genre di database. Pilih genre untuk \"${candidate.judul}\":",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        state.genres.forEach { genre ->
                            Text(
                                genre.nama,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.importMovie(candidate, genre.genreId) }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = viewModel::dismissGenreChooser) { Text("Batal") } }
        )
    }
}

@Composable
private fun CandidateCard(
    candidate: TmdbCandidate,
    imported: Boolean,
    importing: Boolean,
    busy: Boolean,
    onImport: () -> Unit
) {
    // Server menolak film tanpa poster atau tanggal rilis (kolom wajib di database).
    val importable = candidate.posterUrl != null && candidate.tahunRilis != null

    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(10.dp)) {
            Box(
                Modifier
                    .width(64.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (candidate.posterUrl != null) {
                    AsyncImage(
                        model = candidate.posterUrl,
                        contentDescription = "Poster ${candidate.judul}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Tanpa poster", style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    candidate.judul,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${candidate.tahunRilis ?: "-"}  •  ★ ${formatRating(candidate.rating)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (candidate.genreNames.isNotEmpty()) {
                    Text(
                        candidate.genreNames.joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                when {
                    imported -> Text(
                        "Sudah ada di katalog",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    !importable -> Text(
                        "Tidak dapat diimpor (poster atau tanggal rilis tidak ada)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    else -> Button(onClick = onImport, enabled = !busy) {
                        if (importing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = LocalContentColor.current
                            )
                        } else {
                            Text("Impor")
                        }
                    }
                }
            }
        }
    }
}
