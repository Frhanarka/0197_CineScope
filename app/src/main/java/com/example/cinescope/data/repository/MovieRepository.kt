package com.example.cinescope.data.repository

import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.model.Genre
import com.example.cinescope.model.Movie
import com.example.cinescope.model.MoviePage

class MovieRepository(private val api: ApiService) {

    /** Daftar film dari PostgreSQL, selalu urut rating tertinggi (REQ-MOV-1..3). */
    suspend fun movies(search: String?, genreId: Int?, page: Int, limit: Int = 20): ApiResult<MoviePage> =
        safeApiCall { api.movies(search, genreId, page, limit) }

    suspend fun movie(id: Int): ApiResult<Movie> = safeApiCall { api.movie(id) }

    suspend fun genres(): ApiResult<List<Genre>> = safeApiCall { api.genres() }
}
