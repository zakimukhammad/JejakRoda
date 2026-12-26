# Release Notes & Test Report — Jejak Roda V1.1

**Versi Aplikasi:** `1.1.0` (`versionCode = 2`)  
**Application ID:** `com.ezlab.jejakroda`  
**Minimum SDK:** API 24 (Android 7.0 Nougat + Core Library Desugaring)  
**Target / Compile SDK:** API 35 (Android 15)  
**Skema Room Database:** Versi `3` (migrasi aman `1 → 2 → 3` tanpa *destructive migration*)  
**Skema Backup:** `schemaVersion = 2` (backward-compatible membaca & me-restore Backup V1.0 `schemaVersion = 1`)  
**Tanggal Rilis Candidate:** 26 Desember 2026  

---

## 1. Fitur Baru pada V1.1 (Milestone 2)

1. **Manajemen Pengeluaran Lengkap (`SCR-16` — Phase 7):**
   - Segmen **Riwayat Servis | Pengeluaran** pada tab bawah Riwayat dan akses khusus per kendaraan dari Detail Kendaraan.
   - Ringkasan Hero (Total sesuai filter, Bulan Ini, Tahun Ini), grafik distribusi kategori berbasis Compose Canvas, filter periode/kendaraan/kategori, serta pengelolaan **kategori kustom** (dengan *soft-archive* otomatis untuk kategori yang sudah terpakai transaksi).
   - Proteksi anti-pencatatan ganda: pengeluaran otomatis dari Servis (`SERVICE_RECORD`) dan BBM (`FUEL_LOG`) tampil dengan badge asal transaksi dan diarahkan ke layar asalnya untuk pengeditan.

2. **Manajemen Dokumen & Pengingat Pajak Kendaraan (`SCR-17` — Phase 7):**
   - Pencatatan masa berlaku STNK, Pajak Kendaraan, Asuransi, dan dokumen lainnya, lengkap dengan nomor dokumen, estimasi biaya, lampiran foto privat (viewer fullscreen), dan tombol cepat **Perpanjang Dokumen** (+ opsi catat biaya perpanjangan otomatis ke Pengeluaran).
   - Evaluasi kedaluwarsa (`ACTIVE`, `EXPIRING_SOON` H-30/H-7, `DUE_TODAY`, `EXPIRED`) terintegrasi dengan `MaintenanceCheckWorker` (kanal notifikasi lokal `jejakroda_document`, deep link `jejakroda://documents/{vehicleId}`) dan tampil di **Reminder Hub (`SCR-15`)** lengkap dengan tombol *Tunda 3 Hari*.

3. **Checklist Pemeriksaan Rutin (`SCR-18` — Phase 8):**
   - Template pemeriksaan otomatis sesuai jenis kendaraan (Mobil 8 poin, Sepeda Motor 7 poin, Sepeda 6 poin) + tambah poin kustom.
   - 3 status kondisi (*Baik*, *Perlu Diperiksa*, *Perlu Diperbaiki*), histori pemeriksaan per kendaraan, dan tombol cepat **"Catat Servis"** langsung bila ada poin yang perlu diperbaiki.

4. **Catatan Konsumsi BBM (`SCR-19` — Phase 8, Khusus Mobil & Motor):**
   - Perhitungan akurat metode ***Full-to-Full Cumulative*** (`FuelEfficiencyCalculator`): mengakumulasi pengisian parsial hingga isi penuh berikutnya, memutus segmen bila ada pengisian terlewat (`isMissedPrevious`), serta menghitung rata-rata *distance-weighted* (`km/L` & `Rp/km`).
   - Grafik tren efisiensi `km/L` (Compose Canvas), sinkronisasi opsional ke odometer (`FUEL_SYNC`) dan ke pengeluaran (`FUEL_LOG` 1:1 via `UNIQUE INDEX idx_expenses_fuel_unique`), serta tersembunyi/terisolasi otomatis untuk Sepeda.

5. **Prediksi Jadwal Servis (`ServicePredictionEngine` — Phase 8):**
   - Memprediksi estimasi tanggal servis berikutnya pada **Detail Komponen (`SCR-13`)** berdasarkan rata-rata jarak harian 90 hari terakhir (min. 2 catatan odometer dalam ≥ 7 hari) dan memilih yang lebih cepat antara prediksi KM vs target waktu.

6. **Laporan Statistik & Ekspor PDF/CSV Offline (`SCR-20` — Phase 9B):**
   - Ringkasan KPI (total biaya, jarak tempuh, frekuensi servis, rata-rata biaya servis), grafik batang tren biaya bulanan, perbandingan biaya antar kendaraan (Servis vs BBM vs Lainnya), dan Top 5 komponen paling sering diganti.
   - Ekspor **PDF multi-halaman A4** (`PdfReportGenerator` native Android `PdfDocument`) dan **CSV RFC 4180 + UTF-8 BOM** (`CsvReportGenerator`), dapat disimpan lewat SAF (`CreateDocument`) atau langsung dibagikan lewat `FileProvider`.

7. **Upgrade Backup Schema `v2` & Polishing UI/UX:**
   - Backup JSON & ZIP kini mencakup `vehicleDocuments`, `vehicleChecklists`, `checklistItems`, dan `fuelLogs`, dengan `BackupSchemaUpcasterV1ToV2` sehingga file backup V1.0 tetap 100% bisa di-restore di V1.1.
   - Pembaruan kualitas visual & navigasi: font **Plus Jakarta Sans** (bundled offline), custom styled dropdown & pill selector, perbaikan back-stack bottom bar & window insets TopAppBar, serta ikon launcher & splash **Jejak Roda** multi-DPI (`mdpi`–`xxxhdpi` + Adaptive Icon).

---

## 2. Laporan Pengujian & Verifikasi Build (Phase 10B)

| Pemeriksaan | Hasil | Keterangan |
|---|---|---|
| `assembleDebug` | **LULUS** | APK Debug `1.1.0` terkompilasi bersih. |
| `assembleRelease` (`minifyReleaseWithR8` + `shrinkResources` + `lintVitalRelease`) | **LULUS (3,27 MB)** | Ukuran APK Release **3,27 MB** (`3.425.073 bytes`), jauh di bawah batas NFR-06 `≤ 20 MB`. Zero fatal lint issues. |
| `testDebugUnitTest` | **LULUS (60 / 60 test — 20 suites)** | 100% lulus, termasuk `DomainArchitectureBoundaryTest`, `KoinModulesVerificationTest`, `MaintenanceCalculationEngineTest`, `NotificationDeduplicatorTest`, `DocumentExpiryEvaluationTest`, `ExpenseDeduplicationAndUseCasesTest`, `FuelEfficiencyCalculatorTest`, `ServicePredictionEngineTest`, `CsvReportGeneratorTest`, `BackupValidatorTest`, `BackupUpcasterV1ToV2Test`, dan seluruh suite fondasi MVP. |
| `compileDebugAndroidTestKotlin` | **LULUS (0 error, 0 warning)** | 8 instrumented test suites terkompilasi bersih: `OnboardingFlowUiTest`, `JejakRodaDatabaseFoundationTest`, `VehicleDaoTest`, `AddVehicleUiTest`, `ServiceExpenseCascadeTest`, `Migration1To2Test`, `Migration2To3Test` (`1 → 2 → 3`), `PdfReportGeneratorTest`. |
| Jejak Skema Room (`app/schemas/.../`) | **TERVERIFIKASI** | `1.json`, `2.json`, dan `3.json` lengkap untuk jalur upgrade in-place V1.0 → V1.1. |
| Audit Privasi & Izin (`AndroidManifest.xml`) | **LULUS** | Tetap tanpa izin `INTERNET`, tanpa `SCHEDULE_EXACT_ALARM`, dan tanpa izin penyimpanan eksternal legacy. |

---

## 3. Panduan Build & Pengujian

```powershell
# Build Debug + Release R8 + Seluruh Unit Test + Kompilasi Instrumented Tests
.\gradlew.bat "-Dorg.gradle.java.home=<PATH_TO_JDK_17_OR_21>" `
  assembleDebug assembleRelease testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon

# Jalankan Instrumented Tests (Migration 1->2->3, PDF multi-halaman, Room DAO, Compose UI)
.\gradlew.bat "-Dorg.gradle.java.home=<PATH_TO_JDK_17_OR_21>" connectedDebugAndroidTest --no-daemon
```

> **Catatan Signing Produksi:** Artefak `app/build/outputs/apk/release/app-release-unsigned.apk` siap ditandatangani dengan keystore produksi melalui Android Studio (*Build → Generate Signed App Bundle / APK*) untuk rilis ke pengguna.
