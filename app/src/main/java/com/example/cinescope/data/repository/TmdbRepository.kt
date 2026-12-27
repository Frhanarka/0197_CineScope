package com.example.cinescope.data.repository

import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.model.Movie
import com.example.cinescope.model.TmdbImportRequest
import com.example.cinescope.model.TmdbPage

/** Semua pemanggilan TMDB lewat backend (khusus Admin); API key TMDB tidak ada di aplikasi. */
class TmdbRepository(private val api: ApiService) {

    suspend fun search(query: String, page: Int): ApiResult<TmdbPage> = safeApiCall { api.tmdbSearch(query, page) }

    suspend fun popular(page: Int): ApiResult<TmdbPage> = safeApiCall { api.tmdbPopular(page) }

    suspend fun import(tmdbId: Int, genreId: Int?): ApiResult<Movie> =
        safeApiCall { api.tmdbImport(TmdbImportRequest(tmdbId, genreId)) }
}
