package com.example.cinescope.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/* ---------- Pembungkus respons backend ---------- */

@Serializable
data class ApiResponse<T>(
    val success: Boolean = false,
    val message: String? = null,
    val data: T? = null
)

@Serializable
data class FieldError(val field: String? = null, val message: String? = null)

@Serializable
data class ErrorBody(
    val success: Boolean = false,
    val message: String? = null,
    val errors: List<FieldError>? = null,
    val code: String? = null
)

@Serializable
data class HealthData(val status: String = "")

/* ---------- Auth & Pengguna ---------- */

@Serializable
data class User(
    @SerialName("user_id") val userId: Int = 0,
    val nama: String = "",
    val email: String = "",
    val role: String = "User"
) {
    val isAdmin: Boolean get() = role == "Admin"
}

@Serializable
data class RegisterRequest(val nama: String, val email: String, val password: String)
@Serializable
data class LoginRequest(val email: String, val password: String)
@Serializable
data class RefreshRequest(val refreshToken: String)
@Serializable
data class RefreshData(val accessToken: String = "")
@Serializable
data class LoginData(
    val accessToken: String = "",
    val refreshToken: String = "",
    val user: User? = null
)

/** POST /users (password wajib) dan PUT /users/{id} (password opsional). */
@Serializable
data class UserRequest(
    val nama: String,
    val email: String,
    val role: String,
    val password: String? = null
)

/* ---------- Genre & Film ---------- */

@Serializable
data class Genre(
    @SerialName("genre_id") val genreId: Int = 0,
    val nama: String = ""
)

@Serializable
data class GenreRequest(val nama: String)

@Serializable
data class Movie(
    @SerialName("movie_id") val movieId: Int = 0,
    val judul: String = "",
    val sinopsis: String? = null, // hanya ada pada detail film
    @SerialName("tahun_rilis") val tahunRilis: Int = 0,
    val rating: Double = 0.0,
    @SerialName("poster_url") val posterUrl: String = "",
    @SerialName("genre_id") val genreId: Int = 0,
    @SerialName("genre_nama") val genreNama: String? = null
)

@Serializable
data class MoviePage(
    val items: List<Movie> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0
)

@Serializable
data class MovieRequest(
    val judul: String,
    val sinopsis: String,
    @SerialName("tahun_rilis") val tahunRilis: Int,
    val rating: Double,
    @SerialName("poster_url") val posterUrl: String,
    @SerialName("genre_id") val genreId: Int
)

/* ---------- TMDB (khusus Admin) ---------- */

@Serializable
data class TmdbCandidate(
    @SerialName("tmdb_id") val tmdbId: Int = 0,
    val judul: String = "",
    val sinopsis: String = "",
    @SerialName("tahun_rilis") val tahunRilis: Int? = null,
    val rating: Double = 0.0,
    @SerialName("poster_url") val posterUrl: String? = null,
    @SerialName("genre_names") val genreNames: List<String> = emptyList()
)

@Serializable
data class TmdbPage(
    val items: List<TmdbCandidate> = emptyList(),
    val page: Int = 1,
    @SerialName("total_pages") val totalPages: Int = 0,
    @SerialName("total_results") val totalResults: Int = 0
)

@Serializable
data class TmdbImportRequest(
    @SerialName("tmdb_id") val tmdbId: Int,
    @SerialName("genre_id") val genreId: Int? = null
)

/* ---------- Watchlist ---------- */

object WatchlistStatus {
    const val WANT = "Ingin ditonton"
    const val WATCHED = "Sudah ditonton"
}

@Serializable
data class WatchlistItem(
    @SerialName("watchlist_id") val watchlistId: Int = 0,
    @SerialName("movie_id") val movieId: Int = 0,
    val judul: String = "",
    @SerialName("poster_url") val posterUrl: String = "",
    @SerialName("tahun_rilis") val tahunRilis: Int = 0,
    val rating: Double = 0.0,
    val status: String = WatchlistStatus.WANT,
    val catatan: String? = null
)

@Serializable
data class WatchlistAddRequest(@SerialName("movie_id") val movieId: Int)

/** Field yang null tidak dikirim. Kirim catatan = "" untuk mengosongkan catatan. */
@Serializable
data class WatchlistUpdateRequest(val status: String? = null, val catatan: String? = null)

/* ---------- Ulasan ---------- */

@Serializable
data class Review(
    @SerialName("review_id") val reviewId: Int = 0,
    @SerialName("user_id") val userId: Int = 0,
    val nama: String = "",
    @SerialName("movie_id") val movieId: Int = 0,
    val isi: String = "",
    val rating: Int = 0,
    val tanggal: String = ""
)

@Serializable
data class ReviewRequest(val isi: String, val rating: Int)
