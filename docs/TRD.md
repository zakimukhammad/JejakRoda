# Technical Requirements Document (TRD) — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Status:** Menunggu Persetujuan Pengguna (Fase 0 — Product Discovery & Technical Design)  
**Nama Aplikasi:** Jejak Roda  
**Tagline:** Catat. Rawat. Jalan Terus.  
**Platform:** Android Native (`com.ezlab.jejakroda`)  

---

## 1. Ringkasan Eksekutif & Visi Produk

### 1.1. Deskripsi Produk
**Jejak Roda** adalah aplikasi mobile Android Native berkonsep *Personal Vehicle Journal* dan *Vehicle Maintenance Management* yang berfungsi sebagai buku servis digital pribadi. Aplikasi membantu pengguna mencatat, memantau, dan mengelola seluruh riwayat perawatan, jarak tempuh (odometer), kondisi komponen, pengeluaran, dokumen, hingga konsumsi bahan bakar untuk berbagai jenis kendaraan pribadi (**Mobil**, **Sepeda Motor**, dan **Sepeda**).

Aplikasi dirancang dengan prinsip **offline-first**, **tanpa login**, **tanpa registrasi**, dan **tanpa ketergantungan backend eksternal**, sehingga seluruh fitur utama tetap berjalan cepat, aman, privat, dan andal tanpa koneksi internet.

### 1.2. Visi Produk
Menjadikan Jejak Roda sebagai asisten digital perawatan kendaraan pribadi yang membantu pemilik kendaraan merawat kendaraannya secara teratur, mendokumentasikan riwayat servis secara rapi, mencegah keterlambatan penggantian komponen kritis, serta mengontrol biaya kepemilikan kendaraan.

### 1.3. Prinsip & Batasan Produk (Wajib)
| ID | Prinsip Produk | Kategori |
|---|---|---|
| PR-01 | Tanpa login dan tanpa registrasi akun. | Wajib |
| PR-02 | Tanpa server/backend eksternal pada versi awal (V1.x). | Wajib |
| PR-03 | Seluruh data tersimpan lokal di perangkat (Room + Internal Storage + DataStore). | Wajib |
| PR-04 | Pendekatan *offline-first* — 100% fitur utama berjalan tanpa internet. | Wajib |
| PR-05 | Mendukung multi-kendaraan dengan isolasi data ketat per kendaraan. | Wajib |
| PR-06 | Mendukung Mobil, Sepeda Motor, dan Sepeda dengan konfigurasi sesuai karakteristik jenisnya. | Wajib |
| PR-07 | Pencatatan odometer/kilometer tervalidasi beserta penanganan koreksi & reset odometer. | Wajib |
| PR-08 | Riwayat servis terstruktur dan terintegrasi dengan jadwal perawatan serta pengeluaran. | Wajib |
| PR-09 | Rekomendasi perawatan otomatis berbasis kilometer, waktu, kombinasi ("mana lebih dahulu"), dan pemeriksaan kondisi. | Wajib |
| PR-10 | Notifikasi lokal Android yang tetap terjadwal pasca-restart perangkat dan bebas duplikasi. | Wajib |
| PR-11 | Backup & Restore lokal lengkap (JSON + ZIP lampiran) yang aman dan transaksional. | Wajib |
| PR-12 | Antarmuka modern, minimalis, premium, intuitif (Jetpack Compose + Material 3). | Wajib |
| PR-13 | Tidak ada kehilangan data saat aplikasi ditutup, di-kill sistem, atau perangkat direstart. | Wajib |

---

## 2. Target Pengguna & Persona

### 2.1. Segmen Target Pengguna
1. Pemilik mobil pribadi yang ingin disiplin servis berkala dan menyimpan bukti nota servis.
2. Pemilik sepeda motor harian (komuter/ojek/touring) yang jarak tempuhnya cepat bertambah.
3. Pemilik sepeda (roadbike, MTB, gravel, sepeda lipat) yang ingin mencatat jarak tempuh dan perawatan rantai/rem/suspensi tanpa fitur mesin bermotor.
4. Pengguna dengan lebih dari satu kendaraan (misalnya 1 mobil + 1 motor + 1 sepeda dalam satu rumah tangga).
5. Pengguna yang ingin mengetahui kapan komponen kendaraan harus diganti tanpa perlu mengingat manual.
6. Pengguna yang ingin mengontrol dan mengevaluasi biaya kepemilikan kendaraan.

### 2.2. User Persona

#### Persona 1 — Budi (34 tahun, Pekerja Kantoran & Kepala Keluarga)
- **Kendaraan:** 1 Mobil keluarga (MPV) + 1 Sepeda motor matic.
- **Kebutuhan:** Sering lupa kapan terakhir ganti oli motor dan servis berkala mobil, sering kehilangan nota bengkel kertas, ingin tahu total pengeluaran perawatan bulanan serta diingatkan sebelum pajak STNK habis.
- **Frustrasi:** Aplikasi sejenis mewajibkan login/langganan berbayar dan terlalu rumit saat sekadar mencatat odometer.

#### Persona 2 — Rina (26 tahun, Komuter Motor & Pesepeda Akhir Pekan)
- **Kendaraan:** 1 Sepeda motor harian + 1 Sepeda lipat.
- **Kebutuhan:** Mencatat kilometer mingguan dengan cepat dari beranda, memantau kampas rem & rantai motor, serta mencatat jarak tempuh dan pelumasan rantai sepeda tanpa dipaksa mengisi nomor mesin atau BBM.
- **Frustrasi:** Aplikasi otomotif biasanya hanya untuk mobil/motor dan tidak mendukung sepeda secara relevan.

#### Persona 3 — Hendra (42 tahun, Penggemar Otomotif / Pemilik Multi-Kendaraan)
- **Kendaraan:** 2 Mobil + 1 Motor hobi.
- **Kebutuhan:** Kendaraan hobi jarang dipakai sehingga penggantian oli dan cairan rem sering lebih dulu jatuh tempo berdasarkan **waktu (bulan)** daripada **kilometer**. Membutuhkan buku servis rapi yang suatu saat bisa ditunjukkan saat menjual kendaraan dan wajib bisa dipindahkan ke HP baru via Backup/Restore.

---

## 3. Analisis Kebutuhan: Wajib vs Rekomendasi & Daftar Asumsi

### 3.1. Perbedaan Kebutuhan Wajib dan Rekomendasi
| Aspek | Kebutuhan Wajib (Non-Negotiable) | Rekomendasi Teknis & Produk |
|---|---|---|
| **Teknologi Inti** | Android Native, Kotlin, Jetpack Compose, Clean Architecture, MVVM, Room, Koin, Navigation Compose, Coroutines, Flow, WorkManager, Android Notification Manager, DataStore, Coil, Gradle Kotlin DSL, JUnit/MockK/Compose UI Test. | KSP untuk Room, Kotlinx Serialization untuk JSON backup & type-safe route, Compose Canvas kustom untuk grafik ringan, `PdfDocument` native untuk ekspor PDF. |
| **Struktur Proyek** | Clean Architecture (`Presentation`, `Domain`, `Data`) tanpa ketergantungan Android/Room di Domain Layer. | Single Gradle module (`:app`) dengan *package-by-feature* ketat pada MVP/V1.1 agar tidak overengineering (detail di [ARCHITECTURE.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/ARCHITECTURE.md)). |
| **Integrasi Biaya** | Biaya servis terintegrasi dengan pengeluaran tanpa pencatatan ganda. | Otomatis membuat/menyinkronkan satu baris `expenses` tertaut (`service_record_id`) dalam satu transaksi database. |
| **Backup & Restore** | Format JSON & ZIP, validasi sebelum impor, mode Ganti/Gabung, UUID, transaksional. | Menggunakan UUID v4 sebagai Primary Key langsung di seluruh tabel data pengguna untuk mencegah konflik relasi saat mode Gabung (*Merge*). |
| **Penjadwalan Notifikasi** | Notifikasi lokal tetap berjalan setelah restart, anti-duplikasi, deep link, mendukung izin Android modern. | WorkManager berkala + evaluasi instan pasca-aksi pengguna + tabel `notification_dispatch_logs`. Tidak menggunakan `SCHEDULE_EXACT_ALARM` demi kompatibilitas baterai & kebijakan Play Store. |

### 3.2. Daftar Asumsi Penting (`[ASUMSI]`)
Seluruh asumsi berikut ditandai secara eksplisit untuk dikonfirmasi pengguna sebelum memasuki Fase 1 (coding):

1. **`[ASUMSI-01]` Bahasa Aplikasi Default:** Antarmuka pengguna (UI) aplikasi menggunakan **Bahasa Indonesia** sebagai bahasa utama pada rilis MVP (seluruh string dikelola melalui `strings.xml` agar siap multi-bahasa di masa depan).
2. **`[ASUMSI-02]` Satuan & Mata Uang Default:** Satuan jarak default adalah **Kilometer (`km`)**, satuan volume BBM adalah **Liter (`L`)**, dan mata uang default adalah **Rupiah Indonesia (`IDR` / `Rp`)**. Pengaturan satuan jarak (`km`/`mi`) dan mata uang tetap disediakan di halaman Pengaturan.
3. **`[ASUMSI-03]` Minimum & Target SDK:** Proyek template saat ini menggunakan `minSdk = 24`, `compileSdk = 35`, `targetSdk = 35`. Diasumsikan **`minSdk = 24` dipertahankan** dengan mengaktifkan *Core Library Desugaring* (`desugar_jdk_libs`) agar `java.time` berjalan mulus di Android 7.0+, sementara `compileSdk` dan `targetSdk` menggunakan **API 35** (dengan verifikasi versi library AndroidX di Phase 1).
4. **`[ASUMSI-04]` Ambang Default Status Perawatan:** Jika pengguna belum mengubah konfigurasi, status **Segera (`APPROACHING`)** aktif saat progres mencapai **85%** dari interval ATAU sisa jarak **≤ 500 km** (mobil/motor) / **≤ 50 km** (sepeda) ATAU sisa waktu **≤ 14 hari**. Status **Jatuh Tempo (`DUE`)** berlaku pada titik target dengan toleransi jarak **0–100 km** (mobil/motor) / **0–10 km** (sepeda) dan tepat hari-H tanggal target (`0 hari`). Melewati batas tersebut berstatus **Terlambat (`OVERDUE`)**. Semua nilai dapat dikonfigurasi.
5. **`[ASUMSI-05]` Kompresi & Batas Lampiran Foto:** Foto yang dipilih/diambil pengguna dikompresi otomatis ke format JPEG/WebP dengan resolusi maksimal sisi terpanjang **1600 px** dan kualitas **80%** (~150–400 KB/foto) di penyimpanan internal privat aplikasi agar tidak membebani memori maupun ukuran file ZIP backup.
6. **`[ASUMSI-06]` Cakupan Rilis MVP vs V1.1 vs V2:** Rilis **MVP (V1.0)** memfokuskan fitur inti perawatan (Kendaraan, Dashboard, Odometer, Riwayat Servis, Maintenance Recommendation Engine, Notifikasi Lokal, Pengaturan Inti, serta Backup & Restore wajib karena tanpa cloud). Modul Pengeluaran penuh, Dokumen Kendaraan, Checklist, Konsumsi BBM, dan Laporan/PDF/CSV masuk ke **V1.1** (Fase 7–9B), sementara Estimasi Biaya Mendatang, Digital Service Book Resale PDF, QR Code Kendaraan, dan Checklist Perjalanan Jauh masuk ke **V2.0**.
7. **`[ASUMSI-07]` Sumber Data Jarak Tempuh Sepeda:** Untuk kendaraan jenis **Sepeda**, pengguna mencatat jarak tempuh dalam **km** (boleh menggunakan 1 angka desimal, mis. `15,5 km`, atau memasukkan jarak tambahan perjalanan yang otomatis dijumlahkan ke total odometer sepeda).

---

## 4. Ketentuan Teknologi Wajib

Sesuai spesifikasi proyek, stack berikut bersifat **wajib (non-negotiable)**:

| Komponen | Teknologi Wajib | Keterangan & Rencana Implementasi |
|---|---|---|
| Platform | Android Native | `namespace = com.ezlab.jejakroda`, `minSdk = 24`, `targetSdk = 35` |
| Bahasa | Kotlin | Kotlin 2.0.21+, `jvmTarget = 11` |
| UI Framework | Jetpack Compose | Material 3, 100% Compose UI (tanpa XML layout utama) |
| Arsitektur | Clean Architecture | Pemisahan tegas `Presentation`, `Domain`, `Data` |
| Presentation Pattern | MVVM | `ViewModel` + Immutable `UiState` (`StateFlow`) + `UiEvent` (`SharedFlow`/`Channel`) |
| Database | Room Database | KSP compiler, Flow queries, `@Transaction`, FK, Index, Migration tanpa destructive migration |
| Dependency Injection | Koin | `koin-android`, `koin-androidx-compose`, `koin-androidx-workmanager` |
| Navigation | Navigation Compose | Type-safe routes + Deep link notifikasi |
| Asynchronous | Kotlin Coroutines | `Dispatchers.IO`, `Dispatchers.Default`, `Main` terinjeksi |
| Reactive Stream | Kotlin Flow | `Flow`, `StateFlow`, `SharedFlow` |
| Background Task | WorkManager | Evaluasi jadwal berkala & pengingat dokumen/odometer |
| Local Notification | Android Notification Manager | 4 Notification Channels, pending intent deep link |
| Preferences | DataStore | Jetpack Preferences DataStore untuk preferensi global aplikasi |
| Image Loading | Coil | Memuat foto dari internal storage dengan caching efisien |
| Build System | Gradle Kotlin DSL | Version Catalog terpusat di `gradle/libs.versions.toml` |
| Testing | JUnit, MockK, Compose UI Testing | Ditambah Coroutines Test, Turbine, Room Testing, WorkManager Testing |

**Teknologi yang Dilarang:** Flutter, React Native, Kotlin Multiplatform, XML Layout sebagai pendekatan utama UI, Firebase sebagai dependensi fitur inti, backend eksternal untuk fitur utama, SQLite manual pengganti Room, Realm/database alternatif, dan business logic di Activity/ViewModel.

---

## 5. Spesifikasi Kebutuhan Fungsional (Functional Requirements)

Setiap modul dilengkapi daftar kebutuhan terstruktur, *User Stories*, dan *Acceptance Criteria* yang dapat diuji.

---

### 5.1. Manajemen Kendaraan (`FR-VEH`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-VEH-01:** Pengguna dapat menambah banyak kendaraan dengan jenis: **Mobil (`CAR`)**, **Sepeda Motor (`MOTORCYCLE`)**, atau **Sepeda (`BICYCLE`)**.
- **FR-VEH-02:** Data kendaraan mencakup: `id` (UUID), nama kendaraan (wajib), jenis kendaraan (wajib), merek (wajib), model/tipe (wajib), tahun produksi (wajib), nomor polisi (opsional — disembunyikan default untuk Sepeda), nomor rangka (opsional), nomor mesin (opsional — disembunyikan untuk Sepeda), foto kendaraan (opsional), tanggal pembelian (opsional), kilometer awal (wajib, `>= 0`), kilometer saat ini, catatan tambahan (opsional), status kendaraan utama/favorit (`isPrimary`), status arsip (`isArchived`), tanggal dibuat, tanggal diperbarui.
- **FR-VEH-03:** Saat kendaraan baru dibuat, sistem menawarkan penerapan **Template Perawatan Awal** sesuai jenis kendaraan (Mobil/Motor/Sepeda) dengan keterangan bahwa jadwal dapat diubah dan mengacu pada buku manual pabrikan.
- **FR-VEH-04:** Pengguna dapat melihat daftar kendaraan lengkap dengan foto, jenis, kilometer saat ini, badge kendaraan utama, dan ringkasan status perawatan terparah (Normal / Segera / Jatuh Tempo / Terlambat).
- **FR-VEH-05:** Pengguna dapat mengedit detail kendaraan, mengganti/menghapus foto kendaraan, menandai kendaraan sebagai kendaraan utama/favorit, dan berpindah kendaraan aktif dengan cepat.
- **FR-VEH-06:** Pengguna dapat mengarsipkan atau menghapus permanen kendaraan (dengan konfirmasi eksplisit yang menjelaskan bahwa seluruh data terkait kendaraan tersebut akan terhapus).
- **FR-VEH-07:** Seluruh data (odometer, servis, jadwal, komponen, dokumen, checklist, BBM, pengeluaran) **wajib terisolasi penuh** per kendaraan berdasarkan `vehicle_id`.
- **FR-VEH-08:** Untuk jenis kendaraan **Sepeda**, sistem menyembunyikan field khusus bermotor (nomor mesin, nomor polisi opsional minimal, konsumsi BBM) dan menyediakan opsi pencatatan jarak tempuh berbasis total kilometer maupun penambahan jarak per sesi bersepeda.

#### User Stories
- *Sebagai pemilik beberapa kendaraan, saya ingin menambahkan mobil, motor, dan sepeda dalam satu aplikasi agar seluruh riwayat perawatan tersimpan terpisah dan rapi.*
- *Sebagai pesepeda, saya ingin mencatat sepeda saya tanpa dipaksa mengisi nomor mesin atau nomor polisi.*
- *Sebagai pengguna, saya ingin menandai satu kendaraan sebagai kendaraan utama agar ringkasannya langsung mudah diakses di Dashboard.*

#### Acceptance Criteria
- [ ] Menambah kendaraan dengan field wajib terisi menyimpan data ke tabel `vehicles`, membuat entri awal pada `odometer_logs` (dengan nilai `initial_odometer_km`), dan (jika pengguna menyetujui) menghasilkan jadwal perawatan awal dari template jenis kendaraan tersebut dalam satu transaksi database.
- [ ] Menambah kendaraan dengan nama kosong, merek kosong, tahun tidak valid (`< 1900` atau `> tahunSaatIni + 1`), atau kilometer awal negatif (`< 0`) menampilkan pesan error spesifik per field dan mencegah penyimpanan.
- [ ] Hanya satu kendaraan yang dapat berstatus `isPrimary = true` pada satu waktu; menandai kendaraan lain sebagai utama otomatis menonaktifkan status utama kendaraan sebelumnya.
- [ ] Menghapus kendaraan memerlukan dialog konfirmasi dan menghapus seluruh record turunan kendaraan tersebut beserta file foto di internal storage tanpa memengaruhi data kendaraan lain.
- [ ] Memilih kendaraan A di seluruh modul tidak pernah menampilkan data milik kendaraan B.

---

### 5.2. Dashboard (`FR-DSH`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-DSH-01:** Menampilkan switcher cakupan tampilan: **"Semua Kendaraan"** atau **kendaraan tertentu** yang sedang dipilih.
- **FR-DSH-02:** Menampilkan kartu ringkasan kendaraan (jumlah kendaraan aktif, foto/ikon, kilometer terakhir, status perawatan terparah).
- **FR-DSH-03:** Menampilkan ringkasan kesehatan perawatan: jumlah komponen **Terlambat**, **Jatuh Tempo**, **Segera Servis**, dan **Normal**.
- **FR-DSH-04:** Menampilkan daftar **Pengingat Terdekat** (maksimal 3–5 item prioritas tertinggi berdasarkan tingkat keparahan dan sisa waktu/KM).
- **FR-DSH-05:** Menampilkan informasi **Servis Terakhir**, **Jadwal Servis Berikutnya**, dan **Aktivitas Servis Terbaru** (3 aktivitas terakhir).
- **FR-DSH-06:** Menampilkan **Total Pengeluaran Bulan Ini** (pada MVP dihitung dari total biaya servis bulan berjalan; pada V1.1 diperluas mencakup seluruh kategori pengeluaran).
- **FR-DSH-07:** Menyediakan tombol shortcut cepat: **Catat Kilometer**, **Catat Servis**, **Tambah Kendaraan**, dan **Lihat Pengingat**.
- **FR-DSH-08:** Jika belum ada kendaraan terdaftar, menampilkan *Empty State* yang ramah dengan CTA utama **"Tambah Kendaraan Pertama"**.

#### User Stories
- *Sebagai pengguna, saya ingin langsung melihat kondisi seluruh kendaraan dan komponen yang mendesak begitu membuka aplikasi.*
- *Sebagai pengguna, saya ingin mencatat kilometer atau servis dalam maksimal 2 ketukan dari halaman Beranda.*

#### Acceptance Criteria
- [ ] Dashboard diperbarui secara reaktif (`Flow`) tanpa perlu manual refresh setiap kali odometer, servis, atau jadwal berubah.
- [ ] Pergantian filter dari "Semua Kendaraan" ke "Kendaraan X" langsung memfilter statistik pengeluaran, pengingat terdekat, dan aktivitas servis terbaru hanya untuk Kendaraan X.
- [ ] Item perawatan dengan status `OVERDUE` selalu tampil di posisi paling atas dengan badge merah, diikuti `DUE` (oranye), lalu `APPROACHING` (kuning/amber).
- [ ] Menekan shortcut "Catat Kilometer" membuka form pencatatan kilometer dengan kendaraan aktif sudah terpilih secara otomatis.

---

### 5.3. Pencatatan Odometer (`FR-ODO`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-ODO-01:** Pengguna dapat mencatat kilometer baru untuk kendaraan tertentu berisi: kendaraan, nilai kilometer, tanggal & waktu, catatan opsional, dan foto odometer opsional.
- **FR-ODO-02:** Untuk jenis **Sepeda**, pengguna dapat memilih mode input **"Total Kilometer Saat Ini"** atau **"Tambah Jarak Tempuh (+ km)"** yang otomatis dijumlahkan ke kilometer terakhir.
- **FR-ODO-03:** Sistem memvalidasi bahwa kilometer tidak boleh negatif (`>= 0`) dan nilai baru tidak boleh lebih rendah daripada pencatatan reguler sebelumnya pada kronologi yang sama.
- **FR-ODO-04:** Jika pengguna melakukan kesalahan input sebelumnya, sistem menyediakan aksi **Edit / Koreksi Odometer** dengan dialog konfirmasi dan kolom alasan koreksi, tanpa merusak konsistensi histori.
- **FR-ODO-05:** Sistem menyediakan mekanisme khusus **"Reset / Ganti Odometer"** (misalnya speedometer kembali ke 0 atau panel speedometer diganti baru) yang menjaga kesinambungan jarak tempuh kumulatif kendaraan (`cumulative_distance_km`) agar jadwal perawatan tidak rusak.
- **FR-ODO-06:** Setiap pencatatan/koreksi odometer otomatis memperbarui `current_odometer_km` dan `current_cumulative_km` kendaraan serta **memicu evaluasi ulang seluruh jadwal perawatan** kendaraan tersebut dan penjadwalan/pemicuan notifikasi lokal.
- **FR-ODO-07:** Menampilkan halaman Histori Odometer berisi daftar kronologis pencatatan, jarak tempuh sejak servis terakhir, rata-rata jarak tempuh harian & bulanan, serta grafik perkembangan kilometer.

#### User Stories
- *Sebagai pemilik motor, saya ingin mencatat angka odometer dengan cepat dan langsung tahu jika ada komponen yang mendekati jadwal ganti.*
- *Sebagai pengguna yang salah ketik angka 150.000 padahal seharusnya 15.000, saya ingin bisa mengoreksi input dengan aman.*
- *Sebagai pemilik motor lama yang ganti speedometer baru dari 0 km, saya ingin jadwal ganti oli tetap menghitung jarak tempuh secara akurat.*

#### Acceptance Criteria
- [ ] Input odometer negatif ditolak dengan pesan error jelas.
- [ ] Input odometer reguler lebih kecil dari catatan kronologis sebelumnya ditolak dan menawarkan dua opsi terarah: "Perbaiki Angka" atau "Koreksi Histori / Reset Odometer".
- [ ] Setelah menyimpan odometer yang melampaui target jadwal perawatan, status komponen di Dashboard dan Pengingat berubah secara otomatis dalam < 500 ms dan notifikasi lokal dipicu (jika belum dikirim).
- [ ] Mengoreksi entri odometer lama menghitung ulang `cumulative_distance_km` dan mengevaluasi ulang seluruh status jadwal perawatan kendaraan terkait.
- [ ] Event Reset Odometer (mis. dari 99.999 km ke 0 km lalu bertambah menjadi 500 km) tetap terbaca sebagai jarak tempuh +500 km pada Maintenance Calculation Engine.

---

### 5.4. Riwayat Servis (`FR-SRV`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-SRV-01:** Pengguna dapat menambah, melihat detail, mengedit, dan menghapus riwayat servis.
- **FR-SRV-02:** Data servis mencakup: kendaraan, tanggal servis, kilometer saat servis, jenis servis (Servis Berkala, Ganti Oli, Ganti Filter, Ganti Ban, Perbaikan Rem, Perbaikan Mesin, Perawatan Transmisi, Perawatan Kelistrikan, Perawatan Suspensi, Perawatan Rantai, Perawatan Lainnya), nama bengkel (opsional), daftar pekerjaan servis, daftar komponen yang diganti, rincian biaya komponen, biaya jasa, total biaya (otomatis terjumlah namun dapat disesuaikan), catatan tambahan, foto nota (multi-foto), foto kondisi kendaraan (multi-foto), dan lampiran lainnya.
- **FR-SRV-03:** Pengguna dapat mencari riwayat servis (berdasarkan nama bengkel, jenis servis, catatan, atau nama komponen) dan memfilter berdasarkan kendaraan, jenis servis, serta rentang periode.
- **FR-SRV-04:** Menampilkan total biaya servis berdasarkan filter aktif dan histori penggantian per komponen.
- **FR-SRV-05 (Integrasi Jadwal Perawatan):** Saat pengguna memilih komponen yang diganti dalam form servis, sistem menawarkan pembaruan jadwal perawatan terkait (centang aktif default). Jika disetujui, dalam satu transaksi database sistem:
  1. Menyimpan riwayat servis dan detail itemnya (`service_records`, `service_record_items`).
  2. Menambahkan entri permanen pada histori penggantian komponen (`maintenance_logs`) **tanpa menghapus histori sebelumnya**.
  3. Memperbarui `last_done_odometer_km`, `last_done_cumulative_km`, dan `last_done_date` pada `maintenance_schedules` jika servis tersebut lebih baru daripada catatan terakhir jadwal.
  4. Menghitung ulang target KM & target tanggal berikutnya serta mengatur ulang progres perawatan.
  5. Menjadwalkan ulang notifikasi dan membersihkan status notifikasi siklus lama.
- **FR-SRV-06 (Integrasi Odometer):** Jika kilometer saat servis lebih besar daripada `current_odometer_km` kendaraan dan tanggal servis adalah yang terbaru, sistem menawarkan pembaruan odometer kendaraan sekaligus membuat entri `odometer_logs` bertipe `SERVICE_SYNC`.
- **FR-SRV-07 (Integrasi Pengeluaran):** Jika total biaya servis `> 0`, sistem otomatis membuat/memperbarui satu record `expenses` yang tertaut (`service_record_id`) agar tidak ada pencatatan ganda.

#### User Stories
- *Sebagai pemilik mobil, saya ingin mencatat servis berkala beserta foto nota agar suatu saat bisa mengecek riwayat perbaikan dan biayanya.*
- *Sebagai pengguna, ketika saya mencatat ganti oli di 25.000 km, saya ingin jadwal ganti oli berikutnya otomatis dihitung menjadi 30.000 km atau 6 bulan ke depan tanpa menghapus riwayat ganti oli lama.*

#### Acceptance Criteria
- [ ] Menyimpan servis dengan komponen "Oli Mesin" pada 25.000 km (interval 5.000 km / 6 bulan) menghasilkan record di `service_records`, `service_record_items`, `maintenance_logs`, memperbarui `maintenance_schedules` dengan target berikutnya 30.000 km dan tanggal +6 bulan, serta menyimpan 1 record di `expenses` dalam satu transaksi atomik.
- [ ] Riwayat penggantian oli sebelumnya tetap tersimpan utuh di `maintenance_logs` dan dapat dilihat di halaman Detail Komponen.
- [ ] Mencatat servis mundur (*backdated service*, mis. servis 3 bulan lalu yang lupa dicatat) tersimpan di histori namun **tidak menimpa** `last_done_date`/`last_done_km` jadwal jika sudah ada penggantian yang lebih baru.
- [ ] Mengedit biaya servis otomatis memperbarui jumlah biaya pada record `expenses` tertaut.
- [ ] Filter kombinasi (Kendaraan + Jenis Servis + Periode) dan pencarian teks menampilkan hasil akurat beserta total biayanya.

---

### 5.5. Maintenance Recommendation Engine (`FR-MNT`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-MNT-01:** Mendukung 4 mode pemantauan komponen:
  1. Berbasis interval kilometer saja (`KM_ONLY`).
  2. Berbasis interval waktu saja (`TIME_ONLY`).
  3. Kombinasi interval kilometer dan waktu (`KM_AND_TIME`) dengan prinsip **"Mana yang tercapai lebih dahulu"**.
  4. Berbasis kondisi / pemeriksaan berkala (`CONDITION_BASED`) untuk komponen seperti ban, kampas rem, atau rantai.
- **FR-MNT-02:** Menyediakan **Template Perawatan Awal** terpisah untuk **Mobil**, **Sepeda Motor**, dan **Sepeda** yang dapat diedit sepenuhnya oleh pengguna.
- **FR-MNT-03:** Wajib menampilkan keterangan (*disclaimer*) bahwa template awal hanyalah acuan umum dan jadwal aktual harus disesuaikan dengan buku manual/rekomendasi pabrikan serta kondisi pemakaian.
- **FR-MNT-04:** Menghitung secara dinamis: target kilometer berikutnya, target tanggal berikutnya, progres kilometer (%), progres waktu (%), sisa kilometer, sisa waktu (hari/bulan), sumber pemicu (KM/Waktu/Keduanya/Kondisi), dan status perawatan (`NORMAL`, `APPROACHING`, `DUE`, `OVERDUE`).
- **FR-MNT-05:** Pengguna dapat mengelola komponen dan jadwal per kendaraan: tambah komponen kustom, edit interval KM/waktu, edit ambang pengingat, aktifkan/nonaktifkan pengingat, lihat histori penggantian, lihat estimasi jadwal berikutnya, dan aksi cepat **"Tandai Sudah Diganti"** (yang menawarkan pembuatan riwayat servis atau pencatatan log penggantian langsung).

#### User Stories
- *Sebagai pemilik mobil yang jarang dipakai, saya ingin tetap diingatkan ganti oli setelah 6 bulan meskipun jarak tempuh baru 2.000 km.*
- *Sebagai pemilik motor, saya ingin menyesuaikan interval ganti oli menjadi 2.500 km sesuai buku manual pabrikan motor saya.*

#### Acceptance Criteria
- [ ] Untuk komponen `KM_AND_TIME` (oli terakhir 20.000 km pada 1 Jan, interval 5.000 km / 6 bulan):
  - Pada 25.000 km tanggal 1 Mei → status `DUE`, pemicu `KM`.
  - Pada 22.000 km tanggal 1 Juli → status `DUE`, pemicu `TIME`.
  - Pada 22.000 km tanggal 2 Juli → status `OVERDUE`, pemicu `TIME`.
- [ ] Mengubah interval suatu jadwal langsung memperbarui target berikutnya dan progres tanpa menghapus histori di `maintenance_logs`.
- [ ] Menonaktifkan pengingat suatu jadwal mencegah notifikasi untuk komponen tersebut namun tetap mempertahankan catatan histori.
- [ ] Detail lengkap logika dan kasus khusus terdokumentasi di [BUSINESS_LOGIC.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/BUSINESS_LOGIC.md).

---

### 5.6. Notifikasi Lokal (`FR-NTF`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-NTF-01:** Mendukung notifikasi lokal Android 100% tanpa server untuk: komponen mendekati jadwal, komponen jatuh tempo, komponen terlambat, servis berkala, pengingat pencatatan odometer berkala, pengingat pemeriksaan rutin, serta (V1.1) pengingat pajak & kedaluwarsa dokumen.
- **FR-NTF-02:** Menggunakan 4 *Notification Channels* terpisah agar pengguna dapat mengatur prioritas/suara per jenis notifikasi.
- **FR-NTF-03:** Setiap notifikasi memiliki *deep link* yang membuka langsung layar relevan (Detail Komponen/Jadwal, Detail Kendaraan, Form Catat Odometer, atau Detail Dokumen).
- **FR-NTF-04:** Mencegah duplikasi notifikasi menggunakan mekanisme *deduplication key* dan *cooldown* di tabel `notification_dispatch_logs`.
- **FR-NTF-05:** Pengguna dapat mengatur preferensi notifikasi (aktif/nonaktif per jenis, jam pengingat harian, interval pengingat catat odometer, mode hening/snooze).
- **FR-NTF-06:** Penjadwalan menggunakan **WorkManager** yang bertahan setelah perangkat direstart, serta dijadwalkan ulang otomatis setiap kali data perawatan berubah.
- **FR-NTF-07:** Menangani izin `POST_NOTIFICATIONS` (Android 13+) secara ramah dengan penjelasan manfaat sebelumnya, serta tetap menampilkan indikator pengingat di dalam aplikasi (*in-app alerts*) jika izin ditolak.

#### User Stories
- *Sebagai pengguna, saya ingin mendapat notifikasi pengingat ganti oli di jam 08.00 pagi saat kendaraan mendekati jadwal, tanpa di-spam berkali-kali setiap jam.*
- *Sebagai pengguna, ketika saya mengetuk notifikasi "Waktunya Ganti Oli", aplikasi harus langsung membuka halaman detail komponen oli untuk kendaraan terkait.*

#### Acceptance Criteria
- [ ] Notifikasi untuk status `APPROACHING` yang sudah dikirim tidak dikirim ulang pada siklus yang sama kecuali status meningkat ke `DUE` atau `OVERDUE`.
- [ ] Setelah perangkat direstart, periodic worker WorkManager tetap aktif dan tetap mengirim pengingat yang jatuh tempo.
- [ ] Mengetuk notifikasi dalam kondisi aplikasi tertutup (*cold start*) maupun berjalan (*warm start*) menavigasi langsung ke layar target dengan data kendaraan/komponen yang benar.
- [ ] Jika izin notifikasi ditolak di Android 13+, aplikasi tidak crash dan menampilkan banner pengingat di halaman Pengingat dengan tombol pintas ke pengaturan izin sistem.

---

### 5.7. Manajemen Pengeluaran (`FR-EXP`) — Prioritas: Dasar (Integrasi Biaya Servis) di MVP; Lengkap di V1.1

#### Kebutuhan Fungsional
- **FR-EXP-01:** Menyediakan 8 kategori pengeluaran bawaan: Servis Rutin, Suku Cadang, Perbaikan, Bahan Bakar, Pajak, Asuransi, Biaya Administrasi, dan Lainnya — ditambah kemampuan mengelola kategori kustom.
- **FR-EXP-02:** Pengguna dapat menambah, mengedit, dan menghapus pengeluaran manual per kendaraan (tanggal, kategori, nominal, keterangan, lampiran struk opsional).
- **FR-EXP-03:** Biaya dari Riwayat Servis (dan opsional Catatan BBM) terintegrasi otomatis dengan tabel `expenses` menggunakan relasi satu-ke-satu (`service_record_id` / `fuel_log_id`) sehingga **tidak pernah terjadi pencatatan ganda**.
- **FR-EXP-04:** Filter pengeluaran berdasarkan kendaraan, kategori, dan periode (bulan, tahun, rentang kustom).
- **FR-EXP-05:** Menampilkan ringkasan bulanan, ringkasan tahunan, total biaya per kendaraan, serta grafik distribusi dan tren pengeluaran.

#### User Stories
- *Sebagai pemilik mobil, saya ingin mencatat biaya pajak, asuransi, dan tol/administrasi selain servis agar mengetahui total biaya kepemilikan kendaraan per tahun.*

#### Acceptance Criteria
- [ ] Pengeluaran yang berasal dari Riwayat Servis menampilkan label "Dari Riwayat Servis" dan tidak bisa terduplikasi sebagai input terpisah dari servis yang sama.
- [ ] Menghapus Riwayat Servis otomatis menghapus entri pengeluaran tertaut.
- [ ] Grafik bulanan dan ringkasan tahunan selalu cocok 100% dengan jumlah baris pada daftar pengeluaran terfilter.

---

### 5.8. Manajemen Dokumen Kendaraan (`FR-DOC`) — Prioritas: V1.1

#### Kebutuhan Fungsional
- **FR-DOC-01:** Pengguna dapat menyimpan data dokumen kendaraan: jenis (**STNK**, **Pajak Kendaraan**, **Asuransi**, **Lainnya**), judul/nomor referensi, tanggal terbit (opsional), tanggal kedaluwarsa, biaya/nominal (opsional), catatan, dan lampiran foto dokumen.
- **FR-DOC-02:** Sistem menghitung status dokumen otomatis: **Aktif**, **Segera Kedaluwarsa** (default H-30, dapat diubah), **Jatuh Tempo Hari Ini**, dan **Kedaluwarsa**.
- **FR-DOC-03:** Terintegrasi dengan sistem Notifikasi Lokal untuk pengingat sebelum masa berlaku habis (mis. H-30, H-7, H-1, Hari H).
- **FR-DOC-04:** Aksi cepat "Perpanjang Dokumen" untuk memperbarui tanggal kedaluwarsa baru sekaligus (opsional) mencatat biaya perpanjangan ke Pengeluaran.

#### User Stories
- *Sebagai pemilik kendaraan, saya ingin menyimpan foto dan tanggal habis berlaku STNK, pajak, serta asuransi agar diingatkan sebelum terlambat membayar denda.*

#### Acceptance Criteria
- [ ] Dokumen yang tanggal kedaluwarsanya dalam 30 hari tampil pada daftar Pengingat dengan badge peringatan.
- [ ] Foto dokumen tersimpan aman di penyimpanan internal privat aplikasi (tidak muncul di galeri publik perangkat).

---

### 5.9. Laporan dan Statistik (`FR-RPT`) — Prioritas: V1.1

#### Kebutuhan Fungsional
- **FR-RPT-01:** Menampilkan analitik per kendaraan dan gabungan: total pengeluaran per kendaraan, pengeluaran per bulan & per tahun, total jarak tempuh, frekuensi servis, 5 komponen paling sering diganti, rata-rata biaya per servis, grafik tren biaya perawatan, serta perbandingan biaya antar kendaraan.
- **FR-RPT-02:** Menyediakan fitur **Ekspor Laporan PDF** (menggunakan Android `PdfDocument` secara lokal/offline) dan **Ekspor Data CSV** (RFC 4180 UTF-8 dengan BOM agar rapi dibuka di Excel/Sheets) melalui *Storage Access Framework* (`ACTION_CREATE_DOCUMENT`) atau *Share Sheet*.

#### User Stories
- *Sebagai pemilik beberapa kendaraan, saya ingin melihat perbandingan biaya tahunan antar kendaraan dan mengekspor laporan PDF/CSV untuk dokumentasi pribadi atau saat menjual kendaraan.*

#### Acceptance Criteria
- [ ] File PDF yang diekspor dapat dibuka dengan jelas di PDF viewer standar, berisi identitas kendaraan, ringkasan statistik, dan tabel riwayat sesuai filter periode.
- [ ] File CSV memiliki kolom rapi tanpa merusak karakter koma/kutip/baris baru pada catatan pengguna.
- [ ] Seluruh proses ekspor berjalan 100% offline pada `Dispatchers.IO` tanpa memblokir UI.

---

### 5.10. Checklist Pemeriksaan Kendaraan (`FR-CHK`) — Prioritas: V1.1

#### Kebutuhan Fungsional
- **FR-CHK-01:** Menyediakan template checklist sesuai jenis kendaraan:
  - **Mobil:** Kondisi ban, tekanan ban, kondisi rem, lampu kendaraan, aki, oli mesin, cairan pendingin, wiper.
  - **Motor:** Ban, rem, lampu, oli, rantai, aki, suspensi.
  - **Sepeda:** Ban, rem, rantai, gear, pedal, suspensi (opsional).
- **FR-CHK-02:** Pengguna dapat menandai setiap item dengan status: **Baik (`GOOD`)**, **Perlu Diperiksa (`NEEDS_CHECK`)**, atau **Perlu Diperbaiki (`NEEDS_REPAIR`)**, ditambah catatan singkat dan foto opsional.
- **FR-CHK-03:** Menyimpan histori seluruh sesi checklist sebagai riwayat kondisi kendaraan.
- **FR-CHK-04:** Item berstatus `NEEDS_REPAIR` dapat langsung ditindaklanjuti menjadi shortcut "Catat Servis".

#### User Stories
- *Sebagai pengguna mobil/motor/sepeda, saya ingin menjalankan checklist pemeriksaan rutin berkala agar kondisi komponen yang perlu diperiksa atau diperbaiki terdokumentasi dan bisa segera diservis.*

#### Acceptance Criteria
- [ ] Membuat checklist baru untuk kendaraan jenis Sepeda hanya memuat template item Sepeda (bukan aki atau oli mesin).
- [ ] Histori checklist menampilkan ringkasan jumlah item Baik / Perlu Diperiksa / Perlu Diperbaiki per tanggal pemeriksaan.

---

### 5.11. Catatan Konsumsi BBM (`FR-FUE`) — Prioritas: V1.1

#### Kebutuhan Fungsional
- **FR-FUE-01:** Fitur hanya tampil untuk kendaraan bermotor (**Mobil** dan **Sepeda Motor**); otomatis disembunyikan untuk **Sepeda**.
- **FR-FUE-02:** Data pengisian: tanggal, kilometer saat pengisian, volume BBM (liter), harga per liter, total pembayaran (otomatis terhitung dua arah), jenis BBM (mis. Pertalite, Pertamax, Dexlite, dll.), indikator **Isi Penuh (`isFullTank`)**, indikator **Melewatkan Catatan Sebelumnya (`isMissedPrevious`)**, dan catatan.
- **FR-FUE-03:** Menghitung konsumsi BBM (`km/L`), biaya per kilometer (`Rp/km`), rata-rata konsumsi keseluruhan, grafik tren konsumsi BBM, dan histori pengisian.
- **FR-FUE-04:** Secara opsional mencatat otomatis biaya pengisian ke modul Pengeluaran (kategori Bahan Bakar) tanpa duplikasi.
- **FR-FUE-05:** Menampilkan penanda khusus dan penjelasan jika perhitungan tidak tersedia/akurat karena pengisian tidak penuh (*partial fill*) atau ada catatan pengisian yang terlewat (detail rumus di [BUSINESS_LOGIC.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/BUSINESS_LOGIC.md)).

#### User Stories
- *Sebagai pemilik mobil/motor, saya ingin mencatat pengisian BBM untuk mengetahui keiritan `km/L` serta biaya bahan bakar per kilometer secara akurat tanpa terdistorsi pengisian parsial.*

#### Acceptance Criteria
- [ ] Pengisian penuh berurutan (10.000 km → 10.400 km dengan 40 L) menghitung konsumsi tepat `10,0 km/L`.
- [ ] Pengisian parsial tidak menghasilkan angka `km/L` palsu; volume parsial diakumulasi sampai pengisian penuh berikutnya (metode *Full-to-Full Cumulative*), dan jika `isMissedPrevious = true`, segmen tersebut dikecualikan dari perhitungan rata-rata.

---

### 5.12. Backup dan Restore (`FR-BKP`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-BKP-01:** Menyediakan dua opsi ekspor backup melalui *Storage Access Framework* (SAF):
  1. **Backup Data Ringan (`.json`)**: seluruh data terstruktur database + preferensi aplikasi (tanpa foto).
  2. **Backup Lengkap (`.zip`)**: berisi `backup.json`, `manifest.json` (checksum SHA-256 & versi skema), serta folder `media/` berisi seluruh foto kendaraan, nota, odometer, dan dokumen.
- **FR-BKP-02:** Validasi ketat sebelum impor: cek integritas ZIP/JSON, cek versi skema (`schemaVersion`), cek validitas UUID & integritas relasi, dan cek checksum file.
- **FR-BKP-03:** Menampilkan layar **Ringkasan Isi Backup** sebelum pengguna mengeksekusi restore (tanggal backup, versi aplikasi, jumlah kendaraan, riwayat servis, odometer, jadwal, pengeluaran, dokumen, serta jumlah lampiran foto).
- **FR-BKP-04:** Menyediakan dua mode restore:
  1. **Ganti Seluruh Data (*Replace All*)**: menghapus data lama dan menggantinya dengan data backup secara atomik.
  2. **Gabungkan Data (*Merge*)**: menggabungkan berdasarkan UUID (entitas baru ditambahkan; jika UUID sama, menggunakan aturan `updated_at` terbaru atau dilewati sesuai pilihan aman, tanpa menduplikasi data).
- **FR-BKP-05:** **Proteksi Anti-Kegagalan (*Rollback Safety*)**: sebelum melakukan restore, sistem membuat *internal safety snapshot* sementara dan menjalankan impor database di dalam satu `@Transaction`. Jika terjadi error di tengah jalan, seluruh transaksi database dan file media di-rollback sehingga data lama tidak rusak.
- **FR-BKP-06:** Menyediakan histori waktu backup terakhir di layar Pengaturan/Backup.

#### User Stories
- *Sebagai pengguna aplikasi offline tanpa akun, saya ingin mencadangkan seluruh data beserta foto nota ke file ZIP dan memulihkannya di ponsel baru dengan aman tanpa duplikasi atau kerusakan data.*

#### Acceptance Criteria
- [ ] File backup korup, format salah, atau versi skema tidak didukung ditolak dengan pesan error informatif tanpa mengubah data yang sedang ada.
- [ ] Restore mode *Replace All* di perangkat baru memulihkan seluruh kendaraan, riwayat, jadwal, foto, dan preferensi serta langsung menjadwalkan ulang notifikasi lokal.
- [ ] Menjalankan restore mode *Merge* dua kali berturut-turut menggunakan file backup yang sama menghasilkan 0 data duplikat (*idempotent*).

---

### 5.13. Pengaturan Aplikasi (`FR-SET`) — Prioritas: MVP (V1.0)

#### Kebutuhan Fungsional
- **FR-SET-01:** Pilihan tema tampilan: **Terang**, **Gelap**, atau **Ikuti Sistem**.
- **FR-SET-02:** Pengaturan notifikasi (global, per kategori, jam pengingat harian, ambang peringatan default `%`, `km`, dan `hari`).
- **FR-SET-03:** Pengaturan satuan jarak (`km` / `mi`), mata uang (`IDR`, `USD`, `MYR`, `SGD`, kustom), dan format tampilan tanggal.
- **FR-SET-04:** Pengelolaan **Template Perawatan** (tambah/edit komponen bawaan template per jenis kendaraan) dan **Kategori Pengeluaran** (V1.1).
- **FR-SET-05:** Akses cepat ke halaman Backup & Restore.
- **FR-SET-06:** Halaman Informasi Aplikasi (versi aplikasi, nomor build, lisensi open-source, dan **Kebijakan Privasi** yang menegaskan bahwa seluruh data disimpan 100% lokal di perangkat tanpa pengumpulan data ke server).

#### User Stories
- *Sebagai pengguna, saya ingin menyesuaikan tema gelap/terang, jadwal notifikasi, satuan jarak, serta template perawatan bawaan sesuai kenyamanan dan kendaraan saya.*

#### Acceptance Criteria
- [ ] Pergantian tema langsung berlaku seketika tanpa restart Activity paksa dan tersimpan persisten di DataStore.
- [ ] Perubahan ambang pengingat default langsung merefleksikan evaluasi ulang status jadwal yang menggunakan pengaturan global.

---

## 6. Analisis Fitur Tambahan & Prioritas Rilis

Berikut evaluasi 10 fitur tambahan dari spesifikasi produk beserta keputusan klasifikasi rilisnya:

| ID | Fitur Tambahan | Klasifikasi | Alasan Prioritas |
|---|---|---|---|
| FR-ADD-01 | **Prediksi jadwal servis berdasarkan rata-rata jarak tempuh** | **V1.1** | Sangat bernilai bagi pengguna, namun membutuhkan akumulasi data odometer beberapa minggu agar rata-rata harian stabil. Tidak perlu memperlambat rilis MVP. |
| FR-ADD-02 | **Estimasi biaya perawatan mendatang** | **V2.0** | Membutuhkan riwayat biaya servis yang cukup untuk memberikan estimasi realistis per komponen; kompleksitas proyeksi finansial lebih cocok di V2. |
| FR-ADD-03 | **Digital Service Book** (tampilan kronologis terstruktur) | **MVP (V1.0)** | Merupakan esensi utama visi produk ("buku servis digital pribadi"). Tampilan terstruktur riwayat servis per kendaraan dapat dihadirkan langsung di Detail Kendaraan pada MVP tanpa overhead tinggi. |
| FR-ADD-04 | **QR Code kendaraan** | **V2.0** | Fitur diferensiasi menarik untuk berbagi profil ringkas ke bengkel/pembeli, tetapi bukan kebutuhan esensial pencatatan harian pada V1.0 maupun V1.1. |
| FR-ADD-05 | **Perbandingan biaya perawatan antar kendaraan** | **V1.1** | Alami dibangun bersama modul Pengeluaran & Laporan (Fase 9B) saat data biaya seluruh kategori sudah lengkap. |
| FR-ADD-06 | **Pengingat pajak kendaraan** | **V1.1** | Bergantung langsung pada modul Manajemen Dokumen Kendaraan (STNK/Pajak) yang dijadwalkan di Fase 7 (V1.1). |
| FR-ADD-07 | **Pengingat pemeriksaan rutin** | **MVP (dasar) & V1.1 (terhubung checklist)** | Pengingat berkala untuk komponen berbasis kondisi (ban, rem, rantai) sudah didukung oleh Maintenance Engine di MVP; integrasinya langsung dengan sesi Checklist disempurnakan di V1.1. |
| FR-ADD-08 | **Riwayat kondisi kendaraan** | **V1.1** | Merupakan hasil kronologis langsung dari modul Checklist Pemeriksaan Kendaraan di Fase 8 (V1.1). |
| FR-ADD-09 | **Checklist perjalanan jauh (Pre-Trip)** | **V2.0** | Pengembangan lanjutan dari Checklist rutin yang dipadukan dengan simulasi jarak tempuh perjalanan terhadap sisa KM komponen. |
| FR-ADD-10 | **Ekspor Digital Service Book untuk calon pembeli kendaraan** | **V2.0** | Membutuhkan tata letak dokumen PDF khusus *resale-ready* (dengan opsi menyembunyikan data sensitif seperti nomor rangka/polisi & ringkasan verifikasi nota) di atas fondasi ekspor PDF V1.1. |

---

## 7. Kebutuhan Non-Fungsional (Non-Functional Requirements)

| ID | Kategori | Spesifikasi Target |
|---|---|---|
| **NFR-01** | **Performa** | *Cold start* aplikasi ≤ 1,5 detik pada perangkat kelas menengah; perpindahan antar screen ≤ 150 ms; evaluasi 50 jadwal perawatan ≤ 50 ms; scrolling daftar 1.000 entri riwayat tetap 60 fps tanpa frame drop (menggunakan `LazyColumn` dengan `key` stabil dan paging/query terindeks). |
| **NFR-02** | **Stabilitas** | Target *crash-free sessions* ≥ 99,5%. Tidak ada operasi I/O (Room, file foto, ZIP, PDF) di Main Thread. Seluruh error ditangani dengan *sealed result* (`AppResult`) dan fallback UI ramah pengguna. |
| **NFR-03** | **Keamanan Data** | Data disimpan di ruang privat aplikasi (`Context.filesDir` & Room SQLite internal) yang terlindungi sandbox Android. Tidak menggunakan `MODE_WORLD_READABLE`. Backup tidak menyimpan rahasia/token sensitif karena aplikasi tanpa login. File backup menggunakan checksum SHA-256 untuk integritas. |
| **NFR-04** | **Privasi** | **Zero telemetry, zero analytics tracking eksternal, zero cloud upload tanpa aksi manual pengguna.** Tidak meminta izin `INTERNET` untuk fitur inti (bahkan `AndroidManifest` tidak perlu meminta izin jaringan pada MVP!). |
| **NFR-05** | **Efisiensi Baterai** | Menggunakan `WorkManager` dengan constraint sistem (menghormati Doze Mode & App Standby Bucket), periode pengecekan 12–24 jam, tanpa *wake lock* manual dan tanpa *background service* berjalan terus-menerus. |
| **NFR-06** | **Penggunaan Penyimpanan** | Ukuran APK rilis ≤ 20 MB. Foto lampiran dikompres otomatis (maks 1600 px, kualitas 80%) sehingga 100 foto hanya memakan ~25–35 MB. File media yatim (*orphan files*) dibersihkan otomatis saat entitas dihapus atau saat pemeliharaan berkala. |
| **NFR-07** | **Konsistensi Database** | Foreign key constraint aktif (`PRAGMA foreign_keys = ON`), operasi multi-tabel wajib dalam `@Transaction`, skema diekspor ke JSON (`exportSchema = true`), **dilarang** menggunakan `fallbackToDestructiveMigration()` pada rilis produksi, seluruh migrasi diuji dengan `MigrationTestHelper`. |
| **NFR-08** | **Aksesibilitas** | Rasio kontras warna teks minimal 4,5:1 (WCAG AA) pada Light dan Dark Mode; ukuran target sentuh minimal `48dp x 48dp`; seluruh ikon aksi memiliki `contentDescription` berbahasa Indonesia; mendukung Dynamic Font Scaling (`sp`) hingga 150% tanpa teks terpotong fatal; warna status selalu disertai ikon/teks (tidak hanya mengandalkan warna bagi pengguna buta warna). |
| **NFR-09** | **Kompatibilitas Android** | `minSdk = 24` (Android 7.0 Nougat) dengan Core Library Desugaring; `targetSdk = 35` (Android 15); mendukung *edge-to-edge display*, *predictive back gesture*, layar kecil (`360dp`), hingga tablet/foldable dalam orientasi potret dan lanskap. |
| **NFR-10** | **Responsivitas UI** | Menggunakan pola *Unidirectional Data Flow (UDF)* dengan immutable `UiState`, menampilkan *loading skeleton/indicator* untuk aksi > 200 ms, serta mencegah double-click saat menyimpan data (`isSaving` state). |
| **NFR-11** | **Penanganan Error** | Setiap kegagalan (validasi input, penyimpanan penuh, file backup rusak, kamera gagal) diterjemahkan ke pesan Bahasa Indonesia yang jelas dan menyediakan aksi pemulihan (*Retry* / panduan). |
| **NFR-12** | **Penanganan Izin Android** | Prinsip *Least Privilege*: hanya meminta `POST_NOTIFICATIONS` (API 33+, secara kontekstual) dan `CAMERA` (hanya saat pengguna menekan "Ambil Foto"). Untuk memilih foto galeri gunakan **Android Photo Picker** (`PickVisualMedia`, tanpa izin storage!). Untuk ekspor/impor backup & PDF/CSV gunakan **Storage Access Framework (SAF)** tanpa izin `READ/WRITE_EXTERNAL_STORAGE`! |
| **NFR-13** | **Pengujian** | Cakupan unit test ≥ 90% untuk `MaintenanceCalculationEngine` dan Use Cases kritis; ≥ 75% untuk ViewModel & Repository; seluruh skenario migrasi Room dan alur kritis UI teruji otomatis (detail di [TESTING_STRATEGY.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TESTING_STRATEGY.md)). |

---

## 8. Keterkaitan Dokumen Teknis

TRD ini menjadi sumber kebenaran utama (*Single Source of Truth*) yang dijabarkan lebih rinci pada dokumen berikut:

1. **Arsitektur Sistem & Struktur Proyek:** [ARCHITECTURE.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/ARCHITECTURE.md)
2. **Desain Database Room & ERD:** [DATABASE_DESIGN.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/DATABASE_DESIGN.md)
3. **Business Logic & Maintenance Engine:** [BUSINESS_LOGIC.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/BUSINESS_LOGIC.md)
4. **Alur Pengguna (User Flow):** [USER_FLOW.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/USER_FLOW.md)
5. **Panduan UI/UX & Design System:** [UI_UX_GUIDELINE.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/UI_UX_GUIDELINE.md)
6. **Roadmap Produk:** [ROADMAP.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/ROADMAP.md)
7. **Rencana Implementasi Bertahap:** [IMPLEMENTATION_PLAN.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/IMPLEMENTATION_PLAN.md)
8. **Strategi Pengujian:** [TESTING_STRATEGY.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TESTING_STRATEGY.md)
9. **Register Risiko & Mitigasi:** [RISK_REGISTER.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/RISK_REGISTER.md)
