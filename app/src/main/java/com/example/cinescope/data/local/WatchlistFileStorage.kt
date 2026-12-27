package com.example.cinescope.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.cinescope.data.remote.AppJson
import com.example.cinescope.model.User
import com.example.cinescope.model.WatchlistExport
import com.example.cinescope.model.WatchlistExportItem
import com.example.cinescope.model.WatchlistItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(val extension: String, val mimeType: String, val label: String) {
    JSON("json", "application/json", "JSON (.json)"),
    TXT("txt", "text/plain", "Teks (.txt)")
}

data class ExportedFileInfo(
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val format: ExportFormat
)

sealed interface FileResult<out T> {
    data class Success<out T>(val value: T) : FileResult<T>
    data class Failure(val message: String) : FileResult<Nothing>
}

/**
 * Menyimpan dan membaca file watchlist (REQ-FILE-3).
 * - Ekspor: ke penyimpanan internal aplikasi, atau ke lokasi pilihan pengguna lewat Uri (CreateDocument).
 * - Baca: dari penyimpanan internal atau Uri perangkat (OpenDocument), format .json dan .txt.
 * Membaca bersifat read-only: hasilnya hanya ditampilkan dan tidak pernah dikirim ke server.
 * Semua kegagalan dikembalikan sebagai FileResult.Failure, tidak pernah dilempar ke UI.
 */
class WatchlistFileStorage(context: Context) {

    private val appContext = context.applicationContext
    private val exportDir: File get() = File(appContext.filesDir, "exports").apply { mkdirs() }

    /* ---------------- Ekspor ---------------- */

    fun build(user: User, items: List<WatchlistItem>): WatchlistExport = WatchlistExport(
        app = APP_ID,
        version = FORMAT_VERSION,
        exportedAt = now("yyyy-MM-dd'T'HH:mm:ss"),
        user = user.nama,
        items = items.map {
            WatchlistExportItem(
                judul = it.judul,
                tahunRilis = it.tahunRilis,
                status = it.status,
                catatan = it.catatan
            )
        }
    )

    fun render(data: WatchlistExport, format: ExportFormat): String = when (format) {
        ExportFormat.JSON -> prettyJson.encodeToString(WatchlistExport.serializer(), data)
        ExportFormat.TXT -> buildString {
            appendLine(TXT_HEADER)
            appendLine("Pengguna: ${data.user}")
            appendLine("Diekspor: ${data.exportedAt}")
            appendLine("Jumlah: ${data.items.size}")
            appendLine("---")
            data.items.forEachIndexed { index, item ->
                val catatan = item.catatan.orEmpty().replace('\n', ' ').replace('\r', ' ').trim()
                appendLine("${index + 1}. ${item.judul} (${item.tahunRilis}) | ${item.status} | $catatan")
            }
        }
    }

    fun suggestedFileName(userId: Int, format: ExportFormat): String =
        "watchlist_${userId}_${now("yyyyMMdd_HHmmss")}.${format.extension}"

    /** Simpan ke penyimpanan internal aplikasi (tanpa izin tambahan). */
    suspend fun saveInternal(userId: Int, content: String, format: ExportFormat): FileResult<File> =
        withContext(Dispatchers.IO) {
            try {
                val file = File(exportDir, suggestedFileName(userId, format))
                file.writeText(content, Charsets.UTF_8)
                FileResult.Success(file)
            } catch (e: IOException) {
                FileResult.Failure("Gagal menyimpan file ke penyimpanan aplikasi")
            }
        }

    /** Tulis ke lokasi yang dipilih pengguna lewat CreateDocument. */
    suspend fun writeToUri(uri: Uri, content: String): FileResult<Unit> = withContext(Dispatchers.IO) {
        try {
            val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: return@withContext FileResult.Failure("Lokasi penyimpanan tidak dapat dibuka")
            stream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
            FileResult.Success(Unit)
        } catch (e: SecurityException) {
            FileResult.Failure("Tidak ada izin menulis ke lokasi ini")
        } catch (e: IOException) {
            FileResult.Failure("Gagal menyimpan file")
        }
    }

    /* ---------------- Baca ---------------- */

    suspend fun listInternal(): List<ExportedFileInfo> = withContext(Dispatchers.IO) {
        exportDir.listFiles().orEmpty()
            .filter { it.isFile }
            .mapNotNull { file ->
                val format = ExportFormat.entries.firstOrNull { it.extension == file.extension.lowercase() }
                    ?: return@mapNotNull null
                ExportedFileInfo(file.name, file.length(), file.lastModified(), format)
            }
            .sortedByDescending { it.lastModified }
    }

    suspend fun readInternal(name: String): FileResult<WatchlistExport> = withContext(Dispatchers.IO) {
        if (name.contains('/') || name.contains('\\') || name.startsWith(".")) {
            return@withContext FileResult.Failure("Nama file tidak valid")
        }
        val file = File(exportDir, name)
        if (!file.isFile) return@withContext FileResult.Failure("File tidak ditemukan")
        try {
            FileInputStream(file).use { readAndParse(it) }
        } catch (e: IOException) {
            FileResult.Failure("Gagal membaca file")
        }
    }

    /** Membaca file dari Uri perangkat (OpenDocument). Format dikenali dari isinya, bukan dari nama. */
    suspend fun readUri(uri: Uri): FileResult<WatchlistExport> = withContext(Dispatchers.IO) {
        try {
            val stream = appContext.contentResolver.openInputStream(uri)
                ?: return@withContext FileResult.Failure("File tidak dapat dibuka")
            stream.use { readAndParse(it) }
        } catch (e: SecurityException) {
            FileResult.Failure("Tidak ada izin membaca file ini")
        } catch (e: IOException) {
            FileResult.Failure("Gagal membaca file")
        }
    }

    suspend fun displayName(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            appContext.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        } catch (e: Exception) {
            null
        }
    }

    /* ---------------- Internal ---------------- */

    private fun readAndParse(input: InputStream): FileResult<WatchlistExport> {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > MAX_BYTES) return FileResult.Failure("File terlalu besar (maksimal 2 MB)")
            out.write(buffer, 0, n)
        }
        return parse(String(out.toByteArray(), Charsets.UTF_8))
    }

    private fun parse(raw: String): FileResult<WatchlistExport> {
        val text = raw.removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return FileResult.Failure("File kosong")
        if ('\u0000' in text) return FileResult.Failure("File bukan file teks")
        return if (text.startsWith("{")) parseJson(text) else parseTxt(text)
    }

    private fun parseJson(text: String): FileResult<WatchlistExport> {
        val data = try {
            AppJson.decodeFromString(WatchlistExport.serializer(), text)
        } catch (e: IllegalArgumentException) { // termasuk SerializationException
            return FileResult.Failure("Format JSON tidak sesuai file ekspor CineScope")
        }
        if (data.app != APP_ID) return FileResult.Failure("Bukan file ekspor watchlist CineScope")
        if (data.items.any { it.judul.isBlank() }) {
            return FileResult.Failure("Data film pada file tidak lengkap")
        }
        return FileResult.Success(data)
    }

    private fun parseTxt(text: String): FileResult<WatchlistExport> {
        val lines = text.lines().map { it.trimEnd('\r') }
        if (lines.first().trim() != TXT_HEADER) {
            return FileResult.Failure("Bukan file ekspor watchlist CineScope")
        }

        var user = ""
        var exportedAt = ""
        var declared: Int? = null
        val items = mutableListOf<WatchlistExportItem>()

        lines.drop(1).forEachIndexed { index, rawLine ->
            val line = rawLine.trim()
            when {
                line.isEmpty() || line == "---" -> Unit
                line.startsWith("Pengguna:") -> user = line.removePrefix("Pengguna:").trim()
                line.startsWith("Diekspor:") -> exportedAt = line.removePrefix("Diekspor:").trim()
                line.startsWith("Jumlah:") -> declared = line.removePrefix("Jumlah:").trim().toIntOrNull()
                else -> {
                    val match = TXT_ITEM.matchEntire(line)
                        ?: return FileResult.Failure("Baris ${index + 2} tidak sesuai format")
                    val (judul, tahun, status, catatan) = match.destructured
                    items += WatchlistExportItem(
                        judul = judul.trim(),
                        tahunRilis = tahun.toInt(),
                        status = status.trim(),
                        catatan = catatan.trim().ifEmpty { null }
                    )
                }
            }
        }

        val expected = declared
        if (expected != null && expected != items.size) {
            return FileResult.Failure("Jumlah film pada file tidak sesuai")
        }
        return FileResult.Success(
            WatchlistExport(
                app = APP_ID,
                version = FORMAT_VERSION,
                exportedAt = exportedAt,
                user = user,
                items = items
            )
        )
    }

    private fun now(pattern: String): String = SimpleDateFormat(pattern, Locale.US).format(Date())

    private companion object {
        const val APP_ID = "CineScope"
        const val FORMAT_VERSION = 1
        const val TXT_HEADER = "CineScope Watchlist"
        const val MAX_BYTES = 2 * 1024 * 1024

        // "1. Judul (2010) | Status | catatan"
        val TXT_ITEM = Regex("^\\d+\\.\\s+(.+?)\\s+\\((\\d{4})\\)\\s+\\|\\s+([^|]+?)\\s+\\|(.*)$")

        val prettyJson = Json(from = AppJson) { prettyPrint = true }
    }
}
