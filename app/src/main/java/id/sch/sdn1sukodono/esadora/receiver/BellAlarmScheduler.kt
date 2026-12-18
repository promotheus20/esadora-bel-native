package id.sch.sdn1sukodono.esadora.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import id.sch.sdn1sukodono.esadora.data.BellType
import id.sch.sdn1sukodono.esadora.data.EsadoraConfig
import id.sch.sdn1sukodono.esadora.engine.ScheduleEngine
import java.time.ZonedDateTime

object BellAlarmScheduler {

    private const val REQ_MASUK = 1001
    private const val REQ_PULANG = 1002

    fun scheduleNextBells(context: Context, cfg: EsadoraConfig) {
        val now = ScheduleEngine.nowWib()
        scheduleNextForType(context, now, cfg, BellType.MASUK, REQ_MASUK)
        scheduleNextForType(context, now, cfg, BellType.PULANG, REQ_PULANG)
    }

    private fun scheduleNextForType(
        context: Context,
        now: ZonedDateTime,
        cfg: EsadoraConfig,
        type: BellType,
        requestCode: Int
    ) {
        var targetTime: ZonedDateTime? = null
        for (offsetDay in 0..7) {
            val dayDate = now.plusDays(offsetDay.toLong())
            val dow = dayDate.dayOfWeek.value
            if (dow == 7) continue

            val hhmmStr = if (type == BellType.MASUK) {
                cfg.bellMasuk
            } else {
                ScheduleEngine.getPulangRule(dow, cfg)?.third ?: continue
            }

            val hm = ScheduleEngine.parseHHMM(hhmmStr) ?: continue
            val scheduled = dayDate.withHour(hm.first).withMinute(hm.second).withSecond(2).withNano(0)
            if (scheduled.isAfter(now)) {
                targetTime = scheduled
                break
            }
        }

        val finalTarget = targetTime ?: return
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BellAlarmReceiver::class.java).apply {
            putExtra(BellAlarmReceiver.EXTRA_BELL_TYPE, type.key)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val pi = PendingIntent.getBroadcast(context, requestCode, intent, flags)

        val triggerAtMs = finalTarget.toInstant().toEpochMilli()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } catch (_: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }
}
