package com.example.cinescope.util

/** Validasi sisi klien. Mengembalikan pesan error, atau null jika valid. */
object Validators {
    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun nama(value: String): String? = when {
        value.isBlank() -> "Nama wajib diisi"
        value.trim().length > 100 -> "Nama maksimal 100 karakter"
        else -> null
    }

    fun email(value: String): String? = when {
        value.isBlank() -> "Email wajib diisi"
        !EMAIL.matches(value.trim()) -> "Format email tidak valid"
        else -> null
    }

    fun password(value: String): String? = when {
        value.isEmpty() -> "Password wajib diisi"
        value.length < 6 -> "Password minimal 6 karakter"
        else -> null
    }

    /** REQ-REV-6: ulasan tidak boleh kosong. */
    fun reviewText(value: String): String? = when {
        value.isBlank() -> "Ulasan tidak boleh kosong"
        value.trim().length > 2000 -> "Ulasan maksimal 2000 karakter"
        else -> null
    }

    /** REQ-REV-1: rating 1 sampai 5. */
    fun rating(value: Int): String? = if (value in 1..5) null else "Pilih rating 1 sampai 5"
}
