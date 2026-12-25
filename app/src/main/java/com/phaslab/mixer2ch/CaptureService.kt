package com.phaslab.mixer2ch

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlin.concurrent.thread
import kotlin.math.*

class CaptureService : Service() {
    companion object {
        var levels = IntArray(4) { 0 }
        var eqOn = true
        var mediaProjection: MediaProjection? = null
        fun setAktif(on: Boolean) { eqOn = on }
    }
    private var record: AudioRecord? = null
    private var track: AudioTrack? = null
    private var jalan = false
    private class Filter(var freq: Double, var gainDb: Double) {
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
        var b0 = 1.0; var b1 = 0.0; var b2 = 0.0; var a1 = 0.0; var a2 = 0.0
        fun hitung(sr: Double) {
            val A = 10.0.pow(gainDb / 40.0)
            val w = 2 * PI * freq / sr
            val alpha = sin(w) / (2 * 0.9)
            val cw = cos(w)
            b0 = 1 + alpha * A; b1 = -2 * cw; b2 = 1 - alpha * A
            val a0 = 1 + alpha / A; a1 = -2 * cw; a2 = 1 - alpha / A
            b0 /= a0; b1 /= a0; b2 /= a0; a1 /= a0; a2 /= a0
            if (gainDb == 0.0) { b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0 }
        }
        fun proses(x: Double): Double {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y
        }
    }
    override fun onCreate() {
        super.onCreate()
        val chId = "capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(chId, "Capture", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val notif = NotificationCompat.Builder(this, chId).setContentTitle("Mixer 2CH").setContentText("Nangkap Suara").setSmallIcon(android.R.drawable.ic_media_play).build()
        startForeground(2, notif)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (mediaProjection == null && intent != null) {
                val code = intent.getIntExtra("code", -1)
                val data: Intent? = intent.getParcelableExtra("data")
                if (code != -1 && data != null) {
                    val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    mediaProjection = mpm.getMediaProjection(code, data)
                }
            }
            val proj = mediaProjection
            if (proj == null) { stopSelf(); return START_NOT_STICKY }
            mulaiTangkap(proj)
        } catch (e: Exception) {}
        return START_STICKY
    }
    private fun mulaiTangkap(proj: MediaProjection) {
        if (jalan) return
        jalan = true
        thread {
            try {
                val sr = 48000
                val ch = AudioFormat.CHANNEL_IN_STEREO
                val enc = AudioFormat.ENCODING_PCM_16BIT
                val bufSize = AudioRecord.getMinBufferSize(sr, ch, enc) * 2
                val config = AudioPlaybackCaptureConfiguration.Builder(proj).addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build()
                val format = AudioFormat.Builder().setSampleRate(sr).setChannelMask(ch).setEncoding(enc).build()
                record = AudioRecord.Builder().setAudioFormat(format).setBufferSizeInBytes(bufSize).setAudioPlaybackCaptureConfig(config).build()
                val outFormat = AudioFormat.Builder().setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).setEncoding(enc).build()
                val attr = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
                track = AudioTrack.Builder().setAudioAttributes(attr).setAudioFormat(outFormat).setBufferSizeInBytes(bufSize).setTransferMode(AudioTrack.MODE_STREAM).build()
                record?.startRecording()
                track?.play()
                val buf = ByteArray(bufSize)
                val fL = arrayOf(Filter(60.0, 0.0), Filter(250.0, 0.0), Filter(1000.0, 0.0), Filter(6000.0, 0.0))
                val fR = arrayOf(Filter(60.0, 0.0), Filter(250.0, 0.0), Filter(1000.0, 0.0), Filter(6000.0, 0.0))
                var lastGain = intArrayOf(99, 99, 99, 99)
                while (jalan) {
                    val r = record?.read(buf, 0, buf.size) ?: 0
                    if (r > 0) {
                        for (i in 0..3) {
                            val g = if (eqOn) levels[i] else 0
                            if (g != lastGain[i]) {
                                lastGain[i] = g
                                fL[i].gainDb = g.toDouble() * 1.5
                                fR[i].gainDb = g.toDouble() * 1.5
                                fL[i].hitung(sr.toDouble()); fR[i].hitung(sr.toDouble())
                            }
                        }
                        var i = 0
                        while (i + 3 < r) {
                            var sL = ((buf[i].toInt() and 0xFF) or (buf[i+1].toInt() shl 8)).toShort().toDouble() / 32768.0
                            var sR = ((buf[i+2].toInt() and 0xFF) or (buf[i+3].toInt() shl 8)).toShort().toDouble() / 32768.0
                            if (eqOn) { for (k in 0..3) { sL = fL[k].proses(sL); sR = fR[k].proses(sR) } }
                            sL = sL.coerceIn(-1.0, 1.0); sR = sR.coerceIn(-1.0, 1.0)
                            val vL = (sL * 32767).toInt(); val vR = (sR * 32767).toInt()
                            buf[i] = (vL and 0xFF).toByte(); buf[i+1] = ((vL shr 8) and 0xFF).toByte()
                            buf[i+2] = (vR and 0xFF).toByte(); buf[i+3] = ((vR shr 8) and 0xFF).toByte()
                            i += 4
                        }
                        track?.write(buf, 0, r)
                    }
                }
            } catch (e: Exception) {}
        }
    }
    override fun onDestroy() {
        jalan = false
        try { record?.stop(); record?.release(); track?.stop(); track?.release() } catch (e: Exception) {}
        super.onDestroy()
    }
    override fun onBind(i: Intent?): IBinder? { return null }
}
