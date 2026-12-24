package com.phaslab.mixer2ch

import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private var running = false
    private var volL = 0.8f
    private var volR = 0.8f
    private var rec: AudioRecord? = null
    private var track: AudioTrack? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
        }
        val title = TextView(this).apply { text = "MIXER 2CH PRO"; textSize = 24f }
        lay.addView(title)
        fun slider(label: String, onChange: (Float) -> Unit) {
            val t = TextView(this).apply { text = label; textSize = 18f }
            lay.addView(t)
            val s = SeekBar(this).apply {
                max = 100
                progress = 80
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) { onChange(p / 100f) }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            lay.addView(s)
        }
        slider("VOL CH L") { volL = it }
        slider("VOL CH R") { volR = it }
        val btn = Button(this).apply {
            text = "START MIXER"
            setOnClickListener {
                if (!running) {
                    if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 1)
                        return@setOnClickListener
                    }
                    running = true
                    text = "STOP MIXER"
                    startAudio()
                } else {
                    running = false
                    text = "START MIXER"
                    stopAudio()
                }
            }
        }
        lay.addView(btn)
        setContentView(lay)
    }

    private fun startAudio() {
        thread {
            try {
                val sr = 44100
                val buf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
                rec = AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT, buf)
                track = AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT, buf, AudioTrack.MODE_STREAM)
                rec?.startRecording()
                track?.play()
                val data = ShortArray(buf / 2)
                while (running) {
                    val n = rec?.read(data, 0, data.size) ?: 0
                    if (n > 0) {
                        for (i in 0 until n step 2) {
                            if (i < data.size) data[i] = (data[i] * volL).toInt().toShort()
                            if (i + 1 < data.size) data[i + 1] = (data[i + 1] * volR).toInt().toShort()
                        }
                        track?.write(data, 0, n)
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun stopAudio() {
        try { rec?.stop(); rec?.release(); track?.stop(); track?.release() } catch (e: Exception) {}
        rec = null
        track = null
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Ijin mic diijinkan, pencet START maneh", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        running = false
        stopAudio()
        super.onDestroy()
    }
}
