package com.example.cinescope.ui.screens.detail

import com.example.cinescope.ui.components.RatingBadge
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.cinescope.ui.components.cineTopBarColors
import com.example.cinescope.model.Movie
import com.example.cinescope.model.Review
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.components.ConfirmDialog
import com.example.cinescope.ui.components.ErrorState
import com.example.cinescope.ui.components.RatingSelector
import com.example.cinescope.ui.components.SearchField
import com.example.cinescope.util.formatRating
import com.example.cinescope.util.formatTanggal
import com.example.cinescope.viewmodel.MovieDetailViewModel
import kotlinx.coroutines.launch

// Posisi item formulir ulasan di LazyColumn (dipakai untuk menggulir saat "Ubah").
private const val REVIEW_FORM_INDEX = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailScreen(
    factory: ViewModelProvider.Factory,
    onBack: () -> Unit
) {
    val viewModel: MovieDetailViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Formulir ulasan: editingId null = ulasan baru.
    var formIsi by rememberSaveable { mutableStateOf("") }
    var formRating by rememberSaveable { mutableStateOf(0) }
    var editingId by rememberSaveable { mutableStateOf<Int?>(null) }
    var reviewQuery by rememberSaveable { mutableStateOf("") }
    var reviewToDelete by remember { mutableStateOf<Review?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    val currentUser = state.currentUser
    val isAdmin = currentUser?.isAdmin == true

    Scaffold(
        topBar = {
            TopAppBar(
                colors = cineTopBarColors(),
                title = { Text("Detail Film") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val movie = state.movie
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.loading -> CenteredLoading()
                movie == null -> ErrorState(
                    message = state.error ?: "Film tidak ditemukan",
                    onRetry = viewModel::load
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "info") { MovieInfo(movie) }
                    item(key = "watchlist") {
                        Button(
                            onClick = viewModel::addToWatchlist,
                            enabled = !state.addingToWatchlist,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.addingToWatchlist) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = LocalContentColor.current
                                )
                            } else {
                                Text("Tambah ke Watchlist")
                            }
                        }
                    }
                    item(key = "reviews-header") {
                        Column {
                            HorizontalDivider()
                            Text(
                                "Ulasan (${state.reviews.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                    item(key = "review-form") {
                        ReviewForm(
                            isi = formIsi,
                            onIsiChange = {
                                formIsi = it
                                viewModel.clearReviewErrors()
                            },
                            rating = formRating,
                            onRatingChange = {
                                formRating = it
                                viewModel.clearReviewErrors()
                            },
                            isiError = state.reviewIsiError,
                            ratingError = state.reviewRatingError,
                            editing = editingId != null,
                            saving = state.reviewSaving,
                            onSubmit = {
                                viewModel.submitReview(editingId, formIsi, formRating) {
                                    formIsi = ""
                                    formRating = 0
                                    editingId = null
                                }
                            },
                            onCancel = {
                                formIsi = ""
                                formRating = 0
                                editingId = null
                                viewModel.clearReviewErrors()
                            }
                        )
                    }
                    item(key = "review-search") {
                        SearchField(
                            value = reviewQuery,
                            onValueChange = {
                                reviewQuery = it
                                viewModel.onReviewQueryChange(it)
                            },
                            placeholder = "Cari kata kunci di ulasan"
                        )
                    }
                    when {
                        state.reviewsLoading -> item(key = "reviews-loading") {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                            }
                        }
                        state.reviewsError != null -> item(key = "reviews-error") {
                            Column {
                                Text(state.reviewsError.orEmpty())
                                TextButton(onClick = viewModel::refreshReviews) { Text("Coba lagi") }
                            }
                        }
                        state.reviews.isEmpty() -> item(key = "reviews-empty") {
                            Text(
                                if (reviewQuery.isBlank()) "Belum ada ulasan" else "Ulasan tidak ditemukan",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> items(state.reviews, key = { it.reviewId }) { review ->
                            val isOwner = currentUser != null && review.userId == currentUser.userId
                            ReviewItem(
                                review = review,
                                canEdit = isOwner,
                                canDelete = isOwner || isAdmin,
                                onEdit = {
                                    editingId = review.reviewId
                                    formIsi = review.isi
                                    formRating = review.rating
                                    viewModel.clearReviewErrors()
                                    scope.launch { listState.animateScrollToItem(REVIEW_FORM_INDEX) }
                                },
                                onDelete = { reviewToDelete = review }
                            )
                        }
                    }
                }
            }
        }
    }

    reviewToDelete?.let { review ->
        ConfirmDialog(
            title = "Hapus ulasan?",
            message = "Ulasan ini akan dihapus secara permanen.",
            onConfirm = {
                if (editingId == review.reviewId) {
                    formIsi = ""
                    formRating = 0
                    editingId = null
                }
                viewModel.deleteReview(review.reviewId)
                reviewToDelete = null
            },
            onDismiss = { reviewToDelete = null }
        )
    }
}

@Composable
private fun MovieInfo(movie: Movie) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = movie.posterUrl,
                contentDescription = "Poster ${movie.judul}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(200.dp)
                    .aspectRatio(2f / 3f)
                    .shadow(10.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            movie.judul,
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            InfoPill(
                text = movie.genreNama ?: "-",
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer
            )
            InfoPill(
                text = "${movie.tahunRilis}",
                container = MaterialTheme.colorScheme.surfaceVariant,
                content = MaterialTheme.colorScheme.onSurfaceVariant
            )
            RatingBadge(rating = movie.rating)
        }
        Spacer(Modifier.height(16.dp))
        Text("Sinopsis", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(movie.sinopsis ?: "-", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun InfoPill(text: String, container: Color, content: Color) {
    Surface(shape = RoundedCornerShape(50), color = container, contentColor = content) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun ReviewForm(
    isi: String,
    onIsiChange: (String) -> Unit,
    rating: Int,
    onRatingChange: (Int) -> Unit,
    isiError: String?,
    ratingError: String?,
    editing: Boolean,
    saving: Boolean,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(
                if (editing) "Ubah ulasan Anda" else "Tulis ulasan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            RatingSelector(value = rating, onValueChange = onRatingChange)
            if (ratingError != null) {
                Text(
                    ratingError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = isi,
                onValueChange = onIsiChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Ulasan") },
                minLines = 3,
                isError = isiError != null,
                supportingText = isiError?.let { { Text(it) } }
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editing) {
                    TextButton(onClick = onCancel, enabled = !saving) { Text("Batal") }
                    Spacer(Modifier.width(8.dp))
                }
                Button(onClick = onSubmit, enabled = !saving) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = LocalContentColor.current
                        )
                    } else {
                        Text(if (editing) "Simpan" else "Kirim")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewItem(
    review: Review,
    canEdit: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar berisi huruf pertama nama penulis.
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        review.nama.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(review.nama, style = MaterialTheme.typography.titleSmall)
                    Text(
                        formatTanggal(review.tanggal),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "★ ${review.rating}/5",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (canEdit) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Ubah ulasan")
                    }
                }
                if (canDelete) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Hapus ulasan")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(review.isi, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
