package com.example.cinescope.data.remote

import com.example.cinescope.data.local.TokenStore
import com.example.cinescope.model.ApiResponse
import com.example.cinescope.model.RefreshData
import com.example.cinescope.model.RefreshRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST
import java.io.IOException

/** API kecil khusus refresh token (klien terpisah tanpa authenticator agar tidak berputar). */
interface RefreshApi {
    @POST("auth/refresh")
    fun refresh(@Body body: RefreshRequest): Call<ApiResponse<RefreshData>>
}

/**
 * Dipanggil OkHttp saat server menjawab 401. Otomatis meminta access token baru dengan
 * refresh token lalu mengulang request (REQ-AUTH-3). Jika refresh token ditolak server,
 * sesi dihapus sehingga UI kembali ke halaman login.
 */
class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val refreshApi: RefreshApi
) : Authenticator {

    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Request tanpa token (login/register) tidak perlu di-refresh.
        val sentHeader = response.request.header("Authorization") ?: return null
        // Hindari putaran tak berujung: maksimal satu percobaan ulang.
        if (responseCount(response) > 1) return null

        return synchronized(lock) {
            val sentToken = sentHeader.removePrefix("Bearer ").trim()
            val currentToken = runBlocking { tokenStore.accessToken.first() }

            // Request lain sudah memperbarui token saat kita menunggu giliran.
            if (!currentToken.isNullOrEmpty() && currentToken != sentToken) {
                return@synchronized withToken(response.request, currentToken)
            }

            val refreshToken = runBlocking { tokenStore.refreshToken.first() }
            if (refreshToken.isNullOrEmpty()) return@synchronized null

            try {
                val result = refreshApi.refresh(RefreshRequest(refreshToken)).execute()
                val newToken = result.body()?.data?.accessToken
                when {
                    result.isSuccessful && !newToken.isNullOrEmpty() -> {
                        runBlocking { tokenStore.updateAccessToken(newToken) }
                        withToken(response.request, newToken)
                    }
                    // Refresh token ditolak/kedaluwarsa: sesi berakhir.
                    result.code() == 401 -> {
                        runBlocking { tokenStore.clear() }
                        null
                    }
                    else -> null
                }
            } catch (e: IOException) {
                // Gagal koneksi: jangan hapus sesi, biarkan request gagal dengan pesan jaringan.
                null
            }
        }
    }

    private fun withToken(request: Request, token: String): Request =
        request.newBuilder().header("Authorization", "Bearer $token").build()

    private fun responseCount(response: Response): Int {
        var count = 0
        var current: Response? = response
        while (current != null) {
            count++
            current = current.priorResponse
        }
        return count
    }
}
