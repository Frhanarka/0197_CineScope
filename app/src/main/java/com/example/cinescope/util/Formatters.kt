package com.example.cinescope.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 8.8 -> "8.8" (titik desimal tetap, tidak mengikuti bahasa perangkat). */
fun formatRating(rating: Double): String = String.format(Locale.US, "%.1f", rating)

/** "2026-12-06T10:15:00.000Z" -> "2026-12-06" */
fun formatTanggal(iso: String): String = iso.take(10)

fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(millis))
