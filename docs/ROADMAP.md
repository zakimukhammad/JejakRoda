# Roadmap Produk & Pengembangan — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Asumsi Kapasitas Tim:** 1 Senior Android Developer dibantu AI Coding Agent (estimasi dalam hari kerja efektif, 1 minggu = 5 hari kerja)  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md) & [IMPLEMENTATION_PLAN.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/IMPLEMENTATION_PLAN.md)  

---

## 1. Strategi Rilis Bertahap (MVP → V1.1 → V2.0)

Untuk menjaga fokus kualitas, menghindari *feature creep*, dan memastikan aplikasi cepat bermanfaat bagi pengguna tanpa mengorbankan keamanan data lokal:

```mermaid
flowchart LR
    P0["Phase 0<br/>Discovery & Design<br/>(2 Hari)"] --> P1["Phase 1<br/>Foundation<br/>(4 Hari)"]
    P1 --> P2["Phase 2<br/>Vehicle Mgmt<br/>(4 Hari)"]
    P2 --> P3["Phase 3<br/>Odometer<br/>(4 Hari)"]
    P3 --> P4["Phase 4<br/>Service History<br/>(5 Hari)"]
    P4 --> P5["Phase 5<br/>Maintenance Engine<br/>(5 Hari)"]
    P5 --> P6["Phase 6<br/>Notifications<br/>(4 Hari)"]
    P6 --> P9A["Phase 9A<br/>Backup & Restore Inti<br/>(4 Hari)"]
    P9A --> P10A["Phase 10A<br/>QA & Rilis MVP V1.0<br/>(4 Hari)"]

    P10A --> P7["Phase 7<br/>Expense & Document<br/>(5 Hari)"]
    P7 --> P8["Phase 8<br/>Checklist, BBM, Prediksi<br/>(6 Hari)"]
    P8 --> P9B["Phase 9B<br/>Laporan PDF/CSV & Sync Backup<br/>(4 Hari)"]
    P9B --> P10B["Phase 10B<br/>QA & Rilis V1.1<br/>(4 Hari)"]

    P10B --> V2["V2.0 Backlog<br/>Estimasi Biaya, Resale PDF,<br/>QR Code, Pre-Trip"]
```

---

## 2. Pengelompokan Fitur per Versi Rilis

### 2.1. MVP — Rilis V1.0 (*Personal Vehicle Journal & Maintenance Assistant*)
**Target Nilai:** Pengguna bisa langsung menggunakan Jejak Roda 100% offline tanpa login untuk mencatat multi-kendaraan (Mobil/Motor/Sepeda), mencatat odometer, mendokumentasikan buku servis digital, mendapatkan rekomendasi perawatan otomatis + notifikasi lokal, dan mengamankan datanya lewat Backup/Restore ZIP/JSON.

| Fitur | Alasan Masuk MVP |
|---|---|
| Onboarding tanpa login, Splash Screen & Pengaturan Inti (Tema, Satuan, Privasi) | Fondasi pengalaman pertama & prinsip tanpa login. |
| Manajemen Multi-Kendaraan (Mobil, Motor, Sepeda) + Isolasi Data | Inti produk multi-kendaraan. |
| Dashboard (Ringkasan Semua / Kendaraan Aktif + Shortcut Cepat) | Titik interaksi harian utama. |
| Pencatatan Odometer (Validasi, Koreksi, Reset/Ganti, Grafik dasar) | Sumber utama pemicu perhitungan perawatan berbasis kilometer. |
| Riwayat Servis & **Digital Service Book** (Pekerjaan, Komponen, Biaya, Foto Nota) | Nilai utama buku servis digital pribadi. |
| Maintenance Recommendation Engine (Template, KM/Waktu/Kombinasi/Kondisi) | Keunggulan diferensiasi utama Jejak Roda. |
| Notifikasi Lokal (WorkManager, 4 Channels, Deep Link, Anti-Duplikasi) | Mengubah catatan pasif menjadi asisten perawatan proaktif. |
| **Pengingat Pemeriksaan Rutin (Dasar)** | Sudah didukung langsung oleh mode `CONDITION_BASED` di Maintenance Engine. |
| **Backup & Restore Lokal (JSON & ZIP + Foto)** | **Kritis di MVP** karena tidak ada login/cloud; mencegah risiko fatal kehilangan data saat ganti/rusak HP. |

### 2.2. V1.1 (*Smart Ownership, Finance, Compliance & Inspection*)
**Target Nilai:** Memperluas Jejak Roda menjadi pengelola biaya kepemilikan menyeluruh, kepatuhan dokumen/pajak, inspeksi kondisi, dan pelaporan data.

| Fitur | Alasan Masuk V1.1 |
|---|---|
| Manajemen Pengeluaran Lengkap (8 Kategori + Kustom + Grafik + Sinkron Servis/BBM) | Melengkapi pencatatan biaya di luar servis bengkel tanpa memperlambat rilis MVP. |
| Manajemen Dokumen Kendaraan (STNK, Pajak, Asuransi) & **Pengingat Pajak Kendaraan** | Modul kepatuhan administratif yang bernilai tinggi pasca fitur servis inti stabil. |
| Checklist Pemeriksaan Rutin (Mobil/Motor/Sepeda) & **Riwayat Kondisi Kendaraan** | Meningkatkan retensi penggunaan rutin di luar jadwal bengkel. |
| Catatan Konsumsi BBM (Khusus Mobil & Motor, Full-to-Full, km/L, Rp/km) | Fitur bernilai tambah besar untuk pemilik kendaraan bermotor, terisolasi bersih dari Sepeda. |
| **Prediksi Jadwal Servis** berdasarkan rata-rata jarak tempuh | Membutuhkan data histori odometer beberapa minggu agar akurasi prediksi baik. |
| Laporan & Statistik Lengkap, **Perbandingan Biaya antar Kendaraan**, Ekspor PDF & CSV | Memanfaatkan seluruh data servis, pengeluaran, odometer, dan BBM yang sudah terhimpun. |

### 2.3. V2.0 (*Resale Value & Advanced Ownership Intelligence*)
**Target Nilai:** Memaksimalkan nilai jual kembali kendaraan dan kecerdasan perencanaan perawatan jangka panjang.

| Fitur | Alasan Masuk V2.0 |
|---|---|
| **Estimasi Biaya Perawatan Mendatang** (proyeksi 3/6/12 bulan) | Membutuhkan baseline histori biaya pengguna yang cukup kaya untuk proyeksi akurat. |
| **Ekspor Digital Service Book untuk Calon Pembeli** (PDF *Resale-Ready* + opsi privasi plat/rangka) | Pengembangan lanjutan di atas engine PDF V1.1 dengan tata letak editorial & lampiran terkurasi. |
| **QR Code Kendaraan** (profil ringkas offline untuk bengkel/calon pembeli) | Fitur diferensiasi sekunder setelah fitur inti & finansial matang. |
| **Checklist Perjalanan Jauh (Pre-Trip Inspection)** dengan simulasi jarak tempuh | Ekstensi khusus di atas modul Checklist V1.1 + Maintenance Engine. |
| *(Eksplorasi V2.x)* Home Screen Widget (Jetpack Glance) & Evaluasi Multi-Module Gradle | Peningkatan kenyamanan & skalabilitas jangka panjang. |

---

## 3. Tabel Roadmap Fase Implementasi (Phase 0 – Phase 10)

| Fase | Nama Fase | Target Rilis | Estimasi Durasi | Dependensi | Prioritas | Output / Deliverables Utama |
|---|---|---|---:|---|---|---|
| **Phase 0** | Product Discovery & Technical Design | MVP (V1.0) | 2 Hari | — | Kritis (P0) | 10 dokumen spesifikasi lengkap di `docs/` (`TRD`, `ARCHITECTURE`, `DATABASE_DESIGN`, `BUSINESS_LOGIC`, `USER_FLOW`, `UI_UX_GUIDELINE`, `ROADMAP`, `IMPLEMENTATION_PLAN`, `TESTING_STRATEGY`, `RISK_REGISTER`). |
| **Phase 1** | Project Foundation | MVP (V1.0) | 4 Hari | Phase 0 | Kritis (P0) | Konfigurasi Gradle Kotlin DSL & `libs.versions.toml`, struktur Clean Architecture, Koin DI, Room v1 foundation, DataStore, Navigation Compose, Design System (Light/Dark Midnight Navy + Lime Green), Splash & Onboarding, Logging & Error Handling. |
| **Phase 2** | Vehicle Management | MVP (V1.0) | 4 Hari | Phase 1 | Kritis (P0) | CRUD Multi-Kendaraan (Mobil/Motor/Sepeda), kompresi & internal media storage, kendaraan utama/arsip, Dashboard dasar, Detail Kendaraan, isolasi data, unit & UI tests. |
| **Phase 3** | Odometer Management | MVP (V1.0) | 4 Hari | Phase 2 | Kritis (P0) | Pencatatan kilometer (termasuk mode `+ jarak` sepeda), validasi, koreksi histori, mekanisme Reset/Ganti speedometer (`cumulative_distance_km`), metrik & grafik Canvas, unit tests. |
| **Phase 4** | Service History | MVP (V1.0) | 5 Hari | Phase 3 | Kritis (P0) | CRUD Riwayat Servis & item pekerjaan/komponen, Digital Service Book view, multi-foto nota/kondisi, pencarian & filter, integrasi odometer & biaya servis ke tabel pengeluaran, integration tests. |
| **Phase 5** | Maintenance Recommendation Engine | MVP (V1.0) | 5 Hari | Phase 4 | Kritis (P0) | `MaintenanceCalculationEngine` (KM, Waktu, Kombinasi, Kondisi), template perawatan 3 jenis kendaraan + disclaimer, manajemen komponen/jadwal, integrasi otomatis pembaruan jadwal dari servis, suite unit test komprehensif (≥90% coverage). |
| **Phase 6** | Notification System | MVP (V1.0) | 4 Hari | Phase 5 | Kritis (P0) | 4 Notification Channels, `MaintenanceCheckWorker` (WorkManager), anti-duplikasi (`notification_dispatch_logs`), deep link ke layar detail, izin `POST_NOTIFICATIONS`, Reminder Hub (`SCR-15`), Pengaturan lengkap (`SCR-22`). |
| **Phase 9A** | Backup & Restore Inti | MVP (V1.0) | 4 Hari | Phase 6 | Kritis (P0) | Ekspor/Impor JSON & ZIP (+ foto & SHA-256), validasi anti-korup & anti-ZipSlip, pratinjau ringkasan, mode Replace & Merge berbasis UUID, rollback safety, post-restore reschedule. |
| **Phase 10A** | QA & Release MVP (V1.0) | MVP (V1.0) | 4 Hari | Phase 9A | Kritis (P0) | Regression test penuh, uji migrasi & reboot notifikasi, uji backup/restore lintas perangkat, optimasi performa, build signed APK/AAB V1.0, Release Notes V1.0. |
| **Phase 7** | Expense & Document Management | V1.1 | 5 Hari | Phase 10A | Tinggi (P1) | `MIGRATION_1_2` Room, modul Pengeluaran penuh (8 kategori + kustom + grafik + anti-duplikasi), modul Dokumen Kendaraan (STNK/Pajak/Asuransi + foto + perpanjang + pengingat pajak). |
| **Phase 8** | Additional Features (Checklist, BBM, Prediksi) | V1.1 | 6 Hari | Phase 7 | Tinggi (P1) | `MIGRATION_2_3` Room, Checklist pemeriksaan (Mobil/Motor/Sepeda + histori kondisi), Catatan Konsumsi BBM (*Full-to-Full Cumulative* + grafik `km/L`), Prediksi jadwal servis berbasis rata-rata KM harian, statistik lanjutan. |
| **Phase 9B** | Laporan, Statistik & Ekspor PDF/CSV | V1.1 | 4 Hari | Phase 8 | Tinggi (P1) | Halaman Laporan & Perbandingan Biaya antar Kendaraan (`SCR-20`), generator PDF native (`PdfDocument`) & CSV (RFC 4180), upgrade skema Backup JSON ke `schemaVersion = 2` (upcaster backward-compatible dari v1). |
| **Phase 10B** | QA & Release V1.1 | V1.1 | 4 Hari | Phase 9B | Tinggi (P1) | Uji migrasi DB `v1 → v2 → v3`, uji restore backup V1.0 ke aplikasi V1.1, regression & UI test lengkap, optimasi memori/storage, build rilis V1.1. |

---

## 4. Ringkasan Estimasi Total Waktu

| Milestone | Cakupan Fase | Estimasi Hari Kerja | Estimasi Kalender (1 Dev + AI Agent) |
|---|---|---:|---:|
| **Milestone 1 — MVP (V1.0)** | Phase 0, 1, 2, 3, 4, 5, 6, 9A, 10A | **36 Hari Kerja** | **~7–8 Minggu** (termasuk buffer QA 10–15%) |
| **Milestone 2 — V1.1 (Lengkap)** | Phase 7, 8, 9B, 10B | **19 Hari Kerja** | **~4 Minggu** |
| **Total Sampai V1.1 Penuh** | **Seluruh Phase 0 – Phase 10** | **55 Hari Kerja** | **~11–12 Minggu** |
| **Milestone 3 — V2.0 (Jangka Panjang)** | Estimasi Biaya, Resale PDF, QR Code, Pre-Trip | **15–20 Hari Kerja** | **~3–4 Minggu** (pasca umpan balik pengguna V1.1) |

> **Catatan Realistis:** Estimasi mencakup waktu penulisan unit test, instrumented test Room/Compose, review kode, dan perbaikan bug. Apabila pengembang ingin langsung merilis seluruh Phase 0–10 sekaligus sebagai rilis tunggal (tanpa memisahkan V1.0 dan V1.1), total durasi sekitar **51 hari kerja (~10–11 minggu)** karena fase QA rilis (10A & 10B) digabung. Namun **strategi rilis bertahap MVP V1.0 terlebih dahulu sangat direkomendasikan** untuk memvalidasi pengalaman inti lebih cepat.
