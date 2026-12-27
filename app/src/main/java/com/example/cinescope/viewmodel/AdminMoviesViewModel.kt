package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.MovieRepository
import com.example.cinescope.model.Genre
import com.example.cinescope.model.Movie
import com.example.cinescope.model.MovieRequest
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

/** movie null = form tambah film baru. */
data class MovieFormState(val movie: Movie?)

data class AdminMoviesUiState(
    val movies: List<Movie> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val total: Int = 0,
    /** null = tampilkan daftar; terisi = tampilkan form tambah/ubah. */
    val form: MovieFormState? = null,
    val formLoading: Boolean = false,
    val saving: Boolean = false,
    /** Kunci sama dengan nama field di server: judul, sinopsis, tahun_rilis, rating, poster_url, genre_id. */
    val formErrors: Map<String, String> = emptyMap(),
    val message: String? = null
) {
    val canLoadMore: Boolean get() = movies.size < total
}

/** Kelola Film (REQ-FILM-1..6), khusus Admin. */
@OptIn(FlowPreview::class)
class AdminMoviesViewModel(private val repository: MovieRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminMoviesUiState())
    val state: StateFlow<AdminMoviesUiState> = _state.asStateFlow()

    private val queryInput = MutableStateFlow("")

    init {
        loadGenres()
        viewModelScope.launch { loadFirstPage("") }
        viewModelScope.launch {
            queryInput
                .debounce { if (it.isBlank()) 0L else 400L }
                .map { it.trim() }
                .distinctUntilChanged()
                .drop(1)
                .collectLatest { loadFirstPage(it) }
        }
    }

    fun onQueryChange(text: String) {
        queryInput.value = text
    }

    fun retry() {
        viewModelScope.launch { loadFirstPage(queryInput.value.trim()) }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.loadingMore || !current.canLoadMore) return
        val query = queryInput.value.trim()
        viewModelScope.launch {
            _state.update { it.copy(loadingMore = true) }
            val result = repository.movies(query.ifEmpty { null }, null, current.page + 1)
            if (query != queryInput.value.trim()) {
                _state.update { it.copy(loadingMore = false) }
                return@launch
            }
            when (result) {
                is ApiResult.Success -> _state.update { s ->
                    val known = s.movies.map { it.movieId }.toSet()
                    s.copy(
                        movies = s.movies + result.data.items.filter { it.movieId !in known },
                        page = result.data.page,
                        total = result.data.total,
                        loadingMore = false
                    )
                }
                is ApiResult.Error -> _state.update { it.copy(loadingMore = false, message = result.message) }
            }
        }
    }

    /* ---------- Form ---------- */

    fun openAdd() {
        _state.update { it.copy(form = MovieFormState(null), formErrors = emptyMap()) }
    }

    /** Daftar tidak memuat sinopsis, jadi detail film diambil dulu sebelum form ditampilkan. */
    fun openEdit(movieId: Int) {
        if (_state.value.formLoading) return
        viewModelScope.launch {
            _state.update { it.copy(formLoading = true) }
            when (val result = repository.movie(movieId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(formLoading = false, form = MovieFormState(result.data), formErrors = emptyMap())
                }
                is ApiResult.Error -> _state.update { it.copy(formLoading = false, message = result.message) }
            }
        }
    }

    fun closeForm() {
        _state.update { it.copy(form = null, formErrors = emptyMap()) }
    }

    fun clearFormError(field: String) {
        _state.update { it.copy(formErrors = it.formErrors - field) }
    }

    /** movieId null = film baru. Nilai angka datang sebagai teks dari kolom form. */
    fun submit(
        movieId: Int?,
        judul: String,
        sinopsis: String,
        tahun: String,
        rating: String,
        posterUrl: String,
        genreId: Int?
    ) {
        if (_state.value.saving) return

        val errors = buildMap<String, String> {
            Validators.judul(judul)?.let { put("judul", it) }
            Validators.sinopsis(sinopsis)?.let { put("sinopsis", it) }
            Validators.tahunRilis(tahun)?.let { put("tahun_rilis", it) }
            Validators.ratingFilm(rating)?.let { put("rating", it) }
            Validators.posterUrl(posterUrl)?.let { put("poster_url", it) }
            Validators.genrePilihan(genreId)?.let { put("genre_id", it) }
        }
        if (errors.isNotEmpty() || genreId == null) {
            _state.update { it.copy(formErrors = errors) }
            return
        }

        val request = MovieRequest(
            judul = judul.trim(),
            sinopsis = sinopsis.trim(),
            tahunRilis = tahun.trim().toInt(),
            rating = rating.trim().replace(',', '.').toDouble(),
            posterUrl = posterUrl.trim(),
            genreId = genreId
        )

        viewModelScope.launch {
            _state.update { it.copy(saving = true, formErrors = emptyMap()) }
            val result = if (movieId == null) repository.create(request) else repository.update(movieId, request)
            when (result) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            saving = false,
                            form = null,
                            message = if (movieId == null) "Film ditambahkan" else "Film diperbarui"
                        )
                    }
                    loadFirstPage(queryInput.value.trim())
                }
                is ApiResult.Error -> _state.update {
                    val errs = result.fieldErrors.toMutableMap()
                    // Judul + tahun yang sama sudah ada (409): tampilkan di bawah kolom judul.
                    if (result.httpCode == 409) errs["judul"] = result.message
                    it.copy(saving = false, formErrors = errs, message = if (errs.isEmpty()) result.message else null)
                }
            }
        }
    }

    /** Konfirmasi hapus ditangani UI. Watchlist dan ulasan film ikut terhapus di server. */
    fun delete(movieId: Int) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            when (val result = repository.delete(movieId)) {
                is ApiResult.Success -> _state.update { s ->
                    s.copy(
                        saving = false,
                        movies = s.movies.filter { it.movieId != movieId },
                        total = (s.total - 1).coerceAtLeast(0),
                        message = "Film dihapus"
                    )
                }
                is ApiResult.Error -> _state.update { it.copy(saving = false, message = result.message) }
            }
        }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    private suspend fun loadFirstPage(query: String) {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.movies(query.ifEmpty { null }, null, 1)) {
            is ApiResult.Success -> _state.update {
                it.copy(movies = result.data.items, page = result.data.page, total = result.data.total, loading = false)
            }
            is ApiResult.Error -> _state.update {
                it.copy(movies = emptyList(), total = 0, loading = false, error = result.message)
            }
        }
    }

    private fun loadGenres() {
        viewModelScope.launch {
            val result = repository.genres()
            if (result is ApiResult.Success) _state.update { it.copy(genres = result.data) }
        }
    }
}
