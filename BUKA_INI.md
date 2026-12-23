# LogLatih v2, VERSI SQL + API (MySQL di XAMPP)

Data aplikasi sekarang disimpan di database MySQL pada XAMPP. Aplikasi Android tidak langsung
menyambung ke MySQL, tetapi lewat API PHP kecil di folder `api/`. Layar, logika, dan fitur sama
dengan versi JSON. Yang berubah hanya lapisan data (`data/RemoteRepository.kt`).

## Bagian A. Pasang API di XAMPP (di laptop)

1. Buka XAMPP Control Panel, Start **Apache** dan **MySQL** sampai hijau.
2. Buka `http://localhost/phpmyadmin`, klik tab **Import**, pilih `api/database.sql`, lalu Import.
   Database `loglatih` dengan 6 tabel dan 25 gerakan bawaan akan muncul.
   (File ini diawali DROP DATABASE, jadi database `loglatih` lama ikut terhapus.)
3. Salin folder `api` ke `C:\xampp\htdocs\loglatih\api`. Hasil akhirnya harus ada file
   `C:\xampp\htdocs\loglatih\api\index.php` dan `config.php`.
4. Cek di browser: `http://localhost/loglatih/api/index.php?r=ping`
   Kalau tampil `{"ok":false,"error":"Kunci API salah"}`, berarti Apache dan PHP sudah jalan.
   (Kunci memang tidak dikirim dari browser, jadi pesan itu normal.)
5. Kalau MySQL XAMPP-mu memakai password untuk root, isi di `api/config.php`.
   Bawaan XAMPP: user `root`, password kosong.
6. Untuk HP asli: cari IP laptop. Buka Command Prompt, ketik `ipconfig`, lihat IPv4 Address
   (contoh 192.168.1.5). Laptop dan HP harus satu Wi-Fi. Kalau HP tidak bisa menyambung,
   izinkan Apache (httpd.exe) lewat Windows Firewall untuk jaringan Private.

## Bagian B. Buka aplikasi di Android Studio

1. Ekstrak zip ke folder BARU. File, Open, pilih folder `loglatih`, Trust Project.
2. Klik **Sync Project with Gradle Files**. Versi ini tidak memakai Room dan KSP lagi,
   jadi tidak ada risiko versi KSP tidak cocok.
3. Pilih perangkat, lalu Run.
4. Saat pertama dibuka, aplikasi mencoba menyambung ke `http://10.0.2.2/loglatih/api/`
   (alamat untuk emulator). Kalau memakai HP asli, layar **Server** akan muncul:
   isi `http://IP-LAPTOP/loglatih/api/` lalu tekan **Simpan dan hubungkan**.
   Layar ini juga bisa dibuka lagi dari tombol "Pengaturan server" di layar masuk atau tab Atur.
5. Daftar akun, lalu Pengaturan, "Isi data contoh (untuk demo)".

## Melihat isi database saat demo
Di phpMyAdmin, buka database `loglatih`. Tabel `users`, `sessions`, `sets`, `records` akan terisi
saat kamu memakai aplikasi. Tiga query contoh ada di bagian bawah `api/database.sql`.
Tab **Designer** menampilkan relasi antar tabel.

## Jika ada masalah
- "Tidak bisa terhubung ke server": Apache belum menyala, alamat salah, atau HP beda Wi-Fi dengan laptop.
- "Balasan server tidak dikenali": folder `api` belum ada di htdocs, atau alamat kurang `/loglatih/api/`.
- "Kunci API salah": `api_key` di `api/config.php` harus sama dengan Kunci API di layar Server.
- "Kesalahan database": pastikan `api/database.sql` sudah diimport dan MySQL menyala.
- Gagal menyimpan saat dipakai muncul banner merah di atas layar. Data yang belum tersimpan
  tampil di aplikasi tetapi belum masuk database, jadi cek koneksi lalu ulangi aksinya.

## Catatan keamanan (jujur)
Ini rancangan untuk tugas di jaringan lokal. API hanya dilindungi satu kunci yang tertanam di
aplikasi, dan hash password semua akun ikut terkirim ke aplikasi (verifikasi login dilakukan di HP).
Untuk aplikasi sungguhan, login harus diverifikasi di server dan data dibatasi per akun.
