package com.example.cinescope.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.cinescope.model.Genre
import com.example.cinescope.model.Movie
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.components.ConfirmDialog
import com.example.cinescope.ui.components.EmptyState
import com.example.cinescope.ui.components.ErrorState
import com.example.cinescope.ui.components.FormTextField
import com.example.cinescope.ui.components.SearchField
import com.example.cinescope.util.formatRating
import com.example.cinescope.viewmodel.AdminMoviesViewModel

/**
 * Kelola Film: daftar + cari + hapus (dengan konfirmasi), form tambah/ubah manual (REQ-FILM-1, REQ-FILM-3),
 * dan jalan pintas ke impor TMDB. Form tampil di layar yang sama; Back dari form kembali ke daftar.
 */
@Composable
fun AdminMoviesScreen(
    factory: ViewModelProvider.Factory,
    onBack: () -> Unit,
    onOpenTmdbImport: () -> Unit
) {
    val viewModel: AdminMoviesViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val form = state.form

    BackHandler(enabled = form != null) { viewModel.closeForm() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    if (form != null) {
        MovieFormContent(
            movie = form.movie,
            genres = state.genres,
            saving = state.saving,
            errors = state.formErrors,
            snackbarHostState = snackbarHostState,
            onFieldEdited = viewModel::clearFormError,
            onBack = viewModel::closeForm,
            onSubmit = { judul, sinopsis, tahun, rating, poster, genreId ->
                viewModel.submit(form.movie?.movieId, judul, sinopsis, tahun, rating, poster, genreId)
            }
        )
    } else {
        MovieListContent(
            state = state,
            snackbarHostState = snackbarHostState,
            onBack = onBack,
            onOpenTmdbImport = onOpenTmdbImport,
            onQueryChange = viewModel::onQueryChange,
            onRetry = viewModel::retry,
            onLoadMore = viewModel::loadMore,
            onAdd = viewModel::openAdd,
            onEdit = viewModel::openEdit,
            onDelete = viewModel::delete
        )
    }
}

@Composable
private fun MovieListContent(
    state: com.example.cinescope.viewmodel.AdminMoviesUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenTmdbImport: () -> Unit,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Movie?>(null) }

    Scaffold(
        topBar = {
            AdminTopBar(
                title = "Kelola Film",
                onBack = onBack,
                actions = {
                    TextButton(
                        onClick = onOpenTmdbImport,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    ) { Text("Impor TMDB") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah film")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.saving || state.formLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
            SearchField(
                value = query,
                onValueChange = {
                    query = it
                    onQueryChange(it)
                },
                placeholder = "Cari judul film",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Box(Modifier.weight(1f)) {
                when {
                    state.loading -> CenteredLoading()
                    state.error != null && state.movies.isEmpty() ->
                        ErrorState(message = state.error.orEmpty(), onRetry = onRetry)
                    state.movies.isEmpty() -> EmptyState("Film tidak ditemukan")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.movies, key = { it.movieId }) { movie ->
                            AdminMovieCard(
                                movie = movie,
                                onEdit = { onEdit(movie.movieId) },
                                onDelete = { deleting = movie }
                            )
                        }
                        if (state.canLoadMore) {
                            item(key = "footer") {
                                LaunchedEffect(state.page) { onLoadMore() }
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    if (state.loadingMore) {
                                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                                    } else {
                                        TextButton(onClick = onLoadMore) { Text("Muat lebih banyak") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { movie ->
        ConfirmDialog(
            title = "Hapus film?",
            message = "\"${movie.judul}\" beserta watchlist dan ulasan film ini akan dihapus.",
            onConfirm = {
                onDelete(movie.movieId)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun AdminMovieCard(movie: Movie, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = "Poster ${movie.judul}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(56.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    movie.judul,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${movie.tahunRilis}  •  ${movie.genreNama ?: "-"}  •  ★ ${formatRating(movie.rating)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column {
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Ubah film") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Hapus film") }
            }
        }
    }
}

@Composable
private fun MovieFormContent(
    movie: Movie?,
    genres: List<Genre>,
    saving: Boolean,
    errors: Map<String, String>,
    snackbarHostState: SnackbarHostState,
    onFieldEdited: (String) -> Unit,
    onBack: () -> Unit,
    onSubmit: (judul: String, sinopsis: String, tahun: String, rating: String, poster: String, genreId: Int?) -> Unit
) {
    val key = movie?.movieId ?: 0
    var judul by rememberSaveable(key) { mutableStateOf(movie?.judul.orEmpty()) }
    var sinopsis by rememberSaveable(key) { mutableStateOf(movie?.sinopsis.orEmpty()) }
    var tahun by rememberSaveable(key) { mutableStateOf(movie?.tahunRilis?.toString().orEmpty()) }
    var rating by rememberSaveable(key) { mutableStateOf(movie?.let { formatRating(it.rating) }.orEmpty()) }
    var poster by rememberSaveable(key) { mutableStateOf(movie?.posterUrl.orEmpty()) }
    var genreId by rememberSaveable(key) { mutableStateOf(movie?.genreId) }

    Scaffold(
        topBar = { AdminTopBar(if (movie == null) "Tambah Film" else "Ubah Film", onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            FormTextField(
                value = judul,
                onValueChange = { judul = it; onFieldEdited("judul") },
                label = "Judul",
                error = errors["judul"]
            )
            OutlinedTextField(
                value = sinopsis,
                onValueChange = { sinopsis = it; onFieldEdited("sinopsis") },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Sinopsis") },
                minLines = 4,
                isError = errors["sinopsis"] != null,
                supportingText = errors["sinopsis"]?.let { { Text(it) } }
            )
            Spacer(Modifier.height(4.dp))
            FormTextField(
                value = tahun,
                onValueChange = { tahun = it; onFieldEdited("tahun_rilis") },
                label = "Tahun rilis",
                error = errors["tahun_rilis"],
                keyboardType = KeyboardType.Number
            )
            FormTextField(
                value = rating,
                onValueChange = { rating = it; onFieldEdited("rating") },
                label = "Rating (0 sampai 10)",
                error = errors["rating"],
                keyboardType = KeyboardType.Decimal
            )
            FormTextField(
                value = poster,
                onValueChange = { poster = it; onFieldEdited("poster_url") },
                label = "URL poster",
                error = errors["poster_url"],
                keyboardType = KeyboardType.Uri
            )
            if (poster.startsWith("http")) {
                AsyncImage(
                    model = poster,
                    contentDescription = "Pratinjau poster",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(120.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(Modifier.height(8.dp))
            }
            GenreDropdown(
                genres = genres,
                selectedId = genreId,
                onSelected = {
                    genreId = it
                    onFieldEdited("genre_id")
                },
                error = errors["genre_id"]
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onSubmit(judul, sinopsis, tahun, rating, poster, genreId) },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    Text(if (movie == null) "Simpan Film" else "Simpan Perubahan")
                }
            }
        }
    }
}
