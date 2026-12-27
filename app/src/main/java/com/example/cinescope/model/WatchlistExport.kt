package com.example.cinescope.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Isi file ekspor watchlist (.json maupun .txt) setelah dibaca.
 * Default sengaja kosong: `app` harus bernilai "CineScope", sehingga JSON acak ditolak saat divalidasi.
 */
@Serializable
data class WatchlistExport(
    val app: String = "",
    val version: Int = 0,
    @SerialName("exported_at") val exportedAt: String = "",
    val user: String = "",
    val items: List<WatchlistExportItem> = emptyList()
)

@Serializable
data class WatchlistExportItem(
    val judul: String = "",
    @SerialName("tahun_rilis") val tahunRilis: Int = 0,
    val status: String = "",
    val catatan: String? = null
)
