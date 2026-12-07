package com.example.cinescope.data.repository

import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.data.remote.safeApiCallUnit
import com.example.cinescope.model.LoginRequest
import com.example.cinescope.model.RegisterRequest
import com.example.cinescope.model.User
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class AuthRepository(
    private val api: ApiService,
    private val tokenStore: TokenStore
) {
    /** REQ-AUTH-1 */
    suspend fun register(nama: String, email: String, password: String): ApiResult<User> =
        safeApiCall { api.register(RegisterRequest(nama.trim(), email.trim(), password)) }

    /** REQ-AUTH-2: menyimpan access token, refresh token, dan data pengguna di perangkat. */
    suspend fun login(email: String, password: String): ApiResult<User> =
        when (val result = safeApiCall { api.login(LoginRequest(email.trim(), password)) }) {
            is ApiResult.Success -> {
                val data = result.data
                val user = data.user
                if (user == null || data.accessToken.isEmpty() || data.refreshToken.isEmpty()) {
                    ApiResult.Error("Respons login tidak lengkap")
                } else {
                    tokenStore.saveSession(data.accessToken, data.refreshToken, user)
                    ApiResult.Success(user, result.message)
                }
            }
            is ApiResult.Error -> result
        }

    /** REQ-AUTH-5: token dihapus dari perangkat meskipun server tidak terjangkau. */
    suspend fun logout() {
        safeApiCallUnit { api.logout() }
        withContext(NonCancellable) { tokenStore.clear() }
    }
}
