package com.example.cinescope.util

import java.util.Locale

/** 8.8 -> "8.8" (titik desimal tetap, tidak mengikuti bahasa perangkat). */
fun formatRating(rating: Double): String = String.format(Locale.US, "%.1f", rating)

/** "2026-12-06T10:15:00.000Z" -> "2026-12-06" */
fun formatTanggal(iso: String): String = iso.take(10)
