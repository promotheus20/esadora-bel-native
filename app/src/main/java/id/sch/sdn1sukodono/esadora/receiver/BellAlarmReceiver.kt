package id.sch.sdn1sukodono.esadora.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.sch.sdn1sukodono.esadora.MainActivity
import id.sch.sdn1sukodono.esadora.data.ScheduleRepository

class BellAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val typeKey = intent.getStringExtra(EXTRA_BELL_TYPE) ?: return
        val repo = ScheduleRepository(context)
        BellAlarmScheduler.scheduleNextBells(context, repo.loadConfig())

        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_BELL_TYPE, typeKey)
        }
        try { context.startActivity(launch) } catch (_: Exception) {}
    }

    companion object {
        const val EXTRA_BELL_TYPE = "extra_bell_type"
    }
}
