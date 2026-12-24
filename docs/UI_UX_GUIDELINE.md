# Panduan UI/UX & Design System — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Framework UI:** Jetpack Compose + Material Design 3  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md) & [USER_FLOW.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/USER_FLOW.md)  

---

## 1. Identitas Visual (Brand Identity)

- **Nama Brand:** **JEJAK RODA**
- **Tagline:** **CATAT. RAWAT. JALAN TERUS.**
- **Karakter Desain:** Modern, minimalis, premium, bersih, profesional, kontras tinggi, nyaman dibaca di garasi terang maupun malam hari, serta cepat dioperasikan dengan satu tangan.
- **Prinsip Pengalaman Pengguna:**
  1. **Zero Friction Entry:** Tanpa login; catat kilometer atau servis dapat dilakukan ≤ 2 ketukan dari Beranda.
  2. **Status Sekilas Pandang (*Glanceable Health*):** Kondisi kendaraan dan komponen langsung terbaca lewat kombinasi warna semantik, ikon, dan progress bar.
  3. **Kejujuran Konteks Kendaraan:** Antarmuka beradaptasi sesuai jenis kendaraan (mis. tidak menampilkan menu BBM atau nomor mesin pada Sepeda).

---

## 2. Design System Tokens

### 2.1. Color Tokens (Light Mode & Dark Mode)

Palet utama dibangun dari **Midnight Navy**, aksen **Lime Green**, permukaan bersih **White / Deep Navy**, dan teks sekunder **Dark Gray / Cool Slate** dengan rasio kontras ≥ 4,5:1 (WCAG AA).

| Token Semantik | Light Mode (Hex) | Dark Mode (Hex) | Penggunaan |
|---|---|---|---|
| `BrandPrimary` (`primary`) | `#0F172A` (Midnight Navy) | `#A3E635` (Lime Green Bright) | Header utama, elemen penekanan primer, tab aktif |
| `OnBrandPrimary` (`onPrimary`) | `#FFFFFF` | `#0F172A` | Teks/ikon di atas `primary` (kontras > 12:1) |
| `BrandPrimaryContainer` | `#1E293B` | `#1E293B` | Kartu hero dashboard, header banner |
| `OnBrandPrimaryContainer` | `#F8FAFC` | `#F8FAFC` | Teks di atas kartu hero Midnight Navy |
| `BrandAccent` (`secondary`) | `#84CC16` (Lime Green) | `#A3E635` (Lime Green Bright) | FAB, CTA utama aksi cepat, progress aktif, highlight |
| `OnBrandAccent` (`onSecondary`) | `#0F172A` | `#0F172A` | Teks/ikon gelap di atas Lime Green (WCAG AAA) |
| `BrandAccentSubtle` (`secondaryContainer`) | `#ECFCCB` | `#243414` | Chip aktif, badge highlight, background ikon aksen |
| `OnBrandAccentSubtle` | `#365314` | `#D9F99D` | Teks di atas container aksen lembut |
| `AppBackground` (`background`) | `#F8FAFC` | `#0B1120` | Latar belakang utama layar |
| `SurfaceCard` (`surface`) | `#FFFFFF` | `#132238` | Kartu konten, bottom sheet, dialog |
| `SurfaceElevated` (`surfaceVariant`) | `#F1F5F9` | `#1E293B` | Input field, kartu sekunder, chip non-aktif |
| `TextPrimary` (`onSurface`) | `#0F172A` | `#F8FAFC` | Judul, angka odometer, nominal biaya |
| `TextSecondary` (`onSurfaceVariant`) | `#475569` (Dark Gray) | `#94A3B8` | Label metadata, subjudul, tanggal |
| `TextMuted` | `#64748B` | `#64748B` | Placeholder, catatan kaki, teks non-aktif |
| `BorderSubtle` (`outlineVariant`) | `#E2E8F0` | `#27364F` | Garis tepi kartu, divider halus |
| `BorderStrong` (`outline`) | `#CBD5E1` | `#3B4D6B` | Border input aktif, tombol outline |

#### Semantic Status Tokens (Status Perawatan & Kondisi)

| Status | Light Text / Icon | Light Container | Dark Text / Icon | Dark Container | Ikon Pendamping |
|---|---|---|---|---|---|
| **`NORMAL` / Baik** | `#15803D` | `#DCFCE7` | `#4ADE80` | `#122B1E` | `CheckCircle` |
| **`APPROACHING` (Segera)** | `#B45309` | `#FEF3C7` | `#FBBF24` | `#33250E` | `Schedule` / `TrendingUp` |
| **`DUE` (Jatuh Tempo)** | `#C2410C` | `#FFEDD5` | `#FB923C` | `#381E10` | `NotificationsActive` |
| **`OVERDUE` (Terlambat)** | `#B91C1C` | `#FEE2E2` | `#F87171` | `#3B1518` | `Warning` / `Error` |
| **Info / Netral** | `#1D4ED8` | `#DBEAFE` | `#60A5FA` | `#15253E` | `Info` |

> **Aturan Konsistensi Warna:** Dilarang menggunakan hex color hardcoded di dalam Composable fitur. Seluruh warna wajib diakses melalui `JejakRodaTheme.colors` / `MaterialTheme.colorScheme`.

---

### 2.2. Typography Scale

Menggunakan font sans-serif modern berkarakter geometris bersih (**Plus Jakarta Sans** untuk judul/angka atau default **Roboto/System Sans** dengan `fontFeatureSettings = "tnum"` *tabular numerals* pada angka odometer, biaya, dan persentase agar sejajar rapi).

| Token | Ukuran / Line Height | Weight | Penggunaan |
|---|---|---|---|
| `DisplayMetric` | `28sp / 34sp` | Bold (700) | Angka odometer hero, total pengeluaran utama |
| `HeadlineLarge` | `24sp / 30sp` | Bold (700) | Judul onboarding, judul detail kendaraan |
| `HeadlineMedium` | `20sp / 26sp` | SemiBold (600) | Judul TopAppBar, sub-header kartu hero |
| `TitleLarge` | `18sp / 24sp` | SemiBold (600) | Judul section, judul bottom sheet & dialog |
| `TitleMedium` | `16sp / 22sp` | SemiBold (600) | Judul item kartu (nama kendaraan, nama komponen) |
| `TitleSmall` | `14sp / 20sp` | Medium (500) | Label tab, judul metrik kecil |
| `BodyLarge` | `16sp / 24sp` | Normal (400) | Input teks, teks konten utama |
| `BodyMedium` | `14sp / 20sp` | Normal (400) | Deskripsi, catatan servis, teks dialog |
| `BodySmall` | `12sp / 16sp` | Normal (400) | Metadata tanggal, bengkel, helper text |
| `LabelLarge` | `14sp / 20sp` | SemiBold (600) | Label tombol utama & CTA |
| `LabelSmall` | `11sp / 14sp` | SemiBold (600) | Badge status, label bottom navigation |

---

### 2.3. Spacing, Border Radius, Elevation & Iconography

- **Spacing Grid (kelipatan `4dp`):**
  - `xxs = 4dp`, `xs = 8dp`, `sm = 12dp`, `md = 16dp` (padding horizontal layar standar), `lg = 20dp`, `xl = 24dp`, `xxl = 32dp`.
  - Jarak antar kartu dalam daftar: `12dp`. Padding internal kartu standar: `16dp`.
- **Border Radius (`JejakRodaShapes`):**
  - Chip & Status Badge: `8dp` (atau `RoundedCornerShape(50)` untuk pill).
  - Input TextField & Button: `12dp`.
  - Card & List Container: `16dp`.
  - Hero Card & Bottom Sheet (sudut atas): `20dp`–`24dp`.
- **Elevation:**
  - Mengutamakan *tonal elevation* dan border halus `1dp` (`BorderSubtle`) ketimbang bayangan berat agar tampak bersih dan modern di Light maupun Dark Mode.
  - Card standar: `elevation = 0dp` + border `1dp` (Light) atau tonal surface `#132238` (Dark). FAB & Floating Bar: `elevation = 4dp`.
- **Iconography:**
  - Menggunakan **Material Symbols / Material Icons Rounded** (`Icons.Rounded.*`) secara konsisten (ukuran `24dp` standar, `20dp` pada chip/button, `16dp` pada badge, `48dp` pada empty state).
  - Ikon khusus kendaraan: `DirectionsCar`, `TwoWheeler`, `PedalBike`.

---

### 2.4. Katalog Komponen Reusable (`core/designsystem/component/`)

| Komponen | Nama Composable | Spesifikasi Utama |
|---|---|---|
| **Button** | `JejakRodaPrimaryButton`, `JejakRodaSecondaryButton`, `JejakRodaTextButton`, `JejakRodaDangerButton` | Tinggi min `48dp`, radius `12dp`, dukungan `isLoading` (spinner menggantikan teks tanpa mengubah lebar), disabled state jelas. Primary menggunakan Lime Green (`#84CC16`) + teks Midnight Navy atau Navy pada konteks sekunder. |
| **Text Field** | `JejakRodaTextField`, `JejakRodaNumberField`, `JejakRodaCurrencyField` | Outlined rounded `12dp`, label jelas, `supportingText` / `errorText`, suffix unit otomatis (`km`, `L`, `Rp`), tombol clear opsional. |
| **Dropdown** | `JejakRodaDropdownField` | Berbasis `ExposedDropdownMenuBox` atau `ModalBottomSheet` untuk pilihan > 6 item (mis. jenis servis/kendaraan) agar nyaman disentuh satu tangan. |
| **Card** | `JejakRodaCard`, `JejakRodaHeroCard`, `VehicleSummaryCard`, `MaintenanceScheduleCard` | Radius `16dp`, padding `16dp`, border `1dp`, ripple sentuhan mulus, mendukung slot status badge & progress bar. |
| **Dialog** | `JejakRodaConfirmDialog`, `JejakRodaDangerDialog` | Konfirmasi aksi destruktif (hapus kendaraan, replace backup) menggunakan tombol konfirmasi berwarna merah semantik dan teks dampak yang eksplisit. |
| **Bottom Sheet** | `JejakRodaBottomSheet` | ModalBottomSheet dengan drag handle `32x4dp`, header judul, dan padding `navigationBarsPadding()` agar aman dari gesture bar. |
| **Status Badge** | `MaintenanceStatusBadge`, `DocumentStatusBadge`, `ConditionBadge` | Pill badge berisi ikon `14dp` + teks status singkat (`Normal`, `Segera`, `Jatuh Tempo`, `Terlambat`) memakai token warna semantik. |
| **Progress Bar** | `MaintenanceProgressBar` | Linear indicator `8dp` berujung bulat yang warnanya otomatis mengikuti `MaintenanceStatus` + teks rasio persentase. |
| **Empty State** | `JejakRodaEmptyState` | Ikon ilustrasi dalam lingkaran tonal `72dp`, judul singkat, penjelasan manfaat 1–2 baris, dan 1 CTA utama. |
| **Loading State** | `JejakRodaLoadingSkeleton`, `JejakRodaFullScreenLoader` | Shimmer/skeleton card untuk pemuatan daftar agar tidak terasa berkedip (*flicker*), spinner terkendali untuk proses backup/ekspor. |
| **Error State** | `JejakRodaErrorState`, `JejakRodaInlineBanner` | Ikon peringatan, pesan error Bahasa Indonesia non-teknis, tombol **"Coba Lagi"** atau tombol aksi pemulihan (mis. "Buka Pengaturan Izin"). |

---

## 3. Evaluasi Struktur Navigasi

Rekomendasi awal: **5 Tab Navigasi Bawah** (`Beranda`, `Kendaraan`, `Riwayat`, `Pengingat`, `Pengaturan`).

### Hasil Evaluasi UX
- **Kesimpulan: OPTIMAL & DIPERTAHANKAN.**
- **Alasan:**
  1. Memenuhi panduan Material 3 (3–5 destinasi utama) tanpa perlu *Navigation Drawer* tersembunyi.
  2. Seluruh 5 label terdiri dari **1 kata singkat** (`Beranda`, `Kendaraan`, `Riwayat`, `Pengingat`, `Pengaturan`) sehingga terbaca utuh bahkan pada layar sempit `360dp`.
  3. Setiap fitur sekunder terpetakan secara intuitif tanpa membuat pengguna bingung mencari:
     - Fitur per-kendaraan (Odometer, Komponen, Dokumen, Checklist, BBM) diakses langsung dari **Detail Kendaraan** (`Tab Kendaraan`) serta shortcut cepat di **Beranda**.
     - **Pengeluaran** diakses sebagai sub-tab/segmen di **Tab Riwayat** (`Servis` | `Pengeluaran`) serta shortcut ringkasan pengeluaran di **Beranda**.
     - **Laporan & Statistik** diakses dari header **Tab Riwayat** maupun **Tab Pengaturan**.
     - **Backup & Restore** diakses langsung dari **Tab Pengaturan** (dengan indikator waktu backup terakhir).
  4. Bottom Navigation otomatis disembunyikan (*hidden*) pada layar form input, detail mendalam, onboarding, dan splash screen agar ruang konten maksimal.

---

## 4. Spesifikasi Lengkap 22 Screen (`SCR-01` – `SCR-22`)

Setiap screen di bawah dilengkapi seluruh 8 komponen spesifikasi UI/UX: **Tujuan**, **Elemen UI**, **Informasi yang Ditampilkan**, **Aksi Pengguna**, **Navigasi**, **UI State**, **Empty State**, dan **Error State**.

### `SCR-01` — Splash Screen *(MVP — Phase 1)*
- **Tujuan:** Menyambut pengguna sambil memuat status onboarding & preferensi tema dari DataStore secara mulus tanpa flicker.
- **Elemen UI:** Android SplashScreen API, logo vektor **JEJAK RODA**, teks tagline *"Catat. Rawat. Jalan Terus."* berlatar Midnight Navy + aksen Lime Green.
- **Informasi yang Ditampilkan:** Identitas brand & nomor versi kecil di bagian bawah.
- **Aksi Pengguna:** Tidak ada (transisi otomatis ≤ 800 ms setelah preferensi terbaca).
- **Navigasi:** Otomatis ke `SCR-02` (pengguna baru) atau `SCR-03` Dashboard (sudah onboarding); jika dibuka lewat notifikasi deep link, langsung diteruskan ke tujuan deep link.
- **UI State:** `SplashUiState(isLoading, destination)`.
- **Empty State:** Tidak berlaku.
- **Error State:** Jika pembacaan DataStore gagal, fallback aman ke tema Sistem dan arahkan ke `SCR-03`.

### `SCR-02` — Onboarding Tanpa Login *(MVP — Phase 1)*
- **Tujuan:** Memperkenalkan nilai utama Jejak Roda tanpa pendaftaran akun serta memberi opsi restore bagi pengguna yang berpindah perangkat.
- **Elemen UI:** `HorizontalPager` (3 slide), dot indicator Lime Green, tombol *Lewati*, tombol *Lanjut* / *Mulai Sekarang*, tombol teks *"Pulihkan dari Backup"*, serta dialog kontekstual izin notifikasi Android 13+.
- **Informasi yang Ditampilkan:** Slide 1 (Catat servis & kilometer multi-kendaraan), Slide 2 (Rekomendasi perawatan & pengingat otomatis offline), Slide 3 (Privasi 100% lokal + Backup ZIP aman).
- **Aksi Pengguna:** Geser slide, lewati, mulai tambah kendaraan pertama, atau buka restore backup.
- **Navigasi:** *Mulai Sekarang* → `SCR-05` (Tambah Kendaraan Pertama) atau `SCR-03`; *Pulihkan dari Backup* → `SCR-21`.
- **UI State:** `OnboardingUiState(currentPage, isCompleting)`.
- **Empty State:** Tidak berlaku.
- **Error State:** Jika gagal menyimpan status onboarding ke DataStore, tampilkan Snackbar dengan tombol *Coba Lagi*.

### `SCR-03` — Dashboard / Beranda *(MVP — Phase 2–6)*
- **Tujuan:** Memberikan ringkasan seketika tentang kondisi perawatan seluruh kendaraan atau kendaraan aktif serta akses cepat pencatatan harian.
- **Elemen UI:** TopBar dengan *Vehicle Scope Switcher* (`Semua Kendaraan` / pilih kendaraan), Hero Card Midnight Navy, baris 4 tombol Shortcut Aksi Cepat, 4 kartu hitung status perawatan, daftar Pengingat Terdekat (maks 3–5 item), Kartu Pengeluaran Bulan Ini, dan daftar Aktivitas Servis Terakhir (maks 3 item).
- **Informasi yang Ditampilkan:** Jumlah kendaraan, KM terakhir, servis terakhir, jadwal servis berikutnya, komponen mendekati/jatuh tempo/terlambat, total pengeluaran bulan ini, aktivitas servis terbaru, pengingat terdekat.
- **Aksi Pengguna:** Ganti cakupan kendaraan, ketuk shortcut (*Tambah Kendaraan*, *Catat KM*, *Catat Servis*, *Lihat Pengingat*), ketuk kartu pengingat/servis/pengeluaran.
- **Navigasi:** Ke `SCR-05`, `SCR-08`, `SCR-10`, `SCR-11`, `SCR-13`, `SCR-15`, `SCR-16`.
- **UI State:** `DashboardUiState(isLoading, selectedScope, vehicles, healthCounts, urgentReminders, monthlyExpense, recentServices, error)`.
- **Empty State:** Ilustrasi garasi bersih + ajakan *"Belum ada kendaraan. Tambahkan mobil, motor, atau sepeda pertama Anda"* + tombol *"Tambah Kendaraan"*.
- **Error State:** `JejakRodaErrorState` dengan tombol *Muat Ulang*.

### `SCR-04` — Daftar Kendaraan *(MVP — Phase 2)*
- **Tujuan:** Menampilkan dan mengelola seluruh koleksi kendaraan pengguna (Mobil, Motor, Sepeda).
- **Elemen UI:** Chip filter jenis (`Semua`, `Mobil`, `Motor`, `Sepeda`), toggle tampilkan arsip, daftar `VehicleSummaryCard`, overflow menu per kartu, FAB *"Tambah Kendaraan"*.
- **Informasi yang Ditampilkan:** Foto/ikon kendaraan, nama, merek/model/tahun, plat nomor (bila ada), KM terakhir, badge *"Utama"*, badge status perawatan terparah + jumlah item mendesak.
- **Aksi Pengguna:** Filter jenis, buka detail kendaraan, jadikan utama, edit, arsipkan/aktifkan, hapus kendaraan, tambah kendaraan baru.
- **Navigasi:** Kartu → `SCR-07`; FAB → `SCR-05`; Edit → `SCR-06`.
- **UI State:** `VehicleListUiState(isLoading, filterType, showArchived, vehicles, deleteTargetDialog, error)`.
- **Empty State:** Ilustrasi kendaraan + CTA *"Tambah Kendaraan"* (atau pesan *"Tidak ada kendaraan untuk filter ini"* bila hasil filter kosong).
- **Error State:** Pesan gagal memuat daftar + tombol *Coba Lagi*.

### `SCR-05` — Tambah Kendaraan *(MVP — Phase 2)*
- **Tujuan:** Mendaftarkan kendaraan baru beserta profil, foto, odometer awal, dan template perawatan awal.
- **Elemen UI:** 3 kartu pilihan jenis (Mobil/Motor/Sepeda), pemilih foto (Kamera/Photo Picker), field teks & angka berlabel, DatePicker tanggal beli, switch *"Jadikan Kendaraan Utama"*, switch *"Terapkan Template Perawatan Awal"*, kotak info disclaimer pabrikan, tombol *"Simpan Kendaraan"*.
- **Informasi yang Ditampilkan:** Field adaptif sesuai jenis (untuk Sepeda: nomor mesin disembunyikan, plat opsional diminimalkan) dan ringkasan jumlah komponen template yang akan dibuat.
- **Aksi Pengguna:** Pilih jenis, pilih/hapus foto, isi data, ubah toggle, simpan atau batal.
- **Navigasi:** Kembali ke layar asal atau langsung ke `SCR-07` Detail Kendaraan setelah berhasil simpan.
- **UI State:** `VehicleFormUiState(vehicleType, formFields, fieldErrors, applyTemplate, isSubmitting)`.
- **Empty State:** Tidak berlaku (form baru dengan nilai default bersih).
- **Error State:** Error validasi inline per field (nama/merek/model kosong, tahun tidak valid, KM negatif) + Snackbar jika penyimpanan gagal.

### `SCR-06` — Edit Kendaraan *(MVP — Phase 2)*
- **Tujuan:** Memperbarui informasi profil, foto, catatan, atau status kendaraan utama tanpa mengganggu histori.
- **Elemen UI:** Identik dengan `SCR-05` (tanpa opsi terapkan template ulang); jenis kendaraan bersifat *read-only* bila sudah memiliki riwayat servis/jadwal.
- **Informasi yang Ditampilkan:** Seluruh data kendaraan saat ini yang sudah terisi otomatis.
- **Aksi Pengguna:** Ubah profil, ganti/hapus foto, simpan perubahan, batal (dengan dialog konfirmasi jika ada perubahan belum disimpan).
- **Navigasi:** Kembali ke `SCR-07` atau `SCR-04`.
- **UI State:** `VehicleFormUiState(isLoadingExisting, hasUnsavedChanges, fieldErrors, isSubmitting)`.
- **Empty State:** Tidak berlaku.
- **Error State:** Jika ID kendaraan tidak ditemukan tampilkan `JejakRodaErrorState` + tombol Kembali; error field inline saat validasi gagal.

### `SCR-07` — Detail Kendaraan *(MVP — Phase 2–8)*
- **Tujuan:** Menjadi pusat informasi dan **Digital Service Book** terpadu untuk satu kendaraan.
- **Elemen UI:** Collapsing/Clean Header dengan foto & identitas, kartu Odometer + tombol cepat *"Catat KM"*, bar ringkasan status perawatan, grid menu fitur (Komponen, Odometer, Servis, Pengeluaran, Dokumen, Checklist, dan BBM khusus Mobil/Motor), daftar 3 riwayat servis terakhir, menu opsi (Edit, Jadikan Utama, Arsip, Hapus).
- **Informasi yang Ditampilkan:** Profil lengkap (termasuk no. rangka/mesin bila diisi), KM saat ini & tanggal update terakhir, jumlah komponen bermasalah, dan buku servis kronologis terbaru.
- **Aksi Pengguna:** Catat KM, buka sub-modul kendaraan, edit profil, jadikan utama, arsipkan, atau hapus kendaraan (dialog konfirmasi destruktif).
- **Navigasi:** Ke `SCR-06`, `SCR-08`, `SCR-09`, `SCR-10`, `SCR-11`, `SCR-12`, `SCR-16`, `SCR-17`, `SCR-18`, `SCR-19`.
- **UI State:** `VehicleDetailUiState(isLoading, vehicle, maintenanceSummary, recentServices, documentAlertCount, showDeleteDialog, error)`.
- **Empty State:** Pada bagian Buku Servis jika belum ada servis: *"Belum ada riwayat servis"* + tombol *"Catat Servis Pertama"*.
- **Error State:** Kendaraan tidak ditemukan → layar error dengan tombol kembali ke `SCR-04`.

### `SCR-08` — Pencatatan Odometer *(MVP — Phase 3)*
- **Tujuan:** Memungkinkan pencatatan kilometer secepat mungkin beserta validasi anti-salah-input dan dukungan reset speedometer.
- **Elemen UI:** Dropdown kendaraan, (untuk Sepeda: segmented toggle *Total KM* vs *+ Tambah Jarak*), input angka besar KM, pemilih tanggal & waktu, catatan, picker foto odometer, tombol teks *"Catat Reset / Ganti Odometer"*, tombol *"Simpan Kilometer"*, Bottom Sheet penanganan angka mundur.
- **Informasi yang Ditampilkan:** Nilai odometer terakhir, tanggal catatan terakhir, dan pratinjau selisih (`+xxx km`) secara real-time.
- **Aksi Pengguna:** Pilih kendaraan, masukkan KM (atau jarak tambah untuk Sepeda), tambah foto/catatan, akses mode Reset/Ganti speedometer, simpan.
- **Navigasi:** Kembali ke layar pemanggil (`SCR-03`, `SCR-07`, atau `SCR-09`) dengan hasil terbarui otomatis.
- **UI State:** `OdometerFormUiState(selectedVehicle, inputMode, kmText, previewDelta, dateTime, photoUri, lowerValueSheetVisible, isResetMode, fieldError, isSubmitting)`.
- **Empty State:** Jika belum ada kendaraan terdaftar → pesan arahkan ke `SCR-05` Tambah Kendaraan.
- **Error State:** Error inline (kosong/negatif) atau Bottom Sheet konfirmasi (angka lebih rendah daripada catatan terakhir: Perbaiki / Koreksi Lama / Reset Speedometer).

### `SCR-09` — Histori Odometer *(MVP — Phase 3)*
- **Tujuan:** Menampilkan perjalanan odometer dari waktu ke waktu, statistik jarak tempuh, serta fitur koreksi histori.
- **Elemen UI:** Switcher kendaraan, kartu metrik (KM Saat Ini, Sejak Servis Terakhir, Rata-rata Harian & Bulanan), grafik garis Compose Canvas, daftar kronologis log dengan badge tipe (`Awal`, `Rutin`, `Servis`, `Koreksi`, `Reset`), ikon foto (bila ada), menu Edit/Koreksi & Hapus per baris, FAB *"Catat KM"*.
- **Informasi yang Ditampilkan:** Tanggal, angka panel, selisih (`+delta km`), total kumulatif, catatan/alasan koreksi, dan tren grafik.
- **Aksi Pengguna:** Pindah kendaraan, lihat foto odometer, koreksi entri (dialog konfirmasi + alasan), hapus entri, tambah catatan baru.
- **Navigasi:** FAB → `SCR-08`; dialog/sheet koreksi di dalam layar.
- **UI State:** `OdometerHistoryUiState(isLoading, vehicle, metrics, chartPoints, logs, correctionTarget, error)`.
- **Empty State:** Jika baru ada entri `INITIAL`: tampilkan info *"Catat kilometer secara rutin untuk melihat grafik perjalanan dan rata-rata jarak tempuh"*.
- **Error State:** Pesan gagal memuat histori + tombol *Coba Lagi*.

### `SCR-10` — Tambah / Edit Riwayat Servis *(MVP — Phase 4)*
- **Tujuan:** Mendokumentasikan servis kendaraan lengkap dengan pekerjaan, komponen diganti, biaya, foto nota, dan sinkronisasi jadwal perawatan.
- **Elemen UI:** Dropdown kendaraan, DatePicker tanggal servis, input KM saat servis + checkbox *"Perbarui odometer kendaraan"*, dropdown jenis servis, input bengkel, daftar item pekerjaan & komponen diganti + toggle *"Perbarui jadwal perawatan berikutnya"*, input biaya komponen & jasa + total otomatis, galeri multi-foto nota & kondisi, catatan, tombol *"Simpan Servis"*.
- **Informasi yang Ditampilkan:** Daftar komponen jadwal milik kendaraan terpilih agar mudah dicentang, kalkulasi total biaya real-time, info sinkronisasi otomatis ke Pengeluaran.
- **Aksi Pengguna:** Isi form, tambah/hapus item pekerjaan/komponen, lampirkan/hapus foto, simpan atau batal.
- **Navigasi:** Setelah simpan berhasil → `SCR-11` Detail Servis (atau kembali ke pemanggil).
- **UI State:** `ServiceFormUiState(isEditMode, vehicle, serviceDate, km, updateOdometer, serviceType, workshop, items, partsCost, laborCost, totalCost, receiptPhotos, conditionPhotos, fieldErrors, isSubmitting)`.
- **Empty State:** Pada bagian daftar komponen bila kendaraan belum punya jadwal: *"Belum ada jadwal komponen; tambahkan pekerjaan secara manual"*.
- **Error State:** Error validasi inline (KM negatif, biaya negatif, tanggal/kendaraan kosong) + Snackbar gagal kompresi foto atau gagal transaksi DB.

### `SCR-11` — Detail Riwayat Servis *(MVP — Phase 4)*
- **Tujuan:** Menyajikan rincian satu transaksi servis secara rapi dan permanen beserta bukti foto nota.
- **Elemen UI:** Header jenis servis & tanggal, kartu ringkasan kendaraan/KM/bengkel, daftar komponen & pekerjaan (dengan badge *"Jadwal Diperbarui"*), kartu rincian biaya (Komponen, Jasa, Total), kotak catatan, grid thumbnail foto nota & foto kondisi dengan viewer zoom layar penuh, tombol aksi Edit & Hapus.
- **Informasi yang Ditampilkan:** Seluruh metadata servis, `item_name_snapshot` permanen, rincian biaya, dan lampiran foto.
- **Aksi Pengguna:** Zoom foto nota, edit servis, hapus servis (dialog konfirmasi dengan pilihan hapus/pertahankan histori komponen).
- **Navigasi:** Edit → `SCR-10`; Hapus → kembali ke Tab Riwayat / `SCR-07`.
- **UI State:** `ServiceDetailUiState(isLoading, record, items, photos, zoomedPhoto, showDeleteDialog, error)`.
- **Empty State:** Tidak berlaku (jika tanpa foto/catatan, section opsional disembunyikan rapi).
- **Error State:** Record tidak ditemukan → `JejakRodaErrorState` + tombol Kembali.

### `SCR-12` — Daftar Komponen *(MVP — Phase 5)*
- **Tujuan:** Memantau kondisi, progres, dan jadwal seluruh komponen perawatan pada satu kendaraan.
- **Elemen UI:** Switcher kendaraan, filter chip status (`Semua`, `Terlambat`, `Jatuh Tempo`, `Segera`, `Normal`), banner info disclaimer buku manual pabrikan, daftar `MaintenanceScheduleCard`, tombol cepat *"Ganti"* di tiap kartu, FAB *"Tambah Komponen"*.
- **Informasi yang Ditampilkan:** Nama komponen, aturan interval (`5.000 km / 6 bln` atau `Pemeriksaan Berkala`), `MaintenanceStatusBadge`, `MaintenanceProgressBar`, sisa KM & sisa waktu, indikator pengingat aktif/nonaktif.
- **Aksi Pengguna:** Filter status, buka detail komponen, tandai sudah diganti cepat, tambah jadwal komponen baru, atau terapkan template.
- **Navigasi:** Kartu → `SCR-13`; FAB → `SCR-14`; Aksi catat servis → `SCR-10`.
- **UI State:** `ComponentListUiState(isLoading, vehicle, statusFilter, evaluatedSchedules, error)`.
- **Empty State:** *"Belum ada jadwal perawatan untuk kendaraan ini"* + 2 tombol: *"Terapkan Template Awal"* & *"Tambah Komponen Manual"*.
- **Error State:** Pesan gagal mengevaluasi komponen + tombol *Coba Lagi*.

### `SCR-13` — Detail Komponen *(MVP — Phase 5)*
- **Tujuan:** Memberikan analisis lengkap progres perawatan satu komponen (KM & Waktu) beserta seluruh riwayat penggantiannya dari awal.
- **Elemen UI:** Header nama komponen & kendaraan, `MaintenanceStatusBadge` besar, kartu progres terpisah (Progres KM + target panel KM, Progres Waktu + target tanggal, serta label pemicu mana lebih dahulu & estimasi tanggal prediksi di V1.1), switch pengingat + tombol *Tunda*, dua CTA utama (*"Tandai Sudah Diganti"* & *"Catat Servis"*), daftar kronologis **Histori Penggantian (`maintenance_logs`)**, tombol Edit & Hapus Jadwal.
- **Informasi yang Ditampilkan:** Detail interval, terakhir diganti (tanggal & KM), target berikutnya, sisa KM/hari, status anomali odometer (jika ada), dan seluruh catatan histori penggantian.
- **Aksi Pengguna:** Toggle pengingat, snooze pengingat, tandai diganti (Bottom Sheet cepat), buat servis lengkap, edit jadwal, hapus jadwal (dengan penjelasan bahwa histori tetap disimpan).
- **Navigasi:** Edit → `SCR-14`; Catat Servis → `SCR-10` (pre-filled); Hapus → kembali ke `SCR-12`.
- **UI State:** `ComponentDetailUiState(isLoading, schedule, evaluation, predictedDate, historyLogs, showQuickReplaceSheet, showDeleteDialog, error)`.
- **Empty State:** Pada bagian histori: *"Belum ada catatan penggantian untuk komponen ini"*.
- **Error State:** Jadwal tidak ditemukan (mis. deep link kedaluwarsa) → `JejakRodaErrorState` + tombol ke `SCR-12`.

### `SCR-14` — Jadwal Perawatan (Tambah / Edit) *(MVP — Phase 5)*
- **Tujuan:** Menambah atau menyesuaikan aturan interval dan ambang pengingat untuk satu komponen kendaraan.
- **Elemen UI:** Pemilih komponen dari katalog master atau input nama kustom, selector 4 mode (`KM Saja`, `Waktu Saja`, `KM & Waktu`, `Berdasarkan Kondisi`), input interval KM, input interval Bulan/Hari, input terakhir diganti (KM & tanggal), section lipat *"Ambang Pengingat Lanjutan"* (`%`, sisa KM, sisa hari), switch aktifkan pengingat, catatan spesifikasi, tombol *"Simpan Jadwal"*.
- **Informasi yang Ditampilkan:** Field interval tampil dinamis sesuai `MaintenanceTrackingMode` yang dipilih + catatan acuan buku manual pabrikan.
- **Aksi Pengguna:** Pilih/ketik komponen, atur mode & interval, sesuaikan ambang lanjutan, simpan atau batal.
- **Navigasi:** Kembali ke `SCR-12` atau `SCR-13`.
- **UI State:** `ScheduleFormUiState(isEditMode, mode, componentName, intervalKm, intervalMonths, intervalDays, lastDoneKm, lastDoneDate, customThresholds, reminderEnabled, fieldErrors, isSubmitting)`.
- **Empty State:** Tidak berlaku.
- **Error State:** Error inline jika interval kosong/≤ 0 untuk mode yang mensyaratkannya, atau nama komponen kosong.

### `SCR-15` — Pengingat / Reminder Hub *(MVP — Phase 6)*
- **Tujuan:** Menyajikan seluruh pengingat yang perlu perhatian lintas kendaraan dalam satu tempat yang terprioritas.
- **Elemen UI:** Banner status izin notifikasi Android 13+ (jika ditolak), filter kendaraan, filter kategori (`Semua`, `Perawatan`, `Dokumen/Pajak`, `Rutin`), section terkelompok (**Terlambat**, **Jatuh Tempo**, **Segera Datang**), kartu pengingat dengan tombol cepat (*Tandai Selesai*, *Tunda 3 Hari*, *Buka Detail*).
- **Informasi yang Ditampilkan:** Nama komponen/dokumen, nama kendaraan, status badge, pemicu & sisa KM/hari, status apakah notifikasi sudah dikirim atau sedang ditunda.
- **Aksi Pengguna:** Aktifkan izin notifikasi, filter daftar, tandai selesai/diganti, tunda (snooze), atau buka detail.
- **Navigasi:** Kartu perawatan → `SCR-13`; kartu dokumen → `SCR-17`; pengingat odometer → `SCR-08`.
- **UI State:** `ReminderHubUiState(isLoading, hasNotificationPermission, vehicleFilter, categoryFilter, overdueItems, dueItems, approachingItems, error)`.
- **Empty State:** Ilustrasi checklist hijau *"Semua kendaraan Anda terawat dengan baik! Belum ada pengingat mendesak."*
- **Error State:** Pesan gagal memuat pengingat + tombol *Coba Lagi*.

### `SCR-16` — Pengeluaran *(V1.1 — Phase 7)*
- **Tujuan:** Mencatat, memfilter, dan memantau seluruh biaya kepemilikan kendaraan tanpa pencatatan ganda.
- **Elemen UI:** Switcher kendaraan, pemilih periode (`Bulan Ini`, `Tahun Ini`, `Semua`, `Kustom`), chip filter kategori, kartu total biaya & grafik distribusi kategori (Compose Canvas), daftar transaksi pengeluaran (item otomatis memakai badge *"Dari Servis"* / *"Dari BBM"*), FAB *"Tambah Pengeluaran"*, Bottom Sheet form pengeluaran manual.
- **Informasi yang Ditampilkan:** Total pengeluaran periode terpilih, rincian per kategori (nominal & persentase), serta daftar kronologis transaksi.
- **Aksi Pengguna:** Filter kendaraan/periode/kategori, tambah/edit/hapus pengeluaran manual, ketuk transaksi servis/BBM untuk membuka sumber aslinya.
- **Navigasi:** Item *"Dari Servis"* → `SCR-11`; item *"Dari BBM"* → `SCR-19`; shortcut laporan → `SCR-20`.
- **UI State:** `ExpenseUiState(isLoading, filters, totalAmount, categoryBreakdown, expenses, formSheetState, error)`.
- **Empty State:** *"Belum ada pengeluaran tercatat pada periode ini"* + tombol *"Catat Pengeluaran"*.
- **Error State:** Validasi nominal negatif/kosong pada form; `JejakRodaErrorState` bila gagal memuat data.

### `SCR-17` — Dokumen Kendaraan *(V1.1 — Phase 7)*
- **Tujuan:** Mengelola STNK, pajak tahunan, polis asuransi, dan dokumen lainnya beserta pengingat kedaluwarsa.
- **Elemen UI:** Switcher kendaraan, daftar kartu dokumen (ikon jenis, judul, nomor dokumen, tanggal kedaluwarsa, `DocumentStatusBadge`, sisa hari, thumbnail foto), tombol cepat *"Perpanjang"*, FAB *"Tambah Dokumen"*, Bottom Sheet/Screen Form Dokumen.
- **Informasi yang Ditampilkan:** Status aktif/segera/kedaluwarsa, tanggal terbit & habis berlaku, estimasi biaya, foto dokumen (zoomable).
- **Aksi Pengguna:** Tambah/edit/hapus dokumen, lampirkan foto privat, perpanjang tanggal kedaluwarsa (+ opsi catat biaya otomatis ke Pengeluaran).
- **Navigasi:** Dari `SCR-07` Detail Kendaraan atau `SCR-15` Reminder Hub; form via modal/sub-route.
- **UI State:** `DocumentUiState(isLoading, vehicle, documents, selectedDocument, formState, renewSheetState, error)`.
- **Empty State:** *"Belum ada dokumen tersimpan. Catat STNK, pajak, atau asuransi agar selalu diingatkan sebelum jatuh tempo"* + CTA *"Tambah Dokumen"*.
- **Error State:** Validasi judul & tanggal kedaluwarsa wajib diisi; error gagal muat foto/data.

### `SCR-18` — Checklist Pemeriksaan *(V1.1 — Phase 8)*
- **Tujuan:** Memandu pengguna melakukan inspeksi kondisi rutin kendaraan dan menyimpan riwayat kondisi dari waktu ke waktu.
- **Elemen UI:** Segmented Tab (*Mulai Pemeriksaan* | *Riwayat Kondisi*), switcher kendaraan, daftar item sesuai jenis kendaraan (Mobil/Motor/Sepeda) masing-masing dengan 3 tombol pilihan (`Baik`, `Periksa`, `Perbaiki`), input catatan/foto opsional, kartu ringkasan hasil & tombol *"Simpan Pemeriksaan"*.
- **Informasi yang Ditampilkan:** Daftar poin inspeksi kontekstual jenis kendaraan, ringkasan jumlah item Baik / Perlu Diperiksa / Perlu Diperbaiki pada setiap histori sesi.
- **Aksi Pengguna:** Pilih status per item, tambah item kustom, simpan sesi, lihat detail histori lama, atau ketuk *"Catat Servis"* untuk item berstatus `Perbaiki`.
- **Navigasi:** Dari `SCR-07` Detail Kendaraan; shortcut perbaikan → `SCR-10` Tambah Servis.
- **UI State:** `ChecklistUiState(activeTab, vehicle, draftItems, historySessions, selectedSessionDetail, isSubmitting, error)`.
- **Empty State:** Pada tab Riwayat: *"Belum ada riwayat pemeriksaan kondisi untuk kendaraan ini"*.
- **Error State:** Snackbar jika gagal menyimpan sesi pemeriksaan atau foto lampiran.

### `SCR-19` — Konsumsi BBM *(V1.1 — Phase 8)*
- **Tujuan:** Memantau efisiensi konsumsi bahan bakar (`km/L`) dan biaya per kilometer (`Rp/km`) khusus kendaraan bermotor.
- **Elemen UI:** Switcher kendaraan bermotor (Mobil/Motor saja), kartu KPI (Rata-rata `km/L`, Rata-rata `Rp/km`, Total Liter & Biaya bulan ini), grafik garis tren `km/L`, kartu info singkat metode *Full-to-Full*, daftar histori pengisian (badge *Penuh* / *Parsial* / *Terlewat*), FAB *"Catat Isi BBM"*, Form Input BBM.
- **Informasi yang Ditampilkan:** Tanggal, KM, liter, harga/L, total bayar, jenis BBM, nilai `km/L` & `Rp/km` segmen valid, atau keterangan mengapa segmen parsial/terlewat belum dihitung.
- **Aksi Pengguna:** Catat/edit/hapus pengisian BBM, atur toggle *Isi Penuh*, *Ada Pengisian Terlewat*, *Perbarui Odometer*, dan *Catat ke Pengeluaran*.
- **Navigasi:** Dari `SCR-07` Detail Kendaraan (Mobil/Motor); FAB membuka form/sheet BBM.
- **UI State:** `FuelUiState(isLoading, vehicle, stats, chartPoints, logs, formState, error)`.
- **Empty State:** *"Belum ada catatan BBM. Catat minimal 2 pengisian penuh untuk melihat rata-rata km/L."* (Atau state tidak relevan bila pengguna hanya memiliki Sepeda).
- **Error State:** Validasi volume ≤ 0, harga negatif, atau KM tidak valid; error gagal muat data.

### `SCR-20` — Laporan & Statistik *(V1.1 — Phase 9B)*
- **Tujuan:** Menyajikan analitik biaya & performa perawatan lintas periode dan kendaraan serta ekspor PDF/CSV offline.
- **Elemen UI:** Filter cakupan (`Semua / Bandingkan` atau satu kendaraan) & periode (`Bulanan`, `Tahunan`, `Semua`), 4 kartu KPI, grafik tren biaya bulanan, grafik batang perbandingan biaya antar kendaraan, daftar Top 5 komponen tersering diganti, 2 tombol ekspor (**Ekspor PDF** & **Ekspor CSV**).
- **Informasi yang Ditampilkan:** Total pengeluaran per kendaraan, pengeluaran per bulan/tahun, total jarak tempuh, frekuensi servis, rata-rata biaya servis, komponen tersering diganti.
- **Aksi Pengguna:** Ubah filter periode/kendaraan, ekspor PDF/CSV ke lokasi SAF atau bagikan lewat Share Sheet.
- **Navigasi:** Diakses dari Tab Riwayat atau `SCR-22` Pengaturan; memicu SAF `CreateDocument` / Share Sheet.
- **UI State:** `ReportUiState(isLoading, filter, kpi, monthlyTrend, vehicleComparison, topComponents, exportState, error)`.
- **Empty State:** *"Belum cukup data perawatan/pengeluaran pada periode terpilih untuk menampilkan grafik laporan."*
- **Error State:** Dialog/Snackbar error bila ruang penyimpanan penuh atau gagal menulis PDF/CSV + tombol *Coba Lagi*.

### `SCR-21` — Backup & Restore *(MVP — Phase 9A)*
- **Tujuan:** Memberikan kendali penuh pencadangan dan pemulihan data lokal (termasuk foto) secara aman dan transaksional.
- **Elemen UI:** Kartu status backup terakhir, kartu **Ekspor Lengkap (.ZIP + Foto)**, kartu **Ekspor Data Ringan (.JSON)**, kartu **Impor / Pulihkan Data**, Bottom Sheet/Dialog **Pratinjau Isi Backup**, radio pilihan mode (*Gabungkan Data* vs *Ganti Seluruh Data*), dialog konfirmasi akhir, progress indicator proses.
- **Informasi yang Ditampilkan:** Waktu & jenis backup terakhir, estimasi jumlah data & foto lokal; saat impor: tanggal backup, versi aplikasi, jumlah kendaraan, servis, odometer, jadwal, pengeluaran, dokumen, dan foto di dalam file backup.
- **Aksi Pengguna:** Ekspor ZIP/JSON via SAF, pilih file restore via SAF, tinjau ringkasan isi, pilih mode Merge/Replace, konfirmasi restore.
- **Navigasi:** Diakses dari `SCR-22` Pengaturan atau `SCR-02` Onboarding; pasca restore berhasil dapat kembali langsung ke `SCR-03` Dashboard.
- **UI State:** `BackupUiState(lastBackupInfo, localSummary, activeJobProgress, previewSummary, selectedMode, resultDialog, error)`.
- **Empty State:** Banner informasi lembut *"Anda belum pernah mencadangkan data. Lakukan backup berkala untuk melindungi riwayat kendaraan Anda."*
- **Error State:** Pesan spesifik untuk file rusak/bukan backup Jejak Roda, checksum gagal, versi skema lebih baru, path berbahaya (Zip Slip), atau penyimpanan penuh (data lokal tetap utuh).

### `SCR-22` — Pengaturan *(MVP — Phase 1–6)*
- **Tujuan:** Mengelola preferensi tampilan, notifikasi, satuan, template perawatan, kategori, backup, dan informasi privasi aplikasi.
- **Elemen UI:** Daftar pengaturan bergrup dengan header section: (1) *Tampilan* (Tema Terang/Gelap/Sistem), (2) *Notifikasi & Pengingat* (preferensi kanal, jam pengingat harian, ambang default `%`/`km`/`hari`, panduan izin/baterai), (3) *Preferensi & Master Data* (Satuan jarak `km`/`mi`, Mata uang, Kelola Template Perawatan, Kelola Kategori Pengeluaran), (4) *Data & Laporan* (Backup & Restore, Laporan & Statistik), (5) *Tentang* (Versi aplikasi, Kebijakan Privasi offline, Lisensi).
- **Informasi yang Ditampilkan:** Ringkasan nilai aktif di setiap baris pengaturan (mis. `Gelap`, `08:00`, `km • IDR`, `Backup terakhir: 20 Des 2026`, `Versi 1.0.0`).
- **Aksi Pengguna:** Ubah tema, atur preferensi notifikasi/ambang, ubah satuan/mata uang, kelola template/kategori, buka Backup & Restore atau Laporan, baca Kebijakan Privasi.
- **Navigasi:** Ke `SCR-21`, `SCR-20`, sub-halaman *Kelola Template Perawatan*, *Kelola Kategori*, *Pengaturan Notifikasi*, dan dialog/halaman *Kebijakan Privasi*.
- **UI State:** `SettingsUiState(preferences, notificationSettings, lastBackupTime, appVersion, activeDialog, error)`.
- **Empty State:** Pada sub-halaman Template/Kategori kustom bila belum ada item kustom: info bawaan sistem + tombol *"Tambah Baru"*.
- **Error State:** Snackbar jika gagal menyimpan perubahan preferensi atau validasi angka ambang di luar rentang wajar (mis. `%` harus 50–99%).

---

## 5. Wireframe Tekstual Screen Utama

### 5.1. `SCR-03` — Dashboard (Beranda)
```text
+---------------------------------------------------+
|  JEJAK RODA                    [Semua Kendaraan v]|
+---------------------------------------------------+
| +-----------------------------------------------+ |
| | [Midnight Navy Hero Card]                     | |
| | 2 Kendaraan Aktif          Status: [!] 1 Telat| |
| | Avanza Keluarga • 45.200 km                   | |
| | Servis terakhir: 12 Nov • Ganti Oli           | |
| +-----------------------------------------------+ |
|                                                   |
|  Aksi Cepat                                       |
|  [+ Catat KM]  [+ Servis]  [+ Kendaraan] [Ingat]  |
|                                                   |
|  Ringkasan Perawatan                              |
|  +---------+ +---------+ +---------+ +---------+  |
|  |  1      | |  1      | |  2      | |  14     |  |
|  | Terlamb.| | J.Tempo | | Segera  | | Normal  |  |
|  +---------+ +---------+ +---------+ +---------+  |
|                                                   |
|  Pengingat Terdekat                  Lihat Semua >|
|  +-----------------------------------------------+ |
|  | [!] Oli Mesin — Vario 160       [Terlambat]   | |
|  |     Lewat 250 km • Target 12.500 km           | |
|  |     [==================100%================]  | |
|  +-----------------------------------------------+ |
|  +-----------------------------------------------+ |
|  | [o] Filter Udara — Avanza      [Segera 88%]   | |
|  |     Sisa 600 km atau 28 hari                  | |
|  |     [===============88%=============       ]  | |
|  +-----------------------------------------------+ |
|                                                   |
|  Pengeluaran Bulan Ini                            |
|  +-----------------------------------------------+ |
|  | Desember 2026                 Rp 850.000      | |
|  | 2 aktivitas servis • Ketuk lihat rincian    > | |
|  +-----------------------------------------------+ |
|                                                   |
|  Aktivitas Servis Terakhir           Lihat Semua >|
|  • 12 Nov • Avanza • Ganti Oli & Filter • Rp550rb |
|  • 03 Nov • Vario  • Ganti Kampas Rem   • Rp120rb |
+---------------------------------------------------+
| [Beranda*] [Kendaraan] [Riwayat] [Pengingat] [Set]|
+---------------------------------------------------+
```

### 5.2. `SCR-07` — Detail Kendaraan
```text
+---------------------------------------------------+
| <-  Avanza Keluarga                       [Edit] :|
+---------------------------------------------------+
| +-----------------------------------------------+ |
| |  [Foto Kendaraan]     Toyota Avanza 2022      | |
| |  [★ Utama]            B 1234 XYZ • Mobil      | |
| +-----------------------------------------------+ |
| +-----------------------------------------------+ |
| | Odometer Saat Ini                 [+ Catat KM]| |
| | 45.200 km         Diperbarui: 22 Des 2026     | |
| +-----------------------------------------------+ |
|                                                   |
|  Menu Kendaraan                                   |
|  +--------------+ +--------------+ +------------+ |
|  | Komponen (8) | | Odometer     | | Servis (6) | |
|  +--------------+ +--------------+ +------------+ |
|  +--------------+ +--------------+ +------------+ |
|  | Pengeluaran  | | Dokumen (2)  | | Checklist  | |
|  +--------------+ +--------------+ +------------+ |
|  +--------------+                                 |
|  | Konsumsi BBM |  *(Disembunyikan jika Sepeda)*  |
|  +--------------+                                 |
|                                                   |
|  Buku Servis Digital (Terbaru)       Lihat Semua >|
|  +-----------------------------------------------+ |
|  | 12 Nov 2026 • 44.100 km           Rp 550.000  | |
|  | Servis Berkala • Bengkel Resmi                | |
|  | Komponen: Oli Mesin, Filter Oli               | |
|  +-----------------------------------------------+ |
+---------------------------------------------------+
```

### 5.3. `SCR-08` — Pencatatan Odometer
```text
+---------------------------------------------------+
| <-  Catat Kilometer                               |
+---------------------------------------------------+
|  Kendaraan                                        |
|  [ Avanza Keluarga (45.200 km)                v ] |
|                                                   |
|  *(Jika Sepeda: [ Total KM* | + Tambah Jarak ])*  |
|                                                   |
|  Kilometer Saat Ini                               |
|  +----------------------------------------------+ |
|  |  45.850                                  km  | |
|  +----------------------------------------------+ |
|  Terakhir tercatat: 45.200 km (+650 km)           |
|                                                   |
|  Tanggal & Waktu                                  |
|  [ 24 Des 2026, 11:20                      [cal]] |
|                                                   |
|  Catatan (Opsional)                               |
|  [ Pulang perjalanan luar kota                  ] |
|                                                   |
|  Foto Odometer (Opsional)                         |
|  [ + Ambil Foto / Pilih dari Galeri ]             |
|                                                   |
|  Odometer direset atau speedometer diganti?       |
|  [ Catat Reset / Ganti Odometer > ]               |
|                                                   |
|  +----------------------------------------------+ |
|  |          [ SIMPAN KILOMETER ]                | |
|  +----------------------------------------------+ |
+---------------------------------------------------+
```

### 5.4. `SCR-10` — Tambah Riwayat Servis
```text
+---------------------------------------------------+
| <-  Catat Servis                                  |
+---------------------------------------------------+
|  Kendaraan     [ Avanza Keluarga              v ] |
|  Tanggal       [ 24 Des 2026               [cal]] |
|  Kilometer     [ 45.850                      km ] |
|  [x] Perbarui odometer kendaraan (45.200->45.850) |
|                                                   |
|  Jenis Servis  [ Servis Berkala               v ] |
|  Nama Bengkel  [ Bengkel Auto Sejahtera         ] |
|                                                   |
|  Komponen Diganti & Pekerjaan        [+ Tambah]   |
|  +----------------------------------------------+ |
|  | [x] Oli Mesin (0W-20)            Rp 350.000  | |
|  |     [✓] Perbarui jadwal berikutnya           | |
|  | [x] Filter Oli                   Rp  65.000  | |
|  |     [✓] Perbarui jadwal berikutnya           | |
|  +----------------------------------------------+ |
|                                                   |
|  Rincian Biaya                                    |
|  Biaya Komponen   [ Rp 415.000                  ] |
|  Biaya Jasa       [ Rp 150.000                  ] |
|  Total Biaya      Rp 565.000  *(sinkron Pengel.)* |
|                                                   |
|  Foto Nota & Kondisi                              |
|  [+ Nota] [thumb1]  [+ Kondisi]                   |
|                                                   |
|  Catatan                                          |
|  [ Cek kaki-kaki normal                         ] |
|                                                   |
|  +----------------------------------------------+ |
|  |            [ SIMPAN SERVIS ]                 | |
|  +----------------------------------------------+ |
+---------------------------------------------------+
```

### 5.5. `SCR-13` — Detail Komponen
```text
+---------------------------------------------------+
| <-  Oli Mesin                             [Edit]  |
+---------------------------------------------------+
|  Avanza Keluarga • Interval: 5.000 km / 6 bulan   |
|  +----------------------------------------------+ |
|  | Status: [!] JATUH TEMPO (Pemicu: Kilometer)  | |
|  |                                              | |
|  | Progres Kilometer                   100%     | |
|  | [==========================================] | |
|  | Target: 45.000 km • Saat ini: 45.000 km      | |
|  |                                              | |
|  | Progres Waktu                        78%     | |
|  | [===============================           ] | |
|  | Target: 12 Feb 2027 • Sisa 50 hari           | |
|  +----------------------------------------------+ |
|  [ Pengingat Aktif (✓) ]     [ Tunda 3 Hari ]     |
|                                                   |
|  [  Tandai Sudah Diganti  ]   [  Catat Servis  ]  |
|                                                   |
|  Histori Penggantian (3)                          |
|  +----------------------------------------------+ |
|  | 12 Agu 2026 • 40.000 km         Rp 350.000   | |
|  | Diganti via Servis Berkala • 0W-20           | |
|  +----------------------------------------------+ |
|  +----------------------------------------------+ |
|  | 10 Feb 2026 • 35.100 km         Rp 340.000   | |
|  | Diganti via Ganti Oli                        | |
|  +----------------------------------------------+ |
+---------------------------------------------------+
```

### 5.6. `SCR-21` — Backup & Restore
```text
+---------------------------------------------------+
| <-  Backup & Restore                              |
+---------------------------------------------------+
|  +----------------------------------------------+ |
|  | [i] Data tersimpan 100% lokal di perangkat.  | |
|  | Backup terakhir: 20 Des 2026, 20:15 (ZIP)    | |
|  +----------------------------------------------+ |
|                                                   |
|  Cadangkan Data (Ekspor)                          |
|  +----------------------------------------------+ |
|  | Backup Lengkap (.ZIP) — Direkomendasikan     | |
|  | Seluruh data + 18 foto kendaraan & nota      | |
|  |                    [ Ekspor Backup ZIP ]     | |
|  +----------------------------------------------+ |
|  +----------------------------------------------+ |
|  | Backup Data Ringan (.JSON)                   | |
|  | Hanya teks/riwayat tanpa foto                | |
|  |                    [ Ekspor Data JSON ]      | |
|  +----------------------------------------------+ |
|                                                   |
|  Pulihkan Data (Impor)                            |
|  +----------------------------------------------+ |
|  | Pindahkan data dari perangkat lama atau      | |
|  | pulihkan dari file .zip / .json              | |
|  |               [ Pilih File Backup... ]       | |
|  +----------------------------------------------+ |
+---------------------------------------------------+
```
