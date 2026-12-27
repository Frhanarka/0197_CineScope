package com.example.cinescope.data.local

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Foto profil (REQ-FILE-2): gambar dari galeri disalin ke penyimpanan internal aplikasi
 * sehingga tetap tersedia setelah aplikasi ditutup. Satu file per pengguna.
 */
class ProfilePhotoStorage(context: Context) {

    private val appContext = context.applicationContext
    private val dir: File get() = File(appContext.filesDir, "profile").apply { mkdirs() }

    fun fileFor(userId: Int): File = File(dir, "profile_$userId.img")

    fun existing(userId: Int): File? = fileFor(userId).takeIf { it.isFile && it.length() > 0 }

    suspend fun saveFromUri(userId: Int, uri: Uri): FileResult<File> = withContext(Dispatchers.IO) {
        val temp = File(dir, "profile_$userId.tmp")
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: return@withContext FileResult.Failure("Foto tidak dapat dibuka")

            var total = 0L
            input.use { source ->
                temp.outputStream().use { out ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val n = source.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) {
                            return@withContext FileResult.Failure("Foto terlalu besar (maksimal 10 MB)")
                        }
                        out.write(buffer, 0, n)
                    }
                }
            }

            // Pastikan benar-benar gambar sebelum menggantikan foto yang lama.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temp.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext FileResult.Failure("File yang dipilih bukan gambar")
            }

            val target = fileFor(userId)
            temp.copyTo(target, overwrite = true)
            FileResult.Success(target)
        } catch (e: SecurityException) {
            FileResult.Failure("Tidak ada izin membaca foto ini")
        } catch (e: IOException) {
            FileResult.Failure("Gagal menyimpan foto")
        } finally {
            temp.delete()
        }
    }

    private companion object {
        const val MAX_BYTES = 10L * 1024 * 1024
    }
}
