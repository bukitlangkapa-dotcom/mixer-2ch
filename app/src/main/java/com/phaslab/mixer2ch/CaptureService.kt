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
        val notif = NotificationCompat.Builder(this, chId).setContentTitle("Mixer 2CH - Nangkap Suara").setContentText("Suara ditangkap, diolah, diter ke").setSmallIcon(android.R.drawable.ic_media_play).build()
        startForeground(2, notif)
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (mediaProjection
