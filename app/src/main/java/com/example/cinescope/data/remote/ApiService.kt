package com.example.cinescope.data.remote

import com.example.cinescope.model.ApiResponse
import com.example.cinescope.model.Genre
import com.example.cinescope.model.GenreRequest
import com.example.cinescope.model.HealthData
import com.example.cinescope.model.LoginData
import com.example.cinescope.model.LoginRequest
import com.example.cinescope.model.Movie
import com.example.cinescope.model.MoviePage
import com.example.cinescope.model.MovieRequest
import com.example.cinescope.model.RegisterRequest
import com.example.cinescope.model.Review
import com.example.cinescope.model.ReviewRequest
import com.example.cinescope.model.TmdbImportRequest
import com.example.cinescope.model.TmdbPage
import com.example.cinescope.model.User
import com.example.cinescope.model.UserRequest
import com.example.cinescope.model.WatchlistAddRequest
import com.example.cinescope.model.WatchlistItem
import com.example.cinescope.model.WatchlistUpdateRequest
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Semua endpoint backend CineScope. Dipanggil lewat safeApiCall / safeApiCallUnit. */
interface ApiService {

    @GET("health")
    suspend fun health(): Response<ApiResponse<HealthData>>

    /* ---- Auth ---- */
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<ApiResponse<User>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<ApiResponse<LoginData>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<JsonElement>>

    /* ---- Pengguna ---- */
    @GET("users/me")
    suspend fun me(): Response<ApiResponse<User>>

    @GET("users")
    suspend fun users(@Query("search") search: String? = null): Response<ApiResponse<List<User>>>

    @POST("users")
    suspend fun createUser(@Body body: UserRequest): Response<ApiResponse<User>>

    @PUT("users/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body body: UserRequest): Response<ApiResponse<User>>

    @DELETE("users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): Response<ApiResponse<JsonElement>>

    /* ---- Genre ---- */
    @GET("genres")
    suspend fun genres(@Query("search") search: String? = null): Response<ApiResponse<List<Genre>>>

    @POST("genres")
    suspend fun createGenre(@Body body: GenreRequest): Response<ApiResponse<Genre>>

    @PUT("genres/{id}")
    suspend fun updateGenre(@Path("id") id: Int, @Body body: GenreRequest): Response<ApiResponse<Genre>>

    @DELETE("genres/{id}")
    suspend fun deleteGenre(@Path("id") id: Int): Response<ApiResponse<JsonElement>>

    /* ---- Film (daftar selalu urut rating tertinggi) ---- */
    @GET("movies")
    suspend fun movies(
        @Query("search") search: String? = null,
        @Query("genre_id") genreId: Int? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<MoviePage>>

    @GET("movies/{id}")
    suspend fun movie(@Path("id") id: Int): Response<ApiResponse<Movie>>

    @POST("movies")
    suspend fun createMovie(@Body body: MovieRequest): Response<ApiResponse<Movie>>

    @PUT("movies/{id}")
    suspend fun updateMovie(@Path("id") id: Int, @Body body: MovieRequest): Response<ApiResponse<Movie>>

    @DELETE("movies/{id}")
    suspend fun deleteMovie(@Path("id") id: Int): Response<ApiResponse<JsonElement>>

    /* ---- TMDB (khusus Admin) ---- */
    @GET("tmdb/search")
    suspend fun tmdbSearch(
        @Query("query") query: String,
        @Query("page") page: Int = 1
    ): Response<ApiResponse<TmdbPage>>

    @GET("tmdb/popular")
    suspend fun tmdbPopular(@Query("page") page: Int = 1): Response<ApiResponse<TmdbPage>>

    @POST("tmdb/import")
    suspend fun tmdbImport(@Body body: TmdbImportRequest): Response<ApiResponse<Movie>>

    /* ---- Watchlist (milik sendiri) ---- */
    @GET("watchlist")
    suspend fun watchlist(@Query("search") search: String? = null): Response<ApiResponse<List<WatchlistItem>>>

    @POST("watchlist")
    suspend fun addToWatchlist(@Body body: WatchlistAddRequest): Response<ApiResponse<WatchlistItem>>

    @PUT("watchlist/{id}")
    suspend fun updateWatchlist(
        @Path("id") id: Int,
        @Body body: WatchlistUpdateRequest
    ): Response<ApiResponse<WatchlistItem>>

    @DELETE("watchlist/{id}")
    suspend fun deleteWatchlist(@Path("id") id: Int): Response<ApiResponse<JsonElement>>

    /* ---- Ulasan ---- */
    @GET("movies/{movieId}/reviews")
    suspend fun reviews(
        @Path("movieId") movieId: Int,
        @Query("q") q: String? = null
    ): Response<ApiResponse<List<Review>>>

    @POST("movies/{movieId}/reviews")
    suspend fun addReview(
        @Path("movieId") movieId: Int,
        @Body body: ReviewRequest
    ): Response<ApiResponse<Review>>

    @PUT("reviews/{id}")
    suspend fun updateReview(@Path("id") id: Int, @Body body: ReviewRequest): Response<ApiResponse<Review>>

    @DELETE("reviews/{id}")
    suspend fun deleteReview(@Path("id") id: Int): Response<ApiResponse<JsonElement>>
}
