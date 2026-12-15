package com.example.cinescope.data.remote

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/**
 * Pengaturan JSON tunggal untuk seluruh aplikasi (kotlinx.serialization).
 * - ignoreUnknownKeys: field baru dari server tidak merusak aplikasi.
 * - coerceInputValues: null pada field non-null dengan nilai default diganti default.
 * - explicitNulls = false: field null tidak dikirim (mis. password opsional saat ubah pengguna).
 * - encodeDefaults: nilai default tetap dikirim.
 */
@OptIn(ExperimentalSerializationApi::class)
val AppJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
    encodeDefaults = true
}
