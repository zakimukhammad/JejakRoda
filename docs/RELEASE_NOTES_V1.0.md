# Release Notes & Test Report — Jejak Roda MVP V1.0

**Versi Aplikasi:** `1.0.0` (`versionCode = 1`)  
**Application ID:** `com.ezlab.jejakroda`  
**Minimum SDK:** API 24 (Android 7.0 Nougat + Core Library Desugaring)  
**Target / Compile SDK:** API 35 (Android 15)  
**Tanggal Rilis Candidate:** 24 Desember 2026  

---

## 1. Ringkasan Fitur MVP V1.0

1. **100% Offline-First & Tanpa Login:** Seluruh data tersimpan secara eksklusif di penyimpanan internal perangkat (Room SQLite + DataStore + internal private media), tanpa izin `INTERNET` dan tanpa server eksternal.
2. **Design System Midnight Navy & Lime Green:** Dukungan penuh Light Mode, Dark Mode, dan Ikuti Sistem menggunakan Jetpack Compose Material 3.
3. **Onboarding Tanpa Login & Navigasi 5 Tab:** Splash Screen native, 3 slide onboarding + opsi langsung Pulihkan dari Backup, serta 5 tab navigasi bawah (*Beranda*, *Kendaraan*, *Riwayat*, *Pengingat*, *Pengaturan*).
4. **Manajemen Multi-Kendaraan (Mobil, Sepeda Motor, Sepeda):** CRUD profil, foto kendaraan terkompresi (maks 1600 px, koreksi EXIF), kendaraan utama/arsip, isolasi data ketat per kendaraan, serta adaptasi UI khusus Sepeda (tanpa field nomor mesin/BBM).
5. **Pencatatan & Histori Odometer:** Input cepat dari Dashboard, mode `+ Tambah Jarak` desimal khusus Sepeda, validasi anti-mundur dengan Bottom Sheet 3 pilihan, koreksi histori berantai, mekanisme **Reset / Ganti Speedometer** (`cumulative_distance_km`), metrik rata-rata harian/bulanan, serta grafik garis Compose Canvas.
6. **Riwayat Servis & Digital Service Book:** Pencatatan pekerjaan & komponen diganti, rincian biaya komponen/jasa, multi-foto nota & kondisi dengan viewer zoom, pencarian & filter periode/kendaraan, sinkronisasi odometer `SERVICE_SYNC`, serta sinkronisasi 1:1 ke tabel `expenses` tanpa pencatatan ganda.
7. **Maintenance Recommendation Engine:** 4 mode perhitungan (`KM_ONLY`, `TIME_ONLY`, `KM_AND_TIME` dengan prinsip *"mana yang tercapai lebih dahulu"*, `CONDITION_BASED`), template bawaan Mobil/Motor/Sepeda lengkap dengan disclaimer buku manual pabrikan, progres ganda KM & Waktu, histori penggantian permanen (`maintenance_logs`), dan proteksi *backdated service*.
8. **Notifikasi Lokal & Reminder Hub:** 4 Notification Channels, `MaintenanceCheckWorker` periodik 12 jam (WorkManager tahan reboot tanpa `SCHEDULE_EXACT_ALARM`), evaluasi instan pasca catat odometer, anti-duplikasi & cooldown (`notification_dispatch_logs`), deep link `jejakroda://schedule/{scheduleId}`, snooze 3 hari, dan penanganan izin Android 13+.
9. **Backup & Restore Lokal (JSON & ZIP + Foto):** Ekspor/impor melalui Storage Access Framework (tanpa izin storage), SHA-256 checksum, anti-ZipSlip & anti-ZipBomb, Pratinjau Isi Backup, mode *Merge* (idempotent berbasis UUID) & *Replace All* dalam satu transaksi Room + rollback safety media.

---

## 2. Laporan Pengujian & Verifikasi Build (Phase 10A)

| Pemeriksaan | Hasil | Keterangan |
|---|---|---|
| `assembleDebug` | **LULUS** | APK Debug terkompilasi bersih. |
| `assembleRelease` (R8 + `shrinkResources` + `lintVitalRelease`) | **LULUS (2,93 MB)** | Ukuran APK Release **2,93 MB** (memenuhi NFR-06 `≤ 20 MB`). Aturan ProGuard di [proguard-rules.pro](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/app/proguard-rules.pro) menjaga `@Serializable` DTO, Type-Safe Navigation Routes, Room entities, enums, dan `MaintenanceCheckWorker`. |
| `testDebugUnitTest` | **LULUS (100%)** | Seluruh suite unit test lulus: `DomainArchitectureBoundaryTest`, `KoinModulesVerificationTest` (termasuk `workerModule`), `PreferencesDataStoreTest`, `OnboardingViewModelTest`, `RoomConvertersAndFormattersTest`, `VehicleValidatorTest`, `AddVehicleUseCaseTest`, `OdometerMetricsCalculatorTest`, `RecordOdometerUseCaseTest`, `ServiceUseCasesTest`, `MaintenanceCalculationEngineTest` (13 skenario), `NotificationDeduplicatorTest`, `BackupValidatorTest`. |
| `compileDebugAndroidTestKotlin` | **LULUS (100%)** | `OnboardingFlowUiTest`, `JejakRodaDatabaseFoundationTest`, `VehicleDaoTest`, `AddVehicleUiTest`, `ServiceExpenseCascadeTest` terkompilasi bersih. |
| Ekspor Skema Room (`app/schemas/.../1.json`) | **TERVERIFIKASI** | 12 tabel MVP v1 terekspor bersih untuk kebutuhan uji migrasi V1.1 (`MIGRATION_1_2`). |

---

## 3. Panduan Build & Pengujian

```powershell
# Jalankan Debug + Release Build + Seluruh Unit Test (menggunakan JDK 17/21)
.\gradlew.bat "-Dorg.gradle.java.home=<PATH_TO_JDK_17_OR_21>" `
  "-Pkotlin.compiler.execution.strategy=in-process" `
  assembleDebug assembleRelease testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon

# Jalankan Instrumented Tests (memerlukan emulator atau perangkat Android terhubung)
.\gradlew.bat "-Dorg.gradle.java.home=<PATH_TO_JDK_17_OR_21>" connectedDebugAndroidTest --no-daemon
```

> **Catatan Signing Produksi:** Artefak `app-release-unsigned.apk` siap ditandatangani dengan keystore rilis produksi Anda melalui Android Studio (*Build → Generate Signed App Bundle / APK*) sebelum distribusi ke Google Play.
