package com.example.cinescope.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.repository.GenreRepository
import com.example.cinescope.data.repository.TmdbRepository
import com.example.cinescope.model.Genre
import com.example.cinescope.model.TmdbCandidate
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

data class TmdbImportUiState(
    val items: List<TmdbCandidate> = emptyList(),
    val genres: List<Genre> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val totalPages: Int = 0,
    val importingId: Int? = null,
    val importedIds: Set<Int> = emptySet(),
    /** Film yang genre TMDB-nya tidak cocok: Admin diminta memilih genre secara manual. */
    val needsGenre: TmdbCandidate? = null,
    val message: String? = null
) {
    val canLoadMore: Boolean get() = page < totalPages
}

/** Impor film dari TMDB (khusus Admin): pencarian atau film populer sebagai kandidat. */
@OptIn(FlowPreview::class)
class TmdbImportViewModel(
    private val tmdbRepository: TmdbRepository,
    private val genreRepository: GenreRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TmdbImportUiState())
    val state: StateFlow<TmdbImportUiState> = _state.asStateFlow()

    private val queryInput = MutableStateFlow("")

    init {
        loadGenres()
        viewModelScope.launch { loadFirstPage("") }
        viewModelScope.launch {
            queryInput
                .debounce { if (it.isBlank()) 0L else 500L }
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
            val result = fetch(query, current.page + 1)
            if (query != queryInput.value.trim()) {
                _state.update { it.copy(loadingMore = false) }
                return@launch
            }
            when (result) {
                is ApiResult.Success -> _state.update { s ->
                    val known = s.items.map { it.tmdbId }.toSet()
                    s.copy(
                        items = s.items + result.data.items.filter { it.tmdbId !in known },
                        page = result.data.page,
                        totalPages = result.data.totalPages,
                        loadingMore = false
                    )
                }
                is ApiResult.Error -> _state.update { it.copy(loadingMore = false, message = result.message) }
            }
        }
    }

    /** genreId null = biarkan server mencocokkan genre otomatis (tanpa membedakan huruf dan spasi). */
    fun importMovie(candidate: TmdbCandidate, genreId: Int? = null) {
        if (_state.value.importingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(importingId = candidate.tmdbId, needsGenre = null) }
            when (val result = tmdbRepository.import(candidate.tmdbId, genreId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(
                        importingId = null,
                        importedIds = it.importedIds + candidate.tmdbId,
                        message = "Film diimpor: ${result.data.judul}"
                    )
                }
                is ApiResult.Error -> _state.update {
                    when {
                        // Genre TMDB tidak ada padanannya di database: minta Admin memilih genre.
                        result.fieldErrors.containsKey("genre_id") && genreId == null ->
                            it.copy(importingId = null, needsGenre = candidate)
                        // Film dengan judul dan tahun yang sama sudah ada.
                        result.httpCode == 409 -> it.copy(
                            importingId = null,
                            importedIds = it.importedIds + candidate.tmdbId,
                            message = result.message
                        )
                        else -> it.copy(importingId = null, message = result.message)
                    }
                }
            }
        }
    }

    fun dismissGenreChooser() {
        _state.update { it.copy(needsGenre = null) }
    }

    fun messageShown() {
        _state.update { it.copy(message = null) }
    }

    private suspend fun fetch(query: String, page: Int) =
        if (query.isEmpty()) tmdbRepository.popular(page) else tmdbRepository.search(query, page)

    private suspend fun loadFirstPage(query: String) {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = fetch(query, 1)) {
            is ApiResult.Success -> _state.update {
                it.copy(
                    items = result.data.items,
                    page = result.data.page,
                    totalPages = result.data.totalPages,
                    loading = false
                )
            }
            is ApiResult.Error -> _state.update {
                it.copy(items = emptyList(), totalPages = 0, loading = false, error = result.message)
            }
        }
    }

    private fun loadGenres() {
        viewModelScope.launch {
            val result = genreRepository.list(null)
            if (result is ApiResult.Success) _state.update { it.copy(genres = result.data) }
        }
    }
}
