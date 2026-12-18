package id.sch.sdn1sukodono.esadora.data

import android.content.Context
import android.content.SharedPreferences

enum class BellType(val key: String, val displayName: String) {
    MASUK("masuk", "Bel Presensi Masuk"),
    PULANG("pulang", "Bel Presensi Pulang")
}

data class EsadoraConfig(
    val masukStart: String = "06:00",
    val masukEnd: String = "07:00",
    val bellMasuk: String = "06:50",
    val pulangMonThuStart: String = "14:00",
    val pulangMonThuEnd: String = "15:00",
    val bellPulangMonThu: String = "14:00",
    val pulangFriStart: String = "11:00",
    val pulangFriEnd: String = "12:00",
    val bellPulangFri: String = "11:00",
    val pulangSatStart: String = "12:30",
    val pulangSatEnd: String = "13:30",
    val bellPulangSat: String = "12:30",
    val musicVolumePct: Int = 65
)

class ScheduleRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("esadora_native_yt_prefs_v1", Context.MODE_PRIVATE)

    private val dedupPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("esadora_bell_dedup_v1", Context.MODE_PRIVATE)

    fun loadConfig(): EsadoraConfig = EsadoraConfig(
        masukStart = prefs.getString("masukStart", "06:00") ?: "06:00",
        masukEnd = prefs.getString("masukEnd", "07:00") ?: "07:00",
        bellMasuk = prefs.getString("bellMasuk", "06:50") ?: "06:50",
        pulangMonThuStart = prefs.getString("pulangMonThuStart", "14:00") ?: "14:00",
        pulangMonThuEnd = prefs.getString("pulangMonThuEnd", "15:00") ?: "15:00",
        bellPulangMonThu = prefs.getString("bellPulangMonThu", "14:00") ?: "14:00",
        pulangFriStart = prefs.getString("pulangFriStart", "11:00") ?: "11:00",
        pulangFriEnd = prefs.getString("pulangFriEnd", "12:00") ?: "12:00",
        bellPulangFri = prefs.getString("bellPulangFri", "11:00") ?: "11:00",
        pulangSatStart = prefs.getString("pulangSatStart", "12:30") ?: "12:30",
        pulangSatEnd = prefs.getString("pulangSatEnd", "13:30") ?: "13:30",
        bellPulangSat = prefs.getString("bellPulangSat", "12:30") ?: "12:30",
        musicVolumePct = prefs.getInt("musicVolumePct", 65).coerceIn(0, 100)
    )

    fun saveConfig(cfg: EsadoraConfig) {
        prefs.edit()
            .putString("masukStart", cfg.masukStart)
            .putString("masukEnd", cfg.masukEnd)
            .putString("bellMasuk", cfg.bellMasuk)
            .putString("pulangMonThuStart", cfg.pulangMonThuStart)
            .putString("pulangMonThuEnd", cfg.pulangMonThuEnd)
            .putString("bellPulangMonThu", cfg.bellPulangMonThu)
            .putString("pulangFriStart", cfg.pulangFriStart)
            .putString("pulangFriEnd", cfg.pulangFriEnd)
            .putString("bellPulangFri", cfg.bellPulangFri)
            .putString("pulangSatStart", cfg.pulangSatStart)
            .putString("pulangSatEnd", cfg.pulangSatEnd)
            .putString("bellPulangSat", cfg.bellPulangSat)
            .putInt("musicVolumePct", cfg.musicVolumePct.coerceIn(0, 100))
            .apply()
    }

    fun saveVolume(volPct: Int) {
        prefs.edit().putInt("musicVolumePct", volPct.coerceIn(0, 100)).apply()
    }

    fun getLastOpeningTrackId(): String = prefs.getString("lastOpeningTrackId", "") ?: ""
    fun saveLastOpeningTrackId(id: String) {
        prefs.edit().putString("lastOpeningTrackId", id).apply()
    }

    fun hasBellTriggered(dateKey: String, type: BellType): Boolean {
        return dedupPrefs.getBoolean("${dateKey}_${type.key}", false)
    }

    fun markBellTriggered(dateKey: String, type: BellType) {
        val editor = dedupPrefs.edit()
        val allKeys = dedupPrefs.all.keys
        if (allKeys.size > 20) {
            allKeys.sorted().take(allKeys.size - 14).forEach { editor.remove(it) }
        }
        editor.putBoolean("${dateKey}_${type.key}", true).apply()
    }

    fun clearDedupForDate(dateKey: String) {
        dedupPrefs.edit()
            .remove("${dateKey}_${BellType.MASUK.key}")
            .remove("${dateKey}_${BellType.PULANG.key}")
            .apply()
    }
}
