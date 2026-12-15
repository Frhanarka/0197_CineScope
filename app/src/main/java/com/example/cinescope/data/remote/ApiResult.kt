package com.example.cinescope.data.remote

import com.example.cinescope.model.ApiResponse
import com.example.cinescope.model.ErrorBody
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import java.io.IOException

/** Hasil pemanggilan API yang aman: tidak pernah melempar exception ke UI. */
sealed class ApiResult<out T> {
    data class Success<out T>(val data: T, val message: String = "") : ApiResult<T>()

    data class Error(
        val message: String,
        val httpCode: Int? = null,
        val code: String? = null,
        /** Pesan per kolom, mis. {"password": "Password minimal 6 karakter"} untuk teks di bawah input. */
        val fieldErrors: Map<String, String> = emptyMap(),
        val isNetworkError: Boolean = false
    ) : ApiResult<Nothing>()
}

private const val NETWORK_MESSAGE = "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
private const val FORMAT_MESSAGE = "Format respons server tidak dikenali"

/** Untuk endpoint yang mengembalikan data (login, daftar film, dll). */
suspend fun <T> safeApiCall(call: suspend () -> Response<ApiResponse<T>>): ApiResult<T> =
    try {
        val response = call()
        val body = response.body()
        val data = body?.data
        if (response.isSuccessful && body != null && data != null) {
            ApiResult.Success(data, body.message.orEmpty())
        } else if (response.isSuccessful) {
            ApiResult.Error("Respons server tidak lengkap", response.code())
        } else {
            parseError(response)
        }
    } catch (e: IOException) {
        ApiResult.Error(NETWORK_MESSAGE, isNetworkError = true)
    } catch (e: SerializationException) {
        ApiResult.Error(FORMAT_MESSAGE)
    }

/** Untuk endpoint tanpa data (logout, hapus). */
suspend fun safeApiCallUnit(call: suspend () -> Response<ApiResponse<JsonElement>>): ApiResult<Unit> =
    try {
        val response = call()
        if (response.isSuccessful) {
            ApiResult.Success(Unit, response.body()?.message.orEmpty())
        } else {
            parseError(response)
        }
    } catch (e: IOException) {
        ApiResult.Error(NETWORK_MESSAGE, isNetworkError = true)
    } catch (e: SerializationException) {
        ApiResult.Error(FORMAT_MESSAGE)
    }

private fun parseError(response: Response<*>): ApiResult.Error {
    val raw = try {
        response.errorBody()?.string()
    } catch (e: IOException) {
        null
    }
    val parsed: ErrorBody? = try {
        if (raw.isNullOrBlank()) null else AppJson.decodeFromString(ErrorBody.serializer(), raw)
    } catch (e: SerializationException) {
        null
    }

    val fieldErrors = parsed?.errors.orEmpty()
        .mapNotNull { err ->
            val field = err.field
            val msg = err.message
            if (field != null && msg != null) field to msg else null
        }
        .toMap()

    val fallback = when (response.code()) {
        401 -> "Sesi berakhir, silakan login ulang"
        403 -> "Akses ditolak"
        404 -> "Data tidak ditemukan"
        in 500..599 -> "Server sedang bermasalah, coba lagi nanti"
        else -> "Terjadi kesalahan (${response.code()})"
    }

    return ApiResult.Error(
        message = parsed?.message ?: fallback,
        httpCode = response.code(),
        code = parsed?.code,
        fieldErrors = fieldErrors
    )
}
