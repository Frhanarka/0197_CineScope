*Tentang CineScope

CineScope adalah Aplikasi yang nantinya memungkinkan pengguna untuk mencari film, melihat informasi dan detail film, menyimpan film ke watchlist, serta menulis ulasan. 
Selain itu, terdapat fitur khusus Admin untuk mengelola data film, genre, dan pengguna.

Untuk pengembangan aplikasi ini, saya menggunakan Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM, Retrofit, OkHttp, Coil, dan DataStore. 
Aplikasi ini tidak menggunakan Room Database. Pada bagian backend, saya menggunakan Node.js dan Express.js untuk membangun REST API. Sistem autentikasi menggunakan JWT 
dengan access token dan refresh token, sedangkan password pengguna diamankan menggunakan bcrypt.
Database yang digunakan adalah PostgreSQL dengan layanan cloud Neon. Selain itu, saya juga menggunakan TMDB API sebagai sumber data film yang hanya diakses melalui 
backend dan digunakan khusus untuk kebutuhan Admin.

*Catatan Progress (CineScope)

25 November 2026:
-Dokumen kebutuhan sistem atau SRS CineScope versi 0.1 selesai disusun. Dokumen ini menjadi 
pedoman/acuan dalam proses pengembangan aplikasi, baik dari sisi backend maupun Android.

6 Desember 2026:
Pada bagian Android, proses pengembangan sudah sampai pada tahap:
-konfigurasi koneksi ke backend
-implementasi Retrofit dan refresh token otomatis
-halaman login dan registrasi
-navigasi aplikasi
-bottom navigation
-halaman beranda
-halaman detail film.

15 Desember 2026:
pada bagian Android, Proses Pengembangan sudah sampai pada tahap:
-pemasangan foto profil dari galeri disimpan di penyimpanan internal 
-fitur opsi ekspor watchlist ke .json atau .txt dengan CreateDocument
-membuka kembali file dari penyimpanan internal
