# Panduan Kontribusi SISTA Android

Dokumen ini menetapkan standar rekayasa perangkat lunak untuk pengembangan aplikasi Android SISTA. Setiap perubahan kode dan Pull Request wajib mematuhi ketentuan di bawah ini serta lulus seluruh pemeriksaan otomatis di CI.

## 1. Sumber Data dari Server

Seluruh informasi yang ditampilkan di layar wajib berasal dari respons server (`sistem-terpadu`):

- Dilarang menggunakan pembangkit angka acak (`Random`, `.random()`, `.shuffled()`) untuk mengisi tampilan layar, serta dilarang menanam nilai bawaan fiktif yang menyerupai data nyata (seperti jumlah siswa tetap, nama berkas contoh, atau penulis pengumuman tiruan).
- Nilai yang tidak dikirim oleh server harus direpresentasikan sebagai `null` pada model data dan ditampilkan sebagai `"–"` di antarmuka pengguna. Properti model yang bersifat opsional dari backend wajib bertipe nullable, bukan diberi nilai bawaan `0`.
- Daftar data yang kosong harus ditampilkan menggunakan komponen `EmptyState` dengan penjelasan yang relevan, bukan kartu contoh.
- Pengujian arsitektur `NoFabricatedRandomnessTest` di `:app` memeriksa ketiadaan penggunaan nilai acak pada `src/main`. Penggunaan keacakan yang sah secara teknis (seperti efek partikel animasi) harus didaftarkan secara eksplisit beserta alasannya di dalam daftar `allowed` pada pengujian tersebut.

## 2. Persistensi Aksi ke Server

Setiap tombol atau interaksi yang mengubah data wajib memanggil endpoint backend yang sesuai:

- Dilarang mengubah state lokal semata tanpa mengirim perubahan ke server.
- Pembaruan antarmuka secara optimis diperbolehkan, namun wajib dikembalikan ke nilai semula (*rollback*) disertai penayangan pesan kesalahan dari server apabila panggilan jaringan gagal.
- Apabila endpoint backend belum tersedia, tambahkan terlebih dahulu di repositori `sistem-terpadu` atau sembunyikan aksi tersebut dari antarmuka.
- Tampilkan pesan kesalahan yang dikirim oleh server (menggunakan `serverMessageOf` di `:core:data`), bukan sekadar kode status HTTP mentah.

## 3. Kontrol Akses Berbasis Kapabilitas Server

Hak akses layar dan fitur untuk setiap peran pengguna ditentukan sepenuhnya oleh daftar kapabilitas dari server:

- Gunakan mekanisme `capabilities` (`FeatureCatalog`, `LocalCapabilityState.canOpen(route)`, dan `guardedComposable`). Dilarang menambahkan percabangan pemeriksaan nama peran atau daftar peran secara langsung di dalam layar.
- Setiap entri menu dan pintasan harus menavigasi ke rute nyata yang dibangun melalui `createRoute(...)`, bukan pola rute mentah yang masih memuat `{placeholder}` (diverifikasi oleh `FeatureCatalogTest`).
- Layar yang menampilkan data spesifik satu anak atau satu kelas harus membawa pengenalnya di dalam rute (`studentUuid`, `classroomId`), bukan mengambil entri pertama secara implisit.
- Setiap `ViewModel` hanya boleh memuat endpoint yang dibutuhkan oleh layarnya sendiri.

## 4. Standar Antarmuka Pengguna dan `:core:ui`

- Bangun layar baru maupun perubahan layar menggunakan komponen dan token dari `:core:ui` (`SistaTopBar`, `SistaCard`, `StatTile`, `StatusPill`, `InlineBanner`, `EmptyState`, `ErrorState`, `SkeletonList`, `FilterChipRow`, serta `SistaTheme`, `Spacing`, dan `StatusTone`). Hindari penambahan pemakaian komponen warisan `Sulaone*`.
- Pisahkan komposabel layar menjadi dua lapis: `XxxScreen(viewModel, ...)` yang mengelola pengumpulan state dan efek samping, serta `XxxContent(state, callbacks)` yang bersifat *stateless* agar dapat diuji langsung dengan pratinjau dan pengujian tangkapan layar.
- Zona waktu tampilan menggunakan `Asia/Jakarta`. Pemformatan angka dan tanggal mengikuti bahasa aktif aplikasi, dengan tetap menggunakan digit Latin untuk bahasa Arab.

## 5. Dukungan Tiga Bahasa (`id`, `en`, `ar`) dan Tata Letak RTL

Aplikasi mendukung Bahasa Indonesia (`values`), Bahasa Inggris (`values-en`), dan Bahasa Arab (`values-ar`) yang disinkronkan dengan preferensi akun di server melalui `AppLocale` dan `LocaleSync` (`PUT me/locale`):

- Seluruh teks statis di layar wajib diambil dari berkas sumber daya `res/values/strings.xml` beserta terjemahan kuncinya yang identik di `values-en/strings.xml` dan `values-ar/strings.xml`. Gunakan `stringResource(...)` di dalam komposabel atau `UiText` dari `ViewModel` dan fungsi pemformatan.
- Data dinamis dari server (nama pengguna, nama kelas, pesan server) ditampilkan apa adanya karena server telah menyesuaikannya dengan bahasa pengguna.
- Jangan mengambil keputusan logika program berdasarkan teks pesan atau judul dari server karena teks tersebut diterjemahkan. Gunakan kode stabil yang menyertainya (`error_code`, `code`, `category_code`).
- Bahasa Arab menggunakan arah baca kanan-ke-kiri (RTL). Gunakan modifier dan perataan berbasis `start`/`end` (`Arrangement.Start`, `Alignment.Start`, `padding(start = ..., end = ...)`), bukan `left`/`right`.
- Pengujian `LocalizationTest` memastikan keselarasan kunci dan penanda format (`%1$s`, `%d`) di ketiga bahasa. Pengujian `HardcodedUiTextTest` mencegah penambahan teks literal di kode sumber; ketika sebuah berkas diterjemahkan ke `strings.xml`, kurangi angka batasnya atau hapus entrinya dari daftar `debt`.

## 6. Kewajiban Pengujian

Setiap perubahan kode harus disertai pengujian yang memadai sebelum diajukan sebagai Pull Request:

- **Unit Test JVM:** logika murni (pemformatan, pengelompokan, pemetaan model, aturan bisnis, dan state `ViewModel`) wajib memiliki unit test di `src/test`.
- **Screenshot Test Roborazzi:** setiap layar wajib memiliki pengujian tangkapan layar Roborazzi di direktori `screenshots/` modul terkait yang mencakup kondisi data terisi, kosong (`EmptyState`), gagal (`ErrorState`), memuat (`SkeletonList`), mode gelap, serta varian bahasa Inggris (`en-`) dan Arab RTL (`ar-ldrtl-`) untuk layar baru.
- Jangan menghapus atau memperlemah asersi pengujian yang sudah ada hanya untuk meloloskan build. Apabila aturan bisnis berubah, perbarui pengujian sesuai invarian baru dan jelaskan alasannya pada deskripsi Pull Request.

Jalankan rangkaian verifikasi penuh sebelum mengirim perubahan:

```bash
export ANDROID_HOME=/opt/android-sdk JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew :feature:<modul>:recordRoborazziDebug
```

## 7. Konvensi Git dan Pull Request

- Tulis pesan commit dan deskripsi Pull Request dalam Bahasa Indonesia yang jelas: jelaskan permasalahan atau kebutuhan, alasan perubahan, serta ringkasan solusi teknis yang diterapkan.
- Tautkan Pull Request pasangan di repositori `sistem-terpadu` apabila perubahan menyangkut kontrak API.
- Jangan menyertakan baris atribusi otomatis pada pesan commit maupun catatan kaki otomatis pada deskripsi Pull Request.
- Jangan melakukan commit terhadap berkas `local.properties`, `gradle/gradle-daemon-jvm.properties`, berkas keystore, atau kredensial rahasia.
