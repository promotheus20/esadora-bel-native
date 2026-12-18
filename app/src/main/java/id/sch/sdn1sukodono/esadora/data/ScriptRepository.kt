package id.sch.sdn1sukodono.esadora.data

import androidx.annotation.RawRes
import id.sch.sdn1sukodono.esadora.R

data class BellAnnouncement(
    @RawRes val mp3ResId: Int,
    val scriptText: String,
    val voDurationMs: Long
)

object ScriptRepository {
    private val map: Map<Pair<BellType, Int>, BellAnnouncement> = mapOf(
        Pair(BellType.MASUK, 1) to BellAnnouncement(R.raw.masuk_1, "Selamat pagi, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Mengawali hari Senin dengan penuh semangat. Jangan lupa presensi masuk sebelum pukul 07.00 WIB. Selamat bertugas hari ini.", 17600L),
        Pair(BellType.MASUK, 2) to BellAnnouncement(R.raw.masuk_2, "Selamat pagi, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Pengingat presensi masuk hari Selasa sebelum pukul 07.00 WIB. Mari kita berikan pelayanan terbaik untuk siswa hari ini.", 16130L),
        Pair(BellType.MASUK, 3) to BellAnnouncement(R.raw.masuk_3, "Selamat pagi, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Selamat menjalani hari Rabu di pertengahan pekan. Jangan lupa melakukan presensi masuk tepat waktu sebelum pukul 07.00 WIB.", 17000L),
        Pair(BellType.MASUK, 4) to BellAnnouncement(R.raw.masuk_4, "Selamat pagi, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Semoga hari Kamis ini membawa inspirasi dan keberkahan. Jangan lupa presensi masuk sebelum pukul 07.00 WIB.", 14390L),
        Pair(BellType.MASUK, 5) to BellAnnouncement(R.raw.masuk_5, "Selamat pagi, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Mari sambut hari Jumat yang penuh berkah dengan hati gembira. Jangan lupa presensi masuk sebelum pukul 07.00 WIB.", 15450L),
        Pair(BellType.MASUK, 6) to BellAnnouncement(R.raw.masuk_6, "Selamat pagi, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Semangat menuntaskan pekan di hari Sabtu ini. Jangan lupa presensi masuk sebelum pukul 07.00 WIB.", 12110L),
        Pair(BellType.PULANG, 1) to BellAnnouncement(R.raw.pulang_1, "Selamat sore, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Awal pekan telah kita lalui dengan penuh semangat. Jangan lupa melakukan presensi pulang maksimal pukul 15.00 WIB, serta pastikan ruang kerja aman. Terima kasih atas dedikasi hari ini, hati-hati di jalan, dan sampai bertemu esok hari.", 26540L),
        Pair(BellType.PULANG, 2) to BellAnnouncement(R.raw.pulang_2, "Selamat sore, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Terima kasih atas semangat dan pelayanan Bapak dan Ibu hari ini. Jangan lupa presensi pulang maksimal pukul 15.00 WIB. Selamat beristirahat bersama keluarga, sampai bertemu esok hari.", 20760L),
        Pair(BellType.PULANG, 3) to BellAnnouncement(R.raw.pulang_3, "Selamat sore, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Rabu telah membawa kita ke pertengahan pekan. Terima kasih atas semangat dan dedikasi Bapak dan Ibu hari ini. Jangan lupa presensi pulang maksimal pukul 15.00 WIB. Hati-hati di jalan, sampai bertemu esok hari.", 23280L),
        Pair(BellType.PULANG, 4) to BellAnnouncement(R.raw.pulang_4, "Selamat sore, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Semangat di hari Kamis telah mengantar kita mendekati akhir pekan. Jangan lupa presensi pulang maksimal pukul 15.00 WIB. Terima kasih dan sampai bertemu esok hari.", 20390L),
        Pair(BellType.PULANG, 5) to BellAnnouncement(R.raw.pulang_5, "Selamat siang, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Terima kasih telah menuntaskan tugas hari Jumat dengan penuh keikhlasan. Jangan lupa presensi pulang sebelum pukul 12.00 WIB. Selamat beristirahat bersama keluarga.", 18250L),
        Pair(BellType.PULANG, 6) to BellAnnouncement(R.raw.pulang_6, "Selamat siang, Bapak dan Ibu keluarga besar SD Negeri 1 Sukodono. Terima kasih atas kerja keras sepanjang pekan ini. Jangan lupa presensi pulang sebelum pukul 13.30 WIB. Selamat menikmati akhir pekan bersama keluarga, sampai bertemu hari Senin.", 18900L)
    )

    fun get(type: BellType, dayOfWeek1To6: Int): BellAnnouncement {
        val safeDay = dayOfWeek1To6.coerceIn(1, 6)
        return map[Pair(type, safeDay)] ?: map.getValue(Pair(type, 1))
    }
}
