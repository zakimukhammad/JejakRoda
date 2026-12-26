# Jejak Roda

**Catat. Rawat. Jalan Terus.**

Aplikasi Android Native untuk mencatat, memantau, dan mengelola riwayat perawatan serta servis kendaraan pribadi (**Mobil**, **Sepeda Motor**, dan **Sepeda**). Dirancang sebagai buku servis digital pribadi yang **100% offline-first**, **tanpa login/registrasi**, dan menjaga seluruh data tetap aman di perangkat pengguna.

---

## Ringkasan Produk

- **Kategori:** Vehicle Maintenance Management / Personal Vehicle Journal
- **Platform:** Android Native (Kotlin + Jetpack Compose)
- **Application ID:** `com.ezlab.jejakroda`
- **Versi Saat Ini:** `1.1.0` (`versionCode = 2` — Milestone 1 MVP & Milestone 2 V1.1 Selesai)
- **Minimum SDK:** API 24 (Android 7.0 Nougat + Core Library Desugaring)
- **Target / Compile SDK:** API 35 (Android 15)

### Prinsip Utama
1. **Tanpa Login & Tanpa Backend** — langsung dapat digunakan sejak pertama kali dibuka tanpa akun dan tanpa izin `INTERNET`.
2. **100% Offline-First** — seluruh data tersimpan lokal di perangkat (Room SQLite, DataStore Preferences, dan penyimpanan media internal aplikasi).
3. **Multi-Kendaraan Terisolasi** — mendukung Mobil, Sepeda Motor, dan Sepeda dengan isolasi data ketat per kendaraan (termasuk adaptasi UI khusus Sepeda).
4. **Proaktif & Anti-Lupa** — rekomendasi jadwal perawatan otomatis berbasis kilometer, waktu, kombinasi (*mana yang tercapai lebih dahulu*), maupun pemeriksaan kondisi berkala dengan notifikasi lokal.
5. **Aman dari Kehilangan Data** — dilengkapi Backup & Restore lokal (JSON & ZIP beserta foto nota/kendaraan) dengan validasi checksum SHA-256.

---

## Fitur Utama

### MVP V1.0 (Sudah Tersedia)
- **Manajemen Multi-Kendaraan:** Tambah, edit, arsip, hapus, atur kendaraan utama, dan foto kendaraan terkompresi (koreksi EXIF otomatis).
- **Dashboard Terpadu:** Ringkasan seluruh kendaraan atau kendaraan aktif, status perawatan (Normal, Segera, Jatuh Tempo, Terlambat), pengeluaran bulan ini, servis terakhir, dan shortcut aksi cepat.
- **Pencatatan & Histori Odometer:** Input kilometer cepat, mode `+ Tambah Jarak` khusus Sepeda, validasi anti-mundur, koreksi histori berantai, dukungan **Reset / Ganti Speedometer** (`cumulative_distance_km`), metrik rata-rata harian/bulanan, serta grafik garis.
- **Riwayat Servis & Digital Service Book:** Pencatatan pekerjaan & komponen yang diganti, rincian biaya komponen/jasa, multi-foto nota & kondisi kendaraan (dengan zoom viewer), pencarian & filter, serta sinkronisasi otomatis ke odometer & pengeluaran tanpa pencatatan ganda.
- **Maintenance Recommendation Engine:** 4 mode pelacakan (`KM_ONLY`, `TIME_ONLY`, `KM_AND_TIME`, `CONDITION_BASED`), template bawaan untuk Mobil/Motor/Sepeda, histori penggantian komponen permanen, dan pembaruan jadwal otomatis saat mencatat servis.
- **Notifikasi Lokal & Reminder Hub:** 4 Notification Channels, penjadwalan periodik tahan reboot via WorkManager (tanpa `SCHEDULE_EXACT_ALARM`), anti-duplikasi & cooldown, snooze 3 hari, deep link ke detail jadwal, serta penanganan izin notifikasi Android 13+.
- **Backup & Restore Lokal:** Ekspor dan impor via Storage Access Framework (JSON atau ZIP lengkap dengan lampiran foto), pratinjau isi backup, mode *Merge* (idempotent berbasis UUID) dan *Replace All* secara atomik.
- **Pengaturan Aplikasi:** Tema Terang / Gelap / Ikuti Sistem, preferensi notifikasi & jam pengingat, satuan jarak (km/mi), mata uang, dan kebijakan privasi offline.

### V1.1 — Smart Ownership, Finance, Compliance & Reporting (Sudah Tersedia)
- **Manajemen Pengeluaran Lengkap (`SCR-16`):** Segmen *Servis | Pengeluaran* di Tab Riwayat, 8 kategori bawaan + pengelolaan kategori kustom (*soft-archive* otomatis jika terpakai), grafik distribusi kategori (Compose Canvas), filter periode/kendaraan/kategori, serta badge anti-duplikasi untuk transaksi otomatis dari Servis & BBM.
- **Manajemen Dokumen & Pengingat Pajak (`SCR-17`):** Pencatatan STNK, Pajak Kendaraan, Asuransi, dan dokumen lainnya lengkap dengan lampiran foto privat, tombol cepat **Perpanjang Dokumen** (+ catat biaya otomatis ke Pengeluaran), serta pengingat jatuh tempo terintegrasi di Reminder Hub & kanal notifikasi lokal `jejakroda_document`.
- **Checklist Pemeriksaan Rutin (`SCR-18`):** Template pemeriksaan otomatis sesuai jenis kendaraan (Mobil/Motor/Sepeda) + poin kustom, 3 status kondisi (*Baik*, *Periksa*, *Perbaiki*), histori kondisi, dan tombol cepat *"Catat Servis"* untuk item perlu diperbaiki.
- **Catatan Konsumsi BBM (`SCR-19` — Khusus Mobil & Motor):** Perhitungan metode *Full-to-Full Cumulative* (akumulasi pengisian parsial, pemutusan segmen terlewat, rata-rata *distance-weighted* `km/L` & `Rp/km`), grafik tren `km/L`, sinkronisasi odometer & pengeluaran 1:1, terisolasi dari Sepeda.
- **Prediksi Jadwal Servis:** Estimasi tanggal servis berikutnya pada Detail Komponen berdasarkan rata-rata jarak tempuh harian 90 hari terakhir.
- **Laporan Statistik & Ekspor PDF/CSV Offline (`SCR-20`):** KPI kepemilikan, grafik biaya bulanan, perbandingan biaya antar kendaraan, Top 5 komponen paling sering diganti, serta ekspor/bagikan PDF A4 multi-halaman dan CSV RFC 4180 (UTF-8 BOM).
- **Backup Schema `v2` (Backward-Compatible V1.0):** Mencakup seluruh tabel V1.1 dengan upcaster otomatis dari file backup V1.0 (`schemaVersion = 1`).

### Roadmap Pengembangan Berikutnya
- **V2.0 (Milestone 3):** Estimasi biaya perawatan mendatang (proyeksi 3/6/12 bulan), Digital Service Book PDF khusus calon pembeli (*Resale-Ready*), QR Code kendaraan offline, dan Checklist perjalanan jauh (*Pre-Trip*).

---

## Identitas Visual & Design System

Menggunakan Material 3 dengan dukungan penuh **Light Mode** dan **Dark Mode**:
- **Primary:** Midnight Navy (`#0F172A`)
- **Accent:** Lime Green (`#84CC16` / `#A3E635`)
- **Surface / Background:** Clean White (Light) & Deep Slate/Navy (Dark)
- **Navigasi:** 5 tab bawah (*Beranda*, *Kendaraan*, *Riwayat*, *Pengingat*, *Pengaturan*) menggunakan Navigation Compose Type-Safe Routes.

---

## Arsitektur & Technology Stack

Aplikasi menerapkan **Clean Architecture** (`Presentation` → `Domain` → `Data`) dengan pola **MVVM** dan `UiState` immutable. Layer `domain` 100% Pure Kotlin tanpa ketergantungan Android Framework maupun Room (diverifikasi otomatis oleh `DomainArchitectureBoundaryTest`).

| Komponen | Teknologi | Versi Utama |
|---|---|---|
| Bahasa | Kotlin | `2.0.21` |
| UI Framework | Jetpack Compose (Material 3) | BOM `2025.02.00` |
| Arsitektur & Pola | Clean Architecture + MVVM | — |
| Database Lokal | Room Database + KSP | `2.6.1` / `2.0.21-1.0.28` |
| Dependency Injection | Koin | `4.0.2` |
| Navigasi | Navigation Compose (Type-Safe) | `2.8.8` |
| Asynchronous & Stream | Kotlin Coroutines & Flow | `1.9.0` |
| Background Task | WorkManager | `2.10.0` |
| Preferences | DataStore Preferences | `1.1.2` |
| Image Loading | Coil | `2.7.0` |
| Serialization | Kotlinx Serialization JSON | `1.7.3` |
| Logging | Timber | `5.0.1` |
| Build System | Gradle Kotlin DSL + Version Catalog | AGP `8.9.0` / Gradle `8.11.1` |
| Testing | JUnit 4, MockK, Turbine, Compose UI Test | — |

Seluruh versi dependency terkelola terpusat di [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

---

## Struktur Proyek

```text
JejakRoda/
├── app/
│   ├── schemas/                     # Ekspor skema Room Database (verifikasi migrasi)
│   └── src/
│       ├── main/java/com/ezlab/jejakroda/
│       │   ├── core/                # Common, Design System, Navigation, Notification, Util
│       │   ├── data/                # Room DB/DAO/Entity, DataStore, Mapper, Media, Backup, Repository Impl
│       │   ├── di/                  # Modul Koin (Database, Repository, UseCase, ViewModel, Worker)
│       │   ├── domain/              # Pure Kotlin: Model, Repository Interface, UseCase, Maintenance Engine
│       │   └── feature/             # Layar & ViewModel per fitur (Onboarding, Dashboard, Vehicle, Odometer, Service, Maintenance, Reminder, Backup, Settings)
│       ├── test/                    # Unit Tests (Domain, UseCase, Engine, Architecture, Koin Verification)
│       └── androidTest/             # Instrumented Tests (Room DAO/DB, Compose UI)
├── docs/                            # Dokumentasi Produk, Arsitektur, DB, Business Logic, QA & Release Notes
├── gradle/libs.versions.toml        # Version Catalog
└── README.md
```

---

## Panduan Menjalankan & Build

### Prasyarat
- **Android Studio** terbaru (Ladybug / Meerkat atau lebih baru)
- **JDK 17 LTS** atau **JDK 21 LTS** *(disarankan di Settings → Build Tools → Gradle → Gradle JDK; hindari JDK 23+ untuk Kotlin 2.0.21)*
- **Android SDK API 35**

### Menjalankan dari Android Studio
1. Buka folder proyek `JejakRoda` di Android Studio.
2. Pastikan **Gradle JDK** menggunakan **JDK 21** atau **JDK 17**.
3. Klik **Sync Project with Gradle Files**.
4. Pilih emulator atau perangkat Android (minimal Android 7.0 / API 24), lalu klik **Run (`app`)**.

### Perintah Gradle CLI (Windows PowerShell)
```powershell
# Build Debug & Release (R8 minified) + jalankan seluruh Unit Test
.\gradlew.bat assembleDebug assembleRelease testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon

# Jalankan Instrumented Tests (memerlukan emulator/perangkat terhubung)
.\gradlew.bat connectedDebugAndroidTest --no-daemon
```

> Jika `JAVA_HOME` default di sistem bukan JDK 17/21, tambahkan argumen `"-Dorg.gradle.java.home=<PATH_TO_JDK_17_OR_21>"` pada perintah `gradlew.bat`.

---

## Dokumentasi Proyek

Seluruh dokumen spesifikasi teknis dan desain tersimpan di folder [`docs/`](docs/):

| Dokumen | Deskripsi |
|---|---|
| [`docs/TRD.md`](docs/TRD.md) | Technical Requirements Document, persona, user stories, acceptance criteria, NFR |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Arsitektur Clean Architecture, MVVM, Koin DI, strategi notifikasi & navigasi |
| [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md) | Skema lengkap Room Database, relasi, index, aturan delete, strategi migrasi, ERD |
| [`docs/BUSINESS_LOGIC.md`](docs/BUSINESS_LOGIC.md) | Maintenance Calculation Engine, odometer reset/koreksi, sinkronisasi data, edge cases |
| [`docs/USER_FLOW.md`](docs/USER_FLOW.md) | Alur pengguna end-to-end untuk seluruh fitur utama |
| [`docs/UI_UX_GUIDELINE.md`](docs/UI_UX_GUIDELINE.md) | Design System, palet warna Light/Dark, komponen Compose, spesifikasi 22 layar & wireframe |
| [`docs/ROADMAP.md`](docs/ROADMAP.md) | Strategi rilis bertahap MVP V1.0 → V1.1 → V2.0 |
| [`docs/IMPLEMENTATION_PLAN.md`](docs/IMPLEMENTATION_PLAN.md) | Rencana implementasi detail per fase (Phase 0 – Phase 10) |
| [`docs/TESTING_STRATEGY.md`](docs/TESTING_STRATEGY.md) | Strategi pengujian unit, database, integrasi, UI, dan skenario wajib |
| [`docs/RISK_REGISTER.md`](docs/RISK_REGISTER.md) | Daftar risiko produk/teknis dan mitigasinya |
| [`docs/RELEASE_NOTES_V1.0.md`](docs/RELEASE_NOTES_V1.0.md) | Catatan rilis, hasil pengujian, dan panduan build MVP V1.0 |
| [`docs/RELEASE_NOTES_V1.1.md`](docs/RELEASE_NOTES_V1.1.md) | Catatan rilis, laporan pengujian, dan panduan build V1.1 (`1.1.0`) |

---

## Status Pengembangan

| Fase | Cakupan | Status |
|---|---|---|
| Phase 0 | Product Discovery & Technical Design (`docs/`) | Selesai |
| Phase 1 | Project Foundation, Design System, Room v1, Koin, Navigation | Selesai |
| Phase 2 | Vehicle Management (Multi-Kendaraan & Media Storage) | Selesai |
| Phase 3 | Odometer Management (Validasi, Koreksi, Reset, Grafik) | Selesai |
| Phase 4 | Service History & Digital Service Book | Selesai |
| Phase 5 | Maintenance Recommendation Engine & Templates | Selesai |
| Phase 6 | Local Notification System, Reminder Hub & Core Settings | Selesai |
| Phase 9A | Backup & Restore Lokal (JSON & ZIP + Foto) | Selesai |
| Phase 10A | QA, R8 Release Build & Release Notes MVP V1.0 | Selesai |
| Phase 7 | Expense & Document Management (`MIGRATION_1_2`) | Selesai |
| Phase 8 | Checklist Pemeriksaan, Konsumsi BBM & Prediksi Servis (`MIGRATION_2_3`) | Selesai |
| Phase 9B | Laporan Statistik, Ekspor PDF/CSV & Backup Schema `v2` | Selesai |
| Phase 10B | QA, R8 Release Build & Release Notes V1.1 (`1.1.0`) | Selesai |
