package com.phaslab.mixer2ch

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlin.concurrent.thread

class EqService : Service() {
    companion object {
        var levels = IntArray(4) { 0 }
        var eqOn = true
        var eqs = mutableMapOf<Int, Equalizer>()
    }
    private var jalan = false
    override fun onCreate() {
        super.onCreate()
        val chId = "eq"
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(chId, "EQ", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val notif = NotificationCompat.Builder(this, chId).setContentTitle("Mixer 2CH - EQ Jalan").setContentText("Nyambung ke suara sing muter").setSmallIcon(android.R.drawable.ic_media_play).build()
        startForeground(3, notif)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (jalan) return START_STICKY
        jalan = true
        thread {
            while (jalan) {
                try {
                    val am = getSystemService(AUDIO_SERVICE) as AudioManager
                    val aktif = mutableSetOf<Int>()
                    for (c in am.activePlaybackConfigurations) {
                        val sid = c.audioSessionId
                        if (sid == 0) continue
                        aktif.add(sid)
                        if (!eqs.containsKey(sid)) {
                            try {
                                val e = Equalizer(0, sid)
                                e.enabled = true
                                eqs[sid] = e
                            } catch (ex: Exception) {}
                        }
                    }
                    val mati = eqs.keys.filter { !aktif.contains(it) }
                    for (k in mati) {
                        try { eqs[k]?.release() } catch (e: Exception) {}
                        eqs.remove(k)
                    }
                    for ((_, e) in eqs) {
                        try {
                            val n = e.numberOfBands
                            val range = e.getBandLevelRange()
                            for (i in 0..3) {
                                val band = when (i) {
                                    0 -> 0
                                    1 -> (n * 1 / 4).coerceIn(0, n - 1)
                                    2 -> (n * 2 / 4).coerceIn(0, n - 1)
                                    else -> n - 1
                                }
                                val lvl = if (!eqOn) 0 else (levels[i] * 100).coerceIn(range[0].toInt(), range[1].toInt())
                                e.setBandLevel(band.toShort(), lvl.toShort())
                            }
                        } catch (ex: Exception) {}
                    }
                } catch (e: Exception) {}
                Thread.sleep(500)
            }
        }
        return START_STICKY
    }
    override fun onDestroy() {
        jalan = false
        for ((_, e) in eqs) {
            try { e.release() } catch (ex: Exception) {}
        }
        eqs.clear()
        super.onDestroy()
    }
    override fun onBind(i: Intent?): IBinder? {
        return null
    }
}
