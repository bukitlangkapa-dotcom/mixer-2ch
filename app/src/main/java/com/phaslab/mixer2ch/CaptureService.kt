package com.phaslab.mixer2ch

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder

class CaptureService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val ch = "tangkap"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(NotificationChannel(ch, "Tangkap", NotificationManager.IMPORTANCE_LOW))
            }
            val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, ch).setContentTitle("Mixer jalan").setContentText("Tangkap aktif").setSmallIcon(android.R.drawable.ic_btn_speak_now).build()
            } else {
                Notification.Builder(this).setContentTitle("Mixer jalan").setContentText("Tangkap aktif").setSmallIcon(android.R.drawable.ic_btn_speak_now).build()
            }
            startForeground(1, notif)
            val code = intent?.getIntExtra("code", 0) ?: 0
            val data: Intent? = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra("data", Intent::class.java) else @Suppress("DEPRECATION") intent?.getParcelableExtra("data")
            if (code != 0 && data != null) {
                val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val mp = mpm.getMediaProjection(code, data)
                // MediaProjection wes dipegang, ora di-stop ben ora mental
            }
            startService(Intent(this, EqService::class.java))
        } catch (e: Exception) {
            stopSelf()
        }
        return START_STICKY
    }
}
