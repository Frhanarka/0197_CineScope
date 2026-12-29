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

27 Desember 2026:
pada bagian android, Proses Pengembangan sudah sampai pada tahap penyelesaian akhir, yaitu:
  - Menu Admin (Kelola Film, Genre, Pengguna) hanya tampil untuk role Admin di tab Profil. Route-nya juga dijaga di navigasi, sedangkan server tetap memeriksa role di setiap request.
  - Kelola Genre: tambah, lihat, ubah, hapus dengan dialog konfirmasi, dan cari. Nama kembar ditampilkan di bawah kolom, dan genre yang masih dipakai film ditolak server dengan pesan jelas.
  - Kelola Pengguna: tambah, lihat, ubah (termasuk role), hapus dengan konfirmasi, dan cari nama atau email. Password wajib saat tambah dan opsional saat ubah. Admin tidak dapat menghapus akunnya sendiri. Perubahan pada akun sendiri langsung memperbarui sesi di perangkat.
  - Kelola Film: daftar dengan poster, cari, dan halaman berikutnya otomatis. Form tambah dan ubah manual punya validasi per kolom (judul, sinopsis, tahun, rating, URL poster, genre). Film kembar (judul dan tahun sama) ditolak, dan hapus memakai konfirmasi.
  - Impor film dari TMDB lewat backend: film populer atau hasil pencarian, genre dicocokkan otomatis, dengan dialog pilih genre manual jika tidak cocok. Film yang sudah ada ditandai.
  - Arsitektur: 4 ViewModel baru berbasis StateFlow (AdminGenres, AdminUsers, AdminMovies, TmdbImport), 3 repository baru (Genre, User, Tmdb) dan MovieRepository diperluas, serta validasi form di `Validators`.
  - Dengan ini kelima fitur CRUDS wajib (Film, Genre, Pengguna, Watchlist, Ulasan) sudah lengkap di aplikasi.

29 Desember 2026:
pada bagian android, proses penyempurnaan akhir melalui:
  -Melakukan redesign tampilan antarmuka aplikasi CineScope agar terlihat lebih modern, menarik, dan konsisten.
  -Memperbarui visualisasi halaman utama (Home) untuk meningkatkan kenyamanan pengguna dalam menjelajahi daftar film.
  -Menyempurnakan tampilan komponen film, termasuk Movie Card, poster, rating, dan informasi film.
  -Memperbarui tata letak dan tampilan halaman detail film.
  -Menyempurnakan desain halaman Watchlist dan Review agar memiliki tampilan yang lebih rapi dan mudah dipahami.
  -Melakukan penyesuaian warna, tipografi, spacing, ikon, serta elemen visual ant antarmuka.
  -Menjaga konsistensi desain antarhalaman dan komponen aplikasi.
  -Melakukan penyesuaian UI pada halaman pengguna dan administrasi tanpa mengubah fungsionalitas utama aplikasi.
