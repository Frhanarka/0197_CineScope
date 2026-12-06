package com.example.cinescope

import android.content.Context
import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.NetworkModule

/** Wadah dependensi sederhana (tanpa library DI). Repository ditambahkan di langkah berikutnya. */
class AppContainer(context: Context) {
    val tokenStore = TokenStore(context)
    val api: ApiService = NetworkModule.createApiService(tokenStore)
}
