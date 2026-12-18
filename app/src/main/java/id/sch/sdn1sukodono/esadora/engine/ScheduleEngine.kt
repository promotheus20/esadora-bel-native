package id.sch.sdn1sukodono.esadora.engine

import id.sch.sdn1sukodono.esadora.data.BellType
import id.sch.sdn1sukodono.esadora.data.EsadoraConfig
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

enum class AttendancePhase(val label: String, val theme: String) {
    MENUJU_MASUK("Menuju Presensi Masuk", "amber"),
    MASUK_DIBUKA("Presensi Masuk Dibuka", "emerald"),
    BATAS_MASUK("Batas Presensi Masuk", "amber"),
    JAM_KERJA("Jam Kerja Aktif", "cyan"),
    PULANG_DIBUKA("Presensi Pulang Dibuka", "amber"),
    SEGERA_TUTUP("Segera Tutup Presensi", "amber"),
    SELESAI("Kegiatan Selesai", "emerald"),
    LIBUR("Hari Libur", "cyan")
}

data class ScheduleSnapshot(
    val wibTime: ZonedDateTime,
    val dateKey: String,
    val dayOfWeek1To7: Int,
    val hhmm: String,
    val ss: String,
    val indoDate: String,
    val phase: AttendancePhase,
    val showAppreciation: Boolean,
    val eyebrow: String,
    val title: String,
    val note: String,
    val countdownText: String,
    val targetLabel: String,
    val progStartLabel: String,
    val progEndLabel: String,
    val progressThousand: Int,
    val appreciationSub: String,
    val todaySummary: String,
    val bellToTriggerNow: BellType?
)

object ScheduleEngine {

    private val WIB_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")
    private val DATE_KEY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val DAY_NAMES_ID = mapOf(
        DayOfWeek.MONDAY to "Senin",
        DayOfWeek.TUESDAY to "Selasa",
        DayOfWeek.WEDNESDAY to "Rabu",
        DayOfWeek.THURSDAY to "Kamis",
        DayOfWeek.FRIDAY to "Jumat",
        DayOfWeek.SATURDAY to "Sabtu",
        DayOfWeek.SUNDAY to "Minggu"
    )
    private val MONTH_NAMES_ID = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun nowWib(simOffsetMs: Long = 0L): ZonedDateTime {
        return Instant.ofEpochMilli(System.currentTimeMillis() + simOffsetMs).atZone(WIB_ZONE)
    }

    fun parseHHMMToSec(hhmm: String, fallbackSec: Int): Int {
        val parts = hhmm.trim().split(":")
        if (parts.size < 2) return fallbackSec
        val h = parts[0].toIntOrNull() ?: return fallbackSec
        val m = parts[1].toIntOrNull() ?: return fallbackSec
        return (h.coerceIn(0, 23) * 3600) + (m.coerceIn(0, 59) * 60)
    }

    fun parseHHMM(hhmm: String): Pair<Int, Int>? {
        val parts = hhmm.trim().split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return Pair(h, m)
    }

    fun formatDuration(totalSec: Int): String {
        val s = totalSec.coerceAtLeast(0)
        val hh = s / 3600
        val mm = (s % 3600) / 60
        val ss = s % 60
        return String.format("%02d:%02d:%02d", hh, mm, ss)
    }

    fun getPulangRule(dayOfWeek1To7: Int, cfg: EsadoraConfig): Triple<String, String, String>? {
        return when (dayOfWeek1To7) {
            7 -> null
            5 -> Triple(cfg.pulangFriStart, cfg.pulangFriEnd, cfg.bellPulangFri)
            6 -> Triple(cfg.pulangSatStart, cfg.pulangSatEnd, cfg.bellPulangSat)
            else -> Triple(cfg.pulangMonThuStart, cfg.pulangMonThuEnd, cfg.bellPulangMonThu)
        }
    }

    fun evaluate(cfg: EsadoraConfig, simOffsetMs: Long = 0L): ScheduleSnapshot {
        val now = nowWib(simOffsetMs)
        val dateKey = now.format(DATE_KEY_FMT)
        val dow = now.dayOfWeek.value
        val dayName = DAY_NAMES_ID[now.dayOfWeek] ?: "Senin"
        val monthName = MONTH_NAMES_ID[(now.monthValue - 1).coerceIn(0, 11)]
        val indoDate = "$dayName, ${now.dayOfMonth} $monthName ${now.year}"
        val hhmm = String.format("%02d:%02d", now.hour, now.minute)
        val ss = String.format("%02d", now.second)
        val nowSec = now.hour * 3600 + now.minute * 60 + now.second

        val pulangRule = getPulangRule(dow, cfg)
        if (pulangRule == null) {
            return ScheduleSnapshot(
                now, dateKey, dow, hhmm, ss, indoDate,
                AttendancePhase.LIBUR, true,
                "", "", "", "00:00:00", "", "", "", 1000,
                "Hari Minggu Libur • Presensi masuk berikutnya: Senin pukul ${cfg.masukStart} – ${cfg.masukEnd} WIB",
                "Hari Minggu • Libur Operasional",
                null
            )
        }

        val (pStartStr, pEndStr, bellPulangStr) = pulangRule
        val mStart = parseHHMMToSec(cfg.masukStart, 6 * 3600)
        val mEnd = parseHHMMToSec(cfg.masukEnd, 7 * 3600)
        val bellMasukSec = parseHHMMToSec(cfg.bellMasuk, 6 * 3600 + 50 * 60)
        val pStart = parseHHMMToSec(pStartStr, 14 * 3600)
        val pEnd = parseHHMMToSec(pEndStr, 15 * 3600)

        val bellMasukHM = parseHHMM(cfg.bellMasuk)
        val bellPulangHM = parseHHMM(bellPulangStr)
        val triggerNow = when {
            bellMasukHM != null && now.hour == bellMasukHM.first && now.minute == bellMasukHM.second -> BellType.MASUK
            bellPulangHM != null && now.hour == bellPulangHM.first && now.minute == bellPulangHM.second -> BellType.PULANG
            else -> null
        }

        val todaySummary = "Bel Masuk: ${cfg.bellMasuk} • Pulang: $bellPulangStr WIB"

        return when {
            nowSec < mStart -> {
                val rem = mStart - nowSec
                val pct = ((nowSec.toDouble() / mStart.coerceAtLeast(1)) * 1000).toInt().coerceIn(0, 1000)
                ScheduleSnapshot(
                    now, dateKey, dow, hhmm, ss, indoDate,
                    AttendancePhase.MENUJU_MASUK, false,
                    "MENUJU PRESENSI MASUK",
                    "Presensi Masuk Dibuka • Pukul ${cfg.masukStart} WIB",
                    "Presensi masuk ${cfg.masukStart}–${cfg.masukEnd} WIB (> ${cfg.masukEnd} terlambat)",
                    formatDuration(rem), "Mulai ${cfg.masukStart} WIB",
                    "00:00 WIB", "${cfg.masukStart} WIB", pct,
                    "", todaySummary, triggerNow
                )
            }
            nowSec in mStart until mEnd -> {
                val rem = mEnd - nowSec
                val isLastMinutes = nowSec >= bellMasukSec
                val phase = if (isLastMinutes) AttendancePhase.BATAS_MASUK else AttendancePhase.MASUK_DIBUKA
                val pct = (((nowSec - mStart).toDouble() / (mEnd - mStart).coerceAtLeast(1)) * 1000).toInt().coerceIn(0, 1000)
                ScheduleSnapshot(
                    now, dateKey, dow, hhmm, ss, indoDate,
                    phase, false,
                    if (isLastMinutes) "BATAS PRESENSI MASUK" else "PRESENSI MASUK DIBUKA",
                    if (isLastMinutes) "Segera Presensi Sebelum Pukul ${cfg.masukEnd} WIB" else "Silakan Lakukan Presensi Masuk",
                    "Presensi masuk ${cfg.masukStart}–${cfg.masukEnd} WIB • Bel pengingat ${cfg.bellMasuk} WIB",
                    formatDuration(rem), "Batas ${cfg.masukEnd} WIB",
                    "${cfg.masukStart} WIB", "${cfg.masukEnd} WIB", pct,
                    "", todaySummary, triggerNow
                )
            }
            nowSec in mEnd until pStart -> {
                val rem = pStart - nowSec
                val pct = (((nowSec - mEnd).toDouble() / (pStart - mEnd).coerceAtLeast(1)) * 1000).toInt().coerceIn(0, 1000)
                ScheduleSnapshot(
                    now, dateKey, dow, hhmm, ss, indoDate,
                    AttendancePhase.JAM_KERJA, false,
                    "MENUJU PRESENSI PULANG",
                    "Jam Kerja Aktif ($dayName)",
                    "Presensi pulang dibuka $pStartStr – $pEndStr WIB • Bel pulang $bellPulangStr WIB",
                    formatDuration(rem), "Pulang $pStartStr WIB",
                    "${cfg.masukEnd} WIB", "$pStartStr WIB", pct,
                    "", todaySummary, triggerNow
                )
            }
            nowSec in pStart until pEnd -> {
                val rem = pEnd - nowSec
                val closingSoon = rem <= 15 * 60
                val phase = if (closingSoon) AttendancePhase.SEGERA_TUTUP else AttendancePhase.PULANG_DIBUKA
                val pct = (((nowSec - pStart).toDouble() / (pEnd - pStart).coerceAtLeast(1)) * 1000).toInt().coerceIn(0, 1000)
                ScheduleSnapshot(
                    now, dateKey, dow, hhmm, ss, indoDate,
                    phase, false,
                    if (closingSoon) "SEGERA TUTUP PRESENSI" else "PRESENSI PULANG DIBUKA",
                    "Silakan Lakukan Presensi Pulang ($dayName)",
                    "Presensi pulang ditutup tepat pukul $pEndStr WIB",
                    formatDuration(rem), "Ditutup $pEndStr WIB",
                    "$pStartStr WIB", "$pEndStr WIB", pct,
                    "", todaySummary, triggerNow
                )
            }
            else -> {
                val nextDay = if (dow == 6) "Senin" else "Besok"
                ScheduleSnapshot(
                    now, dateKey, dow, hhmm, ss, indoDate,
                    AttendancePhase.SELESAI, true,
                    "", "", "", "00:00:00", "", "", "", 1000,
                    "Presensi pulang $dayName telah ditutup ($pEndStr WIB) • Presensi masuk berikutnya: $nextDay pukul ${cfg.masukStart} – ${cfg.masukEnd} WIB",
                    todaySummary, triggerNow
                )
            }
        }
    }
}
