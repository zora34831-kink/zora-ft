# ZORA FT

Aplikasi Android turnamen Free Fire Clash Squad.

- Nama aplikasi: ZORA FT
- Pengembang: Zora Dev
- Teknologi: Android Java + XML
- Tema: hitam dan putih, dapat diganti dan tersimpan otomatis
- Bahasa antarmuka: Indonesia

## Membuka di AndroidIDE
1. Unduh atau kloning repositori.
2. Buka folder proyek di AndroidIDE.
3. Sinkronkan Gradle.
4. Bangun APK melalui menu Build.

## Firebase
Buat proyek Firebase dan daftarkan aplikasi dengan ID `com.zoraft.app`. Siapkan Authentication, Cloud Firestore, Storage, dan Cloud Messaging. Tambahkan `google-services.json` ke folder `app/` dan aktifkan plugin Google Services sebelum menghubungkan layanan Firebase di kode.

Aturan awal Firestore tersedia di `firestore.rules`. Tinjau sebelum dipakai. Klaim admin harus diberikan melalui Firebase Admin SDK atau lingkungan tepercaya, bukan dari aplikasi pengguna.

## Pembaruan APK
Aplikasi membaca `update.json` dari cabang utama repositori. Isi `download_url` dengan tautan APK rilis GitHub setelah APK tersedia. Naikkan `version` dan `version_code` pada setiap rilis.

## Status implementasi
Kerangka Android, navigasi, halaman awal, pilihan tema, dan pemeriksa manifest pembaruan sudah disiapkan. Chat global, autentikasi Google, jadwal dan klasemen daring, grup privat, serta pesan langsung admin belum aktif sampai konfigurasi dan integrasi Firebase diselesaikan.
