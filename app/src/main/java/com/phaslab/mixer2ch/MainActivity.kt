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
  var tvStatus: TextView? = null
  fun stat(s:String){ runOnUiThread{ tvStatus?.text="STATUS: "+s } }
  override fun onCreate(b: Bundle?) {
    super.onCreate(b)
    val lay = LinearLayout(this).apply{ orientation=LinearLayout.VERTICAL }
    val scr = ScrollView(this); scr.addView(lay)
    fun txt(s:String): TextView { val t=TextView(this); t.text=s; t.textSize=18f; t.setPadding(16,16,16,4); return t }
    fun sl(max:Int, init:Int, fn:(Int)->Unit): SeekBar { val s=SeekBar(this); s.max=max; s.progress=init; s.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{ override fun onProgressChanged(a:SeekBar?,v:Int,f:Boolean){fn(v)} override fun onStartTrackingTouch(a:SeekBar?){} override fun onStopTrackingTouch(a:SeekBar?){} }); return s }
    val btn = Button(this).apply{ text="▶ MULAI TANGKEP AUDIO HP" }
    btn.setOnClickListener{ try{ startForegroundService(Intent(this, CaptureService::class.java)) }catch(e:Exception){}; val m=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager; startActivityForResult(m.createScreenCaptureIntent(),1001) }
    tvStatus = txt("STATUS: DURUNG MULAI")
    lay.addView(txt("MIXER 2CH PRO - EQ 2CH"))
    lay.addView(btn)
    lay.addView(tvStatus)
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
  override fun onActivityResult(c:Int, r:Int, d:Intent?){ super.onActivityResult(c,r,d); if(c==1001 && r==RESULT_OK && d!=null) startCap(d) else stat("IZIN DITOLAK") }
  fun startCap(d:Intent){
    if(on) return; on=true
    th=Thread{
      try{
        val p=(getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(RESULT_OK,d)
        val cfg=AudioPlaybackCaptureConfiguration.Builder(p).addMatchingUsage(AudioAttributes.USAGE_MEDIA).addMatchingUsage(AudioAttributes.USAGE_GAME).addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).addMatchingUsage(AudioAttributes.USAGE_ALARM).build()
        val fmt=AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(44100).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build()
        val minBuf=AudioRecord.getMinBufferSize(44100, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        val rec=AudioRecord.Builder().setAudioFormat(fmt).setBufferSizeInBytes(if(minBuf>0) minBuf*2 else 16384).setAudioPlaybackCaptureConfig(cfg).build()
        if(rec.state!=AudioRecord.STATE_INITIALIZED){ stat("ERROR AudioRecord gagal - HP ora support capture"); on=false; return@Thread }
        val tf=AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(44100).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build()
        val tr=AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(tf).setBufferSizeInBytes(16384).setTransferMode(AudioTrack.MODE_STREAM).build()
        if(tr.state!=AudioTrack.STATE_INITIALIZED){ stat("ERROR AudioTrack gagal"); rec.release(); on=false; return@Thread }
        val fL=Array(15){Biquad()}; val fR=Array(15){Biquad()}
        rec.startRecording(); tr.play()
        stat("WES NYAMBUNG, LAGU O DI-PLAY")
        val buf=ShortArray(2048)
        var noSound=0
        while(on){ val n=rec.read(buf,0,buf.size); if(n>0){ var sum=0L; for(i in 0..n-1 step 2){ sum+=Math.abs(buf[i].toInt()) }; if(sum<100) noSound++ else noSound=0; if(noSound==100) stat("ORA ONO SUARA KECEKEL - APLIKASI LAGU NGE-BLOCK / DURUNG PLAY"); if(noSound>100) noSound=101; val lim=Math.pow(10.0,(limDb/20.0).toDouble()).toFloat(); for(i in 0..n-1 step 2){ var sL=buf[i]/32768f; var sR=buf[i+1]/32768f; for(k in 0..14){ fL[k].setPeaking(freqs[k],eqL[k]); fR[k].setPeaking(freqs[k],eqR[k]); sL=fL[k].process(sL); sR=fR[k].process(sR) }; sL*=volL; sR*=volR; if(sL>lim)sL=lim; if(sL<-lim)sL=-lim; if(sR>lim)sR=lim; if(sR<-lim)sR=-lim; buf[i]=(sL*32767).toInt().toShort(); buf[i+1]=(sR*32767).toInt().toShort() }; tr.write(buf,0,n) } }
        try{ rec.stop() }catch(e:Exception){}; rec.release(); try{ tr.stop() }catch(e:Exception){}; tr.release()
      }catch(e:Exception){ on=false; stat("ERROR: "+(e.message?:"unknown")+" - "+e.javaClass.simpleName) }
    }; th?.start()
  }
  class Biquad{ var a0=1f; var a1=0f; var a2=0f; var b1=0f; var b2=0f; var x1=0f; var x2=0f; var y1=0f; var y2=0f; fun setPeaking(f:Float,g:Float){ if(g==0f){a0=1f;a1=0f;a2=0f;b1=0f;b2=0f;return}; val A=Math.pow(10.0,(g/40.0).toDouble()).toFloat(); val w=(2*Math.PI*f/44100).toDouble(); val cs=Math.cos(w).toFloat(); val sn=Math.sin(w).toFloat(); val al=sn/2f; val b0=1+al*A; val b1v=-2*cs; val b2v=1-al*A; val a0v=1+al/A; val a1v=-2*cs; val a2v=1-al/A; a0=b0/a0v; a1=b1v/a0v; a2=b2v/a0v; b1=a1v/a0v; b2=a2v/a0v }; fun process(x:Float):Float{ val y=a0*x+a1*x1+a2*x2-b1*y1-b2*y2; x2=x1; x1=x; y2=y1; y1=y; return y } }
}
