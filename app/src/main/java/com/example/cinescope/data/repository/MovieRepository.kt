package com.example.cinescope.data.repository

import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.data.remote.safeApiCallUnit
import com.example.cinescope.model.Genre
import com.example.cinescope.model.Movie
import com.example.cinescope.model.MoviePage
import com.example.cinescope.model.MovieRequest

class MovieRepository(private val api: ApiService) {

    /** Daftar film dari PostgreSQL, selalu urut rating tertinggi (REQ-MOV-1..3, REQ-FILM-2, REQ-FILM-5). */
    suspend fun movies(search: String?, genreId: Int?, page: Int, limit: Int = 20): ApiResult<MoviePage> =
        safeApiCall { api.movies(search, genreId, page, limit) }

    suspend fun movie(id: Int): ApiResult<Movie> = safeApiCall { api.movie(id) }

    suspend fun genres(): ApiResult<List<Genre>> = safeApiCall { api.genres() }

    /** REQ-FILM-1 (Admin) */
    suspend fun create(request: MovieRequest): ApiResult<Movie> = safeApiCall { api.createMovie(request) }

    /** REQ-FILM-3 (Admin) */
    suspend fun update(id: Int, request: MovieRequest): ApiResult<Movie> =
        safeApiCall { api.updateMovie(id, request) }

    /** REQ-FILM-4 (Admin); konfirmasi ditangani UI. */
    suspend fun delete(id: Int): ApiResult<Unit> = safeApiCallUnit { api.deleteMovie(id) }
}
