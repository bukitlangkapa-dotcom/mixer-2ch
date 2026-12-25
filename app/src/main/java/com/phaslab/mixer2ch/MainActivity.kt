package com.phaslab.mixer2ch

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.audiofx.Equalizer
import android.os.Bundle
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private var eq: Equalizer? = null
    private var audio: AudioManager? = null
    private var linked = true
    private var muted = false
    private var lastVol = 70
    private val freqs = listOf("20","31","40","63","80","125","250","630","1K","1.6K","2.5K","4K","6.3K","10K","16K")
    private val knobNames = listOf("HPF","LPF","LF Gain","LF Freq","LMF Gain","LMF Q","LMF Freq","HMF Gain","HMF Q","HMF Freq","HF Gain","HF Freq")
    private val knobVals = listOf("20 Hz","20 kHz","0.0 dB","80 Hz","0.0 dB","1.0","800 Hz","0.0 dB","1.0","2.5 kHz","0.0 dB","8 kHz")
    private val eqL = mutableListOf<FaderTegak>()
    private val eqR = mutableListOf<FaderTegak>()
    private var vuText: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try{ eq = Equalizer(0, 0); eq?.enabled = true }catch(e: Exception){}
        val scrollV = ScrollView(this).apply{ setBackgroundColor(Color.parseColor("#0F0F10")) }
        val scrollH = HorizontalScrollView(this)
        val main = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(12,12,12,12) }
        val head = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(TextView(this).apply{ text = "Mixer 2CH - 2-CHANNEL STEREO EQUALIZER"; setTextColor(Color.WHITE); textSize = 16f; setTypeface(null, Typeface.BOLD) })
        head.addView(TextView(this).apply{ text = "  Preset: Flat / User  "; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#222222")); setPadding(12,8,12,8) })
        head.addView(TextView(this).apply{ text = "48 kHz / 24-bit ACTIVE"; setTextColor(Color.parseColor("#FF8C00")); gravity = Gravity.END })
        main.addView(head)
        val row = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
        val chL = makeChannel("CH L","LEFT", eqL, true); chL.layoutParams = LinearLayout.LayoutParams(720, LinearLayout.LayoutParams.WRAP_CONTENT)
        val mast = makeMaster(); mast.layoutParams = LinearLayout.LayoutParams(280, LinearLayout.LayoutParams.WRAP_CONTENT)
        val chR = makeChannel("CH R","RIGHT", eqR, false); chR.layoutParams = LinearLayout.LayoutParams(720, LinearLayout.LayoutParams.WRAP_CONTENT)
        row.addView(chL); row.addView(mast); row.addView(chR)
        main.addView(row)
        scrollH.addView(main); scrollV.addView(scrollH)
        setContentView(scrollV)
    }

    private fun makeChannel(ch: String, sub: String, list: MutableList<FaderTegak>, isLeft: Boolean): LinearLayout {
        val col = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#17171A")) }
        col.addView(TextView(this).apply{ text = ch + " - " + sub; setTextColor(Color.WHITE); textSize = 18f; setTypeface(null, Typeface.BOLD) })
        val eqWrap = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val skala = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        skala.addView(TextView(this).apply{ text = "+12 | +6 | 0 | -6 | -12"; setTextColor(Color.parseColor("#AAAAAA")); textSize = 9f; gravity = Gravity.CENTER })
        eqWrap.addView(skala)
        val eqRow = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        for(i in freqs.indices){
            val v = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(1,0,1,0) }
            v.addView(TextView(this).apply{ text = freqs[i]; setTextColor(Color.parseColor("#AAAAAA")); textSize = 8f; gravity = Gravity.CENTER })
            val lab = TextView(this).apply{ text = "0 dB"; setTextColor(Color.parseColor("#FF8C00")); textSize = 8f; gravity = Gravity.CENTER }
            v.addView(lab)
            val fader = FaderTegak(this)
            fader.onGeser = { p ->
                val db = p - 12
                lab.text = if(db >= 0) "+$db" else "$db"
                try{
                    val bands = eq?.numberOfBands ?: 5
                    val band = (i * bands / 15).toShort()
                    eq?.setBandLevel(band, (db*100).toShort())
                    if(linked){
                        if(isLeft){ if(eqR.size > i) eqR[i].aturNilai(p) } else { if(eqL.size > i) eqL[i].aturNilai(p) }
                    }
                    vuText?.text = "L VU R - $db dB"
                }catch(e: Exception){}
            }
            list.add(fader)
            v.addView(fader)
            eqRow.addView(v)
        }
        eqWrap.addView(eqRow)
        col.addView(eqWrap)
        for(r in 0..1){
            val kr = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            for(c in 0..5){
                val idx = r*6+c
                val kv = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(2,6,2,6) }
                val knop = KnopPuter(this)
                val vlab = TextView(this).apply{ text = knobVals[idx]; setTextColor(Color.parseColor("#FF8C00")); textSize = 7f; gravity = Gravity.CENTER }
                knop.onPutar = { v ->
                    val db = ((v - 0.5f) * 24).toInt()
                    vlab.text = if(knobNames[idx].contains("Gain")) (if(db >= 0) "+$db dB" else "$db dB") else knobVals[idx]
                    try{
                        if(knobNames[idx].contains("Gain")){
                            val band = when(knobNames[idx]){ "LF Gain" -> 1; "LMF Gain" -> 4; "HMF Gain" -> 7; else -> 10 }
                            eq?.setBandLevel(band.toShort(), (db*100).toShort())
                        }
                    }catch(e: Exception){}
                }
                kv.addView(knop)
                kv.addView(TextView(this).apply{ text = knobNames[idx]; setTextColor(Color.WHITE); textSize = 7f; gravity = Gravity.CENTER })
                kv.addView(vlab)
                kr.addView(kv)
            }
            col.addView(kr)
        }
        col.addView(TextView(this).apply{ text = "Master Volume OUT " + if(isLeft) "L" else "R"; setTextColor(Color.WHITE); textSize = 11f })
        val vol = SeekBar(this).apply{ max = 100; progress = 70 }
        vol.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean){
                try{
                    val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
                    audio?.setStreamVolume(AudioManager.STREAM_MUSIC, (p * max / 100), 0)
                    vuText?.text = "L VU R - $p"
                }catch(e: Exception){}
            }
            override fun onStartTrackingTouch(s: SeekBar?){}
            override fun onStopTrackingTouch(s: SeekBar?){}
        })
        col.addView(vol)
        col.addView(TextView(this).apply{ text = "-3.0 dB"; setTextColor(Color.parseColor("#FF8C00")); setTypeface(null, Typeface.BOLD) })
        return col
    }

    private fun makeMaster(): LinearLayout {
        val m = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#1E1E22")); gravity = Gravity.CENTER_HORIZONTAL }
        val linkBtn = Button(this).apply{ text = "L/R LINK"; setBackgroundColor(Color.parseColor("#FF8C00")); setTextColor(Color.BLACK) }
        linkBtn.setOnClickListener{ linked = !linked; linkBtn.text = if(linked) "L/R LINK" else "INDEP" }
        m.addView(TextView(this).apply{ text = "INDEP  L/R LINK"; setTextColor(Color.WHITE); textSize = 9f; gravity = Gravity.CENTER })
        m.addView(linkBtn)
        m.addView(TextView(this).apply{ text = "CLIP - PEAK - SIG"; setTextColor(Color.parseColor("#FF4444")); textSize = 11f; setTypeface(null, Typeface.BOLD) })
        vuText = TextView(this).apply{ text = "L VU R - -6.2 dB - -6.0 dB"; setTextColor(Color.parseColor("#00FF88")); gravity = Gravity.CENTER; textSize = 10f }
        m.addView(vuText)
        m.addView(TextView(this).apply{ text = "MONITOR - PHASE LAB"; setTextColor(Color.WHITE); gravity = Gravity.CENTER; textSize = 10f })
        val muteBtn = Button(this).apply{ text = "MUTE"; setBackgroundColor(Color.parseColor("#332200")); setTextColor(Color.parseColor("#FF8C00")) }
        muteBtn.setOnClickListener{
            muted = !muted
            try{
                if(muted){ audio?.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0); muteBtn.text = "UNMUTE" }
                else { val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15; audio?.setStreamVolume(AudioManager.STREAM_MUSIC, (lastVol * max / 100), 0); muteBtn.text = "MUTE" }
            }catch(e: Exception){}
        }
        m.addView(muteBtn)
        val resetBtn = Button(this).apply{ text = "RESET FLAT"; setBackgroundColor(Color.parseColor("#222222")); setTextColor(Color.WHITE) }
        resetBtn.setOnClickListener{
            try{ val n = eq?.numberOfBands ?: 0; for(b in 0 until n) eq?.setBandLevel(b.toShort(), 0) }catch(e: Exception){}
            for(s in eqL) s.aturNilai(12)
            for(s in eqR) s.aturNilai(12)
        }
        m.addView(resetBtn)
        return m
    }
}

class FaderTegak(ctx: Context) : View(ctx) {
    var nilai = 12
    var onGeser: ((Int) -> Unit)? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init{ layoutParams = LinearLayout.LayoutParams(40, 180) }
    fun aturNilai(v: Int){ nilai = v; invalidate() }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val cx = width/2f
        p.color = Color.parseColor("#333333"); p.style = Paint.Style.FILL
        c.drawRoundRect(RectF(cx-5f, 10f, cx+5f, height-10f), 5f, 5f, p)
        p.color = Color.parseColor("#FF8C00"); p.style = Paint.Style.FILL
        val y = height - 10f - (nilai/24f)*(height-20f)
        c.drawRoundRect(RectF(cx-5f, y, cx+5f, height-10f), 5f, 5f, p)
        p.color = Color.parseColor("#E0E0E0")
        c.drawRoundRect(RectF(cx-18f, y-12f, cx+18f, y+12f), 6f, 6f, p)
        p.color = Color.parseColor("#888888"); p.strokeWidth = 2f; p.style = Paint.Style.STROKE
        c.drawLine(cx-12f, y, cx+12f, y, p)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if(e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE){
            val v = (24 - ((e.y - 10f)/(height-20f)*24f)).toInt()
            val vv = if(v < 0) 0 else if(v > 24) 24 else v
            if(vv != nilai){ nilai = vv; onGeser?.invoke(vv); invalidate() }
            return true
        }
        return super.onTouchEvent(e)
    }
}

class KnopPuter(ctx: Context) : View(ctx) {
    var value = 0.5f
    var onPutar: ((Float) -> Unit)? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init{ layoutParams = LinearLayout.LayoutParams(100,100) }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val cx = width/2f; val cy = height/2f; val r = width/2f - 8f
        p.color = Color.parseColor("#2A2A2E"); p.style = Paint.Style.FILL; c.drawCircle(cx,cy,r,p)
        p.color = Color.parseColor("#555555"); p.style = Paint.Style.STROKE; p.strokeWidth = 3f; c.drawCircle(cx,cy,r,p)
        val ang = Math.toRadians((-135.0 + value*270.0))
        val x2 = (cx + Math.sin(ang)*r*0.75f).toFloat(); val y2 = (cy - Math.cos(ang)*r*0.75f).toFloat()
        p.color = Color.parseColor("#FF8C00"); p.strokeWidth = 7f; p.strokeCap = Paint.Cap.ROUND; c.drawLine(cx,cy,x2,y2,p)
        p.color = Color.WHITE; p.style = Paint.Style.FILL; c.drawCircle(cx,cy,8f,p)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if(e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE){
            try{
                val dx = e.x - width/2f; val dy = e.y - height/2f
                var a = Math.toDegrees(Math.atan2(dx.toDouble(), (-dy).toDouble())).toFloat()
                var v = (a + 135f) / 270f
                if(v < 0f) v = 0f; if(v > 1f) v = 1f
                if(e.action == MotionEvent.ACTION_DOWN || Math.abs(v - value) < 0.4f){ value = v; onPutar?.invoke(v); invalidate() }
            }catch(err: Exception){}
            return true
        }
        return super.onTouchEvent(e)
    }
}
