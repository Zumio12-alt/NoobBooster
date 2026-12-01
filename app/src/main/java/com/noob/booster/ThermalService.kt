package com.noob.booster

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlin.concurrent.thread

class ThermalService : Service() {

    @Volatile private var running = false
    private var worker: Thread? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotif("Watching thermals…"))
        if (!running) {
            running = true
            worker = thread(name = "thermal-watch") {
                while (running) {
                    val severe = isThermallySevere()
                    if (severe) {
                        // Auto-revert everything and stop self
                        BoostEngine(applicationContext).revert()
                        ShellRunner.run("settings put global window_animation_scale 1.0")
                        ShellRunner.run("settings put global transition_animation_scale 1.0")
                        ShellRunner.run("settings put global animator_duration_scale 1.0")
                        updateNotif("Auto-reverted — phone was throttling.")
                        stopSelf()
                        return@thread
                    }
                    Thread.sleep(20_000)
                }
            }
        }
        return START_STICKY
    }

    private fun isThermallySevere(): Boolean {
        val r = ShellRunner.run("dumpsys thermalservice | grep -i 'Thermal Status'")
        if (!r.ok) return false
        return r.out.contains("SEVERE", ignoreCase = true) ||
               r.out.contains("CRITICAL", ignoreCase = true) ||
               r.out.contains("EMERGENCY", ignoreCase = true)
    }

    private fun buildNotif(text: String): Notification {
        val ch = NotificationChannel(CHANNEL_ID, "Thermal Watch", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Noob Booster")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setOngoing(true)
            .build()
    }

    private fun updateNotif(text: String) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIF_ID, buildNotif(text))
    }

    override fun onDestroy() {
        running = false
        worker?.interrupt()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "noob_booster_thermal"
        const val NOTIF_ID = 0xB0057
    }
}
