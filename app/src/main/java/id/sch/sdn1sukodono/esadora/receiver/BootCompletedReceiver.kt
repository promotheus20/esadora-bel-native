package id.sch.sdn1sukodono.esadora.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.sch.sdn1sukodono.esadora.MainActivity
import id.sch.sdn1sukodono.esadora.data.ScheduleRepository

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val repo = ScheduleRepository(context)
            BellAlarmScheduler.scheduleNextBells(context, repo.loadConfig())

            val launch = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try { context.startActivity(launch) } catch (_: Exception) {}
        }
    }
}
