# Lexxy STORE.ID — Auto Clicker Turnamen (Android)

Aplikasi Android (Kotlin + Jetpack Compose) untuk menjalankan pertandingan otomatis di game
The Spike Volleyball Story: pengenalan gambar (MediaProjection) + ketukan otomatis (Accessibility Service).

> **STATUS PENGUJIAN — BACA DULU**
> Kode ini **belum pernah dikompilasi dan belum diuji di perangkat Android nyata**.
> Proyek disusun di lingkungan tanpa Android SDK dan tanpa jaringan, jadi tidak ada APK yang dibangun
> dan tidak ada fitur yang terbukti berfungsi. Kemungkinan ada error kompilasi kecil atau perilaku
> yang perlu disetel saat uji pertama (terutama skor pengenalan gambar dan timing klik).
> Daftar uji ada di bagian "Checklist uji" di bawah.

## Cara membangun APK

### Opsi A — Android Studio (paling mudah)
1. Install Android Studio (Koala atau lebih baru) dengan JDK 17.
2. `File > Open` → pilih folder `LexxyStore`.
3. Tunggu Gradle sync selesai (Android Studio akan mengunduh SDK 34 bila diminta).
4. `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
5. APK ada di `app/build/outputs/apk/debug/app-debug.apk`.

Jika ada error kompilasi, salin pesannya ke saya dan akan saya perbaiki.

### Opsi B — GitHub Actions (tanpa install apa pun)
1. Buat repository GitHub, unggah seluruh isi folder ini.
2. Buka tab **Actions → Build APK Debug → Run workflow**.
3. Unduh artifact `LexxyStoreID-debug-apk`.

## Instalasi di HP
1. Salin `app-debug.apk` ke HP, buka, izinkan "Install dari sumber tidak dikenal".
2. Android 13+: karena APK dipasang di luar Play Store, buka **Setelan → Aplikasi → Lexxy STORE.ID → ⋮ → Izinkan setelan terbatas** *sebelum* mengaktifkan Accessibility.

## Penggunaan
1. **Izin** (panel STATUS IZIN, ketuk yang merah):
   - Accessibility Service → aktifkan "Lexxy STORE.ID".
   - Overlay → izinkan "Tampil di atas aplikasi lain".
   - Screen Capture → pilih "Mulai sekarang". Harus diulang setiap aplikasi dimulai ulang (aturan Android).
2. **Siapkan 6 gambar** (panel IMAGE RECOGNITION): ambil screenshot tombol dari game, lalu tekan **GANTI**,
   pilih screenshot, **crop** pas pada tombol/ikon yang unik, **SIMPAN**. Enam gambar: Persiapan Pertandingan,
   Mulai Pertandingan, MY+, Next/Continue, Menantang Kembali, Konfirmasi.
3. **Tes pengenalan**: tekan **TES** (atau TES SEMUA), lalu dalam 3 detik buka layar game yang menampilkan tombol itu.
   Skor dan koordinat muncul di notifikasi dan Log Aktivitas. Jika skor di bawah threshold, crop ulang atau turunkan Confidence.
4. **Klik manual**: tekan ATUR POSISI KLIK → aplikasi turun ke belakang → dalam 5 detik buka game → ketuk titik yang diinginkan
   (titik yang dipakai setelah MY+ selesai). Atau ketik X/Y langsung.
5. Atur **MATCH CONFIGURATIONS** langsung di Lobby (tersimpan otomatis).
6. Tekan **START**. Panel mengambang muncul; buka game dan kontrol lewat panel (▶ / II / ■).

## Urutan otomatis (default 3 putaran = 17 STEP)
Per putaran: Persiapan → Mulai → MY+ ×14 → klik manual ×1 → Next/Continue.
Akhir siklus: Menantang Kembali → Konfirmasi, lalu kembali ke STEP 1 sesuai pengulangan.
Jumlah STEP = putaran × 5 + 2.

## Perilaku penting
- Jeda normal (default 2000 ms) diberikan setelah setiap STEP normal. Klik MY+ dilakukan beruntun
  tanpa jeda normal (interval default 0 ms = secepat Android memproses gesture; satu klik biasanya puluhan ms).
- Gambar tidak ditemukan sampai timeout → status ERROR dan proses berhenti (tidak lanjut ke STEP berikutnya).
- Setelah klik tombol, aplikasi memverifikasi tombol sudah hilang (maks 2× ulang klik). Bisa dimatikan di SETTING.
- Perubahan konfigurasi saat RUNNING berlaku mulai siklus berikutnya.
- PAUSE menahan klik berikutnya; satu gesture yang sudah terkirim (≈25 ms) tetap selesai.
- Proses berhenti jika Accessibility/Overlay/Screen Capture dicabut. Opsi "Package game" di SETTING menghentikan proses jika aplikasi lain berada di depan.
- Jangan letakkan panel mengambang di atas titik yang akan diklik (panel menangkap sentuhan di areanya).
- Tangkapan layar mengikuti orientasi layar saat ini; template sebaiknya diambil dari perangkat dan orientasi yang sama dengan saat dipakai.

## Catatan teknis
- Pengenalan gambar memakai template matching ZNCC yang ditulis langsung di Kotlin (tanpa OpenCV agar build tidak bergantung pada pustaka eksternal).
- Konfigurasi di DataStore; template gambar sebagai PNG di penyimpanan internal aplikasi.
- Banner: `app/src/main/res/drawable-nodpi/banner_lexxy.jpg` (gambar asli, tidak digambar ulang, proporsi dipertahankan).
- Tata letak: 3 kolom di layar lebar (≥ 840dp, mengikuti referensi), 1 kolom di HP potret.
- Peringatan: automasi pada game online dapat melanggar syarat layanan game. Pakai dengan risiko sendiri.

## Checklist uji (belum dijalankan)
- [ ] Build debug sukses, APK terpasang, ikon & nama "Lexxy STORE.ID"
- [ ] Banner tampil di paling atas, tidak terpotong
- [ ] Tiga izin bisa diaktifkan dan indikator berubah hijau
- [ ] Konfigurasi tersimpan setelah aplikasi ditutup dan HP restart
- [ ] Simpan/crop/tes enam gambar, skor ≥ threshold pada layar game
- [ ] START/PAUSE/STOP dari Lobby dan dari panel mengambang
- [ ] 17 STEP berurutan, MY+ tepat 14 klik beruntun, jeda 2 detik setelahnya
- [ ] Loop Unlimited dan pengulangan terbatas
- [ ] ERROR saat gambar tidak ada, tidak lanjut ke STEP berikutnya
- [ ] Proses berhenti saat izin dicabut / game ditutup
