package com.phaslab.mixer2ch
import android.app.Activity
import android.content.Intent
import android.media.*
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
  @Volatile var on = false
  @Volatile var volL = 1f
  @Volatile var volR = 1f
  @Volatile var limDb = -3f
  @Volatile var eqL = FloatArray(15){0f}
  @Volatile var eqR = FloatArray(15){0f}
  val freqs = floatArrayOf(25f,40f,63f,100f,160f,250f,400f,630f,1000f,1600f,2500f,4000f,6300f,10000f,16000f)
  var th: Thread? = null
  override fun onCreate(b: Bundle?) {
    super.onCreate(b)
    val lay = LinearLayout(this).apply{ orientation=LinearLayout.VERTICAL }
    val scr = ScrollView(this); scr.addView(lay)
    fun txt(s:String): TextView { val t=TextView(this); t.text=s; t.textSize=18f; t.setPadding(16,16,16,4); return t }
    fun sl(max:Int, init:Int, fn:(Int)->Unit): SeekBar { val s=SeekBar(this); s.max=max; s.progress=init; s.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{ override fun onProgressChanged(a:SeekBar?,v:Int,f:Boolean){fn(v)} override fun onStartTrackingTouch(a:SeekBar?){} override fun onStopTrackingTouch(a:SeekBar?){} }); return s }
    val btn = Button(this).apply{ text="▶ MULAI TANGKEP AUDIO HP" }
    btn.setOnClickListener{ val m=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager; startActivityForResult(m.createScreenCaptureIntent(),1001) }
    lay.addView(txt("MIXER 2CH PRO - EQ 2CH"))
    lay.addView(btn)
    lay.addView(txt("VOL CH L")); lay.addView(sl(100,100){volL=it/100f})
    lay.addView(txt("VOL CH R")); lay.addView(sl(100,100){volR=it/100f})
    lay.addView(txt("LIMITER")); lay.addView(sl(20,17){limDb=it-20f})
    lay.addView(txt("=== EQ CH L (15 BAND) ==="))
    for(i in 0..14){ lay.addView(txt("L - "+freqs[i].toInt()+" Hz")); lay.addView(sl(24,12){v->eqL[i]=v-12f}) }
    lay.addView(txt("=== EQ CH R (15 BAND) ==="))
    for(i in 0..14){ lay.addView(txt("R - "+freqs[i].toInt()+" Hz")); lay.addView(sl(24,12){v->eqR[i]=v-12f}) }
    lay.addView(txt("Geser EQ: tengah = 0dB, kanan = +12dB, kiri = -12dB"))
    setContentView(scr)
  }
  override fun onActivityResult(c:Int, r:Int, d:Intent?){ super.onActivityResult(c,r,d); if(c==1001 && r==RESULT_OK && d!=null) startCap(d) }
  fun startCap(d:Intent){
    if(on) return; on=true
    th=Thread{
      val p=(getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(RESULT_OK,d)
      val cfg=AudioPlaybackCaptureConfiguration.Builder(p).addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build()
      val fmt=AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(44100).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build()
      val rec=AudioRecord.Builder().setAudioFormat(fmt).setBufferSizeInBytes(16384).setAudioPlaybackCaptureConfig(cfg).build()
      val tf=AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(44100).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()
      val tr=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(tf).setBufferSizeInBytes(16384).setTransferMode(AudioTrack.MODE_STREAM).build()
      val fL=Array(15){Biquad()}; val fR=Array(15){Biquad()}
      rec.startRecording(); tr.play()
      val buf=ShortArray(2048)
      while(on){ val n=rec.read(buf,0,buf.size); if(n>0){ val lim=Math.pow(10.0,(limDb/20.0).toDouble()).toFloat(); for(i
