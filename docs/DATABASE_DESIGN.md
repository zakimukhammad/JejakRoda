# Desain Database Room — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Database Engine:** Android Room Persistence Library (SQLite)  
**Nama File Database:** `jejak_roda.db`  
**Skema Awal:** `version = 1`, `exportSchema = true`  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md) & [ARCHITECTURE.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/ARCHITECTURE.md)  

---

## 1. Prinsip Desain & Evaluasi Entitas

### 1.1. Prinsip Wajib
1. **UUID v4 sebagai Primary Key (`TEXT`)**: Seluruh tabel data pengguna memakai UUID string (`UUID.randomUUID().toString()`) sebagai Primary Key. Ini menghilangkan kebutuhan remapping ID saat ekspor/impor maupun proses *Merge Restore* di perangkat baru.
2. **Isolasi Data per Kendaraan**: Seluruh tabel transaksional terkait kendaraan memiliki kolom `vehicle_id` dengan Foreign Key ke `vehicles(id)`.
3. **Pelestarian Riwayat (*History Preservation*)**: Mengubah atau menghapus jadwal perawatan (`maintenance_schedules`) atau komponen master (`maintenance_components`) **tidak pernah menghapus** riwayat servis (`service_records`) maupun histori penggantian (`maintenance_logs`).
4. **Anti Pencatatan Ganda Pengeluaran**: Biaya servis dan biaya BBM tertaut melalui Foreign Key unik (`service_record_id`, `fuel_log_id`) di tabel `expenses` sehingga selalu sinkron satu sumber kebenaran.
5. **Integritas Referensial & Transaksi**: Foreign Key aktif secara penuh (`PRAGMA foreign_keys = ON`) dan operasi lintas tabel wajib dibungkus `@Transaction` / `withTransaction`.
6. **Tanpa Destructive Migration**: `fallbackToDestructiveMigration()` dilarang pada rilis produksi. Seluruh perubahan skema menggunakan `Migration(old, new)` yang teruji.
7. **Format Tanggal & Waktu**:
   - Tanggal bisnis (tanggal servis, tanggal pembelian, target perawatan, kedaluwarsa dokumen): disimpan sebagai **`TEXT` ISO-8601 (`YYYY-MM-DD`, mis. `2026-07-01`)** agar kebal terhadap perubahan zona waktu (*timezone-independent*).
   - Timestamp audit & pengurutan presisi (`created_at`, `updated_at`, `recorded_at`): disimpan sebagai **`INTEGER` (Epoch Milliseconds UTC)**.

### 1.2. Evaluasi Daftar Entitas Sistem
Berdasarkan daftar kandidat entitas pada kebutuhan sistem, dilakukan penyesuaian arsitektural berikut:

| Entitas Kandidat | Status | Penjelasan Evaluasi |
|---|---|---|
| `vehicles` | **Digunakan** | Entitas induk kendaraan (Mobil, Motor, Sepeda). |
| `odometer_logs` | **Digunakan** | Riwayat odometer, koreksi, sinkronisasi servis, dan reset/ganti speedometer (dilengkapi `cumulative_distance_km`). |
| `service_records` | **Digunakan** | Header transaksi riwayat servis. |
| `service_record_items` | **Digunakan** | Rincian pekerjaan & komponen yang diganti per servis (menyimpan snapshot nama komponen). |
| `maintenance_components` | **Digunakan** | Katalog master komponen (template bawaan per jenis kendaraan + kustom pengguna). |
| `maintenance_schedules` | **Digunakan** | Jadwal perawatan aktif per kendaraan (interval KM, bulan/hari, ambang pengingat, `last_done_*`). |
| `maintenance_logs` | **Digunakan** | Histori permanen penggantian/pemeriksaan komponen yang tidak terhapus walau jadwal diubah/dihapus. |
| `expenses` | **Digunakan** | Seluruh pengeluaran kendaraan (manual, tertaut servis, atau tertaut BBM). |
| `vehicle_documents` | **Digunakan** | Dokumen kendaraan (STNK, Pajak, Asuransi, Lainnya) & masa berlaku. |
| `vehicle_checklists` | **Digunakan** | Header sesi pemeriksaan kondisi rutin kendaraan. |
| `checklist_items` | **Digunakan** | Rincian item pemeriksaan per sesi checklist. |
| `fuel_logs` | **Digunakan** | Riwayat pengisian BBM (khusus Mobil & Motor) dengan dukungan full-to-full & partial fill. |
| `notification_settings` | **Digunakan** | Preferensi pengingat terstruktur per kendaraan/tipe yang ikut di-backup. |
| `app_settings` | **Dipindahkan ke DataStore** | Preferensi UI ringan (tema, satuan, mata uang, status onboarding, kendaraan aktif terakhir) lebih optimal di **Jetpack DataStore Preferences** agar bebas duplikasi *source of truth*; saat Backup JSON, objek `appPreferences` tetap diekspor dan dipulihkan bersama data Room. |
| `expense_categories` | **Ditambahkan** | Mendukung fitur pengelolaan kategori pengeluaran (8 bawaan + kategori kustom pengguna sesuai FR-EXP-01 & FR-SET-04). |
| `media_attachments` | **Ditambahkan** | Metadata terpusat untuk seluruh foto (kendaraan, odometer, nota, kondisi, dokumen, checklist) guna menjamin *orphan file cleanup* dan integritas paket ZIP Backup/Restore. |
| `notification_dispatch_logs` | **Ditambahkan** | Mencegah duplikasi notifikasi, melacak cooldown, dan menjaga konsistensi pengingat pasca-reboot (lokal perangkat, tidak perlu diimpor ulang saat backup). |

Total: **16 Tabel Room** + **1 DataStore Preferences**.

---

## 2. Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    VEHICLES ||--o{ ODOMETER_LOGS : memiliki
    VEHICLES ||--o{ SERVICE_RECORDS : memiliki
    VEHICLES ||--o{ MAINTENANCE_SCHEDULES : memiliki
    VEHICLES ||--o{ MAINTENANCE_LOGS : memiliki
    VEHICLES ||--o{ EXPENSES : memiliki
    VEHICLES ||--o{ VEHICLE_DOCUMENTS : memiliki
    VEHICLES ||--o{ VEHICLE_CHECKLISTS : memiliki
    VEHICLES ||--o{ FUEL_LOGS : memiliki
    VEHICLES ||--o{ NOTIFICATION_SETTINGS : mengatur
    VEHICLES ||--o{ MEDIA_ATTACHMENTS : melampirkan

    SERVICE_RECORDS ||--o{ SERVICE_RECORD_ITEMS : mencakup
    SERVICE_RECORDS ||--o| EXPENSES : menghasilkan
    SERVICE_RECORDS ||--o{ MAINTENANCE_LOGS : mencatat

    MAINTENANCE_COMPONENTS ||--o{ MAINTENANCE_SCHEDULES : menjadi_dasar
    MAINTENANCE_COMPONENTS ||--o{ MAINTENANCE_LOGS : direkam_pada
    MAINTENANCE_COMPONENTS ||--o{ SERVICE_RECORD_ITEMS : dirujuk_oleh

    MAINTENANCE_SCHEDULES ||--o{ MAINTENANCE_LOGS : memiliki_histori
    MAINTENANCE_SCHEDULES ||--o{ SERVICE_RECORD_ITEMS : diperbarui_oleh

    EXPENSE_CATEGORIES ||--o{ EXPENSES : mengelompokkan
    FUEL_LOGS ||--o| EXPENSES : opsional_menghasilkan
    VEHICLE_CHECKLISTS ||--o{ CHECKLIST_ITEMS : berisi
```

> **Catatan Relasi `MEDIA_ATTACHMENTS`:** Untuk menghindari puluhan kolom FK nullable, `media_attachments` menggunakan `vehicle_id` (FK `CASCADE` ke `vehicles`) ditambah pasangan polimorfik terindeks (`owner_type`, `owner_id`) agar setiap lampiran foto terisolasi per kendaraan dan mudah dibersihkan saat entitas pemilik dihapus.

---

## 3. Spesifikasi Detail Setiap Tabel

### 3.1. `vehicles`
Menyimpan profil utama seluruh kendaraan pengguna (Mobil, Sepeda Motor, Sepeda).

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `name` | `TEXT` | `String` | `NOT NULL` — Nama panggilan kendaraan (mis. "Avanza Keluarga") |
| `vehicle_type` | `TEXT` | `String` | `NOT NULL` — Enum: `CAR`, `MOTORCYCLE`, `BICYCLE` |
| `brand` | `TEXT` | `String` | `NOT NULL` — Merek (mis. Toyota, Honda, Polygon) |
| `model` | `TEXT` | `String` | `NOT NULL` — Model/tipe |
| `manufacture_year` | `INTEGER` | `Int` | `NOT NULL`, `CHECK(manufacture_year >= 1900)` |
| `license_plate` | `TEXT` | `String?` | Nullable (opsional, disembunyikan default untuk `BICYCLE`) |
| `vin_number` | `TEXT` | `String?` | Nullable — Nomor rangka |
| `engine_number` | `TEXT` | `String?` | Nullable — Nomor mesin (disembunyikan untuk `BICYCLE`) |
| `photo_attachment_id` | `TEXT` | `String?` | Nullable — Referensi ke `media_attachments.id` |
| `purchase_date` | `TEXT` | `String?` | Nullable — Format `YYYY-MM-DD` |
| `initial_odometer_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(initial_odometer_km >= 0)` |
| `current_odometer_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(current_odometer_km >= 0)` — Angka panel speedometer saat ini |
| `current_cumulative_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(current_cumulative_km >= 0)` — Total jarak tempuh kumulatif sejak awal (kebal reset panel) |
| `is_primary` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 0` — Kendaraan utama/favorit |
| `is_archived` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 0` — Arsip kendaraan (mis. sudah dijual) |
| `notes` | `TEXT` | `String?` | Nullable — Catatan tambahan |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` — Epoch millis UTC |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` — Epoch millis UTC |

- **Index:** `idx_vehicles_primary_archived (is_archived, is_primary DESC, name ASC)`.
- **Relasi:** Induk bagi hampir seluruh tabel transaksi.
- **Aturan Penghapusan:** Menghapus baris `vehicles` melakukan `ON DELETE CASCADE` ke seluruh tabel anak kendaraan tersebut, disertai penghapusan file fisik foto terkait di internal storage pasca-transaksi.

---

### 3.2. `odometer_logs`
Menyimpan riwayat pencatatan kilometer, koreksi salah input, sinkronisasi dari servis/BBM, serta event reset/ganti odometer.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `odometer_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(odometer_km >= 0)` — Angka odometer panel yang tercatat |
| `cumulative_distance_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(cumulative_distance_km >= 0)` — Jarak kumulatif monotonik |
| `delta_km` | `REAL` | `Double` | `NOT NULL DEFAULT 0` — Selisih jarak dari log aktif sebelumnya |
| `entry_type` | `TEXT` | `String` | `NOT NULL` — Enum: `INITIAL`, `REGULAR`, `CORRECTION`, `RESET_OR_REPLACEMENT`, `SERVICE_SYNC`, `FUEL_SYNC` |
| `previous_panel_km` | `REAL` | `Double?` | Nullable — Terisi saat `RESET_OR_REPLACEMENT` (angka terakhir sebelum panel diganti/direset) |
| `recorded_date` | `TEXT` | `String` | `NOT NULL` — Format `YYYY-MM-DD` |
| `recorded_at` | `INTEGER` | `Long` | `NOT NULL` — Epoch millis UTC |
| `notes` | `TEXT` | `String?` | Nullable — Termasuk alasan koreksi/reset |
| `photo_attachment_id` | `TEXT` | `String?` | Nullable — Referensi foto speedometer |
| `source_reference_id` | `TEXT` | `String?` | Nullable — ID `service_record` / `fuel_log` jika berasal dari sinkronisasi |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_odometer_vehicle_time (vehicle_id, recorded_at DESC)`, `idx_odometer_vehicle_date (vehicle_id, recorded_date DESC)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` jika kendaraan dihapus. Jika user menghapus satu entri odometer, sistem memvalidasi & menghitung ulang `delta_km`, `cumulative_distance_km`, serta `vehicles.current_*` dalam satu transaksi.

---

### 3.3. `service_records`
Menyimpan header aktivitas servis dan perbaikan kendaraan.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `service_date` | `TEXT` | `String` | `NOT NULL` — Format `YYYY-MM-DD` |
| `odometer_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(odometer_km >= 0)` |
| `cumulative_distance_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(cumulative_distance_km >= 0)` |
| `service_type` | `TEXT` | `String` | `NOT NULL` — Enum: `PERIODIC_SERVICE`, `OIL_CHANGE`, `FILTER_CHANGE`, `TIRE_CHANGE`, `BRAKE_REPAIR`, `ENGINE_REPAIR`, `TRANSMISSION_SERVICE`, `ELECTRICAL_SERVICE`, `SUSPENSION_SERVICE`, `CHAIN_SERVICE`, `OTHER` |
| `workshop_name` | `TEXT` | `String?` | Nullable — Nama bengkel |
| `parts_cost` | `REAL` | `Double` | `NOT NULL DEFAULT 0`, `CHECK(parts_cost >= 0)` — Total biaya komponen/suku cadang |
| `labor_cost` | `REAL` | `Double` | `NOT NULL DEFAULT 0`, `CHECK(labor_cost >= 0)` — Biaya jasa |
| `total_cost` | `REAL` | `Double` | `NOT NULL DEFAULT 0`, `CHECK(total_cost >= 0)` — Total akhir dibayar |
| `notes` | `TEXT` | `String?` | Nullable — Catatan tambahan servis |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_service_vehicle_date (vehicle_id, service_date DESC)`, `idx_service_type (service_type)`, `idx_service_workshop (workshop_name)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicles`. Menghapus `service_records` otomatis menghapus `service_record_items` (`CASCADE`) dan `expenses` tertaut (`CASCADE`), sementara `maintenance_logs.service_record_id` diset `NULL` secara default agar histori komponen tidak hilang tak sengaja (atau dihapus bila user memilih opsi hapus penuh pada dialog konfirmasi).

---

### 3.4. `service_record_items`
Menyimpan rincian pekerjaan servis dan komponen yang diganti pada satu `service_records`.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `service_record_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `service_records(id)` `ON DELETE CASCADE` |
| `item_type` | `TEXT` | `String` | `NOT NULL` — Enum: `COMPONENT_REPLACEMENT`, `INSPECTION`, `REPAIR_TASK` |
| `component_id` | `TEXT` | `String?` | Nullable, **FK** → `maintenance_components(id)` `ON DELETE SET NULL` |
| `schedule_id` | `TEXT` | `String?` | Nullable, **FK** → `maintenance_schedules(id)` `ON DELETE SET NULL` |
| `item_name_snapshot` | `TEXT` | `String` | `NOT NULL` — Nama komponen/pekerjaan tersimpan permanen meski master dihapus |
| `quantity` | `REAL` | `Double` | `NOT NULL DEFAULT 1`, `CHECK(quantity > 0)` |
| `unit_cost` | `REAL` | `Double` | `NOT NULL DEFAULT 0`, `CHECK(unit_cost >= 0)` |
| `subtotal_cost` | `REAL` | `Double` | `NOT NULL DEFAULT 0`, `CHECK(subtotal_cost >= 0)` |
| `did_reset_schedule` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 0` — Menandakan apakah item ini memperbarui jadwal perawatan |
| `notes` | `TEXT` | `String?` | Nullable — Mis. merek/spesifikasi oli (0W-20, 10W-40) |

- **Index:** `idx_service_items_record (service_record_id)`, `idx_service_items_component (component_id)`, `idx_service_items_schedule (schedule_id)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `service_records`; `ON DELETE SET NULL` dari `maintenance_components` dan `maintenance_schedules` agar riwayat servis tidak rusak ketika jadwal atau master diubah/dihapus.

---

### 3.5. `maintenance_components`
Katalog master komponen perawatan (berisi template bawaan untuk Mobil, Motor, Sepeda serta komponen kustom buatan pengguna).

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4; ID deterministik untuk template bawaan agar tidak terduplikasi saat merge backup) |
| `name` | `TEXT` | `String` | `NOT NULL` — Nama komponen (mis. "Oli Mesin", "Filter Oli", "Rantai") |
| `category` | `TEXT` | `String` | `NOT NULL` — Enum: `ENGINE`, `FLUIDS`, `BRAKES`, `TIRES`, `DRIVETRAIN`, `ELECTRICAL`, `SUSPENSION`, `BODY_GENERAL` |
| `applicable_vehicle_type` | `TEXT` | `String` | `NOT NULL` — Enum: `CAR`, `MOTORCYCLE`, `BICYCLE`, `ALL` |
| `default_tracking_mode` | `TEXT` | `String` | `NOT NULL` — Enum: `KM_ONLY`, `TIME_ONLY`, `KM_AND_TIME`, `CONDITION_BASED` |
| `default_interval_km` | `REAL` | `Double?` | Nullable — Nilai acuan awal template |
| `default_interval_months` | `INTEGER` | `Int?` | Nullable — Nilai acuan awal bulan |
| `default_interval_days` | `INTEGER` | `Int?` | Nullable — Nilai acuan awal hari (mis. 14 hari untuk sepeda) |
| `description` | `TEXT` | `String?` | Nullable — Penjelasan singkat & catatan mengacu buku manual pabrikan |
| `is_system_template` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 0` — `1` untuk bawaan sistem, `0` untuk kustom pengguna |
| `is_active` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` — Soft-disable agar template bisa disembunyikan tanpa memutus relasi |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_components_vehicle_type (applicable_vehicle_type, is_active)`.
- **Aturan Penghapusan:** Template sistem disarankan di-soft-disable (`is_active = 0`). Jika komponen kustom dihapus, relasi di `maintenance_logs` dan `service_record_items` menjadi `NULL` dengan `snapshot` nama tetap utuh.

---

### 3.6. `maintenance_schedules`
Jadwal perawatan aktif yang terikat pada satu kendaraan tertentu.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `component_id` | `TEXT` | `String?` | Nullable, **FK** → `maintenance_components(id)` `ON DELETE SET NULL` |
| `custom_name` | `TEXT` | `String` | `NOT NULL` — Nama tampilan jadwal pada kendaraan ini |
| `tracking_mode` | `TEXT` | `String` | `NOT NULL` — Enum: `KM_ONLY`, `TIME_ONLY`, `KM_AND_TIME`, `CONDITION_BASED` |
| `interval_km` | `REAL` | `Double?` | Nullable, `CHECK(interval_km IS NULL OR interval_km > 0)` |
| `interval_months` | `INTEGER` | `Int?` | Nullable, `CHECK(interval_months IS NULL OR interval_months > 0)` |
| `interval_days` | `INTEGER` | `Int?` | Nullable, `CHECK(interval_days IS NULL OR interval_days > 0)` |
| `last_done_odometer_km` | `REAL` | `Double?` | Nullable — Angka panel speedometer saat terakhir diganti/diperiksa |
| `last_done_cumulative_km` | `REAL` | `Double?` | Nullable — Angka kumulatif saat terakhir diganti (dasar kalkulasi delta sejati) |
| `last_done_date` | `TEXT` | `String?` | Nullable — Format `YYYY-MM-DD` |
| `last_condition_status` | `TEXT` | `String?` | Nullable — Khusus `CONDITION_BASED`: `GOOD`, `NEEDS_CHECK`, `NEEDS_REPAIR` |
| `warning_threshold_percent` | `REAL` | `Double?` | Nullable — Override ambang persen (mis. `0.85`); jika `NULL`, ikut pengaturan global |
| `reminder_before_km` | `REAL` | `Double?` | Nullable — Override ambang sisa KM (mis. `500.0`) |
| `reminder_before_days` | `INTEGER` | `Int?` | Nullable — Override ambang sisa hari (mis. `14`) |
| `is_reminder_enabled` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` |
| `is_active` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` |
| `notes` | `TEXT` | `String?` | Nullable — Mis. spesifikasi suku cadang/oli pabrikan |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_schedule_vehicle_active (vehicle_id, is_active)`, `idx_schedule_component (component_id)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` saat kendaraan dihapus. Menghapus satu jadwal perawatan (`maintenance_schedules`) **tidak menghapus** histori di `maintenance_logs` maupun `service_record_items` (`ON DELETE SET NULL`).

---

### 3.7. `maintenance_logs`
Histori permanen setiap penggantian atau pemeriksaan komponen kendaraan.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `schedule_id` | `TEXT` | `String?` | Nullable, **FK** → `maintenance_schedules(id)` `ON DELETE SET NULL` |
| `component_id` | `TEXT` | `String?` | Nullable, **FK** → `maintenance_components(id)` `ON DELETE SET NULL` |
| `service_record_id` | `TEXT` | `String?` | Nullable, **FK** → `service_records(id)` `ON DELETE SET NULL` |
| `component_name_snapshot` | `TEXT` | `String` | `NOT NULL` — Nama komponen saat peristiwa terjadi |
| `action_type` | `TEXT` | `String` | `NOT NULL` — Enum: `REPLACED`, `INSPECTED`, `SERVICED`, `ADJUSTED` |
| `performed_date` | `TEXT` | `String` | `NOT NULL` — Format `YYYY-MM-DD` |
| `odometer_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(odometer_km >= 0)` |
| `cumulative_distance_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(cumulative_distance_km >= 0)` |
| `cost` | `REAL` | `Double` | `NOT NULL DEFAULT 0`, `CHECK(cost >= 0)` |
| `condition_result` | `TEXT` | `String?` | Nullable — `GOOD`, `NEEDS_CHECK`, `NEEDS_REPAIR` |
| `notes` | `TEXT` | `String?` | Nullable |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_mlogs_vehicle_date (vehicle_id, performed_date DESC)`, `idx_mlogs_schedule (schedule_id, performed_date DESC)`, `idx_mlogs_component (component_id)`, `idx_mlogs_service (service_record_id)`.
- **Aturan Penghapusan:** Terisolasi permanen. Hanya ikut terhapus apabila kendaraan induk dihapus (`CASCADE`) atau pengguna secara eksplisit memilih menghapus log tersebut.

---

### 3.8. `expense_categories`
Master kategori pengeluaran (8 bawaan sistem + kustom buatan pengguna).

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID deterministik untuk 8 kategori bawaan) |
| `code` | `TEXT` | `String?` | Nullable — Kode bawaan: `ROUTINE_SERVICE`, `SPARE_PARTS`, `REPAIR`, `FUEL`, `TAX`, `INSURANCE`, `ADMINISTRATION`, `OTHER` |
| `name` | `TEXT` | `String` | `NOT NULL` — Nama kategori tampil di UI |
| `icon_name` | `TEXT` | `String` | `NOT NULL` — Identifier ikon Material |
| `color_hex` | `TEXT` | `String` | `NOT NULL` — Kode warna untuk grafik pengeluaran |
| `is_system_default` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 0` |
| `is_archived` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 0` |
| `sort_order` | `INTEGER` | `Int` | `NOT NULL DEFAULT 0` |

- **Index:** `idx_exp_cat_code UNIQUE (code)` (pada nilai non-null), `idx_exp_cat_sort (is_archived, sort_order)`.
- **Aturan Penghapusan:** Kategori yang masih dipakai oleh baris `expenses` tidak boleh dihapus keras (`ON DELETE RESTRICT` — gunakan `is_archived = 1`).

---

### 3.9. `expenses`
Menyimpan seluruh catatan pengeluaran kepemilikan kendaraan tanpa pencatatan ganda.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `category_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `expense_categories(id)` `ON DELETE RESTRICT` |
| `source_type` | `TEXT` | `String` | `NOT NULL` — Enum: `MANUAL`, `SERVICE_RECORD`, `FUEL_LOG`, `DOCUMENT_RENEWAL` |
| `service_record_id` | `TEXT` | `String?` | Nullable, **FK** → `service_records(id)` `ON DELETE CASCADE` |
| `fuel_log_id` | `TEXT` | `String?` | Nullable, **FK** → `fuel_logs(id)` `ON DELETE CASCADE` |
| `document_id` | `TEXT` | `String?` | Nullable, **FK** → `vehicle_documents(id)` `ON DELETE SET NULL` |
| `title` | `TEXT` | `String` | `NOT NULL` — Judul ringkas pengeluaran |
| `amount` | `REAL` | `Double` | `NOT NULL`, `CHECK(amount >= 0)` |
| `expense_date` | `TEXT` | `String` | `NOT NULL` — Format `YYYY-MM-DD` |
| `notes` | `TEXT` | `String?` | Nullable |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:**
  - `idx_expenses_vehicle_date (vehicle_id, expense_date DESC)`
  - `idx_expenses_category_date (category_id, expense_date DESC)`
  - `idx_expenses_service_unique UNIQUE (service_record_id)` — **Menjamin 1 servis hanya punya maksimal 1 baris pengeluaran!** (di SQLite multiple `NULL` diperbolehkan pada `UNIQUE`).
  - `idx_expenses_fuel_unique UNIQUE (fuel_log_id)` — **Menjamin 1 catatan BBM hanya punya maksimal 1 baris pengeluaran!**
- **Aturan Penghapusan:** `ON DELETE CASCADE` saat kendaraan, servis, atau fuel log tertaut dihapus.

---

### 3.10. `vehicle_documents`
Menyimpan dokumen resmi kendaraan dan masa berlakunya (V1.1).

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `document_type` | `TEXT` | `String` | `NOT NULL` — Enum: `STNK`, `VEHICLE_TAX`, `INSURANCE`, `OTHER` |
| `title` | `TEXT` | `String` | `NOT NULL` — Mis. "Pajak Tahunan STNK", "Asuransi All-Risk" |
| `document_number` | `TEXT` | `String?` | Nullable — Nomor polis/referensi |
| `issue_date` | `TEXT` | `String?` | Nullable — `YYYY-MM-DD` |
| `expiry_date` | `TEXT` | `String` | `NOT NULL` — `YYYY-MM-DD` |
| `reminder_days_before` | `INTEGER` | `Int` | `NOT NULL DEFAULT 30`, `CHECK(reminder_days_before >= 0)` |
| `is_reminder_enabled` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` |
| `estimated_cost` | `REAL` | `Double?` | Nullable — Referensi biaya perpanjangan |
| `notes` | `TEXT` | `String?` | Nullable |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_documents_vehicle_expiry (vehicle_id, expiry_date ASC)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicles`.

---

### 3.11. `vehicle_checklists`
Menyimpan sesi pemeriksaan rutin atau perjalanan jauh per kendaraan (V1.1 / V2.0).

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `checklist_type` | `TEXT` | `String` | `NOT NULL DEFAULT 'ROUTINE'` — Enum: `ROUTINE`, `PRE_TRIP` |
| `title` | `TEXT` | `String` | `NOT NULL` — Mis. "Pemeriksaan Rutin Bulanan" |
| `checked_date` | `TEXT` | `String` | `NOT NULL` — `YYYY-MM-DD` |
| `odometer_km` | `REAL` | `Double?` | Nullable — Kilometer saat pemeriksaan |
| `good_count` | `INTEGER` | `Int` | `NOT NULL DEFAULT 0` — Ringkasan item Baik |
| `needs_check_count` | `INTEGER` | `Int` | `NOT NULL DEFAULT 0` — Ringkasan item Perlu Diperiksa |
| `needs_repair_count` | `INTEGER` | `Int` | `NOT NULL DEFAULT 0` — Ringkasan item Perlu Diperbaiki |
| `notes` | `TEXT` | `String?` | Nullable |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_checklists_vehicle_date (vehicle_id, checked_date DESC)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicles`.

---

### 3.12. `checklist_items`
Menyimpan rincian kondisi setiap poin pemeriksaan di dalam `vehicle_checklists`.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `checklist_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicle_checklists(id)` `ON DELETE CASCADE` |
| `item_name` | `TEXT` | `String` | `NOT NULL` — Mis. "Tekanan Ban", "Kondisi Rem", "Rantai" |
| `condition_status` | `TEXT` | `String` | `NOT NULL` — Enum: `GOOD`, `NEEDS_CHECK`, `NEEDS_REPAIR` |
| `sort_order` | `INTEGER` | `Int` | `NOT NULL DEFAULT 0` |
| `notes` | `TEXT` | `String?` | Nullable |

- **Index:** `idx_checklist_items_parent (checklist_id, sort_order ASC)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicle_checklists`.

---

### 3.13. `fuel_logs`
Menyimpan riwayat pengisian BBM khusus kendaraan bermotor (`CAR`, `MOTORCYCLE`) (V1.1).

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `refuel_date` | `TEXT` | `String` | `NOT NULL` — `YYYY-MM-DD` |
| `recorded_at` | `INTEGER` | `Long` | `NOT NULL` — Epoch millis UTC untuk pengurutan beberapa pengisian di hari sama |
| `odometer_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(odometer_km >= 0)` |
| `cumulative_distance_km` | `REAL` | `Double` | `NOT NULL`, `CHECK(cumulative_distance_km >= 0)` |
| `volume_liters` | `REAL` | `Double` | `NOT NULL`, `CHECK(volume_liters > 0)` |
| `price_per_liter` | `REAL` | `Double` | `NOT NULL`, `CHECK(price_per_liter >= 0)` |
| `total_cost` | `REAL` | `Double` | `NOT NULL`, `CHECK(total_cost >= 0)` |
| `fuel_type` | `TEXT` | `String` | `NOT NULL` — Mis. "Pertamax", "Pertalite", "Solar/Dex", "Shell Super" |
| `is_full_tank` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` — `1` jika isi penuh (dasar metode full-to-full) |
| `is_missed_previous` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 0` — `1` jika ada pengisian sebelumnya yang lupa dicatat |
| `calculated_km_per_liter` | `REAL` | `Double?` | Nullable — Hasil kalkulasi efisiensi (diisi ulang saat re-kalkulasi) |
| `calculated_cost_per_km` | `REAL` | `Double?` | Nullable — Hasil kalkulasi biaya per km |
| `notes` | `TEXT` | `String?` | Nullable |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_fuel_vehicle_time (vehicle_id, recorded_at DESC)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicles`. Menghapus satu baris `fuel_logs` menghapus `expenses` tertaut (`CASCADE`) dan memicu perhitungan ulang efisiensi baris sesudahnya.

---

### 3.14. `notification_settings`
Menyimpan preferensi notifikasi global maupun override khusus per kendaraan.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4; ID deterministik `"GLOBAL_DEFAULT"` untuk pengaturan global) |
| `vehicle_id` | `TEXT` | `String?` | Nullable, **FK** → `vehicles(id)` `ON DELETE CASCADE` (`NULL` = pengaturan global) |
| `enable_approaching` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` — Notifikasi komponen mendekati jadwal |
| `enable_due_overdue` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` — Notifikasi jatuh tempo & terlambat |
| `enable_document_expiry` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` — Pengingat pajak & dokumen |
| `enable_odometer_reminder` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` — Pengingat catat kilometer rutin |
| `odometer_reminder_interval_days` | `INTEGER` | `Int` | `NOT NULL DEFAULT 14` — Default tiap 14 hari tanpa catatan odometer |
| `enable_inspection_reminder` | `INTEGER` | `Boolean` | `NOT NULL DEFAULT 1` — Pengingat pemeriksaan kendaraan |
| `inspection_reminder_interval_days` | `INTEGER` | `Int` | `NOT NULL DEFAULT 30` — Default tiap 30 hari |
| `preferred_hour` | `INTEGER` | `Int` | `NOT NULL DEFAULT 8`, `CHECK(preferred_hour BETWEEN 0 AND 23)` |
| `preferred_minute` | `INTEGER` | `Int` | `NOT NULL DEFAULT 0`, `CHECK(preferred_minute BETWEEN 0 AND 59)` |
| `overdue_repeat_days` | `INTEGER` | `Int` | `NOT NULL DEFAULT 7`, `CHECK(overdue_repeat_days >= 1)` — Cooldown pengingat ulang item terlambat |
| `updated_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_notif_settings_vehicle UNIQUE (vehicle_id)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicles`.

---

### 3.15. `notification_dispatch_logs`
Tabel operasional lokal perangkat untuk mencegah duplikasi notifikasi dan mencatat status pengiriman terakhir. *(Tidak diekspor ke Backup JSON agar perangkat baru mengevaluasi status terkini secara bersih).*

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `dedup_key` | `TEXT` | `String` | **PRIMARY KEY** — Format: `{TYPE}:{VEHICLE_ID}:{TARGET_ID}:{CYCLE_KEY}` |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `notification_type` | `TEXT` | `String` | `NOT NULL` — `MAINTENANCE`, `DOCUMENT`, `ODOMETER_HABIT`, `INSPECTION_HABIT` |
| `target_id` | `TEXT` | `String` | `NOT NULL` — ID `schedule` / `document` / `vehicle` |
| `last_notified_status` | `TEXT` | `String` | `NOT NULL` — Mis. `APPROACHING`, `DUE`, `OVERDUE`, `EXPIRING_30D` |
| `last_dispatched_at` | `INTEGER` | `Long` | `NOT NULL` — Epoch millis UTC |
| `snoozed_until` | `INTEGER` | `Long?` | Nullable — Epoch millis jika pengguna menunda pengingat |
| `notification_id` | `INTEGER` | `Int` | `NOT NULL` — Integer stabil (hash deterministik) untuk update/cancel di `NotificationManager` |

- **Index:** `idx_dispatch_vehicle_target (vehicle_id, target_id)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicles`. Dibersihkan otomatis saat jadwal diperbarui/diganti atau dokumen diperpanjang.

---

### 3.16. `media_attachments`
Metadata terpusat seluruh file foto/lampiran yang disimpan di internal storage privat aplikasi.

| Kolom | Tipe SQLite | Tipe Kotlin | Constraint & Keterangan |
|---|---|---|---|
| `id` | `TEXT` | `String` | **PRIMARY KEY** (UUID v4) |
| `vehicle_id` | `TEXT` | `String` | `NOT NULL`, **FK** → `vehicles(id)` `ON DELETE CASCADE` |
| `owner_type` | `TEXT` | `String` | `NOT NULL` — Enum: `VEHICLE_PHOTO`, `ODOMETER_PHOTO`, `SERVICE_RECEIPT`, `SERVICE_CONDITION`, `SERVICE_OTHER`, `DOCUMENT_PHOTO`, `CHECKLIST_PHOTO`, `EXPENSE_RECEIPT` |
| `owner_id` | `TEXT` | `String` | `NOT NULL` — UUID entitas pemilik |
| `relative_path` | `TEXT` | `String` | `NOT NULL` — Path relatif di dalam `filesDir/media/` (mis. `service/9f1a...jpg`) |
| `mime_type` | `TEXT` | `String` | `NOT NULL` — Mis. `image/jpeg`, `image/webp`, `application/pdf` |
| `file_size_bytes` | `INTEGER` | `Long` | `NOT NULL`, `CHECK(file_size_bytes >= 0)` |
| `sha256_hash` | `TEXT` | `String?` | Nullable — Validasi integritas file saat Backup/Restore ZIP |
| `created_at` | `INTEGER` | `Long` | `NOT NULL` |

- **Index:** `idx_media_owner (owner_type, owner_id)`, `idx_media_vehicle (vehicle_id)`.
- **Aturan Penghapusan:** `ON DELETE CASCADE` dari `vehicles`. Untuk entitas anak (mis. `service_records`), repository menghapus baris `media_attachments` di dalam transaksi penghapusan induk, lalu menghapus file fisik pada `filesDir/media/{relative_path}` pasca-commit.

---

## 4. Batas Transaksi Kritis (`@Transaction`)

Operasi multi-tabel berikut **wajib** berjalan atomik dalam satu transaksi database Room (`database.withTransaction { ... }`):

1. **Tambah Kendaraan Baru (`AddVehicle`)**:
   - Insert `vehicles` + unset `is_primary` kendaraan lain (jika `isPrimary == true`) + insert `odometer_logs` (`INITIAL`) + insert `media_attachments` (jika ada foto) + insert batch `maintenance_schedules` (jika pengguna menerapkan template awal).
2. **Catat / Koreksi / Reset Odometer (`Record/Correct/ResetOdometer`)**:
   - Insert/Update `odometer_logs` + hitung ulang rantai `delta_km` & `cumulative_distance_km` (bila koreksi mundur) + update `vehicles.current_odometer_km` & `vehicles.current_cumulative_km` + insert `media_attachments` (opsional).
3. **Catat / Edit Riwayat Servis (`Record/UpdateService`)**:
   - Upsert `service_records` + replace `service_record_items` + insert `maintenance_logs` (untuk setiap komponen yang diganti) + update `maintenance_schedules.last_done_*` (jika servis ini >= `last_done_date` jadwal) + hapus `notification_dispatch_logs` siklus lama untuk jadwal yang diperbarui + insert `odometer_logs` (`SERVICE_SYNC`, opsional) & update `vehicles.current_*` + upsert `expenses` tertaut (`service_record_id`) + simpan `media_attachments`.
4. **Tandai Komponen Sudah Diganti (`MarkComponentReplaced`)**:
   - Insert `maintenance_logs` + update `maintenance_schedules.last_done_*` + hapus `notification_dispatch_logs` siklus lama + (opsional) buat `service_records` & `expenses` jika pengguna memilih sekalian mencatat ke riwayat servis.
5. **Catat Pengisian BBM (`RecordFuelLog`)**:
   - Insert `fuel_logs` + re-kalkulasi segmen full-to-full + (opsional) sync `odometer_logs` (`FUEL_SYNC`) & `vehicles` + (opsional) upsert `expenses` tertaut (`fuel_log_id`).
6. **Restore Backup (`RestoreBackup`)**:
   - Untuk mode *Replace All*: hapus data tabel dalam urutan aman FK lalu insert seluruh tabel dalam urutan induk → anak di dalam **satu transaksi tunggal**. Jika terjadi exception, seluruh transaksi di-rollback otomatis sehingga data lama tetap utuh.
   - Untuk mode *Merge*: upsert berurutan induk → anak berdasarkan UUID & perbandingan `updated_at` di dalam satu transaksi tunggal.

---

## 5. Strategi Migrasi & Pre-Population

### 5.1. Pre-Population Awal (`RoomDatabase.Callback.onCreate`)
Saat database dibuat pertama kali, sistem otomatis mengisi:
1. **8 Kategori Pengeluaran Bawaan** (`expense_categories`) dengan UUID deterministik.
2. **Template Master Komponen Perawatan** (`maintenance_components`) untuk:
   - **Mobil**: Oli Mesin (5.000 km / 6 bln), Filter Oli (10.000 km / 12 bln), Filter Udara (10.000 km / 12 bln), Filter Kabin/AC (10.000 km / 12 bln), Busi (20.000 km / 24 bln), Oli Transmisi (40.000 km / 24 bln), Minyak Rem (24 bln), Cairan Pendingin/Coolant (24 bln), Ban (Kondisi / Cek 3 bln), Kampas Rem (Kondisi / Cek 6 bln), Aki (Kondisi / Cek 6 bln), Wiper (Kondisi / Cek 6 bln).
   - **Sepeda Motor**: Oli Mesin (2.500 km / 3 bln), Oli Gardan/Transmisi Matic (8.000 km / 8 bln), Filter Udara (10.000 km / 12 bln), Busi (8.000 km / 12 bln), V-Belt / Rantai & Gir (Kondisi / Cek 3 bln), Kampas Rem (Kondisi / Cek 3 bln), Ban (Kondisi / Cek 3 bln), Minyak Rem (24 bln), Cairan Pendingin (24 bln), Aki (Kondisi / Cek 6 bln).
   - **Sepeda**: Pelumasan & Pembersihan Rantai (300 km / 1 bln), Cek Keausan Rantai (2.000 km / 6 bln), Kampas Rem Sepeda (Kondisi / Cek 3 bln), Tekanan & Kondisi Ban (Kondisi / Cek 14 hari), Setel Gear & Kabel Shifter (Kondisi / Cek 6 bln), Servis Hub & Bottom Bracket (5.000 km / 12 bln), Servis Suspensi/Fork (Kondisi / Cek 12 bln).
3. **Pengaturan Notifikasi Global Default** (`notification_settings` dengan `id = "GLOBAL_DEFAULT"`).

> **Penting:** Seluruh angka interval di atas ditampilkan dengan *disclaimer* eksplisit bahwa nilainya adalah contoh awal yang dapat disesuaikan dan pengguna wajib mengacu pada buku manual pabrikan.

### 5.2. Kebijakan Evolusi Skema & Matriks Versi Migrasi
- `RoomDatabase` mengaktifkan `exportSchema = true` dengan argumen KSP `room.schemaLocation = "$projectDir/schemas"`.
- Setiap perubahan kolom/tabel pada rilis V1.1 atau V2.0 wajib menaikkan `version` dan menyediakan objek `Migration(from, to)` eksplisit yang terdaftar di `Room.databaseBuilder(...).addMigrations(...)`.
- Setiap migrasi wajib diverifikasi melalui `MigrationTestHelper` di `androidTest` sebelum kode digabungkan ke branch rilis.

#### Matriks Tabel per Versi Skema Room (Selaras dengan `IMPLEMENTATION_PLAN.md`)
| Versi Room | Fase | Tabel & Perubahan Skema | Catatan Integritas Foreign Key |
|---|---|---|---|
| **Version 1 (MVP V1.0)** | Phase 1–6 & 9A | 12 Tabel Inti: `vehicles`, `odometer_logs`, `service_records`, `service_record_items`, `maintenance_components`, `maintenance_schedules`, `maintenance_logs`, `expense_categories`, `expenses` *(awal dengan `service_record_id` FK & UNIQUE index)*, `notification_settings`, `notification_dispatch_logs`, `media_attachments`. | Seluruh FK saling menunjuk ke tabel yang sudah eksis di v1. |
| **Version 2 (V1.1 — Phase 7)** | Phase 7 (`MIGRATION_1_2`) | Tambah tabel `vehicle_documents`; tambahkan kolom nullable `document_id` pada `expenses` (`REFERENCES vehicle_documents(id) ON DELETE SET NULL`) beserta index pendukung. | `ALTER TABLE ADD COLUMN` nullable di SQLite 3.9+ aman terhadap data eksisting V1.0. |
| **Version 3 (V1.1 — Phase 8)** | Phase 8 (`MIGRATION_2_3`) | Tambah tabel `vehicle_checklists`, `checklist_items`, `fuel_logs`; tambahkan kolom nullable `fuel_log_id` pada `expenses` (`REFERENCES fuel_logs(id) ON DELETE CASCADE`) beserta `UNIQUE INDEX idx_expenses_fuel_unique`. | Memastikan rantai migrasi `1→2`, `2→3`, dan `1→3` terlatih dan teruji penuh sebelum rilis V1.1. |
