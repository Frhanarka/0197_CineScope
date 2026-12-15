package com.example.cinescope

import android.content.Context
import com.example.cinescope.data.local.ProfilePhotoStorage
import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.local.WatchlistFileStorage
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.NetworkModule
import com.example.cinescope.data.repository.AuthRepository
import com.example.cinescope.data.repository.MovieRepository
import com.example.cinescope.data.repository.ReviewRepository
import com.example.cinescope.data.repository.WatchlistRepository

/** Wadah dependensi sederhana (tanpa library DI). */
class AppContainer(context: Context) {
    val tokenStore = TokenStore(context)
    val api: ApiService = NetworkModule.createApiService(tokenStore)

    val authRepository = AuthRepository(api, tokenStore)
    val movieRepository = MovieRepository(api)
    val reviewRepository = ReviewRepository(api)
    val watchlistRepository = WatchlistRepository(api)

    // Penyimpanan file lokal (REQ-FILE-2 dan REQ-FILE-3)
    val photoStorage = ProfilePhotoStorage(context)
    val fileStorage = WatchlistFileStorage(context)
}
