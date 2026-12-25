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
import android.media.audiofx.Equalizer
import kotlin.concurrent.thread

class CaptureService : Service() {
    companion object {
        var eq: Equalizer? = null
        var levels = IntArray(5) { 0 }
        var eqOn = true
        var mediaProjection: MediaProjection? = null
        fun terapkan() {
            try {
                val e = eq ?: return
                if (!e.enabled) e.enabled = true
                for (b in 0 until e.numberOfBands) {
                    e.setBandLevel(b.toShort(), levels[b].coerceIn(-1500, 1500).toShort())
                }
            } catch (e: Exception) {}
        }
        fun setAktif(on: Boolean) {
            eqOn = on
            try { eq?.enabled = on } catch (e: Exception) {}
            if (on) terapkan()
        }
    }
    private var record: AudioRecord? = null
    private var track: AudioTrack? = null
    private var jalan = false
    override fun onCreate() {
        super.onCreate()
        val chId = "capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(chId, "Capture", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val notif = NotificationCompat.Builder(this, chId).setContentTitle("Mixer 2CH - Nangkap Suara").setContentText("Suara ditangkap, diolah, diter ke").setSmallIcon(android.R.drawable.ic_media_play).build()
        startForeground(2, notif)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (mediaProjection == null && intent != null) {
                val code = intent.getIntExtra("code", -1)
                val data: Intent? = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra("data", Intent::class.java) else @Suppress("DEPRECATION") intent.getParcelableExtra("data")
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
                try { eq = Equalizer(0, track!!.audioSessionId); eq?.enabled = true; terapkan() } catch (e: Exception) {}
                record?.startRecording()
                track?.play()
                val buf = ByteArray(bufSize)
                while (jalan) {
                    val r = record?.read(buf, 0, buf.size) ?: 0
                    if (r > 0) track?.write(buf, 0, r)
                }
            } catch (e: Exception) {}
        }
    }
    override fun onDestroy() {
        jalan = false
        try { record?.stop(); record?.release(); track?.stop(); track?.release(); eq?.release() } catch (e: Exception) {}
        super.onDestroy()
    }
    override fun onBind(i: Intent?): IBinder? { return null }
}
