# Rencana Implementasi Bertahap (Implementation Plan) — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md), [ARCHITECTURE.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/ARCHITECTURE.md), [DATABASE_DESIGN.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/DATABASE_DESIGN.md), [BUSINESS_LOGIC.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/BUSINESS_LOGIC.md), [ROADMAP.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/ROADMAP.md)  

> **Aturan Eksekusi Wajib:** Implementasi dikerjakan **satu fase pada satu waktu** setelah persetujuan eksplisit pengguna. Tidak diperbolehkan melompati dependency atau menyatakan fase selesai sebelum seluruh *Acceptance Criteria* dan *Definition of Done* terpenuhi serta pengujian lulus.

---

## Phase 0 — Product Discovery & Technical Design

1. **Tujuan:** Menyusun fondasi kebutuhan produk, arsitektur, desain database, business logic, UI/UX, pengujian, dan mitigasi risiko secara menyeluruh dan saling konsisten sebelum penulisan kode dimulai.
2. **Ruang Lingkup:** Analisis kebutuhan seluruh modul (Section 5 & 6 TRD), penentuan scope MVP vs V1.1 vs V2.0, serta finalisasi 10 dokumen teknis resmi di direktori `docs/`.
3. **Daftar Pekerjaan:**
   - Analisis kebutuhan fungsional & non-fungsional, identifikasi ambiguitas, dependensi, dan asumsi.
   - Finalisasi cakupan MVP dan prioritas fitur tambahan.
   - Perancangan Clean Architecture, MVVM, Koin, struktur package, dan strategi notifikasi.
   - Perancangan 16 tabel Room, ERD, aturan penghapusan, transaksi, dan migrasi.
   - Perancangan *Maintenance Calculation Engine* lengkap dengan pseudocode, kode referensi, dan 12 kasus khusus.
   - Perancangan user flow, design system (Light/Dark Midnight Navy & Lime Green), spesifikasi 22 screen, dan wireframe tekstual.
   - Penyusunan roadmap, implementation plan Phase 0–10, testing strategy, dan risk register.
   - Cross-review konsistensi seluruh dokumen & presentasi persetujuan pengguna.
4. **Detail Teknis:** Audit konfigurasi awal proyek (`com.ezlab.jejakroda`, `minSdk 24`, `targetSdk 35`, AGP `8.9.0`, Kotlin `2.0.21`) agar dokumen sesuai kondisi nyata repositori.
5. **Dependency:** Master Prompt & persetujuan spesifikasi dari pemilik produk.
6. **Deliverables:** `docs/TRD.md`, `docs/ARCHITECTURE.md`, `docs/DATABASE_DESIGN.md`, `docs/BUSINESS_LOGIC.md`, `docs/USER_FLOW.md`, `docs/UI_UX_GUIDELINE.md`, `docs/ROADMAP.md`, `docs/IMPLEMENTATION_PLAN.md`, `docs/TESTING_STRATEGY.md`, `docs/RISK_REGISTER.md`.
7. **Acceptance Criteria:**
   - Seluruh 10 dokumen tersedia di `docs/` dalam Bahasa Indonesia.
   - Seluruh fitur di TRD terpetakan ke database, business logic, screen, fase implementasi, dan skenario uji.
   - Belum ada perubahan kode produksi sebelum persetujuan pengguna.
8. **Test Scenario:** Pemeriksaan silang konsistensi penamaan tabel, kolom, enum, screen ID, requirement ID, dan teknologi wajib antar ke-10 dokumen.
9. **Definition of Done:** Semua dokumen lolos review silang tanpa kontradiksi dan pengguna memberikan persetujuan eksplisit untuk memulai Phase 1.
10. **Estimasi Durasi:** 2 Hari Kerja.

---

## Phase 1 — Project Foundation

1. **Tujuan:** Membangun kerangka proyek Android Native yang siap produksi dengan seluruh stack wajib, Design System Jejak Roda, fondasi database Room, DataStore, navigasi, dan pengujian dasar.
2. **Ruang Lingkup:** Konfigurasi Gradle/Version Catalog, Koin DI, Room v1 skeleton, DataStore Preferences, Navigation Compose 5-tab scaffold, Design System tokens & komponen reusable, Splash Screen (`SCR-01`), Onboarding tanpa login (`SCR-02`), Logging, dan Error Handling.
3. **Daftar Pekerjaan:**
   - Verifikasi & penyelarasan `gradle/libs.versions.toml` dan `app/build.gradle.kts` (tambahkan KSP, Room, Koin, Navigation Compose, Serialization, WorkManager, DataStore, Coil, ExifInterface, SplashScreen, Timber, Core Library Desugaring, MockK, Turbine).
   - Buat kerangka package Clean Architecture (`core/`, `domain/`, `data/`, `feature/`).
   - Implementasi `AppResult`, `AppError`, `DispatcherProvider`, `DateTimeProvider`, dan `AppLogger`.
   - Setup `JejakRodaApp` dengan inisialisasi Koin & WorkManagerFactory.
   - Setup `JejakRodaDatabase` v1 (schema export aktif, FK enabled, `Converters` untuk `LocalDate` & enum) + `TransactionRunner`.
   - Implementasi `PreferencesDataStoreManager` (tema, onboarding, kendaraan aktif, satuan, mata uang, ambang default).
   - Implementasi Design System lengkap (`Color.kt`, `Type.kt`, `Spacing.kt`, `Shape.kt`, `Theme.kt` Light/Dark Midnight Navy + Lime Green, serta komponen reusable: Button, TextField, Dropdown, Card, Dialog, BottomSheet, StatusBadge, ProgressBar, EmptyState, LoadingSkeleton, ErrorState).
   - Implementasi `MainActivity` (edge-to-edge), Navigation Compose (`JejakRodaNavHost`, 5 Bottom Tabs placeholder), `SCR-01` Splash Screen, dan `SCR-02` Onboarding tanpa login.
   - Buat `KoinModulesVerificationTest` dan tes arsitektur batas package Domain.
4. **Detail Teknis:** Aktifkan `isCoreLibraryDesugaringEnabled = true` di `compileOptions`; set `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`; pastikan `AndroidManifest.xml` tidak menambahkan izin `INTERNET`.
5. **Dependency:** Phase 0 disetujui.
6. **Deliverables:** Project skeleton terkompilasi bersih, `libs.versions.toml` final, fondasi Room & DataStore, Koin modules, Design System reusable + Compose Preview Light/Dark, Splash & Onboarding berjalan mulus.
7. **Acceptance Criteria:**
   - `./gradlew assembleDebug testDebugUnitTest` lulus 100% tanpa error.
   - Buka aplikasi pertama kali menampilkan Splash → Onboarding → Main Scaffold 5 tab; buka ulang aplikasi langsung melewati Onboarding ke Beranda.
   - Ganti tema Light/Dark di DataStore langsung mengubah seluruh komponen Design System secara konsisten.
   - Koin graph verification test lulus tanpa missing definition.
8. **Test Scenario:**
   - `KoinModulesVerificationTest` memverifikasi seluruh dependency bindings.
   - `PreferencesDataStoreTest` menguji persistensi tema & status onboarding.
   - `OnboardingFlowUiTest` menguji navigasi slide & transisi ke Main Scaffold.
9. **Definition of Done:** Build debug sukses, semua unit & UI test Phase 1 hijau, zero Android import di `domain/`, kode rapi dan sesuai Design System.
10. **Estimasi Durasi:** 4 Hari Kerja.

---

## Phase 2 — Vehicle Management

1. **Tujuan:** Menghadirkan pengelolaan multi-kendaraan (Mobil, Sepeda Motor, Sepeda) beserta isolasi data, penyimpanan foto lokal, detail kendaraan, dan Dashboard dasar.
2. **Ruang Lingkup:** Tabel `vehicles`, `media_attachments`, `odometer_logs` (entri `INITIAL`), `InternalMediaStorage` + `ImageCompressor`, CRUD kendaraan, kendaraan utama & arsip, serta `SCR-03` (Dashboard dasar), `SCR-04` (Daftar Kendaraan), `SCR-05` (Tambah), `SCR-06` (Edit), `SCR-07` (Detail Kendaraan).
3. **Daftar Pekerjaan:**
   - Implementasi Room Entity & DAO (`VehicleEntity`, `VehicleDao`, `MediaAttachmentEntity`, `MediaAttachmentDao`) dan Mapper.
   - Implementasi `InternalMediaStorage` & `ImageCompressor` (EXIF fix, downscale maks 1600px, kualitas 80%, simpan ke `filesDir/media/`, hitung SHA-256, cleanup file aman).
   - Implementasi Domain models, `VehicleRepository`, dan Use Cases (`AddVehicleUseCase`, `UpdateVehicleUseCase`, `DeleteVehicleUseCase`, `SetPrimaryVehicleUseCase`, `ArchiveVehicleUseCase`, `ObserveVehiclesUseCase`, `ObserveVehicleDetailUseCase`).
   - Implementasi UI `SCR-04`, `SCR-05`, `SCR-06` (field adaptif: sembunyikan no. mesin & opsi plat opsional untuk Sepeda; Photo Picker + Camera FileProvider).
   - Implementasi `SCR-07` Detail Kendaraan dan `SCR-03` Dashboard dasar (switcher Semua / Kendaraan X, kartu ringkasan kendaraan, 4 shortcut aksi cepat, Empty State).
4. **Detail Teknis:** Saat kendaraan baru disimpan, `AddVehicleUseCase` menjalankan satu transaksi database untuk insert `vehicles`, set tunggal `is_primary`, insert `odometer_logs(INITIAL)`, dan simpan metadata foto.
5. **Dependency:** Phase 1 selesai.
6. **Deliverables:** Modul Vehicle lengkap (Data, Domain, Presentation), penyimpanan media internal privat, Dashboard dasar, unit tests & Compose UI tests.
7. **Acceptance Criteria:**
   - Dapat menambah, mengedit, mengarsipkan, dan menghapus Mobil, Motor, dan Sepeda.
   - Menandai kendaraan B sebagai utama otomatis menonaktifkan status utama kendaraan A.
   - Foto kendaraan tersimpan di `filesDir/media/` (tidak muncul di galeri publik) dan terhapus saat kendaraan dihapus.
   - Validasi input menolak nama/merek/model kosong, tahun tidak wajar, atau KM awal negatif.
8. **Test Scenario:**
   - `VehicleValidationTest` (nama kosong, tahun <1900, KM negatif, khusus Sepeda).
   - `VehicleDaoTest` (CRUD, single primary rule, cascade delete, isolasi multi-kendaraan).
   - `AddVehicleUiTest` (menambah Mobil dan Sepeda lalu tampil di Daftar & Dashboard).
9. **Definition of Done:** Seluruh Acceptance Criteria terpenuhi, unit/DAO/UI test Phase 2 lulus 100%, tidak ada kebocoran memori foto saat scrolling daftar.
10. **Estimasi Durasi:** 4 Hari Kerja.

---

## Phase 3 — Odometer Management

1. **Tujuan:** Membangun fitur pencatatan kilometer yang akurat, aman terhadap salah input dan reset speedometer, lengkap dengan analitik jarak tempuh serta grafik perkembangan kilometer.
2. **Ruang Lingkup:** `OdometerLogEntity`, `OdometerDao`, `OdometerMetricsCalculator`, Use Cases (`RecordOdometerUseCase`, `CorrectOdometerUseCase`, `ResetOdometerUseCase`, `DeleteOdometerLogUseCase`, `ObserveOdometerHistoryUseCase`), `SCR-08` Pencatatan Odometer, `SCR-09` Histori Odometer + Grafik Compose Canvas.
3. **Daftar Pekerjaan:**
   - Lengkapi `OdometerDao` (query kronologis per kendaraan, entri terakhir, rentang tanggal, agregasi).
   - Implementasi `OdometerMetricsCalculator` di Domain Layer (perhitungan `delta_km`, rantai `cumulative_distance_km`, jarak sejak servis terakhir, rata-rata harian & bulanan 90 hari).
   - Implementasi validasi odometer & 3 alur input: Reguler (termasuk mode `+ Tambah Jarak` untuk Sepeda), Koreksi (dengan konfirmasi & alasan + re-kalkulasi rantai), dan Reset/Ganti Odometer (`RESET_OR_REPLACEMENT`).
   - Implementasi UI `SCR-08` (termasuk Bottom Sheet saat angka lebih rendah dari catatan terakhir dan picker foto odometer opsional) serta `SCR-09` (kartu metrik + grafik garis Compose Canvas + daftar histori dengan badge tipe).
   - Integrasi shortcut "Catat KM" langsung dari Dashboard (`SCR-03`) dan Detail Kendaraan (`SCR-07`).
4. **Detail Teknis:** Setiap perubahan `odometer_logs` (insert, koreksi, hapus, reset) wajib mengupdate `vehicles.current_odometer_km` dan `vehicles.current_cumulative_km` dalam satu transaksi atomik dan memicu hook evaluasi jadwal perawatan (yang diaktifkan penuh di Phase 5).
5. **Dependency:** Phase 2 selesai.
6. **Deliverables:** Modul Odometer lengkap, kalkulator metrik, grafik Canvas ringan, layar `SCR-08` & `SCR-09`, unit & DAO tests.
7. **Acceptance Criteria:**
   - Odometer negatif atau mundur (mode reguler) selalu ditolak sebelum menyentuh database.
   - Koreksi entri lama menghitung ulang `delta_km` dan `cumulative_distance_km` seluruh entri sesudahnya secara konsisten.
   - Reset speedometer (99.999 km → 0 km lalu 500 km) menghasilkan `currentOdometerKm = 500` dan `currentCumulativeKm = 100.499` (+500 km sejati).
   - Mode `+ Tambah Jarak` tersedia khusus untuk Sepeda dan otomatis menjumlahkan ke total KM.
8. **Test Scenario:**
   - `OdometerCalculatorTest` (normal, koreksi tengah rantai, reset 0 km, ganti panel 12.000 km, rata-rata harian/bulanan, sepeda desimal).
   - `OdometerDaoTest` (transaksi sinkronisasi dengan `vehicles`, isolasi multi-kendaraan).
9. **Definition of Done:** Seluruh Acceptance Criteria & test lulus, grafik tampil mulus untuk 1 titik data (fallback informatif) hingga 500 titik data.
10. **Estimasi Durasi:** 4 Hari Kerja.

---

## Phase 4 — Service History

1. **Tujuan:** Menyediakan pencatatan riwayat servis terstruktur, Digital Service Book per kendaraan, dokumentasi foto nota/kondisi, pencarian/filter, dan integrasi awal biaya ke pengeluaran serta odometer.
2. **Ruang Lingkup:** `ServiceRecordEntity`, `ServiceRecordItemEntity`, `ExpenseCategoryEntity` & `ExpenseEntity` (dasar untuk sinkronisasi 1:1 biaya servis agar bebas duplikasi sejak awal), `ServiceDao`, Use Cases CRUD & Search, `SCR-10` Tambah/Edit Servis, `SCR-11` Detail Servis, dan Tab Riwayat.
3. **Daftar Pekerjaan:**
   - Implementasi Entity, DAO, Relation POJO (`ServiceRecordWithItemsAndMedia`), dan pre-population 8 `expense_categories` bawaan.
   - Implementasi `RecordServiceUseCase`, `UpdateServiceUseCase`, `DeleteServiceUseCase`, `ObserveServiceHistoryUseCase` (filter kendaraan, jenis servis, rentang tanggal, pencarian teks, total biaya terfilter).
   - Implementasi sinkronisasi atomik dalam `@Transaction`: simpan servis & item → opsional sync odometer (`SERVICE_SYNC`) → upsert 1:1 ke `expenses` (`service_record_id` unik) → simpan multi-foto nota & foto kondisi.
   - Implementasi UI Tab Riwayat (daftar servis + filter + search bar + ringkasan total biaya), `SCR-10` Form Servis, `SCR-11` Detail Servis (dengan zoom viewer foto nota), serta section Digital Service Book pada `SCR-07` Detail Kendaraan dan pengeluaran bulan ini + aktivitas terbaru di `SCR-03` Dashboard.
4. **Detail Teknis:** Menyimpan `item_name_snapshot` di `service_record_items` agar catatan servis permanen dan tetap terbaca walaupun jadwal/komponen diubah di kemudian hari.
5. **Dependency:** Phase 3 selesai.
6. **Deliverables:** Modul Service History lengkap, Digital Service Book view, sinkronisasi biaya servis tanpa duplikasi, integration tests.
7. **Acceptance Criteria:**
   - Menyimpan servis dengan komponen, jasa, dan 3 foto nota berjalan dalam satu transaksi; detail menampilkan seluruh data & foto dapat diperbesar.
   - Mengedit biaya servis otomatis memperbarui angka pada record `expenses` tertaut dan total pengeluaran bulan ini di Dashboard.
   - Menghapus servis menghapus item, foto fisik nota, dan record `expenses` tertaut.
   - Filter kombinasi (Kendaraan + Jenis Servis + Rentang Tanggal + Kata Kunci) bekerja akurat.
8. **Test Scenario:**
   - `RecordServiceIntegrationTest` (transaksi multi-tabel, sync odometer, upsert 1:1 expense, anti-duplikasi).
   - `ServiceSearchAndFilterDaoTest` (filter jenis, periode, bengkel, isolasi antar kendaraan).
   - `ServiceFormUiTest` (kalkulasi otomatis komponen + jasa = total, simpan, verifikasi detail).
9. **Definition of Done:** Seluruh Acceptance Criteria & test lulus, tidak ada foto yatim saat servis dihapus atau foto dilepas saat edit.
10. **Estimasi Durasi:** 5 Hari Kerja.

---

## Phase 5 — Maintenance Recommendation Engine

1. **Tujuan:** Membangun mesin rekomendasi perawatan otomatis (keunggulan utama Jejak Roda) dengan dukungan 4 mode interval, prinsip "mana yang tercapai lebih dahulu", template 3 jenis kendaraan, dan integrasi penuh dengan Odometer serta Riwayat Servis.
2. **Ruang Lingkup:** `MaintenanceComponentEntity`, `MaintenanceScheduleEntity`, `MaintenanceLogEntity`, pre-population template Mobil/Motor/Sepeda, `MaintenanceCalculationEngine` (Pure Kotlin Domain), Use Cases manajemen komponen & penandaan diganti, integrasi dua arah dengan Phase 2/3/4, `SCR-12` Daftar Komponen, `SCR-13` Detail Komponen, `SCR-14` Form Jadwal Perawatan, dan penyempurnaan `SCR-03` Dashboard.
3. **Daftar Pekerjaan:**
   - Implementasi tabel & DAO (`MaintenanceComponentDao`, `MaintenanceScheduleDao`, `MaintenanceLogDao`) + pre-population katalog komponen bawaan Mobil, Motor, Sepeda dengan UUID deterministik.
   - Implementasi `MaintenanceCalculationEngine` persis sesuai spesifikasi [BUSINESS_LOGIC.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/BUSINESS_LOGIC.md) (4 tracking modes, status `NORMAL`/`APPROACHING`/`DUE`/`OVERDUE`, trigger source, progres dinamis, anomali odometer, timezone-safe `LocalDate`).
   - Integrasikan opsi "Terapkan Template Perawatan Awal" pada `SCR-05` Tambah Kendaraan lengkap dengan disclaimer pabrikan.
   - Integrasikan `RecordServiceUseCase` (Phase 4) dengan pembaruan jadwal komponen otomatis (`maintenance_logs` + update `maintenance_schedules` dengan proteksi *backdated service*).
   - Implementasi `MarkComponentReplacedUseCase` (opsi cepat atau diarahkan ke `SCR-10` Catat Servis), CRUD jadwal & komponen kustom.
   - Implementasi `SCR-12` Daftar Komponen, `SCR-13` Detail Komponen (progres ganda KM + Waktu + histori permanen `maintenance_logs`), `SCR-14` Tambah/Edit Jadwal, serta panel ringkasan kesehatan perawatan & pengingat terdekat di `SCR-03` Dashboard.
4. **Detail Teknis:** `MaintenanceCalculationEngine` wajib menerima `today: LocalDate` dan `thresholds: ReminderThresholdConfig` via parameter sehingga 100% deterministik dan tidak pernah memanggil `LocalDate.now()` langsung di dalam engine.
5. **Dependency:** Phase 4 selesai.
6. **Deliverables:** `MaintenanceCalculationEngine` + suite unit test menyeluruh, modul Maintenance lengkap, layar `SCR-12`/`SCR-13`/`SCR-14`, Dashboard kesehatan perawatan penuh.
7. **Acceptance Criteria:**
   - Seluruh 10+ skenario wajib Maintenance Engine (KM lebih dulu, Waktu lebih dulu, ganti awal, ganti terlambat, ubah interval, kendaraan jarang dipakai, koreksi/reset odometer, hapus jadwal tanpa hapus histori) berfungsi persis sesuai `BUSINESS_LOGIC.md`.
   - Mencatat ganti oli 25.000 km di Riwayat Servis otomatis mencatat histori baru tanpa menghapus histori lama dan memperbarui target berikutnya ke 30.000 km / +6 bulan.
   - Disclaimer *"Jadwal mengacu pada buku manual/rekomendasi pabrikan"* tampil jelas saat memilih template dan di daftar komponen.
8. **Test Scenario:**
   - `MaintenanceCalculationEngineTest` — mencakup minimal 20 unit test (semua skenario wajib Bagian 13 Master Prompt + 12 edge cases).
   - `ServiceToMaintenanceIntegrationTest` — verifikasi transaksi servis, backdated service, dan pelestarian `maintenance_logs` saat jadwal dihapus.
9. **Definition of Done:** Cakupan unit test `MaintenanceCalculationEngine` ≥ 95%, seluruh test lulus, zero Android dependency di `domain/maintenance/`.
10. **Estimasi Durasi:** 5 Hari Kerja.

---

## Phase 6 — Notification System & Core Settings

1. **Tujuan:** Mengaktifkan sistem notifikasi lokal Android yang andal, hemat baterai, bebas duplikasi, tahan restart perangkat, mendukung deep link, serta melengkapi halaman Pengingat (`SCR-15`) dan Pengaturan (`SCR-22`).
2. **Ruang Lingkup:** `NotificationSettingEntity`, `NotificationDispatchLogEntity`, 4 Notification Channels, `MaintenanceCheckWorker` (WorkManager), `EvaluateAndDispatchRemindersUseCase`, Deep Link Navigation Compose, penanganan izin `POST_NOTIFICATIONS` (API 33+), `SCR-15` Reminder Hub, dan `SCR-22` Pengaturan lengkap (Tema, Notifikasi, Ambang Default, Satuan, Template Perawatan, Info & Privasi).
3. **Daftar Pekerjaan:**
   - Implementasi `NotificationSettingDao` & `NotificationDispatchLogDao` (beserta pre-population `GLOBAL_DEFAULT`).
   - Implementasi `NotificationChannelManager` (4 kanal: Urgent, Reminder, Document, Habit) dan `NotificationHelper` dengan `PendingIntent` deep link (`jejakroda://schedule/{id}`, `jejakroda://odometer/add/{vehicleId}`, dll.).
   - Implementasi `EvaluateAndDispatchRemindersUseCase` dengan logika anti-duplikasi `dedup_key` & cooldown `overdue_repeat_days`.
   - Implementasi `MaintenanceCheckWorker` menggunakan `CoroutineWorker` + Koin `workerOf`, dijadwalkan dengan `ExistingPeriodicWorkPolicy.UPDATE` dan initial delay menuju jam preferensi pengguna.
   - Hubungkan pemicu evaluasi instan pasca simpan odometer, simpan servis, dan edit jadwal.
   - Implementasi `SCR-15` Reminder Hub (banner izin notifikasi jika ditolak, pengelompokan Terlambat/Jatuh Tempo/Segera, aksi cepat Tandai Selesai & Snooze 3/7 hari).
   - Implementasi `SCR-22` Pengaturan (Tema, Preferensi Notifikasi & Jam Pengingat, Ambang Pengingat Default, Satuan/Mata Uang, Pengelolaan Template Perawatan, Kebijakan Privasi Offline).
4. **Detail Teknis:** Konfigurasi `navDeepLink` di `JejakRodaNavHost` + `intent-filter` di `AndroidManifest.xml` untuk skema `jejakroda://` (internal only, `exported` tetap terkendali via `PendingIntent` eksplisit ke `MainActivity`).
5. **Dependency:** Phase 5 selesai.
6. **Deliverables:** Modul Notification & WorkManager, layar `SCR-15` & `SCR-22`, skenario pengujian notifikasi & deep link.
7. **Acceptance Criteria:**
   - Mencatat odometer hingga oli masuk `DUE` memicu notifikasi lokal pada kanal `jejakroda_urgent` tepat satu kali (tidak duplikat meski worker berjalan ulang).
   - Mengetuk notifikasi dalam kondisi *cold start* membuka langsung `SCR-13` Detail Komponen yang benar.
   - Menolak izin `POST_NOTIFICATIONS` di Android 13+ tidak menyebabkan crash dan menampilkan banner jelas di `SCR-15`.
   - Restart emulator/perangkat tetap mempertahankan jadwal WorkManager aktif.
8. **Test Scenario:**
   - `NotificationDeduplicationTest` (status sama dilewati, eskalasi `APPROACHING → DUE` dikirim, cooldown `OVERDUE` 7 hari, reset pasca penggantian).
   - `MaintenanceCheckWorkerTest` menggunakan `TestListenableWorkerBuilder`.
   - Pengujian manual & instrumented deep link cold-start dan pasca-reboot (`adb reboot` / WorkManager `adb shell dumpsys jobscheduler`).
9. **Definition of Done:** Seluruh test lulus, notifikasi diverifikasi di Android API 24–35 (termasuk API 33+ runtime permission), tidak ada spam notifikasi.
10. **Estimasi Durasi:** 4 Hari Kerja.

---

## Phase 9A — Backup & Restore Inti *(Bagian Kritis MVP)*

> **Catatan Urutan Eksekusi:** Berdasarkan evaluasi risiko kehilangan data pada aplikasi tanpa login, **Backup & Restore (Phase 9A)** didahulukan tepat setelah Phase 6 sebelum rilis **MVP V1.0** agar pengguna V1.0 sudah terlindungi sejak hari pertama. Modul Laporan PDF/CSV (Phase 9B) menyusul setelah Phase 8 pada rilis V1.1.

1. **Tujuan:** Menyediakan fitur pencadangan (`.json` & `.zip` termasuk foto) dan pemulihan data yang tervalidasi, aman dari kerusakan data, dan mendukung migrasi perangkat baru.
2. **Ruang Lingkup:** `BackupSerializer` (Kotlinx Serialization), `BackupZipPackager` (`ZipOutputStream`/`ZipInputStream` + SHA-256 + anti-ZipSlip), `BackupValidator`, `BackupRestoreCoordinator` (Replace & Merge + Rollback Safety), `PostRestoreSyncUseCase`, dan `SCR-21` Backup & Restore.
3. **Daftar Pekerjaan:**
   - Definisikan Backup DTO (`schemaVersion = 1`) untuk seluruh tabel MVP + `appPreferences` dari DataStore.
   - Implementasi ekspor JSON & ZIP melalui *Storage Access Framework* (`CreateDocument`).
   - Implementasi inspeksi & validasi file backup (`OpenDocument`) termasuk verifikasi SHA-256, proteksi Zip Bomb & Zip Slip, dan tampilan **Pratinjau Ringkasan Isi Backup**.
   - Implementasi Restore mode *Replace All* dan *Merge* (berbasis UUID & `updated_at`) di dalam satu transaksi Room + safety snapshot media untuk rollback otomatis jika gagal.
   - Implementasi `PostRestoreSyncUseCase` (reset dispatch logs, re-evaluasi jadwal, reschedule WorkManager).
   - Implementasi `SCR-21` Backup & Restore (termasuk opsi Restore langsung dari Onboarding `SCR-02`).
4. **Detail Teknis:** Proses ekspor/impor ZIP dijalankan di `Dispatchers.IO` dengan streaming buffer (`8 KB`) agar tidak memicu `OutOfMemoryError` saat memproses ratusan foto.
5. **Dependency:** Phase 6 selesai.
6. **Deliverables:** Modul Backup & Restore lengkap, `SCR-21`, dan suite test skenario backup/restore & korupsi file.
7. **Acceptance Criteria:**
   - Ekspor ZIP menyertakan `manifest.json`, `backup.json`, dan seluruh foto aktif.
   - Restore mode *Replace All* pada instalasi bersih memulihkan 100% data kendaraan, odometer, servis, jadwal, histori, foto, dan preferensi.
   - Restore mode *Merge* dua kali berturut-turut dengan file sama menghasilkan 0 duplikasi.
   - File korup/dimodifikasi ditolak pada tahap validasi tanpa menyentuh database lokal.
8. **Test Scenario:**
   - `BackupValidatorTest` (file bukan ZIP/JSON, checksum tidak cocok, Zip Slip `../`, `schemaVersion` lebih tinggi).
   - `BackupRestoreIntegrationTest` (Replace All, Merge idempotency, rollback saat transaksi gagal).
9. **Definition of Done:** Seluruh test lulus, uji lintas perangkat/emulator bersih berhasil 100% termasuk tampilan foto dan jadwal notifikasi.
10. **Estimasi Durasi:** 4 Hari Kerja.

---

## Phase 10A — Quality Assurance & Release MVP (V1.0)

1. **Tujuan:** Memverifikasi kualitas, stabilitas, performa, dan keamanan seluruh fitur MVP sebelum membangun artefak rilis V1.0 (APK/AAB).
2. **Ruang Lingkup:** Regression test seluruh fase MVP (Phase 1–6 & 9A), pengujian end-to-end, optimasi R8/ProGuard, audit privasi & izin, dokumentasi build, dan pembuatan release candidate V1.0.
3. **Daftar Pekerjaan:**
   - Eksekusi penuh unit tests, DAO tests, WorkManager tests, dan Compose UI tests.
   - Pengujian end-to-end manual pada minimal 2 tingkat API Android (mis. API 26/29 dan API 34/35) pada mode Terang & Gelap serta font scale 130%.
   - Verifikasi ProGuard/R8 rules (`minifyEnabled = true`, `shrinkResources = true`) khususnya untuk Kotlinx Serialization DTO, Room entities, dan Koin.
   - Profiling cold start, ukuran APK, konsumsi memori foto, dan verifikasi nol `StrictMode` disk/main-thread violation.
   - Perbaikan seluruh bug Blocker/High/Medium.
   - Penyusunan Test Report & Release Notes V1.0.
4. **Detail Teknis:** Pastikan aturan ProGuard mempertahankan `@Serializable` backup DTO dan Room generated classes; lakukan smoke test penuh pada **Release Build** (bukan hanya Debug Build!).
5. **Dependency:** Phase 9A selesai.
6. **Deliverables:** Signed Release APK/AAB V1.0, Test Report V1.0, Release Notes V1.0, panduan build.
7. **Acceptance Criteria:**
   - 0 Blocker/Critical/High bugs terbuka.
   - 100% automated tests lulus; ukuran APK ≤ 20 MB; cold start ≤ 1,5 detik.
   - Backup/Restore dan Notifikasi berfungsi normal pada build Release ter-obfuscate (R8).
8. **Test Scenario:** Eksekusi lengkap Regression Checklist MVP di [TESTING_STRATEGY.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TESTING_STRATEGY.md).
9. **Definition of Done:** Release Candidate V1.0 terverifikasi penuh dan siap distribusi.
10. **Estimasi Durasi:** 4 Hari Kerja.

---

## Phase 7 — Expense & Document Management *(Rilis V1.1)*

1. **Tujuan:** Menghadirkan manajemen pengeluaran kepemilikan kendaraan yang lengkap (multi-kategori + grafik) serta manajemen dokumen & pengingat pajak kendaraan (STNK, Pajak, Asuransi).
2. **Ruang Lingkup:** Room `MIGRATION_1_2` (penambahan tabel `vehicle_documents` serta kolom nullable `expenses.document_id` beserta index pendukung), CRUD Pengeluaran manual & pengelolaan kategori kustom, analitik pengeluaran (`SCR-16`), CRUD Dokumen Kendaraan + aksi Perpanjang + foto dokumen + pengingat kedaluwarsa (`SCR-17`), integrasi ke `SCR-15` Reminder Hub dan `SCR-03` Dashboard.
3. **Daftar Pekerjaan:**
   - Buat & uji `MIGRATION_1_2` dengan `MigrationTestHelper` (memastikan 0 kehilangan data pengguna V1.0).
   - Lengkapi `ExpenseRepository`, `ManageExpenseUseCase`, `ManageExpenseCategoryUseCase`, dan `ObserveExpenseSummaryUseCase` (ringkasan bulanan, tahunan, per kendaraan, per kategori).
   - Implementasi `SCR-16` Pengeluaran (sebagai segmen pada Tab Riwayat & diakses dari Detail Kendaraan) lengkap dengan grafik kategori Canvas, filter periode/kendaraan/kategori, dan badge *"Dari Servis"* (read-only redirect ke edit servis agar anti-duplikasi).
   - Implementasi `VehicleDocumentEntity`, `DocumentDao`, `EvaluateDocumentExpiryUseCase`, dan `SCR-17` Dokumen Kendaraan (STNK/Pajak/Asuransi/Lainnya, foto privat, tombol cepat Perpanjang + opsional catat biaya ke Pengeluaran).
   - Integrasikan evaluasi dokumen ke `MaintenanceCheckWorker` pada kanal `jejakroda_document` dan tampilkan di `SCR-15` Reminder Hub.
4. **Detail Teknis:** Pastikan penghapusan kategori yang masih dipakai oleh transaksi dicegah (`ON DELETE RESTRICT`) dan diarahkan ke soft-archive (`is_archived = 1`).
5. **Dependency:** Phase 10A (MVP V1.0) selesai.
6. **Deliverables:** `MIGRATION_1_2` teruji, modul Expense & Document lengkap, layar `SCR-16` & `SCR-17`, pengingat pajak aktif.
7. **Acceptance Criteria:**
   - Migrasi database dari skema V1.0 ke V1.1 mempertahankan 100% data kendaraan, servis, dan jadwal lama.
   - Total pengeluaran selalu konsisten antara Dashboard, Tab Pengeluaran, dan rincian servis tanpa pencatatan ganda.
   - Dokumen dengan masa berlaku ≤ 30 hari muncul di Reminder Hub dan mengirim notifikasi lokal pada kanal Pajak & Dokumen.
8. **Test Scenario:**
   - `Migration1To2Test` (Room `MigrationTestHelper`).
   - `ExpenseDeduplicationTest` & `DocumentExpiryEvaluationTest` (H-30, H-7, H-0, kedaluwarsa, perpanjangan).
9. **Definition of Done:** Semua Acceptance Criteria dan test Phase 7 lulus 100%.
10. **Estimasi Durasi:** 5 Hari Kerja.

---

## Phase 8 — Additional Features: Checklist, Konsumsi BBM & Prediksi Servis *(Rilis V1.1)*

1. **Tujuan:** Menghadirkan fitur pemeriksaan rutin kendaraan (riwayat kondisi), pemantauan konsumsi BBM khusus kendaraan bermotor, serta prediksi jadwal servis berbasis pola jarak tempuh.
2. **Ruang Lingkup:** Room `MIGRATION_2_3` (penambahan tabel `vehicle_checklists`, `checklist_items`, `fuel_logs` serta kolom nullable `expenses.fuel_log_id` dan `UNIQUE INDEX idx_expenses_fuel_unique`), template checklist 3 jenis kendaraan (`SCR-18`), modul Konsumsi BBM (`FuelEfficiencyCalculator` metode *Full-to-Full Cumulative*, `SCR-19`), `ServicePredictionEngine` (prediksi tanggal servis dari rata-rata KM harian), dan penyempurnaan statistik kendaraan.
3. **Daftar Pekerjaan:**
   - Buat & uji `MIGRATION_2_3` dengan `MigrationTestHelper`.
   - Implementasi modul Checklist (`ChecklistDao`, template Mobil/Motor/Sepeda, `CreateChecklistSessionUseCase`, `SCR-18` dengan 3 status kondisi, histori kondisi, dan shortcut *"Catat Servis"* untuk item `NEEDS_REPAIR`).
   - Implementasi `FuelEfficiencyCalculator` (*Full-to-Full Cumulative*, penanganan *partial fill*, `isMissedPrevious`, distance-weighted average `km/L` dan `Rp/km`).
   - Implementasi modul BBM (`FuelLogDao`, `RecordFuelLogUseCase` dengan opsional sync odometer `FUEL_SYNC` & upsert 1:1 `expenses`, `SCR-19` lengkap grafik tren BBM — otomatis disembunyikan untuk Sepeda).
   - Implementasi `ServicePredictionEngine` (mengestimasi tanggal mencapai target KM berdasarkan rata-rata KM harian 90 hari terakhir) dan tampilkan badge estimasi di `SCR-13` Detail Komponen.
4. **Detail Teknis:** Ketika satu baris `fuel_logs` di tengah kronologi diedit atau dihapus, jalankan `recalculateFuelChain(vehicleId)` dalam transaksi agar seluruh `calculated_km_per_liter` sesudahnya tetap akurat.
5. **Dependency:** Phase 7 selesai.
6. **Deliverables:** `MIGRATION_2_3` teruji, modul Checklist & Fuel Log lengkap, `ServicePredictionEngine`, layar `SCR-18` & `SCR-19`, unit & integration tests.
7. **Acceptance Criteria:**
   - Checklist untuk Sepeda hanya menampilkan item sepeda; item `NEEDS_REPAIR` dapat diteruskan ke form servis.
   - Fitur BBM tidak muncul untuk kendaraan jenis Sepeda.
   - Pengisian parsial diakumulasi akurat hingga pengisian penuh berikutnya; pengisian dengan `isMissedPrevious = true` memutus segmen tanpa merusak rata-rata.
   - Prediksi tanggal servis tampil hanya bila data odometer mencukupi (≥ 2 catatan dalam ≥ 7 hari), selain itu menampilkan keterangan informatif.
8. **Test Scenario:**
   - `FuelEfficiencyCalculatorTest` (full-to-full normal, 2x partial lalu full, missed previous, edit/hapus baris tengah, distance-weighted avg).
   - `ServicePredictionEngineTest` (penggunaan normal, jarang dipakai, data odometer belum cukup).
   - `Migration2To3Test` & `ChecklistUiTest`.
9. **Definition of Done:** Seluruh test lulus 100%, edge cases BBM terdokumentasi di UI secara jelas untuk pengguna.
10. **Estimasi Durasi:** 6 Hari Kerja.

---

## Phase 9B — Report, Statistics & Backup Schema Upgrade *(Rilis V1.1)*

1. **Tujuan:** Menyediakan halaman Laporan & Statistik lengkap, perbandingan biaya antar kendaraan, ekspor PDF & CSV offline, serta pembaruan skema Backup/Restore agar mencakup seluruh modul V1.1 secara backward-compatible.
2. **Ruang Lingkup:** `GenerateReportDataUseCase`, `PdfReportGenerator` (`android.graphics.pdf.PdfDocument`), `CsvReportGenerator` (RFC 4180), `SCR-20` Laporan & Statistik, dan upgrade `BackupSerializer` ke `schemaVersion = 2` (mendukung upcasting dari file backup V1.0 `schemaVersion = 1`).
3. **Daftar Pekerjaan:**
   - Implementasi kueri agregasi analitik (pengeluaran bulanan/tahunan, total jarak tempuh, frekuensi servis, top 5 komponen paling sering diganti, rata-rata biaya servis, perbandingan biaya antar kendaraan).
   - Implementasi `SCR-20` Laporan & Statistik dengan grafik tren biaya & grafik batang perbandingan antar kendaraan (Compose Canvas).
   - Implementasi `PdfReportGenerator` (multi-halaman A4 rapi dengan header brand Jejak Roda, ringkasan KPI, tabel riwayat, dan footer nomor halaman) serta `CsvReportGenerator` (UTF-8 BOM + escaping koma/kutip).
   - Integrasi ekspor via SAF (`CreateDocument`) dan Share Sheet (`FileProvider`).
   - Perbarui `BackupSerializer` (`schemaVersion = 2`) menyertakan `vehicleDocuments`, `vehicleChecklists`, `checklistItems`, `fuelLogs`, serta buat `BackupSchemaUpcasterV1ToV2` agar file backup V1.0 tetap dapat di-restore mulus ke V1.1.
4. **Detail Teknis:** Seluruh rendering PDF & penulisan CSV berjalan di `Dispatchers.IO` dengan proteksi pagination agar catatan panjang tidak terpotong antar halaman PDF.
5. **Dependency:** Phase 8 selesai.
6. **Deliverables:** Modul Report & Export (`SCR-20`), generator PDF & CSV offline, Backup v2 + upcaster v1→v2, unit & integration tests.
7. **Acceptance Criteria:**
   - PDF multi-halaman terbaca rapi tanpa teks bertumpuk dan berfungsi 100% offline.
   - CSV terbuka rapi di Microsoft Excel / Google Sheets dengan angka dan teks berkarakter koma/baris baru tetap berada di kolom yang benar.
   - File backup yang dibuat di V1.0 (`schemaVersion = 1`) dapat di-restore 100% sukses di V1.1 tanpa error.
8. **Test Scenario:**
   - `CsvReportGeneratorTest` (escaping koma, kutip ganda, newline, UTF-8).
   - `PdfReportGeneratorTest` (verifikasi pembuatan file PDF valid & multi-halaman untuk >50 baris data).
   - `BackupUpcasterV1ToV2Test` (restore file JSON/ZIP V1.0 ke database V1.1).
9. **Definition of Done:** Seluruh Acceptance Criteria & automated tests lulus.
10. **Estimasi Durasi:** 4 Hari Kerja.

---

## Phase 10B — Quality Assurance & Release V1.1

1. **Tujuan:** Memastikan stabilitas penuh seluruh aplikasi versi V1.1 (termasuk jalur upgrade dari pengguna eksisting V1.0) sebelum rilis publik V1.1.
2. **Ruang Lingkup:** Regression test menyeluruh (seluruh 22 screen), uji upgrade aplikasi in-place dari APK V1.0 ke V1.1, audit performa/penyimpanan/keamanan, perbaikan bug, dan rilis APK/AAB V1.1.
3. **Daftar Pekerjaan:**
   - Eksekusi penuh seluruh test suite (Unit, DAO, Migration `1→2→3`, WorkManager, Backup/Restore v1 & v2, Compose UI Tests).
   - Simulasi upgrade in-place (instal V1.0 → isi data lengkap → upgrade ke V1.1 → verifikasi seluruh data & foto utuh).
   - Audit kebocoran memori, ukuran penyimpanan, kinerja grafik untuk dataset besar (1.000+ log), dan aksesibilitas (TalkBack, kontras, font scaling 150%).
   - Verifikasi build Release R8/ProGuard dan pembuatan Release Notes V1.1.
4. **Detail Teknis:** Pastikan `versionCode` dinaikkan secara konsisten (`versionCode = 2`, `versionName = "1.1.0"`) dan seluruh schema Room (`1.json`, `2.json`, `3.json`) tersimpan rapi di version control (`app/schemas/`).
5. **Dependency:** Phase 9B selesai.
6. **Deliverables:** Signed Release APK/AAB V1.1, Laporan Pengujian Akhir V1.1, Release Notes V1.1, dokumentasi build & pemeliharaan.
7. **Acceptance Criteria:**
   - 0 Blocker/Critical/High bugs terbuka.
   - Uji upgrade in-place V1.0 → V1.1 lulus 100% tanpa kehilangan satu pun record atau foto.
   - Seluruh 15+ skenario pengujian wajib pada `TESTING_STRATEGY.md` lulus pada build Release.
8. **Test Scenario:** Eksekusi Regression Test Suite Penuh V1.1 + Upgrade Path Test + Backup Cross-Version Test.
9. **Definition of Done:** Release Candidate V1.1 disetujui QA dan siap rilis produksi.
10. **Estimasi Durasi:** 4 Hari Kerja.
