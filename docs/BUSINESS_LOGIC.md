# Spesifikasi Business Logic — Jejak Roda

**Versi Dokumen:** 1.0  
**Tanggal:** 24 Desember 2026  
**Layer Implementasi:** Domain Layer (`com.ezlab.jejakroda.domain.*`) — Pure Kotlin tanpa dependensi Android/Room  
**Referensi Utama:** [TRD.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/TRD.md) & [DATABASE_DESIGN.md](file:///c:/Users/zakim/AndroidStudioProjects/JejakRoda/docs/DATABASE_DESIGN.md)  

---

## 1. Maintenance Calculation Engine (`BL-MNT`)

`MaintenanceCalculationEngine` adalah komponen inti di `domain/maintenance/` yang bersifat **pure function** (deterministik, bebas side-effect, menerima tanggal hari ini `today: LocalDate` sebagai parameter agar 100% mudah diuji).

### 1.1. Input & Output Kontrak

```kotlin
enum class MaintenanceTrackingMode {
    KM_ONLY,          // Hanya berdasarkan interval kilometer
    TIME_ONLY,        // Hanya berdasarkan interval waktu (bulan atau hari)
    KM_AND_TIME,      // Kombinasi KM dan waktu — prinsip "Mana yang tercapai lebih dahulu"
    CONDITION_BASED   // Pemeriksaan berkala / kondisi manual (ban, kampas rem, rantai)
}

enum class MaintenanceStatus(val severityRank: Int) {
    NORMAL(0),        // Masih aman, jauh dari jadwal
    APPROACHING(1),   // Mendekati batas (Segera Servis)
    DUE(2),           // Mencapai batas (Jatuh Tempo)
    OVERDUE(3)        // Melewati batas (Terlambat)
}

enum class TriggerSource {
    NONE,
    KM,
    TIME,
    BOTH,
    CONDITION
}

data class ReminderThresholdConfig(
    val warningPercent: Double = 0.85,          // Default 85% interval terpakai
    val reminderBeforeKm: Double = 500.0,       // Default 500 km (50 km untuk sepeda)
    val reminderBeforeDays: Int = 14,           // Default 14 hari sebelum jatuh tempo
    val dueGraceKm: Double = 100.0,             // Jendela status DUE pada KM (10 km untuk sepeda)
    val dueGraceDays: Int = 0                   // 0 hari: hari H = DUE, H+1 = OVERDUE
)

data class MaintenanceCalculationInput(
    val vehicleType: VehicleType,
    val currentOdometerKm: Double,              // Angka panel saat ini
    val currentCumulativeKm: Double,            // Jarak kumulatif saat ini (kebal reset panel)
    val trackingMode: MaintenanceTrackingMode,
    val lastDoneOdometerKm: Double?,            // Angka panel terakhir ganti
    val lastDoneCumulativeKm: Double?,          // Jarak kumulatif terakhir ganti
    val lastDoneDate: LocalDate?,               // Tanggal terakhir ganti/periksa
    val lastConditionStatus: ConditionStatus?,  // Untuk CONDITION_BASED
    val intervalKm: Double?,
    val intervalMonths: Int?,
    val intervalDays: Int?,
    val today: LocalDate,
    val thresholds: ReminderThresholdConfig
)

data class MaintenanceEvaluationResult(
    val status: MaintenanceStatus,
    val triggerSource: TriggerSource,
    val overallProgress: Float,                 // 0.0f .. 1.0f (clamp untuk progress bar UI)
    val rawOverallProgress: Double,             // Bisa > 1.0 (mis. 1.25 = 125% terpakai)
    // Dimensi Kilometer
    val targetOdometerKm: Double?,              // Perkiraan angka panel speedometer target berikutnya
    val targetCumulativeKm: Double?,            // Target kumulatif internal
    val distanceSinceLastKm: Double?,
    val remainingKm: Double?,                   // Negatif jika sudah melewati target
    val kmProgress: Double?,                    // Rasio 0.0 .. ∞
    val kmStatus: MaintenanceStatus?,
    // Dimensi Waktu
    val targetDate: LocalDate?,
    val elapsedDays: Long?,
    val remainingDays: Long?,                   // Negatif jika sudah melewati tanggal target
    val timeProgress: Double?,                  // Rasio 0.0 .. ∞
    val timeStatus: MaintenanceStatus?,
    // Peringatan Anomali
    val hasOdometerAnomaly: Boolean = false     // True jika currentCumulativeKm < lastDoneCumulativeKm
)
```

### 1.2. Aturan Eksplisit Status Perawatan

#### A. Dimensi Kilometer (`KM_ONLY` & `KM_AND_TIME`)
Syarat aktif: `intervalKm != null && intervalKm > 0 && lastDoneCumulativeKm != null`.
1. Hitung jarak tempuh sejak perawatan terakhir:
   - Jika `currentCumulativeKm < lastDoneCumulativeKm`: tandai `hasOdometerAnomaly = true`, set `distanceSinceLastKm = 0.0`.
   - Selain itu: `distanceSinceLastKm = currentCumulativeKm - lastDoneCumulativeKm`.
2. Hitung sisa dan target:
   - `remainingKm = intervalKm - distanceSinceLastKm`
   - `targetCumulativeKm = lastDoneCumulativeKm + intervalKm`
   - `targetOdometerKm = max(0.0, currentOdometerKm + remainingKm)` *(selalu akurat terhadap angka panel speedometer aktif, bahkan setelah speedometer diganti/direset!)*
   - `kmProgress = distanceSinceLastKm / intervalKm`
3. Tentukan `kmStatus`:
   - **`OVERDUE` (Terlambat):** `remainingKm < -thresholds.dueGraceKm`
   - **`DUE` (Jatuh Tempo):** `remainingKm <= 0.0 && remainingKm >= -thresholds.dueGraceKm`
   - **`APPROACHING` (Segera):** `remainingKm > 0.0 && (kmProgress >= thresholds.warningPercent || remainingKm <= thresholds.reminderBeforeKm)`
   - **`NORMAL`:** kondisi lainnya (`remainingKm > 0.0`, progres `< warningPercent`, dan sisa `> reminderBeforeKm`).

#### B. Dimensi Waktu (`TIME_ONLY`, `KM_AND_TIME`, atau `CONDITION_BASED` dengan jadwal inspeksi berkala)
Syarat aktif: `lastDoneDate != null` DAN (`intervalMonths > 0` ATAU `intervalDays > 0`).
1. Hitung tanggal target:
   - Jika `intervalMonths != null && intervalMonths > 0`: `targetDate = lastDoneDate.plusMonths(intervalMonths.toLong())`
   - Else (`intervalDays != null && intervalDays > 0`): `targetDate = lastDoneDate.plusDays(intervalDays.toLong())`
   - *(Jika keduanya diisi secara tidak sengaja, gunakan `lastDoneDate.plusMonths(m).plusDays(d)`).*
2. Hitung rentang hari:
   - `totalIntervalDays = ChronoUnit.DAYS.between(lastDoneDate, targetDate).coerceAtLeast(1L)`
   - `elapsedDays = ChronoUnit.DAYS.between(lastDoneDate, today).coerceAtLeast(0L)`
   - `remainingDays = ChronoUnit.DAYS.between(today, targetDate)` *(positif = sisa hari, `0` = tepat hari H, negatif = lewat target)*
   - `timeProgress = elapsedDays.toDouble() / totalIntervalDays.toDouble()`
3. Tentukan `timeStatus`:
   - **`OVERDUE` (Terlambat):** `remainingDays < -thresholds.dueGraceDays`
   - **`DUE` (Jatuh Tempo):** `remainingDays <= 0L && remainingDays >= -thresholds.dueGraceDays`
   - **`APPROACHING` (Segera):** `remainingDays > 0L && (timeProgress >= thresholds.warningPercent || remainingDays <= thresholds.reminderBeforeDays)`
   - **`NORMAL`:** kondisi lainnya.

#### C. Prinsip Kombinasi "Mana yang Tercapai Lebih Dahulu" (`KM_AND_TIME`)
1. Bandingkan `kmStatus.severityRank` dan `timeStatus.severityRank`:
   - `finalStatus` = status dengan `severityRank` paling tinggi.
2. Tentukan `triggerSource`:
   - Jika `kmStatus == NORMAL && timeStatus == NORMAL` → `TriggerSource.NONE` (atau dimensi dengan progres lebih tinggi jika ingin menampilkan indikator utama).
   - Jika `kmStatus.severityRank > timeStatus.severityRank` → `TriggerSource.KM`.
   - Jika `timeStatus.severityRank > kmStatus.severityRank` → `TriggerSource.TIME`.
   - Jika keduanya sama-sama `>= APPROACHING` dan `severityRank` sama → `TriggerSource.BOTH`.
3. Progres gabungan:
   - `rawOverallProgress = maxOf(kmProgress ?: 0.0, timeProgress ?: 0.0)`
   - `overallProgress = rawOverallProgress.toFloat().coerceIn(0f, 1f)`

#### D. Mode Berbasis Kondisi (`CONDITION_BASED`)
1. Jika `lastConditionStatus == NEEDS_REPAIR` → status langsung `OVERDUE` (`triggerSource = CONDITION`, `overallProgress = 1.0f`).
2. Jika `lastConditionStatus == NEEDS_CHECK` → status minimal `APPROACHING` (`triggerSource = CONDITION`, `overallProgress = max(0.85f, timeProgress)`).
3. Jika memiliki interval pemeriksaan berkala (mis. cek ban setiap 3 bulan), hitung `timeStatus` seperti dimensi Waktu lalu ambil `maxSeverity(conditionStatus, timeStatus)`.
4. Jika `lastConditionStatus == GOOD` dan belum mendekati jadwal pemeriksaan berikutnya → `NORMAL`.

### 1.3. Pseudocode & Referensi Implementasi Kotlin

```kotlin
class MaintenanceCalculationEngine {

    fun evaluate(input: MaintenanceCalculationInput): MaintenanceEvaluationResult {
        val useKm = input.trackingMode == MaintenanceTrackingMode.KM_ONLY ||
            input.trackingMode == MaintenanceTrackingMode.KM_AND_TIME
        val useTime = input.trackingMode == MaintenanceTrackingMode.TIME_ONLY ||
            input.trackingMode == MaintenanceTrackingMode.KM_AND_TIME ||
            (input.trackingMode == MaintenanceTrackingMode.CONDITION_BASED &&
                ((input.intervalMonths ?: 0) > 0 || (input.intervalDays ?: 0) > 0))

        // 1. Evaluasi Dimensi KM
        var hasAnomaly = false
        var distanceSinceLast: Double? = null
        var remainingKm: Double? = null
        var targetCumulativeKm: Double? = null
        var targetOdometerKm: Double? = null
        var kmProgress: Double? = null
        var kmStatus: MaintenanceStatus? = null

        if (useKm && input.intervalKm != null && input.intervalKm > 0.0 && input.lastDoneCumulativeKm != null) {
            val rawDiff = input.currentCumulativeKm - input.lastDoneCumulativeKm
            if (rawDiff < 0.0) {
                hasAnomaly = true
                distanceSinceLast = 0.0
            } else {
                distanceSinceLast = rawDiff
            }
            remainingKm = input.intervalKm - distanceSinceLast
            targetCumulativeKm = input.lastDoneCumulativeKm + input.intervalKm
            targetOdometerKm = (input.currentOdometerKm + remainingKm).coerceAtLeast(0.0)
            kmProgress = distanceSinceLast / input.intervalKm
            kmStatus = classifyDistanceStatus(
                remainingKm = remainingKm,
                progress = kmProgress,
                thresholds = input.thresholds
            )
        }

        // 2. Evaluasi Dimensi Waktu
        var targetDate: LocalDate? = null
        var elapsedDays: Long? = null
        var remainingDays: Long? = null
        var timeProgress: Double? = null
        var timeStatus: MaintenanceStatus? = null

        if (useTime && input.lastDoneDate != null && ((input.intervalMonths ?: 0) > 0 || (input.intervalDays ?: 0) > 0)) {
            var calculatedTarget = input.lastDoneDate
            if ((input.intervalMonths ?: 0) > 0) {
                calculatedTarget = calculatedTarget.plusMonths(input.intervalMonths!!.toLong())
            }
            if ((input.intervalDays ?: 0) > 0) {
                calculatedTarget = calculatedTarget.plusDays(input.intervalDays!!.toLong())
            }
            targetDate = calculatedTarget
            val totalDays = ChronoUnit.DAYS.between(input.lastDoneDate, calculatedTarget).coerceAtLeast(1L)
            elapsedDays = ChronoUnit.DAYS.between(input.lastDoneDate, input.today).coerceAtLeast(0L)
            remainingDays = ChronoUnit.DAYS.between(input.today, calculatedTarget)
            timeProgress = elapsedDays.toDouble() / totalDays.toDouble()
            timeStatus = classifyTimeStatus(
                remainingDays = remainingDays,
                progress = timeProgress,
                thresholds = input.thresholds
            )
        }

        // 3. Evaluasi Kondisi Manual (khusus CONDITION_BASED)
        val conditionStatus: MaintenanceStatus? = if (input.trackingMode == MaintenanceTrackingMode.CONDITION_BASED) {
            when (input.lastConditionStatus) {
                ConditionStatus.NEEDS_REPAIR -> MaintenanceStatus.OVERDUE
                ConditionStatus.NEEDS_CHECK -> MaintenanceStatus.APPROACHING
                ConditionStatus.GOOD, null -> MaintenanceStatus.NORMAL
            }
        } else null

        // 4. Gabungkan — Prinsip "Mana yang Tercapai Lebih Dahulu"
        val (finalStatus, trigger) = resolveCombinedStatus(kmStatus, timeStatus, conditionStatus)
        val rawProgress = listOfNotNull(
            kmProgress,
            timeProgress,
            when (conditionStatus) {
                MaintenanceStatus.OVERDUE -> 1.0
                MaintenanceStatus.APPROACHING -> input.thresholds.warningPercent
                else -> null
            }
        ).maxOrNull() ?: 0.0

        return MaintenanceEvaluationResult(
            status = finalStatus,
            triggerSource = trigger,
            overallProgress = rawProgress.toFloat().coerceIn(0f, 1f),
            rawOverallProgress = rawProgress,
            targetOdometerKm = targetOdometerKm,
            targetCumulativeKm = targetCumulativeKm,
            distanceSinceLastKm = distanceSinceLast,
            remainingKm = remainingKm,
            kmProgress = kmProgress,
            kmStatus = kmStatus,
            targetDate = targetDate,
            elapsedDays = elapsedDays,
            remainingDays = remainingDays,
            timeProgress = timeProgress,
            timeStatus = timeStatus,
            hasOdometerAnomaly = hasAnomaly
        )
    }

    private fun classifyDistanceStatus(
        remainingKm: Double,
        progress: Double,
        thresholds: ReminderThresholdConfig
    ): MaintenanceStatus = when {
        remainingKm < -thresholds.dueGraceKm -> MaintenanceStatus.OVERDUE
        remainingKm <= 0.0 -> MaintenanceStatus.DUE
        progress >= thresholds.warningPercent || remainingKm <= thresholds.reminderBeforeKm ->
            MaintenanceStatus.APPROACHING
        else -> MaintenanceStatus.NORMAL
    }

    private fun classifyTimeStatus(
        remainingDays: Long,
        progress: Double,
        thresholds: ReminderThresholdConfig
    ): MaintenanceStatus = when {
        remainingDays < -thresholds.dueGraceDays -> MaintenanceStatus.OVERDUE
        remainingDays <= 0L -> MaintenanceStatus.DUE
        progress >= thresholds.warningPercent || remainingDays <= thresholds.reminderBeforeDays ->
            MaintenanceStatus.APPROACHING
        else -> MaintenanceStatus.NORMAL
    }

    private fun resolveCombinedStatus(
        kmStatus: MaintenanceStatus?,
        timeStatus: MaintenanceStatus?,
        conditionStatus: MaintenanceStatus?
    ): Pair<MaintenanceStatus, TriggerSource> {
        val candidates = listOfNotNull(
            kmStatus?.let { it to TriggerSource.KM },
            timeStatus?.let { it to TriggerSource.TIME },
            conditionStatus?.let { it to TriggerSource.CONDITION }
        )
        if (candidates.isEmpty()) return MaintenanceStatus.NORMAL to TriggerSource.NONE

        val maxRank = candidates.maxOf { it.first.severityRank }
        val winners = candidates.filter { it.first.severityRank == maxRank }
        val finalStatus = winners.first().first

        val trigger = when {
            finalStatus == MaintenanceStatus.NORMAL -> TriggerSource.NONE
            winners.any { it.second == TriggerSource.KM } && winners.any { it.second == TriggerSource.TIME } ->
                TriggerSource.BOTH
            else -> winners.first().second
        }
        return finalStatus to trigger
    }
}
```

### 1.4. Contoh Perhitungan Konkret
Diketahui: Oli mesin diganti pada **20.000 km** tanggal **1 Januari 2026**, interval **5.000 km** dan **6 bulan**, ambang default (`85%` / `500 km` / `14 hari`, `dueGraceKm = 100 km`, `dueGraceDays = 0`):
- **Target KM:** `25.000 km` | **Target Tanggal:** `1 Juli 2026`
- **Skenario 1 (15 April, 22.000 km):** `kmProgress = 40%`, `timeProgress = 57,5%` → **`NORMAL`** (`sisa 3.000 km / 77 hari`).
- **Skenario 2 (10 Mei, 24.500 km):** `kmProgress = 90%`, `remainingKm = 500 km`, `timeProgress = 71,3%` → **`APPROACHING`** (`trigger = KM`).
- **Skenario 3 (20 Mei, 25.000 km):** `remainingKm = 0 km` (sebelum 1 Juli) → **`DUE`** (`trigger = KM`).
- **Skenario 4 (1 Juli, 21.500 km):** `kmProgress = 30%`, `remainingDays = 0` → **`DUE`** (`trigger = TIME`).
- **Skenario 5 (5 Juli, 21.500 km):** `remainingDays = -4` → **`OVERDUE`** (`trigger = TIME`, terlambat 4 hari).
- **Skenario 6 (25 Mei, 25.400 km):** `remainingKm = -400 km < -100 km` → **`OVERDUE`** (`trigger = KM`, terlambat 400 km).

---

## 2. Penanganan 12 Kasus Khusus (`Edge Cases`)

| No | Kasus Khusus | Aturan Penanganan Sistem |
|---|---|---|
| 1 | **Penggantian komponen lebih awal** (mis. target 25.000 km, diganti di 23.000 km pada 15 Mei) | Siklus baru dihitung **dari titik penggantian aktual** (`23.000 km` dan `15 Mei`), BUKAN diakumulasi dari target lama. Target baru menjadi `28.000 km` / `15 November`. Histori lama tetap tercatat di `maintenance_logs`. |
| 2 | **Penggantian komponen terlambat** (mis. target 25.000 km, baru diganti di 26.500 km pada 20 Juli) | Siklus baru dihitung **dari titik penggantian aktual** (`26.500 km` dan `20 Juli`) sehingga target baru menjadi `31.500 km` / `20 Januari`. Progres kembali ke `0%`, status menjadi `NORMAL`, dan log notifikasi siklus lama dibersihkan. |
| 3 | **Perubahan interval** (mis. user mengubah oli dari 5.000 km ke 4.000 km atau 6 bln ke 4 bln) | `last_done_cumulative_km` dan `last_done_date` tetap dipertahankan. Engine langsung menghitung ulang target (`20.000 + 4.000 = 24.000 km`). Jika kendaraan sudah di `24.500 km`, status segera menjadi `OVERDUE` dan evaluasi notifikasi dijalankan. Histori tidak terhapus. |
| 4 | **Kendaraan jarang digunakan** (kilometer nyaris tidak naik dalam berbulan-bulan) | Dimensi `TIME` pada `KM_AND_TIME` atau `TIME_ONLY` tetap berjalan sesuai kalender sehingga komponen sensitif usia (oli, minyak rem, coolant) tetap memicu status `APPROACHING`/`DUE`/`OVERDUE`. Untuk komponen `KM_ONLY`, status tetap `NORMAL` namun pengingat catat odometer berkala tetap dapat menyapa pengguna. |
| 5 | **Odometer tidak valid** (negatif, kosong, karakter non-numerik, atau mundur dari log reguler terakhir) | Validasi layer Domain menolak penyimpanan sebelum menyentuh Room. Jika lebih rendah dari log terakhir, UI menawarkan: (a) perbaiki input, (b) edit/koreksi entri lama, atau (c) catat sebagai Reset/Ganti Odometer. |
| 6 | **Odometer direset atau panel speedometer diganti** (mis. 99.999 km → 0 km, atau ganti panel bekas mulai 12.000 km) | User memilih mode `RESET_OR_REPLACEMENT`, mengisi angka panel terakhir sebelum ganti (opsional jika ada selisih) dan angka awal panel baru. Sistem menyambung `cumulative_distance_km` tanpa pernah turun, dan `MaintenanceCalculationEngine` memakai `cumulative_distance_km` sehingga progres oli tetap akurat! |
| 7 | **Komponen tanpa interval kilometer** (mis. Minyak Rem — hanya 24 bulan) | `trackingMode = TIME_ONLY`, `intervalKm = null`. Engine mengabaikan dimensi KM sepenuhnya (`kmStatus = null`, `targetOdometerKm = null`), hanya menampilkan progres & sisa waktu. |
| 8 | **Komponen tanpa interval waktu** (mis. komponen custom 10.000 km saja) | `trackingMode = KM_ONLY`, `intervalMonths = null`, `intervalDays = null`. Engine mengabaikan dimensi waktu sepenuhnya, hanya menampilkan progres & sisa kilometer. |
| 9 | **Komponen dengan interval KM dan waktu** | `trackingMode = KM_AND_TIME`. Evaluasi kedua dimensi dan ambil status paling berat ("mana yang tercapai lebih dahulu"), sekaligus menampilkan kedua metrik (sisa KM dan sisa hari) secara transparan di Detail Komponen. |
| 10 | **Penghapusan jadwal perawatan** | Baris `maintenance_schedules` dihapus, log notifikasi jadwal terkait dibersihkan, namun **seluruh `maintenance_logs` dan `service_record_items` tetap tersimpan utuh** dengan `schedule_id = NULL` dan `component_name_snapshot` terbaca normal. |
| 11 | **Restore backup** (mode Replace atau Merge) | Setelah transaksi Room commit berhasil, sistem wajib menjalankan `PostRestoreSyncUseCase`: (a) hapus `notification_dispatch_logs` lama, (b) evaluasi ulang seluruh kendaraan & jadwal, (c) jadwalkan ulang WorkManager sesuai `notification_settings` hasil restore, (d) verifikasi ketersediaan file media ZIP. |
| 12 | **Perubahan zona waktu (*Timezone Change*)** | Semua tanggal target (`last_done_date`, `target_date`, `expiry_date`, `service_date`) disimpan dan dihitung memakai `java.time.LocalDate` (`YYYY-MM-DD`), sehingga berpindah zona waktu (mis. WIB → WITA/WIT atau ke luar negeri) **tidak pernah menggeser tanggal servis maupun tanggal jatuh tempo**. Jam pengingat lokal otomatis mengikuti `ZoneId.systemDefault()`. |

---

## 3. Logika Pencatatan & Metrik Odometer (`BL-ODO`)

### 3.1. Perhitungan Jarak Kumulatif (`cumulative_distance_km`)
Saat menambah log odometer baru pada akhir kronologi untuk kendaraan $V$:
1. **`REGULAR` / `SERVICE_SYNC` / `FUEL_SYNC`**:
   - Validasi: `newOdometerKm >= lastLog.odometerKm`.
   - `deltaKm = newOdometerKm - lastLog.odometerKm`.
   - `cumulativeDistanceKm = lastLog.cumulativeDistanceKm + deltaKm`.
2. **`RESET_OR_REPLACEMENT`**:
   - Input: `previousPanelKm` (opsional, jika `>= lastLog.odometerKm`), `newPanelStartKm >= 0`.
   - `preResetDelta = max(0.0, (previousPanelKm ?: lastLog.odometerKm) - lastLog.odometerKm)`.
   - `deltaKm = preResetDelta`.
   - `cumulativeDistanceKm = lastLog.cumulativeDistanceKm + preResetDelta`.
   - `odometerKm = newPanelStartKm`.
   - `vehicles.currentOdometerKm = newPanelStartKm`, `vehicles.currentCumulativeKm = cumulativeDistanceKm`.
3. **`CORRECTION` (Edit/Koreksi Entri Lama)**:
   - Validasi: nilai baru harus valid terhadap tetangga kronologis (`prevLog <= corrected <= nextLog` jika berada di segmen panel yang sama tanpa event reset di antaranya).
   - Setelah entri diubah, sistem menjalankan `recalculateOdometerChain(vehicleId)` secara kronologis ASC dari awal hingga entri terbaru untuk memperbarui `delta_km`, `cumulative_distance_km`, serta `vehicles.current_odometer_km` & `vehicles.current_cumulative_km`.
   - Kemudian memicu evaluasi ulang jadwal perawatan.
4. **Mode Tambah Jarak untuk Sepeda (`BICYCLE`)**:
   - Pengguna dapat memasukkan jarak sesi (mis. `+24,5 km`).
   - Sistem menghitung `newOdometerKm = currentOdometerKm + addedDistanceKm` dan menyimpannya sebagai `REGULAR`.

### 3.2. Rata-Rata Jarak Tempuh & Prediksi Jadwal Servis (V1.1)
- **Jarak sejak servis terakhir:** `currentCumulativeKm - latestServiceRecord.cumulativeDistanceKm`.
- **Rata-rata jarak harian (`avgDailyKm`)** menggunakan jendela 90 hari terakhir (atau seluruh rentang bila `< 90` hari dan minimal rentang `>= 7` hari dengan `>= 2` entri odometer):
  $$\text{avgDailyKm} = \frac{\text{cumulativeKm}_{\text{akhir}} - \text{cumulativeKm}_{\text{awal}}}{\max(1, \text{daysBetween})}$$
- **Rata-rata bulanan:** $\text{avgMonthlyKm} = \text{avgDailyKm} \times 30.4375$.
- **Prediksi tanggal mencapai target KM (V1.1):**
  - Jika `avgDailyKm >= 0.5` dan `remainingKm > 0`:
    `predictedKmDate = today.plusDays(ceil(remainingKm / avgDailyKm).toLong())`
  - Jika jadwal memiliki `targetDate` (mode `KM_AND_TIME`):
    `predictedNextServiceDate = minOf(predictedKmDate, targetDate)` *(prediksi mana yang lebih cepat tercapai!)*.

---

## 4. Logika Sinkronisasi Riwayat Servis (`BL-SRV`)

Ketika pengguna menyimpan `service_record`:
1. **Validasi Dasar:** `vehicleId` valid, `odometerKm >= 0`, `partsCost >= 0`, `laborCost >= 0`, `totalCost >= 0`, minimal ada 1 pekerjaan/komponen atau jenis servis terpilih.
2. **Penentuan `cumulative_distance_km` untuk Servis:**
   - Jika `serviceDate >= latestOdometerLog.recordedDate` dan `odometerKm >= vehicle.currentOdometerKm`:
     - Hitung `cumulative = vehicle.currentCumulativeKm + (odometerKm - vehicle.currentOdometerKm)`.
     - Jika user mencentang *"Perbarui odometer kendaraan"* (default `true`): buat entri `odometer_logs` (`SERVICE_SYNC`) dan perbarui `vehicles.current_*`.
   - Jika *backdated service* (`serviceDate < latestOdometerLog.recordedDate`):
     - Cari `odometer_logs` terdekat sebelum/pada `serviceDate` untuk estimasi `cumulative_distance_km` historis tanpa menimpa odometer terbaru kendaraan.
3. **Pembaruan Jadwal Komponen:**
   - Untuk setiap `service_record_item` dengan `scheduleId != null` dan `didResetSchedule == true`:
     - Selalu buat 1 baris baru di `maintenance_logs` (`action_type = REPLACED`).
     - Bandingkan `serviceDate` dengan `schedule.lastDoneDate`:
       - **Hanya jika** `schedule.lastDoneDate == null || serviceDate >= schedule.lastDoneDate`:
         perbarui `last_done_date`, `last_done_odometer_km`, `last_done_cumulative_km`, serta hapus entri `notification_dispatch_logs` milik `scheduleId` agar siklus notifikasi dimulai bersih dari awal.
       - Jika `serviceDate < schedule.lastDoneDate` (input histori lama): **jangan menimpa** `last_done_*` jadwal aktif; cukup simpan di `maintenance_logs`.
4. **Sinkronisasi Pengeluaran (Anti Pencatatan Ganda):**
   - Jika `totalCost > 0`: upsert 1 baris pada `expenses` dengan `source_type = SERVICE_RECORD`, `service_record_id = record.id`, `amount = totalCost`, `expense_date = serviceDate`, dan kategori default sesuai `service_type` (Servis Rutin / Suku Cadang / Perbaikan).
   - Jika `totalCost == 0` saat diedit: hapus baris `expenses` tertaut jika ada.

---

## 5. Logika Perhitungan Konsumsi BBM (`BL-FUE`) — V1.1

### 5.1. Metode Perhitungan: *Full-to-Full Cumulative*
Metode paling akurat untuk kendaraan bermotor adalah mengukur jumlah liter yang dibutuhkan untuk mengembalikan tangki dari kondisi **penuh** ke **penuh** berikutnya.

Misalkan daftar `fuel_logs` suatu kendaraan diurutkan kronologis ASC (`log[0], log[1], ..., log[n]`):
1. `log[0]` (pengisian pertama): tidak bisa dihitung `km/L` karena belum ada titik awal → `calculated_km_per_liter = null`.
2. Untuk setiap `log[i]` (`i >= 1`):
   - Jika `log[i].isMissedPrevious == true`:
     - Putus rantai perhitungan karena jarak sejak pengisian tercatat terakhir mencakup BBM yang tidak tercatat → `calculated_km_per_liter = null`, reset akumulator parsial.
   - Jika `log[i].isFullTank == false` (*pengisian tidak penuh*):
     - Tidak menghitung `km/L` instan pada baris ini (`calculated_km_per_liter = null`) karena level tangki akhir tidak diketahui.
     - Tambahkan `log[i].volumeLiters` dan `log[i].totalCost` ke akumulator parsial untuk digabungkan saat pengisian penuh berikutnya tiba.
   - Jika `log[i].isFullTank == true`:
     - Cari titik jangkar penuh terakhir (`lastFullLog`) sebelum `i` tanpa ada `isMissedPrevious == true` di antaranya.
     - Jika ada `lastFullLog`:
       - `distanceKm = log[i].cumulativeDistanceKm - lastFullLog.cumulativeDistanceKm`
       - `totalVolumeL = sum(volumeLiters dari lastFullLog+1 sampai i)`
       - `totalCostSegment = sum(totalCost dari lastFullLog+1 sampai i)`
       - Jika `distanceKm > 0 && totalVolumeL > 0`:
         - `kmPerLiter = distanceKm / totalVolumeL`
         - `costPerKm = totalCostSegment / distanceKm`
       - Jika `distanceKm <= 0`: tandai anomali (`null`).

### 5.2. Kondisi yang Membuat Hasil Tidak Akurat (Wajib Ditampilkan ke Pengguna)
1. **Pengisian tidak penuh (*Partial Fill*)**: Aplikasi menandai catatan dengan badge *"Parsial — akan dihitung saat isi penuh berikutnya"*.
2. **Ada pengisian yang lupa dicatat (`isMissedPrevious = true`)**: Aplikasi memutus segmen perhitungan agar rata-rata tidak melonjak tidak realistis (mis. 90 km/L pada mobil).
3. **Kesalahan angka odometer saat isi BBM**: Divalidasi terhadap log BBM/odometer sebelumnya.
4. **Rata-rata konsumsi keseluruhan (`avgKmPerLiter`)**: Dihitung secara *distance-weighted* (`totalValidDistance / totalValidLiters`), **bukan** rata-rata aritmetika biasa dari masing-masing segmen, agar hasil benar-benar akurat secara fisika!

---

## 6. Logika Anti-Duplikasi Notifikasi (`BL-NTF`)

Untuk setiap kandidat notifikasi yang dihasilkan dari evaluasi jadwal perawatan atau dokumen:
1. Bentuk **`cycleKey`**:
   - Jadwal Perawatan: `"${schedule.lastDoneDate ?: "INIT"}_${schedule.lastDoneCumulativeKm?.toInt() ?: 0}"`
   - Dokumen: `"${document.expiryDate}"`
   - Pengingat Kebiasaan (Odometer/Inspeksi): `"${year}_W${weekOfYear}"`
2. Bentuk **`dedupKey`**: `"$type:$vehicleId:$targetId:$cycleKey"`.
3. Cek tabel `notification_dispatch_logs` berdasarkan `dedupKey`:
   - **Belum pernah dikirim:** Kirim notifikasi & simpan log.
   - **Sudah dikirim dengan status lebih rendah** (mis. sebelumnya `APPROACHING`, kini naik ke `DUE` atau `OVERDUE`): **Kirim notifikasi** & perbarui `last_notified_status` dan `last_dispatched_at`.
   - **Sudah dikirim dengan status sama (`APPROACHING` atau `DUE`)**: **Lewati** (tidak spam).
   - **Sudah dikirim dengan status `OVERDUE`**: Kirim ulang hanya jika `(now - last_dispatched_at) >= overdue_repeat_days` (default 7 hari) DAN `now >= (snoozed_until ?: 0)`.
4. **Pembersihan otomatis:** Begitu komponen diganti (`last_done_*` berubah), `cycleKey` otomatis berubah DAN entri `notification_dispatch_logs` lama dibersihkan sehingga siklus perawatan berikutnya mulai dari nol.

---

## 7. Logika Backup & Restore (`BL-BKP`)

### 7.1. Struktur Paket Backup
> **Kompatibilitas Versi Skema Backup:**
> - **`schemaVersion = 1` (MVP V1.0 — Phase 9A):** Menyertakan `appPreferences` dan 11 tabel data pengguna v1 (`expenseCategories`, `maintenanceComponents`, `vehicles`, `odometerLogs`, `serviceRecords`, `serviceRecordItems`, `maintenanceSchedules`, `maintenanceLogs`, `expenses`, `notificationSettings`, `mediaAttachments`).
> - **`schemaVersion = 2` (V1.1 — Phase 9B):** Menambahkan array opsional `vehicleDocuments`, `vehicleChecklists`, `checklistItems`, dan `fuelLogs`. Aplikasi V1.1 menyediakan `BackupSchemaUpcasterV1ToV2` (mengisi 4 array baru sebagai list kosong saat membaca file `schemaVersion = 1`) sehingga backup V1.0 100% kompatibel di V1.1.

- **Mode JSON Ringan (`.json`):**
  ```json
  {
    "schemaVersion": 1,
    "appVersion": "1.0.0",
    "exportedAt": 1798089600000,
    "deviceTimezone": "Asia/Jakarta",
    "appPreferences": { ... },
    "data": {
      "expenseCategories": [...],
      "maintenanceComponents": [...],
      "vehicles": [...],
      "odometerLogs": [...],
      "serviceRecords": [...],
      "serviceRecordItems": [...],
      "maintenanceSchedules": [...],
      "maintenanceLogs": [...],
      "expenses": [...],
      "vehicleDocuments": [...],
      "vehicleChecklists": [...],
      "checklistItems": [...],
      "fuelLogs": [...],
      "notificationSettings": [...],
      "mediaAttachments": [...]
    }
  }
  ```
- **Mode ZIP Lengkap (`.zip`):**
  - `manifest.json`: `{ "backupFormatVersion": 1, "schemaVersion": 1, "backupJsonSha256": "...", "mediaCount": 12, "createdAt": ... }`
  - `backup.json`: identik dengan format JSON di atas.
  - `media/{relative_path}`: seluruh file gambar yang terdaftar pada `mediaAttachments`.

### 7.2. Aturan Validasi & Resolusi Konflik Restore
1. **Validasi Pra-Impor:**
   - Cek ukuran file (proteksi *Zip Bomb*: rasio kompresi & total ukuran ekstrak maks 500 MB, serta proteksi *Zip Slip*: tolak path berisi `..` atau path absolut).
   - Cek `schemaVersion <= CURRENT_SUPPORTED_SCHEMA_VERSION`. (Jika `schemaVersion < current`, jalankan *JSON Upcaster* migrasi skema sebelum insert; jika `> current`, tolak dengan pesan *"File backup dibuat oleh versi Jejak Roda yang lebih baru, harap perbarui aplikasi"*).
   - Verifikasi SHA-256 `backup.json` terhadap `manifest.json`.
   - Verifikasi seluruh UUID tidak kosong dan seluruh referensi `vehicle_id` eksis di daftar `vehicles` (atau sudah ada di DB saat mode *Merge*).
2. **Mode Ganti Seluruh Data (*Replace All*):**
   - Cadangkan media eksisting ke folder temp -> jalankan transaksi Room (hapus semua tabel user -> insert urut induk ke anak) -> ganti folder media -> commit -> hapus folder temp. Jika gagal di langkah mana pun → rollback DB & pulihkan media dari temp!
3. **Mode Gabungkan Data (*Merge*):**
   - Cocokkan setiap record berdasarkan `id` (UUID):
     - Jika UUID belum ada di DB → **INSERT**.
     - Jika UUID sudah ada di DB → bandingkan `updated_at`; jika `incoming.updated_at > existing.updated_at`, lakukan **UPDATE**, selain itu pertahankan data lokal (**SKIP**).
   - Pastikan aturan tunggal `is_primary`: jika hasil merge memunculkan >1 kendaraan `is_primary = true`, pertahankan kendaraan utama yang paling baru `updated_at`-nya.

---

## 8. Matriks Sinkronisasi Data Antar-Modul

```mermaid
flowchart LR
    ODO["Catat / Koreksi / Reset<br/>Odometer"] -->|Update current_km & cumulative_km| VEH["Kendaraan"]
    ODO -->|Re-evaluasi jadwal| MNT["Maintenance Engine"]
    MNT -->|Cek status & cooldown| NTF["Notifikasi Lokal"]

    SRV["Catat / Edit / Hapus<br/>Riwayat Servis"] -->|Opsional sync KM| ODO
    SRV -->|Tambah histori permanen| MLOG["Histori Komponen"]
    SRV -->|Update last_done & reset progres| MNT
    SRV -->|Upsert 1:1 tanpa duplikat| EXP["Pengeluaran"]

    COMP["Ubah Interval / Tandai Diganti<br/>Jadwal Komponen"] -->|Catat log bila diganti| MLOG
    COMP -->|Hitung ulang target| MNT

    FUE["Catat Pengisian BBM"] -->|Opsional sync KM| ODO
    FUE -->|Opsional upsert 1:1| EXP

    DOC["Simpan / Perpanjang<br/>Dokumen"] -->|Evaluasi kedaluwarsa| NTF
    DOC -->|Opsional catat biaya| EXP

    BKP["Restore Backup"] -->|Transaksi penuh & PostRestoreSync| VEH
    BKP -->|Re-evaluasi & Reschedule| MNT
```

| Perubahan Sumber | Dampak Sinkronisasi Otomatis |
|---|---|
| **Tambah/Edit/Reset Odometer** | Perbarui `vehicles.current_*` → evaluasi ulang semua `maintenance_schedules` kendaraan tsb → perbarui Dashboard/Pengingat via `Flow` → kirim notifikasi instan jika ada jadwal naik status. |
| **Tambah/Edit Riwayat Servis** | Simpan item servis → tambah `maintenance_logs` → perbarui `maintenance_schedules` (bila tanggal terbaru) → bersihkan `notification_dispatch_logs` jadwal terkait → opsional sync `odometer_logs` → upsert 1:1 `expenses` → evaluasi notifikasi. |
| **Hapus Riwayat Servis** | Hapus `service_record_items` & `expenses` tertaut (`CASCADE`) → bersihkan foto lampiran servis → tawarkan apakah `maintenance_logs` ikut dihapus atau dipertahankan. |
| **Edit Interval / Hapus Jadwal** | Hitung ulang target & status seketika → jadwalkan ulang notifikasi → histori `maintenance_logs` & `service_records` tetap utuh. |
| **Catat Pengeluaran Manual** | Perbarui agregasi Dashboard & Laporan bulanan/tahunan secara reaktif tanpa menyentuh `service_records`. |
| **Restore Backup** | Transaksi DB atomik → pulihkan media → reset `notification_dispatch_logs` → evaluasi semua jadwal & dokumen → jadwalkan ulang `WorkManager`. |
