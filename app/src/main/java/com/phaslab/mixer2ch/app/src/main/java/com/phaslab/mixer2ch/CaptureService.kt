package com.phaslab.mixer2ch
import android.app.*
import android.content.Intent
import android.os.IBinder
class CaptureService : Service() {
  override fun onBind(i: Intent?): IBinder? = null
  override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
    val ch = NotificationChannel("cap", "Capture", NotificationManager.IMPORTANCE_LOW)
    (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
    val n = Notification.Builder(this, "cap").setContentTitle("Mixer lagi jalan").setContentText("Nangkep audio HP").setSmallIcon(android.R.drawable.ic_media_play).build()
    startForeground(1, n)
    return START_STICKY
  }
}
