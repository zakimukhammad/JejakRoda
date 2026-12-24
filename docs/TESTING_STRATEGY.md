# Strategi Pengujian (Testing Strategy) — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Stack Testing:** JUnit 4, MockK, Kotlinx Coroutines Test, Turbine, Room Testing (`MigrationTestHelper`), WorkManager Testing, Jetpack Compose UI Testing  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md), [BUSINESS_LOGIC.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/BUSINESS_LOGIC.md), [DATABASE_DESIGN.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/DATABASE_DESIGN.md)  

---

## 1. Filosofi & Piramida Pengujian

Pengujian **Jejak Roda** menganut *Testing Pyramid* yang kuat pada lapis **Unit Test Domain** (eksekusi < 5 detik di JVM lokal) dipadukan dengan **Instrumented Test** yang terarah untuk Room Database, Migrasi, WorkManager, dan alur kritis Jetpack Compose.

```mermaid
flowchart TB
    E2E["Regression & Release Smoke Test (~10%)<br/>End-to-End, Reboot Notifikasi, Upgrade V1.0->V1.1, Build R8"]
    UI["Compose UI & Integration Tests (~20%)<br/>Alur Kritis Form, Filter, Backup/Restore, Room DAO & Migration"]
    UNIT["Unit Tests — Pure JVM (~70%)<br/>Maintenance Engine, Odometer, Fuel, Use Cases, ViewModels, Mappers, Validator"]

    E2E --- UI
    UI --- UNIT
```

---

## 2. Cakupan Setiap Lapisan Pengujian

| Lapisan Pengujian | Lokasi | Tools & Pendekatan | Target Cakupan |
|---|---|---|---|
| **Unit Test (Domain Engine & Calculator)** | `app/src/test/.../domain/maintenance/` | JUnit 4 murni tanpa mock berat; injeksi `today: LocalDate` deterministik. Menguji `MaintenanceCalculationEngine`, `OdometerMetricsCalculator`, `FuelEfficiencyCalculator`, `ServicePredictionEngine`, validator. | **≥ 95%** |
| **Use Case Test** | `app/src/test/.../domain/usecase/` | JUnit 4 + MockK + `runTest` (Coroutines Test). Memverifikasi orkestrasi validasi, panggilan repository, dan hasil `AppResult`. | **≥ 90%** |
| **Repository & Mapper Test** | `app/src/test/.../data/` | JUnit 4 + MockK / Fake DAO. Memverifikasi pemetaan Entity ↔ Domain, konsistensi sinkronisasi multi-entitas, dan pembersihan file media. | **≥ 80%** |
| **ViewModel Test** | `app/src/test/.../feature/` | JUnit 4 + MockK + `StandardTestDispatcher` + **Turbine** (`test { awaitItem() }`). Memverifikasi transisi `Loading → Content/Empty/Error`, validasi form, anti double-submit, dan one-shot `UiEffect`. | **≥ 80%** |
| **Room Database & Migration Test** | `app/src/androidTest/.../database/` | `Room.inMemoryDatabaseBuilder` + `MigrationTestHelper` + file skema di `app/schemas/`. Memverifikasi FK constraint, `ON DELETE CASCADE / SET NULL / RESTRICT`, unique index anti-duplikasi, `@Transaction` rollback, dan migrasi `1→2→3`. | **100% DAO & Semua Migrasi** |
| **WorkManager & Notification Test** | `app/src/androidTest/.../notification/` | `TestListenableWorkerBuilder` + `WorkManagerTestInitHelper`. Memverifikasi penjadwalan periodik, evaluasi status, anti-duplikasi `notification_dispatch_logs`, dan deep link URI parsing. | **100% Skenario Inti** |
| **Compose UI Test** | `app/src/androidTest/.../feature/` | `createComposeRule()` & `createAndroidComposeRule<MainActivity>()`. Menguji alur utama: Onboarding, Tambah Kendaraan (Mobil & Sepeda), Catat Odometer + error mundur, Catat Servis + update jadwal, Reminder Hub, Backup Preview. | **Seluruh Alur Kritis (P0)** |
| **Integration & Regression Test** | `androidTest` + Manual Checklist pada Build Release | Uji lintas modul menyeluruh (Odometer → Maintenance → Notification → Service → Expense → Backup ZIP → Restore di perangkat bersih → Reboot). | **100% Checklist Sebelum Rilis** |
| **Arsitektur & DI Test** | `app/src/test/.../di/` | `KoinModulesVerificationTest` (`verify()`) + test refleksi/scanner bahwa package `domain.*` memiliki 0 impor `android.*` / `androidx.*`. | **Wajib Lulus di Setiap Commit** |

---

## 3. Matriks Skenario Pengujian Wajib (Maintenance Engine & Inti Sistem)

Seluruh **15 skenario wajib** pada spesifikasi produk dipetakan menjadi test case terstruktur (`TC-01` – `TC-15`) ditambah **10 edge cases kritis tambahan** (`TC-16` – `TC-25`):

### 3.1. 15 Skenario Wajib

| ID | Skenario Uji | Prasyarat & Input | Hasil yang Diharapkan | Lapisan Uji |
|---|---|---|---|---|
| **TC-01** | **Oli diganti pada 20.000 km (interval 5.000 km / 6 bln)** | Servis ganti oli dicatat pada `20.000 km`, `2026-01-01`. | `maintenance_logs` bertambah 1; `targetOdometerKm = 25.000`, `targetDate = 2026-07-01`, `progress = 0%`, `status = NORMAL`. | Unit + Integration |
| **TC-02** | **Odometer mencapai tepat 25.000 km** | Dari TC-01, odometer dicatat `25.000 km` pada `2026-04-15`. | `remainingKm = 0`, `kmProgress = 1.0`, `status = DUE`, `triggerSource = KM`. Notifikasi lokal kanal urgent dipicu. | Unit + Integration |
| **TC-03** | **Tanggal mencapai 6 bulan sebelum KM tercapai** | Dari TC-01, odometer baru `21.500 km`, `today = 2026-07-01` (dan uji juga `2026-07-05`). | Pada `2026-07-01`: `status = DUE`, `triggerSource = TIME`. Pada `2026-07-05`: `status = OVERDUE`, `remainingDays = -4`, `triggerSource = TIME`. | Unit |
| **TC-04** | **Kilometer tercapai sebelum tanggal interval** | Dari TC-01, odometer mencapai `25.300 km` pada `2026-03-20` (masih >3 bulan sebelum 1 Juli). | `remainingKm = -300` (`< -dueGraceKm`), `status = OVERDUE`, `triggerSource = KM` ("mana lebih dahulu"). | Unit |
| **TC-05** | **Komponen diganti lebih awal** | Target `25.000 km / 2026-07-01`, diganti lebih awal di `23.000 km` pada `2026-05-15`. | Target baru dihitung dari aktual: `28.000 km` & `2026-11-15` (bukan 30.000 km). Progres reset ke `0%`, histori lama utuh di `maintenance_logs`. | Unit + Integration |
| **TC-06** | **Komponen diganti terlambat** | Target `25.000 km / 2026-07-01`, baru diganti di `26.800 km` pada `2026-08-01`. | Target baru `31.800 km` & `2027-02-01`. Status kembali `NORMAL`, `notification_dispatch_logs` siklus lama terhapus. | Unit + Integration |
| **TC-07** | **Interval komponen diubah** | Last done `20.000 km`, odometer saat ini `24.200 km`. Interval diubah dari `5.000 km` → `4.000 km`. | Target langsung menjadi `24.000 km`, status langsung berubah menjadi `OVERDUE` (`remainingKm = -200`), histori `maintenance_logs` tidak hilang. | Unit + Integration |
| **TC-08** | **Kendaraan jarang digunakan** | Kendaraan hobi baru jalan `400 km` dalam `5,5 bulan` (`today = 2026-06-20`, target `2026-07-01`). | `kmProgress = 8%`, `remainingDays = 11 <= 14` → status `APPROACHING`, `triggerSource = TIME`. | Unit |
| **TC-09** | **Odometer mengalami koreksi** | User salah input `450.000 km` (memicu status `OVERDUE` palsu), lalu koreksi menjadi `45.000 km` dengan konfirmasi. | Rantai `delta_km` & `cumulative_distance_km` dihitung ulang, `vehicles.current_*` menjadi `45.000 km`, status seluruh jadwal kembali akurat (`NORMAL`). | Unit + Room DAO |
| **TC-10** | **Pengguna memiliki banyak kendaraan** | 3 kendaraan aktif: Mobil (oli terlambat), Motor (normal), Sepeda (rantai segera). | Dashboard "Semua Kendaraan" menampilkan agregasi tepat (1 Terlambat, 1 Segera); filter "Motor" hanya menampilkan status Motor. | Room DAO + UI Test |
| **TC-11** | **Notifikasi tidak boleh terduplikasi** | `MaintenanceCheckWorker` dijalankan 3 kali berturut-turut untuk komponen `APPROACHING` yang sama. | Hanya **1 notifikasi** yang dikirim; pemanggilan ke-2 dan ke-3 dilewati oleh `notification_dispatch_logs`. Baru kirim lagi jika status naik ke `DUE`. | Unit + Worker Test |
| **TC-12** | **Perangkat direstart dan pengingat tetap tersedia** | Jadwalkan `MaintenanceCheckWorker` lalu restart perangkat/emulator. | `WorkManager` mempertahankan status `ENQUEUED` pasca-reboot (`adb shell dumpsys jobscheduler`) dan mengeksekusi pengecekan pada siklus berikutnya. | Instrumented / QA |
| **TC-13** | **Pengguna menghapus kendaraan** | Kendaraan A & B sama-sama punya odometer, servis, jadwal, pengeluaran, dan foto. Hapus Kendaraan A. | Seluruh record & file foto Kendaraan A terhapus tuntas (`CASCADE` + cleanup media); 100% data & foto Kendaraan B tetap utuh. | Room DAO + Integration |
| **TC-14** | **Pengguna melakukan restore backup** | Ekspor ZIP (2 kendaraan + 5 servis + foto), instal ulang/bersihkan DB, lalu Restore (uji mode *Replace All* dan mode *Merge* 2x). | Mode *Replace All* memulihkan 100% data, foto, preferensi, dan menjadwalkan ulang notifikasi. Mode *Merge* 2x menghasilkan 0 duplikasi. | Integration |
| **TC-15** | **Data antar kendaraan tidak boleh tercampur** | Catat servis, odometer, pengeluaran, dokumen, dan jadwal untuk Kendaraan A dan B di tanggal yang sama. | Seluruh query DAO, statistik, grafik, dan detail layar Kendaraan A hanya mengembalikan record dengan `vehicle_id = A`. | Room DAO + UI Test |

### 3.2. Edge Cases Tambahan Kritis (`TC-16` – `TC-25`)

| ID | Skenario Edge Case | Hasil yang Diharapkan | Lapisan Uji |
|---|---|---|---|
| **TC-16** | **Odometer direset / speedometer diganti** (99.999 km → 0 km, lalu melaju ke 3.000 km) | `currentOdometerKm = 3.000`, `currentCumulativeKm = 102.999`. Oli yang terakhir diganti di `98.000 km` (interval 5.000 km) terbaca telah menempuh `4.999 km` (`APPROACHING`), target panel = `3.001 km`. | Unit + Integration |
| **TC-17** | **Komponen `KM_ONLY`, `TIME_ONLY`, dan `CONDITION_BASED`** | `TIME_ONLY` (Minyak Rem 24 bln) mengabaikan KM; `KM_ONLY` mengabaikan tanggal; `CONDITION_BASED` dengan `NEEDS_REPAIR` langsung berstatus `OVERDUE`. | Unit |
| **TC-18** | **Perubahan zona waktu perangkat (WIB → UTC-8 / JST)** | Tanggal target `LocalDate("2026-07-01")` dan tanggal servis tidak bergeser satu hari pun; `remainingDays` konsisten dengan tanggal lokal perangkat. | Unit |
| **TC-19** | **Backdated Service (mencatat servis lama yang lupa dicatat)** | Jadwal oli terakhir diganti `2026-06-01` (30.000 km). User mencatat servis lama `2026-01-01` (25.000 km). Histori `maintenance_logs` bertambah, namun `last_done_date` jadwal aktif tetap `2026-06-01`! | Integration |
| **TC-20** | **Penghapusan jadwal perawatan tidak menghapus histori** | Hapus jadwal "Oli Mesin" di `maintenance_schedules`. Seluruh `maintenance_logs` dan `service_record_items` lama tetap terbaca lengkap dengan `component_name_snapshot`. | Room DAO |
| **TC-21** | **Anti pencatatan ganda Servis ↔ Pengeluaran** | Simpan servis Rp 500.000 → 1 baris `expenses` tercipta. Edit jadi Rp 650.000 → baris `expenses` ikut Rp 650.000 (bukan tambah baris baru). Hapus servis → baris `expenses` terhapus. | Room DAO + Integration |
| **TC-22** | **Konsumsi BBM: Partial Fill & Missed Previous (V1.1)** | Isi 1 Full (10.000 km), Isi 2 Parsial 10 L (10.150 km) → `null`, Isi 3 Full 30 L (10.400 km) → `400 / (10+30) = 10,0 km/L`. Isi 4 dengan `isMissedPrevious = true` → `null` & tidak merusak rata-rata. | Unit |
| **TC-23** | **Restore file backup korup, Zip Slip, atau versi skema lebih tinggi** | File ditolak di fase validasi; pesan error informatif tampil; data lokal yang sudah ada 100% tidak berubah. | Unit + Integration |
| **TC-24** | **Izin `POST_NOTIFICATIONS` ditolak pada Android 13+ (API 33+)** | Aplikasi tidak crash saat memicu evaluasi notifikasi; status pengingat tetap tampil di Dashboard & Reminder Hub disertai banner ajakan aktifkan izin. | UI Test / Manual |
| **TC-25** | **Kendaraan Sepeda: adaptasi UI & mode `+ Tambah Jarak`** | Field nomor mesin & menu Konsumsi BBM tidak muncul untuk Sepeda; input `+15,5 km` dari `100,0 km` menghasilkan `115,5 km`. | Unit + UI Test |

---

## 4. Perintah Eksekusi Pengujian (Gradle)

Setiap selesai satu fase implementasi, perintah berikut wajib dijalankan dan lulus sebelum transisi ke fase berikutnya:

```powershell
# 1. Jalankan seluruh JVM Unit Tests (Domain, Use Case, ViewModel, Mapper, DI)
.\gradlew.bat testDebugUnitTest

# 2. Jalankan Room DAO, Migration, WorkManager & Compose UI Tests (memerlukan emulator/perangkat)
.\gradlew.bat connectedDebugAndroidTest

# 3. Verifikasi kompilasi Debug & Release (R8/ProGuard)
.\gradlew.bat assembleDebug assembleRelease
```

---

## 5. Kriteria Kelulusan Rilis (Release Exit Criteria)

1. **100% Unit Test & Instrumented Test lulus** tanpa test yang di-`@Ignore` tanpa alasan terdokumentasi.
2. **0 Blocker, 0 Critical, dan 0 High severity bugs** terbuka.
3. Seluruh migrasi Room (`1→2`, `2→3`) lulus `MigrationTestHelper` dan uji upgrade in-place dari versi sebelumnya.
4. Uji smoke test penuh pada **APK Release (R8/ProGuard aktif)** lulus untuk: tambah kendaraan, catat odometer, catat servis + foto, evaluasi perawatan, notifikasi + deep link, ekspor ZIP, dan restore ZIP.
