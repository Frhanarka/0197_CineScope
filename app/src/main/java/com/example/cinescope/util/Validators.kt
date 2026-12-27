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

    /** Nama genre (REQ-GEN-1). */
    fun genreNama(value: String): String? = when {
        value.isBlank() -> "Nama genre wajib diisi"
        value.trim().length > 50 -> "Nama genre maksimal 50 karakter"
        else -> null
    }

    /** Password pada form pengguna: wajib saat tambah, opsional saat ubah (kosong = tidak diubah). */
    fun passwordUser(value: String, required: Boolean): String? = when {
        value.isEmpty() -> if (required) "Password wajib diisi" else null
        value.length < 6 -> "Password minimal 6 karakter"
        else -> null
    }

    /* ---- Form film (REQ-FILM-1) ---- */

    fun judul(value: String): String? = when {
        value.isBlank() -> "Judul wajib diisi"
        value.trim().length > 255 -> "Judul maksimal 255 karakter"
        else -> null
    }

    fun sinopsis(value: String): String? = if (value.isBlank()) "Sinopsis wajib diisi" else null

    fun tahunRilis(value: String): String? {
        val year = value.trim().toIntOrNull() ?: return if (value.isBlank()) "Tahun rilis wajib diisi" else "Tahun rilis harus berupa angka"
        return if (year in 1888..2100) null else "Tahun rilis harus antara 1888 dan 2100"
    }

    fun ratingFilm(value: String): String? {
        val rating = value.trim().replace(',', '.').toDoubleOrNull()
            ?: return if (value.isBlank()) "Rating wajib diisi" else "Rating harus berupa angka"
        return if (rating in 0.0..10.0) null else "Rating harus antara 0 dan 10"
    }

    fun posterUrl(value: String): String? {
        val url = value.trim()
        return when {
            url.isEmpty() -> "URL poster wajib diisi"
            !(url.startsWith("http://") || url.startsWith("https://")) -> "URL poster harus diawali http:// atau https://"
            else -> null
        }
    }

    fun genrePilihan(genreId: Int?): String? = if (genreId == null) "Genre wajib dipilih" else null
}
