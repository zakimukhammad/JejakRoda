# Arsitektur Sistem — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md)  

---

## 1. Tujuan & Prinsip Arsitektur

Arsitektur **Jejak Roda** dirancang untuk menghasilkan aplikasi Android Native yang:
1. **100% Offline-First & Tangguh**: Seluruh state bisnis bersumber dari penyimpanan lokal (Room Database & DataStore) tanpa ketergantungan jaringan.
2. **Clean & Testable**: Business logic (terutama *Maintenance Calculation Engine*) terisolasi penuh di **Domain Layer** tanpa impor Android SDK atau Room sehingga dapat diuji dengan JUnit murni dalam milidetik.
3. **Reaktif & Konsisten**: Perubahan data di Room mengalir otomatis melalui `Kotlin Flow` menuju `ViewModel` (`StateFlow`) dan dirender oleh Jetpack Compose.
4. **Pragmatis (Anti-Overengineering)**: Struktur bersih dan modular tanpa kompleksitas build berlebihan, tetap siap dikembangkan untuk jangka panjang.

---

## 2. Arsitektur Lapisan (Clean Architecture + MVVM)

```mermaid
flowchart TB
    subgraph Presentation["Presentation Layer (Jetpack Compose + MVVM)"]
        UI["Screens & Reusable Components<br/>(Jetpack Compose + Material 3)"]
        VM["ViewModels<br/>(Immutable UiState + One-Shot UiEvent)"]
        NAV["Navigation Compose<br/>(Type-Safe Routes + Deep Links)"]
    end

    subgraph Domain["Domain Layer (Pure Kotlin — Tanpa Android SDK / Room)"]
        UC["Use Cases<br/>(Orkestrasi Aksi & Validasi Bisnis)"]
        ENG["Maintenance Calculation Engine<br/>(Kalkulasi Interval, Progres, Status)"]
        MODEL["Domain Models & Business Rules"]
        REPO_IF["Repository Interfaces<br/>(Dependency Inversion)"]
    end

    subgraph Data["Data Layer (Implementasi Penyimpanan Lokal)"]
        REPO_IMPL["Repository Implementations<br/>(Transaksi & Koordinasi Data)"]
        MAPPER["Data Mappers<br/>(Entity <-> Domain)"]
        ROOM["Room Database & DAOs<br/>(SQLite + Foreign Keys + Indexes)"]
        DS["DataStore Preferences<br/>(Tema, Satuan, Ambang Global)"]
        MEDIA["Local Media Storage<br/>(Internal filesDir + Kompresi Foto)"]
        BKP["Backup & Export Engine<br/>(JSON/ZIP + PDF/CSV)"]
    end

    subgraph System["Android Platform & Background Services"]
        WM["WorkManager<br/>(MaintenanceCheckWorker)"]
        NTF["NotificationManager<br/>(4 Channels + Deep Link PendingIntent)"]
        SAF["Storage Access Framework & Photo Picker"]
    end

    UI --> VM
    NAV --> UI
    VM --> UC
    UC --> ENG
    UC --> REPO_IF
    UC --> MODEL
    REPO_IMPL -.->|implements| REPO_IF
    REPO_IMPL --> MAPPER
    REPO_IMPL --> ROOM
    REPO_IMPL --> DS
    REPO_IMPL --> MEDIA
    REPO_IMPL --> BKP
    WM --> UC
    WM --> NTF
    VM --> SAF
```

### 2.1. Tanggung Jawab Tiap Layer

| Layer | Isi Komponen | Aturan Ketergantungan |
|---|---|---|
| **Presentation** | Screen Composable, Reusable Design System Components, `ViewModel`, `UiState` (data class immutable), `UiAction` / `UiEvent`. | Hanya boleh mengakses **Domain Layer** (Use Cases & Domain Models) dan `core/designsystem`, `core/ui`, `core/navigation`. Tidak boleh mengakses DAO/Room Entity secara langsung. |
| **Domain** | Domain Entities, Value Objects, Repository Interfaces, Use Cases, `MaintenanceCalculationEngine`, `OdometerCalculator`, `FuelEfficiencyCalculator`, `ValidationRules`. | **Pure Kotlin + `java.time` + `kotlinx.coroutines.flow` saja.** Dilarang keras mengimpor `android.*`, `androidx.*`, Room, Koin, atau class dari Data/Presentation Layer. |
| **Data** | Room Database, Entities, DAOs, TypeConverters, Migrations, Repository Implementations, Mappers, DataStore wrapper, `InternalMediaManager`, `BackupZipManager`, `ReportExporter`. | Mengimplementasikan interface dari **Domain Layer**. Menyembunyikan detail skema tabel, transaksi Room, dan file sistem dari Domain & Presentation. |
| **Core / Platform** | Koin DI modules, Coroutine Dispatchers provider, WorkManager Workers, `JejakRodaNotificationManager`, `AppLogger`, Design System tokens & components, Navigation graph. | Menghubungkan komponen sistem Android dengan Use Cases dan UI secara terpusat. |

### 2.2. Pola Unidirectional Data Flow (UDF) di Presentation Layer

```mermaid
flowchart LR
    USER["Interaksi Pengguna<br/>(Klik, Input, Filter)"] --> ACTION["UiAction / Event Masuk"]
    ACTION --> VM["ViewModel"]
    VM --> UC["Domain Use Case"]
    UC --> DB["Room / DataStore"]
    DB -->|Kotlin Flow| UC
    UC -->|Domain Result / Flow| VM
    VM -->|Immutable StateFlow| UI["Jetpack Compose Screen"]
    VM -->|Channel One-Shot Effect| EFFECT["Snackbar / Navigasi / Dialog"]
```

- **State (`StateFlow<XxxUiState>`)**: Selalu `immutable data class`, menggunakan `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), XxxUiState.Loading)`.
- **Side Effects (`Channel<XxxUiEffect>` → `receiveAsFlow()`)**: Digunakan untuk aksi satu kali (navigasi setelah simpan berhasil, tampilkan Snackbar, buka share sheet, trigger izin).
- **Anti Double-Submit**: Setiap form `UiState` wajib memiliki flag `isSubmitting: Boolean` agar klik cepat berulang tidak membuat record duplikat.

---

## 3. Evaluasi & Keputusan Struktur Proyek (Single Module vs Multi-Module)

### 3.1. Analisis Perbandingan

| Kriteria | Package Modular dalam Single Module (`:app`) | Multi-Module Gradle (`:core:*`, `:domain`, `:data`, `:feature:*`) |
|---|---|---|
| **Kecepatan Setup & Iterasi (1 Developer + AI Agent)** | Sangat cepat, konfigurasi Gradle tunggal dan minim boilerplate. | Membutuhkan 15–20 file `build.gradle.kts`, convention plugins, serta wiring KSP & Compose berulang. |
| **Waktu Build Proyek (~22 Screen)** | Cepat dengan Kotlin 2.0 + KSP + Gradle Build Cache. | Overhead konfigurasi Gradle justru lebih berat daripada penghematan kompilasi pada skala 1 developer. |
| **Pemisahan Clean Architecture** | Tetap ketat melalui aturan batas package (`domain` bebas Android SDK) + unit test verifikasi dependensi. | Dipaksa oleh compiler Gradle secara fisik. |
| **Kemudahan Migrasi Masa Depan** | Sangat mudah — setiap sub-package sudah terisolasi rapi sehingga dapat diekstrak ke module terpisah 1-to-1 jika tim berkembang. | Sudah terpecah sejak awal, namun menyulitkan refactoring lintas fitur di tahap awal. |

### 3.2. Rekomendasi Resmi
**Gunakan Package-by-Feature Modularity dalam Single Gradle Module (`:app`) untuk MVP (V1.0) dan V1.1.**  
Evaluasi ekstraksi menjadi Multi-Module Gradle (`:domain`, `:data`, `:core:designsystem`, `:feature:*`) baru dilakukan pada **V2.0+** apabila ukuran codebase melebihi > 50.000 baris kode atau dikerjakan oleh lebih dari 2 developer secara paralel.

### 3.3. Struktur Direktori Lengkap (`com.ezlab.jejakroda`)

```text
JejakRoda/
├── docs/                                # Seluruh dokumentasi teknis & produk
├── gradle/
│   └── libs.versions.toml               # Version Catalog terpusat
└── app/
    ├── schemas/                         # Ekspor JSON skema Room (wajib untuk uji migrasi)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   └── java/com/ezlab/jejakroda/
        │       ├── JejakRodaApp.kt              # Application class (init Koin & Notification Channels)
        │       ├── MainActivity.kt              # Single Activity (Edge-to-edge + Compose Root)
        │       │
        │       ├── core/
        │       │   ├── common/                  # AppResult, DispatcherProvider, DateTimeProvider, Formatters, Logger
        │       │   ├── di/                      # Koin modules (AppModule, DatabaseModule, RepositoryModule, UseCaseModule, ViewModelModule, WorkerModule)
        │       │   ├── designsystem/
        │       │   │   ├── theme/               # Color.kt, Type.kt, Spacing.kt, Shape.kt, Theme.kt
        │       │   │   └── component/           # Buttons, Cards, Inputs, StatusBadge, EmptyState, Loading, Error, BottomSheet, Dialogs, Charts
        │       │   ├── navigation/              # JejakRodaNavHost, Destinations (@Serializable), DeepLinks, BottomNavItems
        │       │   ├── notification/            # NotificationChannelManager, NotificationHelper, MaintenanceCheckWorker, BootRescheduleHelper
        │       │   └── media/                   # InternalMediaStorage, ImageCompressor, FileProviderHelper
        │       │
        │       ├── domain/                      # PURE KOTLIN — ZERO ANDROID / ROOM IMPORTS
        │       │   ├── model/                   # Vehicle, OdometerLog, ServiceRecord, MaintenanceComponent, MaintenanceSchedule, Expense, Document, Checklist, FuelLog, BackupSummary, AppPreferences
        │       │   ├── repository/              # VehicleRepository, OdometerRepository, ServiceRepository, MaintenanceRepository, ExpenseRepository, DocumentRepository, ChecklistRepository, FuelRepository, NotificationRepository, PreferencesRepository, BackupRepository, ReportRepository
        │       │   ├── maintenance/             # MaintenanceCalculationEngine, MaintenanceTemplates, OdometerMetricsCalculator, FuelEfficiencyCalculator, ServicePredictionEngine
        │       │   └── usecase/
        │       │       ├── vehicle/             # AddVehicleUseCase, UpdateVehicleUseCase, DeleteVehicleUseCase, SetPrimaryVehicleUseCase, ObserveVehiclesUseCase
        │       │       ├── odometer/            # RecordOdometerUseCase, CorrectOdometerUseCase, ResetOdometerUseCase, ObserveOdometerHistoryUseCase
        │       │       ├── service/             # RecordServiceUseCase, UpdateServiceUseCase, DeleteServiceUseCase, SearchServicesUseCase
        │       │       ├── maintenance/         # EvaluateVehicleMaintenanceUseCase, MarkComponentReplacedUseCase, ManageScheduleUseCase
        │       │       ├── notification/        # EvaluateAndDispatchRemindersUseCase, RescheduleRemindersUseCase
        │       │       ├── expense/             # ManageExpenseUseCase, ObserveExpenseSummaryUseCase
        │       │       ├── document/            # ManageDocumentUseCase, EvaluateDocumentExpiryUseCase
        │       │       ├── checklist/           # CreateChecklistSessionUseCase, ObserveChecklistHistoryUseCase
        │       │       ├── fuel/                # RecordFuelLogUseCase, CalculateFuelStatsUseCase
        │       │       ├── report/              # GenerateReportDataUseCase, ExportReportUseCase
        │       │       └── backup/              # ExportBackupUseCase, InspectBackupUseCase, RestoreBackupUseCase
        │       │
        │       ├── data/
        │       │   ├── local/
        │       │   │   ├── database/            # JejakRodaDatabase, Converters, Migrations, DatabaseCallback, TransactionRunner
        │       │   │   ├── entity/              # 16 Room @Entity classes + Relation POJOs
        │       │   │   └── dao/                 # 14 Room @Dao interfaces
        │       │   ├── datastore/               # PreferencesDataStoreManager
        │       │   ├── mapper/                  # Entity <-> Domain mappers & Backup DTO mappers
        │       │   ├── backup/                  # BackupSerializer, BackupZipPackager, BackupValidator, BackupRestoreCoordinator
        │       │   ├── export/                  # PdfReportGenerator, CsvReportGenerator
        │       │   └── repository/              # Implementasi seluruh Repository interfaces
        │       │
        │       └── feature/
        │           ├── onboarding/              # Splash & Onboarding screens
        │           ├── dashboard/               # DashboardScreen + ViewModel + UiState
        │           ├── vehicle/                 # VehicleList, VehicleForm (Add/Edit), VehicleDetail
        │           ├── odometer/                # RecordOdometer, OdometerHistory + Chart
        │           ├── service/                 # ServiceList, ServiceForm (Add/Edit), ServiceDetail
        │           ├── maintenance/             # ComponentList, ComponentDetail, ScheduleForm
        │           ├── reminder/                # ReminderHubScreen (Maintenance + Document + Habit)
        │           ├── expense/                 # ExpenseList, ExpenseForm, ExpenseAnalytics
        │           ├── document/                # DocumentList, DocumentForm, DocumentDetail
        │           ├── checklist/               # ChecklistList, ChecklistSessionForm, ChecklistDetail
        │           ├── fuel/                    # FuelList, FuelForm, FuelStats
        │           ├── report/                  # ReportScreen + Export PDF/CSV dialog
        │           ├── backup/                  # BackupRestoreScreen + Preview Dialog
        │           └── settings/                # SettingsScreen, NotificationSettings, TemplateManager, CategoryManager, AboutPrivacy
        ├── test/                                # Unit tests (Domain Engine, Use Cases, ViewModels, Mappers)
        └── androidTest/                         # Instrumented tests (Room DAO, Migrations, WorkManager, Compose UI)
```

---

## 4. Dependency Injection (Koin)

Koin dipilih sesuai standar wajib karena ringan, deklaratif di Kotlin, cepat tanpa code-generation berat, dan terintegrasi langsung dengan Jetpack Compose (`koinViewModel()`) serta WorkManager (`koinWorker`).

### Pembagian Koin Modules
1. `coreModule`: `DispatcherProvider`, `Clock` / `DateTimeProvider`, `InternalMediaStorage`, `NotificationHelper`, `AppLogger`.
2. `databaseModule`: `JejakRodaDatabase` (singleton + migrations + FK callback), seluruh DAO, `TransactionRunner`, `PreferencesDataStoreManager`.
3. `domainModule`: `MaintenanceCalculationEngine`, `OdometerMetricsCalculator`, `FuelEfficiencyCalculator`, `ServicePredictionEngine`, dan seluruh Use Cases (`factoryOf`).
4. `repositoryModule`: Seluruh implementasi Repository di-bind ke interface Domain (`singleOf(::VehicleRepositoryImpl) bind VehicleRepository::class`).
5. `backupAndExportModule`: `Json` (Kotlinx Serialization), `BackupValidator`, `BackupZipPackager`, `PdfReportGenerator`, `CsvReportGenerator`.
6. `viewModelModule`: Seluruh ViewModel (`viewModelOf`).
7. `workerModule`: `MaintenanceCheckWorker` (`workerOf`), diinisialisasi menggunakan `workManagerFactory()` di `JejakRodaApp`.

> **Catatan Pengujian DI:** Pada suite test, wajib terdapat `KoinModulesVerificationTest` menggunakan `checkModules` / `verify()` agar kegagalan wiring dependency terdeteksi saat build test, bukan saat runtime.

---

## 5. Strategi Penyimpanan & Media Offline-First

### 5.1. Pembagian Penyimpanan Lokal
| Jenis Data | Mekanisme Penyimpanan | Alasan |
|---|---|---|
| Data relasional utama (kendaraan, odometer, servis, jadwal, pengeluaran, dokumen, checklist, BBM, log notifikasi) | **Room Database (`jejak_roda.db`)** | Kueri kompleks, indeks cepat, integritas FK, transaksi atomik, aliran reaktif `Flow`. |
| Preferensi global UI & konfigurasi ringan (tema, satuan, mata uang, kendaraan aktif terakhir, status onboarding, timestamp backup terakhir) | **Jetpack DataStore Preferences (`jejak_roda_prefs.preferences_pb`)** | Asinkron aman dengan Coroutines/Flow, bebas *ANR*, ringan dibaca di startup sebelum database dibutuhkan. |
| Foto kendaraan, nota servis, foto odometer, foto dokumen, foto checklist | **Internal Storage (`filesDir/media/{category}/{uuid}.webp`)** | Privat bagi aplikasi (tidak mengotori galeri pengguna), tidak perlu izin storage, mudah dikemas ke Backup ZIP, dan referensinya disimpan di tabel `media_attachments`. |

### 5.2. Kebijakan Manajemen Media
- Setiap gambar yang diambil dari Kamera atau Photo Picker diproses di `Dispatchers.IO`:
  1. Baca orientasi EXIF (`ExifInterface`) agar rotasi foto tidak miring.
  2. *Downscale* proporsional jika lebar/tinggi > 1600 px.
  3. Simpan sebagai JPEG/WebP kualitas 80% dengan nama file berbasis UUID (`{attachmentId}.jpg`) di `filesDir/media/`.
  4. Simpan metadata (`relative_path`, `mime_type`, `file_size_bytes`, `sha256_hash`) ke tabel `media_attachments`.
- Saat entitas induk dihapus (mis. kendaraan atau riwayat servis dihapus), `InternalMediaStorage` menghapus file fisik terkait secara aman setelah transaksi Room berhasil (*post-commit cleanup*), plus mekanisme *orphan file sweeper* ringan di WorkManager.

---

## 6. Strategi Penjadwalan Notifikasi & Batasan Teknis Android

### 6.1. Tantangan & Batasan Android Modern
1. **Android 13+ (API 33+):** Izin `POST_NOTIFICATIONS` wajib diminta saat runtime. Jika pengguna menolak, notifikasi sistem diblokir oleh OS.
2. **Android 12–15 (API 31–35) Exact Alarm Restriction:** Izin `SCHEDULE_EXACT_ALARM` tidak diberikan otomatis pada Android 14+ dan kebijakan Google Play membatasi `USE_EXACT_ALARM` khusus untuk aplikasi alarm/kalender.
3. **Doze Mode & OEM Battery Optimization (Xiaomi/MIUI, Samsung, Oppo/ColorOS, Vivo):** Background job agresif sering ditunda oleh vendor untuk menghemat baterai.
4. **Device Reboot:** Alarm biasa hilang saat perangkat direstart jika tidak dijadwalkan ulang.

### 6.2. Arsitektur Solusi Hibrida (Tanpa Exact Alarm)

```mermaid
flowchart TD
    TRIG1["Aksi Pengguna<br/>(Catat Odometer / Servis / Edit Jadwal / Restore)"] --> EVAL["EvaluateAndDispatchRemindersUseCase"]
    TRIG2["WorkManager Periodic<br/>(MaintenanceCheckWorker — tiap 12 jam, fleksibel dekat jam pilihan user)"] --> EVAL
    TRIG3["App Open / Foreground<br/>(Sinkronisasi ringan 1x per hari jika worker tertunda OEM)"] --> EVAL

    EVAL --> ENGINE["MaintenanceCalculationEngine & DocumentExpiryEvaluator"]
    ENGINE --> DEDUP{"Cek notification_dispatch_logs<br/>(Sudah terkirim / dalam cooldown?)"}
    DEDUP -->|Ya| SKIP["Lewati (Anti-Duplikasi)"]
    DEDUP -->|Belum| PREF{"Cek Preferensi User &<br/>Izin POST_NOTIFICATIONS"}
    PREF -->|Izin Aktif| NOTIFY["Kirim Notifikasi via NotificationManager<br/>(Channel sesuai prioritas + Deep Link)"]
    NOTIFY --> LOG["Catat ke notification_dispatch_logs"]
    PREF -->|Izin Ditolak / Senyap| INAPP["Tampilkan di In-App Reminder Hub & Dashboard"]
```

- **Mengapa WorkManager dipilih dan bukan AlarmManager?**
  - Pengingat perawatan kendaraan (jatuh tempo tanggal, pajak dokumen, catat odometer) tidak membutuhkan presisi hingga ke detik tertentu — rentang jendela jam (mis. sekitar 08.00–09.00 pagi) sudah sangat ideal.
  - WorkManager secara bawaan **bertahan setelah reboot**, menghormati Doze Mode, hemat baterai, dan tidak membutuhkan izin sensitif `SCHEDULE_EXACT_ALARM` yang berisiko ditolak review Google Play.
  - Untuk pengingat berbasis **kilometer**, pemicuan terjadi **instan (event-driven)** tepat setelah pengguna menyimpan odometer, sehingga tidak perlu menunggu jadwal background!
  - Untuk mengantisipasi pembatasan baterai agresif OEM Android, pengecekan ringan juga dijalankan saat aplikasi dibuka jika pengecekan terakhir > 12 jam.

### 6.3. Daftar Notification Channels & Deep Link
| Channel ID | Nama Kanal | Importance | Penggunaan | Deep Link Target |
|---|---|---|---|---|
| `jejakroda_urgent` | Perawatan Mendesak | `IMPORTANCE_HIGH` | Komponen `DUE` & `OVERDUE` | `jejakroda://schedule/{scheduleId}` |
| `jejakroda_reminder` | Pengingat Perawatan | `IMPORTANCE_DEFAULT` | Komponen `APPROACHING` & servis berkala | `jejakroda://schedule/{scheduleId}` |
| `jejakroda_document` | Pajak & Dokumen | `IMPORTANCE_HIGH` | STNK, Pajak, Asuransi mendekati/lewat kedaluwarsa | `jejakroda://document/{documentId}` |
| `jejakroda_habit` | Pengingat Rutin | `IMPORTANCE_LOW` | Pengingat catat odometer & cek kendaraan berkala | `jejakroda://odometer/add/{vehicleId}` |

---

## 7. Rencana Version Catalog (`gradle/libs.versions.toml`)

Berdasarkan inspeksi konfigurasi awal proyek saat ini (`agp = 8.9.0`, `kotlin = 2.0.21`, `gradle = 8.11.1`, `compileSdk = 35`, `minSdk = 24`, `targetSdk = 35`), berikut rencana dependency lengkap yang akan dikonfigurasi pada **Phase 1**:

> **Catatan Teknis Temuan Awal Repo:** Di `gradle/libs.versions.toml` template saat ini terdapat `coreKtx = "1.17.0"`, `lifecycleRuntimeKtx = "2.10.0"`, dan `activityCompose = "1.12.1"` sementara `compileSdk = 35`. Beberapa versi AndroidX terbaru mensyaratkan `compileSdk = 36` saat build. Pada awal **Phase 1**, wajib dilakukan verifikasi Gradle sync: menyelaraskan versi AndroidX stabil kompatibel dengan `compileSdk = 35` (atau menaikkan `compileSdk = 36` jika SDK 36 tersedia di mesin build, sambil mempertahankan `targetSdk = 35`).

| Library / Plugin | Versi Target Stabil | Tujuan Penggunaan |
|---|---|---|
| AGP (`com.android.application`) | `8.9.0` | Build system Android |
| Kotlin & Compose Plugin | `2.0.21` | Bahasa Kotlin & Compose Compiler |
| KSP (`com.google.devtools.ksp`) | `2.0.21-1.0.28` | Annotation processing Room (lebih cepat dari KAPT) |
| Kotlinx Serialization Plugin & JSON | `1.7.3` | Serialisasi Backup JSON & Type-Safe Navigation Compose |
| Jetpack Compose BOM | `2025.02.00` | UI Toolkit Material 3 + Icons Extended |
| Navigation Compose | `2.8.5` | Navigasi & Deep Link |
| Room (`runtime`, `ktx`, `compiler`, `testing`) | `2.6.1` | Database lokal utama |
| Koin (`android`, `androidx-compose`, `androidx-workmanager`, `test`) | `4.0.2` | Dependency Injection |
| Kotlinx Coroutines (`android`, `test`) | `1.9.0` | Asinkron & Flow |
| WorkManager (`work-runtime-ktx`, `work-testing`) | `2.10.0` | Penjadwalan notifikasi lokal & cleanup |
| DataStore Preferences | `1.1.2` | Preferensi aplikasi lokal |
| Coil (`io.coil-kt:coil-compose`) | `2.7.0` | Image loading file lokal tanpa overhead network engine |
| ExifInterface (`androidx.exifinterface`) | `1.3.7` | Normalisasi orientasi foto kamera/galeri |
| Core Library Desugaring (`desugar_jdk_libs`) | `2.1.4` | Dukungan `java.time` penuh pada `minSdk = 24` |
| SplashScreen (`androidx.core:core-splashscreen`) | `1.0.1` | Splash Screen native Android 12+ backward-compatible |
| Timber | `5.0.1` | Logging terstruktur khusus debug build |
| JUnit 4 / MockK / Turbine | `4.13.2` / `1.13.13` / `1.2.0` | Unit testing, mocking, dan pengujian Flow |

---

## 8. Penanganan Error & Observabilitas Lokal

### 8.1. Pola `AppResult<T>`
Operasi write/I/O yang dapat gagal mengembalikan sealed interface:
```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    data class Validation(val field: String, val messageKey: String) : AppError
    data class NotFound(val entity: String, val id: String) : AppError
    data class Storage(val cause: String) : AppError
    data class BackupInvalid(val reason: BackupErrorReason) : AppError
    data class Unexpected(val throwable: Throwable) : AppError
}
```
ViewModel menerjemahkan `AppError` menjadi string resource Bahasa Indonesia yang informatif tanpa mengekspos stack trace mentah ke pengguna.

### 8.2. Logging Lokal
- Menggunakan wrapper `AppLogger` yang diimplementasikan oleh Timber hanya pada build `DEBUG`.
- Pada build `RELEASE`, log debug dinonaktifkan sepenuhnya dan tidak pernah mencatat data pribadi kendaraan pengguna ke logcat sistem.
