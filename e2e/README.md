# Pengujian E2E, ADB Stress, dan Anggaran Memori/ANR

Modul ini berisi rangkaian pengujian ujung-ke-ujung (E2E) berbasis Appium serta skrip pengujian ketahanan perangkat melalui `adb` untuk aplikasi Android SISTA.

## Arsitektur Modul Terpisah

Direktori `e2e/` memiliki `settings.gradle` tersendiri dan tidak disertakan di `settings.gradle` utama. Pemisahan ini menjaga agar dependensi `appium-java-client` dan `selenium` tidak membebani resolusi classpath pada siklus build aplikasi utama (`./gradlew assembleDebug` atau `testDebugUnitTest`).

## Prasyarat Eksekusi

1. Android SDK dan emulator (atau perangkat fisik) yang sedang berjalan dengan APK debug (`:app:assembleDebug`) terpasang.
2. Server Appium berjalan di `http://127.0.0.1:4723` (atau sesuai variabel lingkungan `APPIUM_URL`).
3. Perintah `adb` tersedia di `PATH`.
4. Variabel lingkungan berikut wajib diatur sebelum menjalankan pengujian:
   - `E2E_STUDENT_ID` dan `E2E_STUDENT_PASSWORD`: kredensial akun siswa yang terdaftar di server target.
   - `E2E_CBT_EXAM_TOKEN`: token 6 digit dari sesi ujian CBT yang sedang aktif di server target.
   - `ANDROID_E2E_UDID` (opsional): pengenal perangkat apabila terdapat lebih dari satu perangkat terhubung ke `adb`.

## Menjalankan Pengujian

```bash
cd e2e
./gradlew test
```

Untuk menjalankan pengujian stress dan pemeriksaan anggaran memori/ANR:

```bash
e2e/scripts/monkey_stress_test.sh com.sultanagung1.sista 800
e2e/scripts/memory_anr_budget_check.sh com.sultanagung1.sista
```

## Penanda Aksesibilitas (`testTag`)

Appium (melalui driver UiAutomator2) membaca pohon aksesibilitas native Android. Agar elemen Compose dapat ditemukan sebagai `resource-id` oleh UiAutomator2:

- Properti `testTagsAsResourceId = true` diaktifkan pada root semantics Compose di `MainActivity.kt` untuk build debug.
- `Modifier.testTag(...)` dipasang pada komponen utama alur pengujian: pemilih peran login, kolom identitas dan kata sandi, tombol masuk, `home_screen_root`, input token CBT, tombol mulai ujian, opsi jawaban (`cbt_option_A`..`E`), navigasi soal, serta dialog konfirmasi pengumpulan ujian.
