package com.example.cinescope.data.repository

import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.data.remote.safeApiCallUnit
import com.example.cinescope.model.Genre
import com.example.cinescope.model.GenreRequest

class GenreRepository(private val api: ApiService) {

    /** REQ-GEN-2 dan REQ-GEN-5 */
    suspend fun list(search: String?): ApiResult<List<Genre>> = safeApiCall { api.genres(search) }

    /** REQ-GEN-1 (Admin) */
    suspend fun create(nama: String): ApiResult<Genre> = safeApiCall { api.createGenre(GenreRequest(nama)) }

    /** REQ-GEN-3 (Admin) */
    suspend fun update(id: Int, nama: String): ApiResult<Genre> =
        safeApiCall { api.updateGenre(id, GenreRequest(nama)) }

    /** REQ-GEN-4 (Admin): server menolak jika genre masih dipakai film. */
    suspend fun delete(id: Int): ApiResult<Unit> = safeApiCallUnit { api.deleteGenre(id) }
}
