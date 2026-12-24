package com.phaslab.mixer2ch
import android.Manifest
import android.content.pm.PackageManager
import android.media.*
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
  private var running = false
  private var vol1 = 0.8f; private var vol2 = 0.8f; private var master = 0.8f
  private lateinit var status: TextView
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40,40,40,40) }
    val title = TextView(this).apply { text = "MIXER 2CH PRO"; textSize = 26f }
    status = TextView(this).apply { text = "Status: STOP"; textSize = 18f }
    fun slider(label: String, onChange: (Float)->Unit): LinearLayout {
      val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
      val t = TextView(this).apply { text = label; textSize = 18f }
      val s = SeekBar(this).apply { max = 100; progress = 80; setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
        override fun onProgressChanged(a: SeekBar?, p: Int, u: Boolean){ onChange(p/100f) }
        override fun onStartTrackingTouch(a: SeekBar?){}; override fun onStopTrackingTouch(a: SeekBar?){} }) }
      l.addView(t); l.addView(s); return l
    }
    val btn = Button(this).apply { text = "START MIXER" }
    btn.setOnClickListener {
      if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1); return@setOnClickListener
      }
      if (!running) { running = true; btn.text = "STOP MIXER"; status.text = "Status: LIVE - CH1 + CH2"; startAudio() }
      else { running = false; btn.text = "START MIXER"; status.text = "Status: STOP" }
    }
    lay.addView(title); lay.addView(status)
    lay.addView(slider("CH 1 - MIC / INPUT 1") { vol1 = it })
    lay.addView(slider("CH 2 - INPUT 2") { vol2 = it })
    lay.addView(slider("MASTER") { master = it })
    lay.addView(btn)
    setContentView(lay)
  }
  private fun startAudio() {
    thread {
      val sr = 44100; val bufSize = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
      val rec = AudioRecord(MediaRecorder.AudioSource.MIC, sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize)
      val track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setAudioFormat(AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setBufferSizeInBytes(bufSize).setTransferMode(AudioTrack.MODE_STREAM).build()
      val buf = ShortArray(bufSize/2)
      rec.startRecording(); track.play()
      while (running) {
        val n = rec.read(buf, 0, buf.size)
        if (n > 0) { for (i in 0 until n) { val v = (buf[i] * vol1 * master).toInt().coerceIn(-32768,32767); buf[i] = v.toShort() }; track.write(buf, 0, n) }
      }
      rec.stop(); rec.release(); track.stop(); track.release()
    }
  }
}
