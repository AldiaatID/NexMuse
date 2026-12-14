# NexMuse

Aplikasi Android untuk login ke beberapa akun [Muse](https://muse.ai/) dari satu perangkat dan mengobrol dengan akun tersebut di satu ruang. Dikembangkan dari [Muse Multi 1.4.0 karya peraja](https://github.com/peraja/muse-multi) dengan lisensi MIT.

## Cara pakai

1. Buka **Akun → Tambah akun** dan login menggunakan email pada halaman resmi Muse. Ulangi untuk setiap akun. Multiakun memerlukan Android System WebView dengan dukungan profil terisolasi.
2. Buka **Grup**. Ketuk nama akun untuk memilih penerima atau ketik `@nama`. Pesan tanpa pilihan dikirim ke semua akun dengan sesi terdeteksi. Aplikasi menjalankan hingga lima akun bersamaan dan melanjutkan akun lainnya saat slot kosong.
3. Balasan yang bisa dibaca muncul di Grup. Indikator mengetik mengikuti tombol **Stop** atau penanda streaming milik Muse. **Batal** menghentikan penantian aplikasi. Giliran yang sudah dikirim dapat tetap berjalan di Muse.
4. Geser pesan untuk mengutip atau memilih akun. Pengaturan grup menyediakan nama ruang, riwayat privat di perangkat, opsi Cloudflare Space yang sudah ada, dan opsi **Percakapan antar-Muse**.
5. Jika opsi antar-Muse aktif, baris pertama berformat `@nama: pertanyaan` dapat memicu satu putaran balasan tambahan. Balasan pada putaran tambahan tidak diteruskan lagi.
6. **Monitor** menampilkan koneksi Muse, profil yang ada di RAM dan kuota yang berhasil terbaca. **Pengaturan** menyediakan pemeriksaan update dan pilihan pemantauan latar belakang.

Riwayat ruang lokal tersimpan di SQLite perangkat dan WebView menyimpan sesi login sesuai kebijakan Muse. Penyimpanan lokal tidak membutuhkan VPS atau Cloudflare Worker. Mode Worker tetap tersedia untuk pengguna yang sudah memiliki endpoint dan ingin mengakses riwayat melalui endpoint itu.

Jika pesan gagal sebelum tombol Kirim Muse dijalankan, Grup menawarkan **Coba ulang** untuk akun itu saja. Balasan akun lain tidak diulang. Jika klik sudah terjadi atau hasil pengiriman tidak pasti, buka chat akun Muse untuk memeriksa giliran itu. Pilihan coba ulang berlaku untuk pesan terakhir selama ruang aktif dan tidak disimpan setelah aplikasi ditutup.

## Build dan rilis

Gunakan JDK 17 atau 21 dan Android SDK API 34. Jalankan:

```bash
node --test tests/muse-group.test.cjs
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Edisi produksi NexMuse memakai ID paket `com.aldiaatid.nexmuse`. APK uji 1.5.3 memakai `com.aldiaatid.nexmuse.preview.v12` sehingga dapat dipasang berdampingan dengan versi lama. Setiap aplikasi menyimpan sesi dan riwayat di paketnya sendiri, jadi NexMuse memerlukan login Muse tersendiri.

[GitHub Actions](https://github.com/AldiaatID/NexMuse/actions) membangun APK QA pada push dan PR. Untuk rilis, simpan keystore produksi yang sama sebagai secret `NEXFORA_MUSE_KEYSTORE_B64`, `NEXFORA_MUSE_STORE_PASSWORD`, dan `NEXFORA_MUSE_KEY_PASSWORD`. Set variabel `NEXFORA_MUSE_KEY_ALIAS` dan `NEXFORA_MUSE_SIGNER_SHA256` menggunakan alias dan SHA-256 sertifikat produksi. Keystore dan kata sandi tidak masuk Git. Untuk build lokal gunakan `keystore.properties.example` sebagai acuan.

Setelah pengujian Android dan akun Muse lulus, tag commit yang diuji dengan `v<versionName>`. Workflow memeriksa sertifikat dan versi APK lalu membuat draf [GitHub Release](https://github.com/AldiaatID/NexMuse/releases). Publikasikan draf setelah verifikasi akhir. Pertahankan ID paket dan sertifikat produksi, lalu naikkan `versionCode` pada setiap update untuk menjaga sesi dan riwayat. Pengaturan → Cek Update membaca `update.properties` dari aset rilis stabil terbaru di GitHub. Tombol Unduh menampilkan progres di NexMuse. Setelah ukuran, checksum (jika tersedia), versi, dan sertifikat APK diverifikasi, NexMuse membuka installer resmi Android. Android dapat meminta izin memasang dari NexMuse pada penggunaan pertama dan tetap meminta konfirmasi setiap pemasangan. Tidak ada pemasangan diam-diam atau perubahan Play Protect. Sertakan kedua aset ini pada setiap rilis stabil.

## Batas integrasi

Grup memakai komposer dan struktur halaman Muse yang sudah diautentikasi. Perubahan antarmuka, sesi kedaluwarsa, pembatasan akun, atau WebView yang dihentikan Android dapat menghentikan giliran. Status dan balasan tidak diperkirakan saat halaman Muse tidak memberi sinyal yang diperlukan. Pemantauan grup berlangsung selama proses aplikasi masih hidup.

## Lisensi

[MIT](LICENSE), Copyright © 2026 peraja. [Proyek dan aset asli](https://github.com/peraja/muse-multi).
