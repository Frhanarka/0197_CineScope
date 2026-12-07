package com.example.cinescope.data.repository

import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.data.remote.safeApiCallUnit
import com.example.cinescope.model.WatchlistAddRequest
import com.example.cinescope.model.WatchlistItem
import com.example.cinescope.model.WatchlistUpdateRequest

class WatchlistRepository(private val api: ApiService) {

    /** REQ-WL-2 dan REQ-WL-5: watchlist milik sendiri, opsional cari berdasarkan judul. */
    suspend fun list(search: String?): ApiResult<List<WatchlistItem>> =
        safeApiCall { api.watchlist(search) }

    /** REQ-WL-1 dan REQ-WL-6 (duplikat ditolak server dengan pesan jelas). */
    suspend fun add(movieId: Int): ApiResult<WatchlistItem> =
        safeApiCall { api.addToWatchlist(WatchlistAddRequest(movieId)) }

    /** REQ-WL-3. Catatan "" mengosongkan catatan. */
    suspend fun update(id: Int, status: String, catatan: String): ApiResult<WatchlistItem> =
        safeApiCall { api.updateWatchlist(id, WatchlistUpdateRequest(status, catatan)) }

    /** REQ-WL-4 */
    suspend fun delete(id: Int): ApiResult<Unit> =
        safeApiCallUnit { api.deleteWatchlist(id) }
}
