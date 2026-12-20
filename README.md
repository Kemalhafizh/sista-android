# SISTA Android

Aplikasi seluler Sistem Informasi Sekolah Terpadu (SISTA) untuk SMA Islam Sultan Agung 1 Semarang. Aplikasi ini dibangun dengan Kotlin dan Jetpack Compose menggunakan arsitektur multi-modul serta terhubung ke backend Laravel (`sistem-terpadu`).

## Ruang Lingkup Fungsional

Aplikasi Android melayani kebutuhan operasional harian di kelas dan di rumah berdasarkan kapabilitas akun yang diberikan oleh server:

- **Siswa:** beranda kontekstual, jadwal pelajaran, presensi sesi kelas melalui pemindaian kode QR per mata pelajaran, nilai akademik, rapor, remedial, ujian berbasis komputer (CBT), materi dan tugas e-learning, tagihan keuangan, katalog perpustakaan, kalender akademik, bimbingan konseling, pelaporan perundungan, riwayat kesehatan UKS, kedisiplinan, ekstrakurikuler, prestasi, Mutabaah Yaumiyah, setoran audio Tahsin, evaluasi guru, dan pengumuman.
- **Orang Tua / Wali Murid:** pemantauan kehadiran dan perkembangan akademik anak, rincian kehadiran per mata pelajaran, konsultasi dengan wali kelas, rincian tagihan dan pembayaran SPP, serta pengumuman sekolah.
- **Guru:** pembukaan sesi kelas dan penayangan kode QR presensi dinamis, daftar hadir dan jurnal mengajar harian, penilaian harian dan remedial, bank soal dan pengawasan ujian CBT, peninjauan setoran Tahsin siswa, serta komunikasi dengan orang tua.
- **BK, UKS, dan Staf Akademik:** pencatatan sesi konseling, kunjungan UKS, manajemen sesi kelas aktif, serta koreksi presensi teraudit.
- **Widget Layar Utama:** ringkasan jadwal pelajaran, rekap presensi harian, status tagihan SPP, dan jadwal waktu sholat.

## Struktur Modul

Repositori ini dibagi ke dalam modul aplikasi utama, modul inti (`:core:*`), modul fitur (`:feature:*`), serta proyek pengujian E2E terpisah:

### Modul Utama
- `:app`: titik masuk aplikasi (`SulaoneApplication`, `MainActivity`), graf navigasi utama (`AppNavigation`), penyedia widget layar utama, serta konfigurasi injeksi dependensi Hilt (`NetworkModule`, `RepositoryModule`, `StorageModule`).

### Modul Inti (`:core`)
- `:core:model`: kelas data domain dan DTO serialisasi tanpa dependensi Android.
- `:core:common`: utilitas lintas modul, manajemen sesi dan lokalisasi (`AppLocale`, `SessionManager`), katalog fitur dan kapabilitas (`FeatureCatalog`, `Screen`), perutean tautan dalam (`DeepLinkRouter`), penyimpanan konsep formulir (`FormDraftStore`), serta telemetri.
- `:core:database`: basis data lokal Room (`SistaDatabase`), DAO, entitas antrean luring, dan penyimpanan lokal (`SulaoneLocalStore`).
- `:core:network`: klien HTTP Retrofit/OkHttp (`ApiClient`), antarmuka layanan REST API, pencegat autentikasi dan bahasa, antrean sinkronisasi luring (`OfflineActionQueue`, `SyncManager`), penyedia waktu server (`ServerTimeProvider`), serta klien WebSocket Reverb (`ReverbWebSocketManager`).
- `:core:designsystem`: token desain, tipografi, warna, tata letak adaptif, dan komponen dasar.
- `:core:ui`: sistem desain bersama (`SistaTheme`, `Spacing`, `StatusTone`, `UiText`) serta komponen standar layar (`SistaTopBar`, `SistaCard`, `StatTile`, `StatusPill`, `InlineBanner`, `EmptyState`, `ErrorState`, `SkeletonList`, `FilterChipRow`).
- `:core:data`: implementasi repositori yang menjembatani layanan jaringan, basis data lokal, dan lapisan presentasi.

### Modul Fitur (`:feature`)
- `:feature:auth`: autentikasi pengguna dan masuk dengan biometrik perangkat.
- `:feature:home`: layar beranda lintas peran dan pusat layanan (`ServicesHub`).
- `:feature:academic`: jadwal, presensi QR siswa, nilai, rapor, e-learning, perpustakaan, kalender, BK, laporan perundungan, UKS, kedisiplinan, ekstrakurikuler, prestasi, evaluasi guru, pengumuman, dan SPMB.
- `:feature:cbt`: daftar ujian, validasi token ujian, ruang pengerjaan ujian CBT, dan pengamanan sesi ujian.
- `:feature:finance`: rincian tagihan, riwayat pembayaran, dan instruksi pembayaran SPP.
- `:feature:ibadah`: pencatatan ibadah harian (Mutabaah) serta perekaman dan peninjauan Tahsin.
- `:feature:chat`: daftar percakapan dan ruang pesan antara orang tua dan guru.
- `:feature:profile`: profil pengguna, pengaturan bahasa dan tampilan, pemindai QR acara, serta pembaruan aplikasi.
- `:feature:parent`: dasbor orang tua dan rincian perkembangan anak.
- `:feature:teacher`: dasbor guru, manajemen sesi kelas dan kode QR, daftar hadir, jurnal mengajar, penilaian, dan pengawasan CBT.
- `:feature:admin`: dasbor pimpinan, manajemen sesi kelas lintas rombongan belajar, dan koreksi presensi.

### Pengujian Ujung-ke-Ujung (`e2e/`)
- Proyek Gradle mandiri untuk pengujian Appium dan pemeriksaan anggaran memori/ANR menggunakan `adb`. Lihat [`e2e/README.md`](e2e/README.md) untuk rincian penggunaan.

## Prasyarat Lingkungan Pengembangan

- **JDK:** Java 21 LTS (misalnya OpenJDK 21 / Zulu 21; target bytecode APK tetap Java 17 demi kompatibilitas `minSdk 26`).
- **Android SDK:** `compileSdk 37`, `targetSdk 35`, `minSdk 26`.
- **Gradle:** menggunakan Gradle Wrapper (`./gradlew`) yang disertakan di repositori.

Pastikan variabel lingkungan `JAVA_HOME` dan `ANDROID_HOME` (atau berkas `local.properties` di root proyek) menunjuk ke instalasi JDK 21 LTS dan Android SDK yang valid:

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/opt/android-sdk
```

## Konfigurasi Koneksi Server

Konfigurasi titik akhir backend berada pada `core/network/src/main/java/com/sultanagung1/sista/core/util/Constants.kt`:

- **Emulator Android (AVD):** otomatis mengarah ke `http://10.0.2.2:8000/api/v1/` (REST API) dan `10.0.2.2:8080` (Reverb WebSocket).
- **Perangkat Fisik (melalui USB debugging):** mengarah ke `http://127.0.0.1:8000/api/v1/`. Jalankan penerusan porta `adb` agar perangkat fisik dapat menjangkau server lokal di mesin pengembang:
  ```bash
  adb reverse tcp:8000 tcp:8000
  adb reverse tcp:8080 tcp:8080
  ```

Berkas konfigurasi lokal seperti `local.properties`, keystore penandatanganan rilis, dan kunci rahasia tidak boleh dimasukkan ke dalam repositori.

## Perintah Build dan Pengujian

Jalankan perintah berikut dari direktori root proyek:

1. **Membangun APK Debug, Menjalankan Unit Test JVM, dan Pemeriksaan Lint:**
   ```bash
   ./gradlew assembleDebug testDebugUnitTest lintDebug
   ```

2. **Menjalankan Unit Test pada Modul Tertentu:**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :feature:teacher:testDebugUnitTest
   ```

3. **Merekam atau Memverifikasi Screenshot Roborazzi:**
   ```bash
   ./gradlew :feature:<nama-modul>:recordRoborazziDebug
   ./gradlew :feature:<nama-modul>:verifyRoborazziDebug
   ```

## Panduan Kontribusi

Standar arsitektur, aturan integrasi API, lokalisasi tiga bahasa (`id`, `en`, `ar`), serta persyaratan pengujian dapat dilihat pada [`CONTRIBUTING.md`](CONTRIBUTING.md).
