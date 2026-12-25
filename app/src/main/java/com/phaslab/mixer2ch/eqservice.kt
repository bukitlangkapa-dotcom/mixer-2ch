package com.phaslab.mixer2ch

import android.app.Service
import android.content.Intent
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.IBinder
import kotlin.concurrent.thread

class EqService : Service() {
    companion object {
        var levels = IntArray(4)
        var eqOn = true
        var eqs = mutableMapOf<Int, Equalizer>()
    }
    var jalan = false
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (jalan) return START_STICKY
        jalan = true
        thread {
            while (jalan) {
                try {
                    val am = getSystemService(AUDIO_SERVICE) as AudioManager
                    val aktif = mutableSetOf<Int>()
                    for (c in am.activePlaybackConfigurations) {
                        var sid = 0
                        try {
                            val m = c.javaClass.getMethod("getAudioSessionId")
                            sid = (m.invoke(c) as? Int) ?: 0
                        } catch (e: Exception) {}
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
                            val range = e.bandLevelRange
                            for (i in 0..3) {
                                val band = when (i) {
                                    0 -> 0
                                    1 -> (n * 1 / 4).coerceIn(0, n - 1)
                                    2 -> (n * 2 / 4).coerceIn(0, n - 1)
                                    else -> n - 1
                                }
                                val lvl = if (!eqOn) 0 else levels[i] * 100
                                val clamped = lvl.coerceIn(range[0].toInt(), range[1].toInt())
                                e.setBandLevel(band.toShort(), clamped.toShort())
                            }
                        } catch (e: Exception) {}
                    }
                } catch (e: Exception) {}
                try { Thread.sleep(1000) } catch (e: Exception) {}
            }
        }
        return START_STICKY
    }
    override fun onDestroy() {
        jalan = false
        for ((_, e) in eqs) {
            try { e.release() } catch (e: Exception) {}
        }
        eqs.clear()
        super.onDestroy()
    }
}
