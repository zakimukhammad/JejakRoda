# Alur Pengguna (User Flow) — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md) & [UI_UX_GUIDELINE.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/UI_UX_GUIDELINE.md)  

---

## 1. Peta Navigasi Keseluruhan (22 Screen)

Aplikasi menggunakan **5 Tab Bottom Navigation** sebagai jangkar utama dengan kedalaman navigasi maksimal 3 tingkat agar pengguna selalu mudah kembali ke beranda.

```mermaid
flowchart TD
    S01["SCR-01: Splash Screen"] --> CHECK{"Sudah Onboarding?"}
    CHECK -->|Belum| S02["SCR-02: Onboarding Tanpa Login"]
    CHECK -->|Sudah| ROOT["Main Scaffold (5 Bottom Tabs)"]
    S02 -->|Mulai / Restore Backup| ROOT

    subgraph TABS["Bottom Navigation"]
        T1["Tab 1: Beranda<br/>SCR-03 Dashboard"]
        T2["Tab 2: Kendaraan<br/>SCR-04 Daftar Kendaraan"]
        T3["Tab 3: Riwayat<br/>SCR-10/11 Servis & SCR-16 Pengeluaran"]
        T4["Tab 4: Pengingat<br/>SCR-15 Pengingat & SCR-14 Jadwal"]
        T5["Tab 5: Pengaturan<br/>SCR-22 Pengaturan"]
    end

    ROOT --> T1 & T2 & T3 & T4 & T5

    T1 --> S05["SCR-05: Tambah Kendaraan"]
    T1 --> S08["SCR-08: Catat Odometer"]
    T1 --> S10["SCR-10: Tambah Servis"]
    T1 --> S15["SCR-15: Pengingat"]

    T2 --> S05
    T2 --> S07["SCR-07: Detail Kendaraan"]
    S07 --> S06["SCR-06: Edit Kendaraan"]
    S07 --> S09["SCR-09: Histori Odometer"]
    S07 --> S12["SCR-12: Daftar Komponen"]
    S07 --> S17["SCR-17: Dokumen Kendaraan"]
    S07 --> S18["SCR-18: Checklist Pemeriksaan"]
    S07 --> S19["SCR-19: Konsumsi BBM (Mobil/Motor)"]
    S09 --> S08
    S12 --> S13["SCR-13: Detail Komponen"]
    S12 --> S14["SCR-14: Jadwal Perawatan"]
    S13 --> S10

    T3 --> S10
    T3 --> S11["SCR-11: Detail Riwayat Servis"]
    T3 --> S16["SCR-16: Pengeluaran"]
    T3 --> S20["SCR-20: Laporan & Statistik"]

    T4 --> S13
    T4 --> S14
    T4 --> S17

    T5 --> S21["SCR-21: Backup & Restore"]
    T5 --> S20
```

---

## 2. Alur 1 — Onboarding Tanpa Login & Tambah Kendaraan Pertama

```mermaid
flowchart TD
    A["Buka Aplikasi Pertama Kali<br/>(SCR-01 Splash)"] --> B["SCR-02 Onboarding<br/>Slide 1: Catat Servis & Kilometer<br/>Slide 2: Pengingat Otomatis Tanpa Internet<br/>Slide 3: Data Aman Lokal + Backup"]
    B --> C{"Pilihan Pengguna"}
    C -->|Restore dari Backup Lama| D["SCR-21 Backup & Restore<br/>(Impor JSON/ZIP)"]
    D --> E["SCR-03 Dashboard<br/>(Data Terpulihkan)"]
    C -->|Mulai Baru| F["Dialog Izin Notifikasi Kontekstual<br/>(Android 13+, bisa Lewati)"]
    F --> G["SCR-05 Tambah Kendaraan Pertama<br/>Pilih Jenis: Mobil / Motor / Sepeda"]
    G --> H{"Jenis Kendaraan?"}
    H -->|Mobil / Motor| I["Isi Profil Lengkap<br/>(Nama, Merek, Model, Tahun, KM Awal,<br/>Opsional: Plat/Rangka/Mesin/Foto)"]
    H -->|Sepeda| J["Isi Profil Sepeda<br/>(Nama, Merek, Model, Tahun, KM Awal,<br/>Tanpa Field Mesin/BBM)"]
    I & J --> K["Opsi Terapkan Template Perawatan Awal<br/>+ Disclaimer Buku Manual Pabrikan"]
    K --> L["Simpan Transaksi Room:<br/>Vehicle + Initial Odometer + Schedules"]
    L --> M["SCR-03 Dashboard<br/>Menampilkan Kendaraan Pertama"]
```

---

## 3. Alur 2 — Pencatatan, Koreksi, dan Reset Odometer

```mermaid
flowchart TD
    A["Mulai dari Shortcut Dashboard /<br/>SCR-09 Histori Odometer"] --> B["SCR-08 Pencatatan Odometer<br/>Pilih Kendaraan (pre-selected)"]
    B --> C{"Jenis Kendaraan = Sepeda?"}
    C -->|Ya| D["Pilih Mode Input:<br/>Total KM atau Tambah Jarak (+ km)"]
    C -->|Tidak| E["Input Angka Odometer Panel (km)"]
    D & E --> F["Opsional: Ubah Tanggal, Catatan, Foto Odometer"]
    F --> G["Klik Simpan"]
    G --> H{"Validasi Domain<br/>(>= 0 dan >= Log Sebelumnya?)"}
    H -->|Negatif / Kosong| I["Tampilkan Inline Error<br/>di TextField"]
    H -->|Lebih Kecil dari Log Terakhir| J["Bottom Sheet Penanganan:<br/>1. Perbaiki Angka<br/>2. Koreksi Catatan Sebelumnya<br/>3. Catat Reset / Ganti Speedometer"]
    J -->|Opsi 1| E
    J -->|Opsi 2| K["Buka Edit Koreksi Entri Lama<br/>(Wajib Konfirmasi & Alasan)"]
    J -->|Opsi 3| L["Form Reset/Ganti Odometer<br/>(Angka Akhir Panel Lama + Awal Panel Baru)"]
    H -->|Valid| M["Simpan Transaksi Room<br/>Update Vehicle & Cumulative KM"]
    K & L --> M
    M --> N["MaintenanceCalculationEngine<br/>Evaluasi Ulang Semua Jadwal"]
    N --> O{"Ada Jadwal Naik ke<br/>APPROACHING / DUE / OVERDUE?"}
    O -->|Ya| P["Kirim Notifikasi Lokal<br/>(Jika lolos anti-duplikasi) +<br/>Tampilkan Snackbar Status"]
    O -->|Tidak| Q["Snackbar 'Odometer berhasil diperbarui'"]
    P & Q --> R["Kembali ke Layar Sebelumnya<br/>(UI Update Reaktif via Flow)"]
```

---

## 4. Alur 3 — Pencatatan Riwayat Servis & Pembaruan Jadwal Komponen

```mermaid
flowchart TD
    A["Klik 'Catat Servis' dari Dashboard /<br/>Tab Riwayat / Detail Komponen"] --> B["SCR-10 Form Tambah Servis"]
    B --> C["Isi Header:<br/>Kendaraan, Tanggal, KM Saat Servis,<br/>Jenis Servis, Nama Bengkel"]
    C --> D["Tambah Daftar Pekerjaan &<br/>Pilih Komponen yang Diganti<br/>(dari Jadwal Kendaraan atau Kustom)"]
    D --> E{"Ada Komponen Terhubung<br/>ke Jadwal Perawatan?"}
    E -->|Ya| F["Tampilkan Toggle Aktif Default:<br/>'Perbarui jadwal perawatan berikutnya<br/>untuk komponen terpilih'"]
    E -->|Tidak| G["Lanjut Rincian Biaya"]
    F --> G["Isi Biaya Komponen + Biaya Jasa<br/>(Total terhitung otomatis)<br/>+ Lampirkan Foto Nota / Kondisi"]
    G --> H{"KM Servis > KM Kendaraan Saat Ini?"}
    H -->|Ya| I["Tampilkan Checkbox Aktif Default:<br/>'Perbarui odometer kendaraan'"]
    H -->|Tidak| J["Klik Simpan Servis"]
    I --> J
    J --> K["Satu Transaksi Atomik Room:<br/>1. Simpan service_records & items<br/>2. Tambah maintenance_logs (histori permanen)<br/>3. Update maintenance_schedules (jika tanggal terbaru)<br/>4. Reset status notifikasi siklus lama<br/>5. Sync odometer_logs (jika dicentang)<br/>6. Upsert 1:1 ke tabel expenses (jika biaya > 0)<br/>7. Simpan metadata foto"]
    K --> L["Tampilkan Ringkasan Snackbar:<br/>'Servis tersimpan & jadwal oli diperbarui'"]
    L --> M["Navigasi ke SCR-11 Detail Servis"]
```

---

## 5. Alur 4 — Interaksi Pengingat & Deep Link Notifikasi

```mermaid
flowchart TD
    A["Notifikasi Lokal Tampil di Status Bar<br/>Contoh: 'Jejak Roda - Waktunya Ganti Oli!'"] --> B["Pengguna Mengetuk Notifikasi"]
    B --> C["Deep Link Handler<br/>(jejakroda://schedule/{scheduleId})"]
    C --> D["Buka Langsung SCR-13 Detail Komponen<br/>dengan Back Stack rapi ke Beranda"]
    D --> E["Lihat Progres KM, Progres Waktu,<br/>Target Berikutnya & Histori Penggantian"]
    E --> F{"Aksi Pengguna"}
    F -->|Sudah Ganti di Bengkel| G["Klik 'Tandai Sudah Diganti'"]
    G --> H{"Catat Sekalian sebagai<br/>Riwayat Servis Lengkap?"}
    H -->|Ya (Direkomendasikan)| I["Buka SCR-10 Tambah Servis<br/>(Kendaraan & Komponen Sudah Terisi)"]
    H -->|Catat Cepat Saja| J["Bottom Sheet Cepat:<br/>Tanggal, KM, Biaya Opsional →<br/>Simpan maintenance_logs & Reset Jadwal"]
    F -->|Ubah Interval| K["Buka SCR-14 Edit Jadwal<br/>(Sesuaikan KM / Bulan / Ambang)"]
    F -->|Ingatkan Nanti| L["Snooze Pengingat 3 atau 7 Hari<br/>(Update snoozed_until)"]
```

---

## 6. Alur 5 — Manajemen Dokumen, Checklist, & Konsumsi BBM (V1.1)

```mermaid
flowchart LR
    subgraph DOC["Alur Dokumen & Pajak"]
        D1["SCR-17 Daftar Dokumen"] --> D2["Tambah/Edit Dokumen<br/>(STNK/Pajak/Asuransi + Foto + Tanggal Expired)"]
        D2 --> D3["Evaluasi Status & Jadwalkan Pengingat H-30/H-7"]
        D1 -->|Aksi Perpanjang| D4["Input Tanggal Expired Baru<br/>+ Opsional Catat Biaya ke Pengeluaran"]
    end

    subgraph CHK["Alur Checklist Pemeriksaan"]
        C1["SCR-18 Checklist"] --> C2["Mulai Sesi Baru<br/>(Muat Template Mobil/Motor/Sepeda)"]
        C2 --> C3["Tandai Tiap Item:<br/>Baik / Perlu Diperiksa / Perlu Diperbaiki"]
        C3 --> C4["Simpan Histori Kondisi"]
        C4 -->|Ada Item Perlu Diperbaiki| C5["Tawarkan Shortcut 'Catat Servis'"]
    end

    subgraph FUE["Alur Konsumsi BBM (Mobil & Motor)"]
        F1["SCR-19 Konsumsi BBM"] --> F2["Input Tanggal, KM, Liter, Harga/L,<br/>Toggle 'Isi Penuh' & 'Ada yang Terlewat'"]
        F2 --> F3["Kalkulasi Full-to-Full Cumulative<br/>+ Opsional Sync Odometer & Pengeluaran"]
        F3 --> F4["Tampilkan Grafik km/L & Rp/km"]
    end
```

---

## 7. Alur 6 — Backup & Restore Aman (Offline-First)

```mermaid
flowchart TD
    A["SCR-22 Pengaturan → SCR-21 Backup & Restore"] --> B{"Pilih Aksi"}

    B -->|Ekspor Backup| C["Pilih Format:<br/>1. Backup Lengkap (.zip + Foto)<br/>2. Data Ringan (.json saja)"]
    C --> D["Pilih Lokasi Simpan via SAF<br/>(Penyimpanan HP / Google Drive / USB)"]
    D --> E["Proses Background (Progress Bar):<br/>Serialisasi JSON + Hitung SHA-256 + Kemas Media"]
    E --> F["Simpan Timestamp Backup Terakhir<br/>+ Tampilkan Ringkasan Berhasil"]

    B -->|Impor / Restore| G["Pilih File .zip atau .json via SAF"]
    G --> H["Validasi Pra-Impor:<br/>Format, Anti-ZipSlip, SchemaVersion,<br/>SHA-256 Checksum, Integritas UUID"]
    H -->|Tidak Valid / Korup| I["Tampilkan Dialog Error Spesifik<br/>(Data Eksisting 100% Tidak Tersentuh)"]
    H -->|Valid| J["Tampilkan Layar Pratinjau Isi Backup:<br/>Tanggal, Jumlah Kendaraan, Servis,<br/>Odometer, Jadwal, Pengeluaran, Foto"]
    J --> K["Pilih Mode Restore:<br/>1. Gabungkan Data (Merge by UUID)<br/>2. Ganti Seluruh Data (Replace All)"]
    K --> L["Konfirmasi Eksplisit Pengguna"]
    L --> M["Backup Safety Snapshot Internal →<br/>Transaksi Room Atomik + Ekstrak Media"]
    M -->|Gagal di Tengah Jalan| N["Rollback Otomatis DB & Media<br/>+ Pesan Pemulihan"]
    M -->|Berhasil| O["PostRestoreSync:<br/>Re-evaluasi Jadwal & Reschedule WorkManager"]
    O --> P["Dialog Berhasil → Muat Ulang Dashboard"]
```
