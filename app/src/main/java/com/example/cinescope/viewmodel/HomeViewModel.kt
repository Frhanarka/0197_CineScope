package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.MovieRepository
import com.example.cinescope.model.Genre
import com.example.cinescope.model.Movie
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val movies: List<Movie> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val selectedGenreId: Int? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    /** Pesan sesaat untuk Snackbar (mis. gagal memuat halaman berikutnya). */
    val message: String? = null,
    val page: Int = 1,
    val total: Int = 0,
    /** Nama depan pengguna untuk sapaan di Beranda. */
    val userName: String = ""
) {
    val canLoadMore: Boolean get() = movies.size < total
}

@OptIn(FlowPreview::class)
class HomeViewModel(
    private val repository: MovieRepository,
    tokenStore: TokenStore
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val queryInput = MutableStateFlow("")
    private val genreInput = MutableStateFlow<Int?>(null)

    init {
        viewModelScope.launch {
            tokenStore.user.collect { user ->
                val firstName = user?.nama?.trim()?.substringBefore(' ').orEmpty()
                _state.update { it.copy(userName = firstName) }
            }
        }
        loadGenres()
        viewModelScope.launch {
            // Pencarian ditunda 400 ms setelah berhenti mengetik; filter genre langsung diproses.
            combine(
                queryInput.debounce { if (it.isBlank()) 0L else 400L },
                genreInput
            ) { query, genre -> query.trim() to genre }
                .distinctUntilChanged()
                .collectLatest { (query, genre) -> loadFirstPage(query, genre) }
        }
    }

    fun onQueryChange(text: String) {
        queryInput.value = text
    }

    fun onGenreSelected(genreId: Int?) {
        genreInput.value = genreId
        _state.update { it.copy(selectedGenreId = genreId) }
    }

    fun retry() {
        viewModelScope.launch { loadFirstPage(queryInput.value.trim(), genreInput.value) }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.loadingMore || !current.canLoadMore) return
        val query = queryInput.value.trim()
        val genre = genreInput.value

        viewModelScope.launch {
            _state.update { it.copy(loadingMore = true) }
            val result = repository.movies(query.ifEmpty { null }, genre, current.page + 1)
            // Filter berubah saat memuat: hasil halaman lama dibuang.
            if (query != queryInput.value.trim() || genre != genreInput.value) {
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

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    private suspend fun loadFirstPage(query: String, genre: Int?) {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.movies(query.ifEmpty { null }, genre, 1)) {
            is ApiResult.Success -> _state.update {
                it.copy(
                    movies = result.data.items,
                    page = result.data.page,
                    total = result.data.total,
                    loading = false
                )
            }
            is ApiResult.Error -> _state.update {
                it.copy(movies = emptyList(), total = 0, loading = false, error = result.message)
            }
        }
    }

    private fun loadGenres() {
        viewModelScope.launch {
            val result = repository.genres()
            if (result is ApiResult.Success) {
                _state.update { it.copy(genres = result.data) }
            }
        }
    }
}
