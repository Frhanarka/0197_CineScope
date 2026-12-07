package com.example.cinescope.data.repository

import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.data.remote.safeApiCallUnit
import com.example.cinescope.model.Review
import com.example.cinescope.model.ReviewRequest

class ReviewRepository(private val api: ApiService) {

    /** REQ-REV-2 dan REQ-REV-5: daftar ulasan film, opsional cari kata kunci. */
    suspend fun reviews(movieId: Int, keyword: String? = null): ApiResult<List<Review>> =
        safeApiCall { api.reviews(movieId, keyword) }

    /** REQ-REV-1 */
    suspend fun add(movieId: Int, isi: String, rating: Int): ApiResult<Review> =
        safeApiCall { api.addReview(movieId, ReviewRequest(isi, rating)) }

    /** REQ-REV-3 (hanya milik sendiri; dijaga server). */
    suspend fun update(id: Int, isi: String, rating: Int): ApiResult<Review> =
        safeApiCall { api.updateReview(id, ReviewRequest(isi, rating)) }

    /** REQ-REV-4 (milik sendiri, atau siapa pun jika Admin; dijaga server). */
    suspend fun delete(id: Int): ApiResult<Unit> =
        safeApiCallUnit { api.deleteReview(id) }
}
