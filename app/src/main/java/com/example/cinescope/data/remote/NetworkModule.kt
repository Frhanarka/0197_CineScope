package com.example.cinescope.data.remote

import com.example.cinescope.BuildConfig
import com.example.cinescope.data.local.TokenStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    // Server gratis di cloud bisa butuh sekitar satu menit untuk "bangun" pada request pertama.
    private const val TIMEOUT_SECONDS = 60L

    private val jsonMediaType = "application/json".toMediaType()

    fun createApiService(tokenStore: TokenStore): ApiService {
        val refreshApi = Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(baseClient().build())
            .addConverterFactory(AppJson.asConverterFactory(jsonMediaType))
            .build()
            .create(RefreshApi::class.java)

        val client = baseClient()
            .addInterceptor(AuthInterceptor(tokenStore))
            .authenticator(TokenAuthenticator(tokenStore, refreshApi))
            .apply {
                if (BuildConfig.DEBUG) {
                    // BASIC: hanya baris request/respons. Token disamarkan dan body tidak dicatat.
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                            redactHeader("Authorization")
                        }
                    )
                }
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(AppJson.asConverterFactory(jsonMediaType))
            .build()
            .create(ApiService::class.java)
    }

    private fun baseClient(): OkHttpClient.Builder = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
}
