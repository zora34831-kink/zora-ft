# ZORA FT

Aplikasi Android turnamen Free Fire Clash Squad. Pengembang: **Zora Dev**.

## Fitur yang disiapkan
- Masuk menggunakan akun Google melalui Firebase Authentication.
- Chat global real-time.
- Jadwal FT, informasi room, dan panel admin.
- Klasemen kemenangan dan catatan juara.
- Chat pribadi pengguna dengan admin manusia.
- Grup privat yang dibuat admin dan dibatasi berdasarkan UID anggota.
- Tema hitam / putih dengan pilihan tersimpan.
- Informasi aplikasi dan pemeriksaan versi melalui `update.json`.

## Buka di AndroidIDE
1. Unduh repositori sebagai ZIP atau kloning.
2. Buka folder proyek di AndroidIDE.
3. Buat proyek Firebase di Firebase Console.
4. Tambahkan aplikasi Android dengan ID `com.zoraft.app`.
5. Unduh `google-services.json` dan letakkan di folder `app/`.
6. Aktifkan Google sebagai penyedia di Firebase Authentication.
7. Buat Cloud Firestore dan Storage.
8. Publikasikan `firestore.rules` dan `storage.rules`.
9. Sinkronkan Gradle dan bangun APK.

## Tanda tangan APK permanen (wajib untuk setiap pembaruan)
Gunakan **file keystore yang sama** untuk semua versi ZORA FT. Jangan membuat keystore baru saat merilis pembaruan.

1. Simpan file pribadi `zoraft-release.jks` di folder utama proyek (sejajar dengan `settings.gradle`).
2. Buat file `keystore.properties` di folder utama proyek dengan isi berikut, lalu ganti nilai contoh dengan kredensial keystore milikmu:
   ```properties
   storeFile=zoraft-release.jks
   storePassword=GANTI_DENGAN_PASSWORD_STORE
   keyAlias=zoraft
   keyPassword=GANTI_DENGAN_PASSWORD_KEY
   ```
3. Pastikan `keystore.properties` dan `zoraft-release.jks` tidak diunggah ke GitHub. Keduanya sudah dikecualikan melalui `.gitignore`.
4. Sinkronkan Gradle, lalu pilih tugas `assembleRelease` atau Build APK release di AndroidIDE.
5. Cadangkan file JKS dan password di tempat aman. Jangan mengubah atau kehilangan keduanya.

Jika `keystore.properties` belum dibuat, konfigurasi release belum ditandatangani dengan keystore rilis. Jangan distribusikan APK sebelum memastikan tanda tangan rilisnya benar.

## Penting: konfigurasi admin
Akses admin menggunakan Firebase custom claim `admin: true`. Berikan claim dari lingkungan tepercaya menggunakan Firebase Admin SDK. Jangan pernah menambahkan cara menjadikan diri admin dari aplikasi Android. Setelah claim diberikan, pengguna perlu keluar dan masuk kembali agar token diperbarui.

Contoh pemberian claim (jalankan hanya di server/admin tepercaya):
```js
await getAuth().setCustomUserClaims("UID_ADMIN", { admin: true });
```

## Pemeriksaan pembaruan
Aplikasi membaca `update.json` di cabang utama. Setiap rilis:
1. Naikkan `version` dan `version_code`.
2. Unggah APK ke GitHub Releases.
3. Isi `download_url` dengan tautan unduh rilis yang benar.
4. Isi `notes` dengan catatan versi.

## Format turnamen
Clash Squad, BO1, empat tim, dua semifinal dan satu final. Hanya satu Juara 1 dicatat.

## Batasan yang harus diselesaikan sebelum rilis publik
- Notifikasi push FCM perlu layanan pengiriman tepercaya dan token perangkat.
- Unggah foto, status pesan terkirim/terbaca, moderasi lanjutan, dan alur instalasi APK perlu pengujian perangkat.
- Aplikasi perlu diuji dan dibangun di AndroidIDE dengan konfigurasi Firebase yang valid.
