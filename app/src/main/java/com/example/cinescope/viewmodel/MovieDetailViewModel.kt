package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.MovieRepository
import com.example.cinescope.data.repository.ReviewRepository
import com.example.cinescope.data.repository.WatchlistRepository
import com.example.cinescope.model.Movie
import com.example.cinescope.model.Review
import com.example.cinescope.model.User
import com.example.cinescope.util.Validators
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MovieDetailUiState(
    val loading: Boolean = true,
    val movie: Movie? = null,
    val error: String? = null,
    val currentUser: User? = null,
    val addingToWatchlist: Boolean = false,

    val reviews: List<Review> = emptyList(),
    val reviewsLoading: Boolean = true,
    val reviewsError: String? = null,
    val reviewSaving: Boolean = false,
    val reviewIsiError: String? = null,
    val reviewRatingError: String? = null,

    /** Pesan sesaat untuk Snackbar. */
    val message: String? = null
)

@OptIn(FlowPreview::class)
class MovieDetailViewModel(
    private val movieId: Int,
    private val movieRepository: MovieRepository,
    private val reviewRepository: ReviewRepository,
    private val watchlistRepository: WatchlistRepository,
    tokenStore: TokenStore
) : ViewModel() {

    private val _state = MutableStateFlow(MovieDetailUiState())
    val state: StateFlow<MovieDetailUiState> = _state.asStateFlow()

    private val reviewQuery = MutableStateFlow("")

    init {
        // Pengguna yang login: menentukan tombol Ubah/Hapus pada ulasan.
        viewModelScope.launch {
            tokenStore.user.collect { user -> _state.update { it.copy(currentUser = user) } }
        }
        // Pencarian ulasan (REQ-REV-5), ditunda 400 ms setelah berhenti mengetik.
        viewModelScope.launch {
            reviewQuery
                .debounce { if (it.isBlank()) 0L else 400L }
                .map { it.trim() }
                .distinctUntilChanged()
                .drop(1)
                .collectLatest { loadReviews(it) }
        }
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            when (val result = movieRepository.movie(movieId)) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, movie = result.data) }
                is ApiResult.Error -> _state.update { it.copy(loading = false, error = result.message) }
            }
        }
        refreshReviews()
    }

    fun refreshReviews() {
        viewModelScope.launch { loadReviews(reviewQuery.value.trim()) }
    }

    fun onReviewQueryChange(text: String) {
        reviewQuery.value = text
    }

    /** REQ-WL-1 dan REQ-WL-6: pesan "Film sudah ada di watchlist" datang dari server. */
    fun addToWatchlist() {
        if (_state.value.addingToWatchlist) return
        viewModelScope.launch {
            _state.update { it.copy(addingToWatchlist = true) }
            val message = when (val result = watchlistRepository.add(movieId)) {
                is ApiResult.Success -> "Ditambahkan ke watchlist"
                is ApiResult.Error -> result.message
            }
            _state.update { it.copy(addingToWatchlist = false, message = message) }
        }
    }

    /** REQ-REV-1 (reviewId null = ulasan baru) dan REQ-REV-3 (reviewId terisi = ubah ulasan sendiri). */
    fun submitReview(reviewId: Int?, isi: String, rating: Int, onSuccess: () -> Unit) {
        if (_state.value.reviewSaving) return

        val isiError = Validators.reviewText(isi)
        val ratingError = Validators.rating(rating)
        if (isiError != null || ratingError != null) {
            _state.update { it.copy(reviewIsiError = isiError, reviewRatingError = ratingError) }
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(reviewSaving = true, reviewIsiError = null, reviewRatingError = null)
            }
            val result = if (reviewId == null) {
                reviewRepository.add(movieId, isi.trim(), rating)
            } else {
                reviewRepository.update(reviewId, isi.trim(), rating)
            }
            when (result) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            reviewSaving = false,
                            message = if (reviewId == null) "Ulasan dikirim" else "Ulasan diperbarui"
                        )
                    }
                    onSuccess()
                    refreshReviews()
                }
                is ApiResult.Error -> _state.update {
                    it.copy(
                        reviewSaving = false,
                        reviewIsiError = result.fieldErrors["isi"],
                        reviewRatingError = result.fieldErrors["rating"],
                        message = result.message
                    )
                }
            }
        }
    }

    /** REQ-REV-4: pemilik atau Admin (konfirmasi ditangani UI sebelum memanggil ini). */
    fun deleteReview(reviewId: Int) {
        viewModelScope.launch {
            when (val result = reviewRepository.delete(reviewId)) {
                is ApiResult.Success -> {
                    _state.update { s ->
                        s.copy(
                            reviews = s.reviews.filter { it.reviewId != reviewId },
                            message = "Ulasan dihapus"
                        )
                    }
                }
                is ApiResult.Error -> _state.update { it.copy(message = result.message) }
            }
        }
    }

    fun clearReviewErrors() {
        _state.update { it.copy(reviewIsiError = null, reviewRatingError = null) }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    private suspend fun loadReviews(query: String) {
        val hadReviews = _state.value.reviews.isNotEmpty()
        if (!hadReviews) _state.update { it.copy(reviewsLoading = true, reviewsError = null) }

        when (val result = reviewRepository.reviews(movieId, query.ifEmpty { null })) {
            is ApiResult.Success -> _state.update {
                it.copy(reviews = result.data, reviewsLoading = false, reviewsError = null)
            }
            is ApiResult.Error -> _state.update {
                if (hadReviews) it.copy(reviewsLoading = false, message = result.message)
                else it.copy(reviewsLoading = false, reviewsError = result.message)
            }
        }
    }
}
