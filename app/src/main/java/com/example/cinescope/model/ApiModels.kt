package com.example.cinescope.model

import com.google.gson.annotations.SerializedName

/* ---------- Pembungkus respons backend ---------- */

data class ApiResponse<T>(
    val success: Boolean = false,
    val message: String? = null,
    val data: T? = null
)

data class FieldError(val field: String? = null, val message: String? = null)

data class ErrorBody(
    val success: Boolean = false,
    val message: String? = null,
    val errors: List<FieldError>? = null,
    val code: String? = null
)

data class HealthData(val status: String = "")

/* ---------- Auth & Pengguna ---------- */

data class User(
    @SerializedName("user_id") val userId: Int = 0,
    val nama: String = "",
    val email: String = "",
    val role: String = "User"
) {
    val isAdmin: Boolean get() = role == "Admin"
}

data class RegisterRequest(val nama: String, val email: String, val password: String)
data class LoginRequest(val email: String, val password: String)
data class RefreshRequest(val refreshToken: String)
data class RefreshData(val accessToken: String = "")
data class LoginData(
    val accessToken: String = "",
    val refreshToken: String = "",
    val user: User? = null
)

/** POST /users (password wajib) dan PUT /users/{id} (password opsional). */
data class UserRequest(
    val nama: String,
    val email: String,
    val role: String,
    val password: String? = null
)

/* ---------- Genre & Film ---------- */

data class Genre(
    @SerializedName("genre_id") val genreId: Int = 0,
    val nama: String = ""
)

data class GenreRequest(val nama: String)

data class Movie(
    @SerializedName("movie_id") val movieId: Int = 0,
    val judul: String = "",
    val sinopsis: String? = null, // hanya ada pada detail film
    @SerializedName("tahun_rilis") val tahunRilis: Int = 0,
    val rating: Double = 0.0,
    @SerializedName("poster_url") val posterUrl: String = "",
    @SerializedName("genre_id") val genreId: Int = 0,
    @SerializedName("genre_nama") val genreNama: String? = null
)

data class MoviePage(
    val items: List<Movie> = emptyList(),
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0
)

data class MovieRequest(
    val judul: String,
    val sinopsis: String,
    @SerializedName("tahun_rilis") val tahunRilis: Int,
    val rating: Double,
    @SerializedName("poster_url") val posterUrl: String,
    @SerializedName("genre_id") val genreId: Int
)

/* ---------- TMDB (khusus Admin) ---------- */

data class TmdbCandidate(
    @SerializedName("tmdb_id") val tmdbId: Int = 0,
    val judul: String = "",
    val sinopsis: String = "",
    @SerializedName("tahun_rilis") val tahunRilis: Int? = null,
    val rating: Double = 0.0,
    @SerializedName("poster_url") val posterUrl: String? = null,
    @SerializedName("genre_names") val genreNames: List<String> = emptyList()
)

data class TmdbPage(
    val items: List<TmdbCandidate> = emptyList(),
    val page: Int = 1,
    @SerializedName("total_pages") val totalPages: Int = 0,
    @SerializedName("total_results") val totalResults: Int = 0
)

data class TmdbImportRequest(
    @SerializedName("tmdb_id") val tmdbId: Int,
    @SerializedName("genre_id") val genreId: Int? = null
)

/* ---------- Watchlist ---------- */

object WatchlistStatus {
    const val WANT = "Ingin ditonton"
    const val WATCHED = "Sudah ditonton"
}

data class WatchlistItem(
    @SerializedName("watchlist_id") val watchlistId: Int = 0,
    @SerializedName("movie_id") val movieId: Int = 0,
    val judul: String = "",
    @SerializedName("poster_url") val posterUrl: String = "",
    @SerializedName("tahun_rilis") val tahunRilis: Int = 0,
    val rating: Double = 0.0,
    val status: String = WatchlistStatus.WANT,
    val catatan: String? = null
)

data class WatchlistAddRequest(@SerializedName("movie_id") val movieId: Int)

/** Field yang null tidak dikirim. Kirim catatan = "" untuk mengosongkan catatan. */
data class WatchlistUpdateRequest(val status: String? = null, val catatan: String? = null)

/* ---------- Ulasan ---------- */

data class Review(
    @SerializedName("review_id") val reviewId: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    val nama: String = "",
    @SerializedName("movie_id") val movieId: Int = 0,
    val isi: String = "",
    val rating: Int = 0,
    val tanggal: String = ""
)

data class ReviewRequest(val isi: String, val rating: Int)
