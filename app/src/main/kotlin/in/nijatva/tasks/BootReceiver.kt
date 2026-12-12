package `in`.nijatva.tasks

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import `in`.nijatva.tasks.data.Tasks

/** The system drops every pending reminder on a reboot. This puts them back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Tasks.rescheduleAll(context)
        }
    }
}
