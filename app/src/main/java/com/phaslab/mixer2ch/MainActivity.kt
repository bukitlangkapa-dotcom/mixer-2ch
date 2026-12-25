package com.phaslab.mixer2ch

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.*
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.Equalizer
import android.os.Build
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
    private var isPotrait = true
    private var statusText: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isPotrait = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try{
            val it = Intent(this, EqService::class.java)
            if(Build.VERSION.SDK_INT >= 26) startForegroundService(it) else startService(it)
        }catch(e: Exception){}
        val session = intent?.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0) ?: 0
        try{
            if(session != 0){ eq = Equalizer(0, session); eq?.enabled = true }
            else { eq = EqService.eq; if(eq == null){ eq = Equalizer(0, 0); eq?.enabled = true } }
        }catch(e: Exception){}
        val scrollV = ScrollView(this).apply{ layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT); setBackgroundColor(Color.parseColor("#0F0F10")) }
        val main = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(6,6,6,6); layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        val head = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        head.addView(TextView(this).apply{ text = "Mixer 2CH - EQ GLOBAL OTOMATIS"; setTextColor(Color.WHITE); textSize = 13f; setTypeface(null, Typeface.BOLD) })
        head.addView(TextView(this).apply{ text = "  Flat / User  "; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#222222")); setPadding(8,6,8,6) })
        head.addView(TextView(this).apply{ text = "48 kHz ACTIVE"; setTextColor(Color.parseColor("#FF8C00")); gravity = Gravity.END })
        main.addView(head)
        statusText = TextView(this).apply{ text = "EQ GLOBAL AKTIF - Sumber suara seko aplikasi opo ae langsung keolah. Ojo hapus notifikasi neng nduwur."; setTextColor(Color.parseColor("#00FF88")); textSize = 11f; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#222222")) }
        main.addView(statusText)
        val chL = makeChannel("CH L","LEFT", eqL, true)
        val mast = makeMaster()
        val chR = makeChannel("CH R","RIGHT", eqR, false)
        if(isPotrait){
            chL.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            mast.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            chR.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            main.addView(chL); main.addView(mast); main.addView(chR)
        } else {
            val row = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
            chL.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            mast.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.38f)
            chR.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(chL); row.addView(mast); row.addView(chR)
            main.addView(row)
        }
        scrollV.addView(main)
        setContentView(scrollV)
    }

    private fun makeChannel(ch: String, sub: String, list: MutableList<FaderTegak>, isLeft: Boolean): LinearLayout {
        val col = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(4,4,4,4); setBackgroundColor(Color.parseColor("#17171A")) }
        col.addView(TextView(this).apply{ text = ch + " - " + sub; setTextColor(Color.WHITE); textSize = 15f; setTypeface(null, Typeface.BOLD) })
        val eqWrap = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        val skala = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        skala.addView(TextView(this).apply{ text = "+12 | +6 | 0 | -6 | -12"; setTextColor(Color.parseColor("#AAAAAA")); textSize = 7f; gravity = Gravity.CENTER })
        eqWrap.addView(skala)
        val eqRow = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
        for(i in freqs.indices){
            val v = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0,0,0,0); layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            v.addView(TextView(this).apply{ text = freqs[i]; setTextColor(Color.parseColor("#AAAAAA")); textSize = 7f; gravity = Gravity.CENTER })
            val lab = TextView(this).apply{ text = "0"; setTextColor(Color.parseColor("#FF8C00")); textSize = 7f; gravity = Gravity.CENTER }
            v.addView(lab)
            val fader = FaderTegak(this)
            fader.onGeser = { p ->
                val db = p - 12
                lab.text = if(db >= 0) "+$db" else "$db"
                try{
                    val e = eq ?: EqService.eq
                    val bands = e?.numberOfBands ?: 5
                    val band = (i * bands / 15).toShort()
                    e?.setBandLevel(band, (db*100).toShort())
                    EqService.levels[band.toInt()] = db * 100
                    EqService.terapkan()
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
            val kr = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) }
            for(c in 0..5){
                val idx = r*6+c
                val kv = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(1,4,1,4) }
                kv.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                val knop = KnopPuter(this)
                val vlab = TextView(this).apply{ text = knobVals[idx]; setTextColor(Color.parseColor("#FF8C00")); textSize = 6f; gravity = Gravity.CENTER }
                knop.onPutar = { v ->
                    val db = ((v - 0.5f) * 24).toInt()
                    vlab.text = if(knobNames[idx].contains("Gain")) (if(db >= 0) "+$db dB" else "$db dB") else knobVals[idx]
                    try{
                        if(knobNames[idx].contains("Gain")){
                            val band = when(knobNames[idx]){ "LF Gain" -> 1; "LMF Gain" -> 4; "HMF Gain" -> 7; else -> 10 }
                            eq?.setBandLevel(band.toShort(), (db*100).toShort())
                            EqService.levels[band] = db * 100
                            EqService.terapkan()
                        }
                    }catch(e: Exception){}
                }
                kv.addView(knop)
                kv.addView(TextView(this).apply{ text = knobNames[idx]; setTextColor(Color.WHITE); textSize = 6f; gravity = Gravity.CENTER })
                kv.addView(vlab)
                kr.addView(kv)
            }
            col.addView(kr)
        }
        col.addView(TextView(this).apply{ text = "Master Volume OUT " + if(isLeft) "L" else "R"; setTextColor(Color.WHITE); textSize = 10f })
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
        val m = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(4,4,4,4); setBackgroundColor(Color.parseColor("#1E1E22")); gravity = Gravity.CENTER_HORIZONTAL }
        val linkBtn = Button(this).apply{ text = "L/R LINK"; setBackgroundColor(Color.parseColor("#FF8C00")); setTextColor(Color.BLACK); textSize = 10f }
        linkBtn.setOnClickListener{ linked = !linked; linkBtn.text = if(linked) "L/R LINK" else "INDEP" }
        m.addView(TextView(this).apply{ text = "INDEP  L/R LINK"; setTextColor(Color.WHITE); textSize = 8f; gravity = Gravity.CENTER })
        m.addView(linkBtn)
        m.addView(TextView(this).apply{ text = "CLIP - PEAK - SIG"; setTextColor(Color.parseColor("#FF4444")); textSize = 10f; setTypeface(null, Typeface.BOLD) })
        vuText = TextView(this).apply{ text = "L VU R - -6.2 dB - -6.0 dB"; setTextColor(Color.parseColor("#00FF88")); gravity = Gravity.CENTER; textSize = 9f }
        m.addView(vuText)
        m.addView(TextView(this).apply{ text = "MONITOR - PHASE LAB"; setTextColor(Color.WHITE); gravity = Gravity.CENTER; textSize = 9f })
        val eqBtn = Button(this).apply{ text = "EQ ON"; setBackgroundColor(Color.parseColor("#00AA55")); setTextColor(Color.WHITE); textSize = 10f }
        eqBtn.setOnClickListener{
            val on = !EqService.eqOn
            EqService.setAktif(on)
            try{ eq?.enabled = on }catch(e: Exception){}
            if(on){ eqBtn.text = "EQ ON"; eqBtn.setBackgroundColor(Color.parseColor("#00AA55")); statusText?.text = "EQ GLOBAL AKTIF - Sumber suara seko aplikasi opo ae langsung keolah." }
            else { eqBtn.text = "EQ OFF"; eqBtn.setBackgroundColor(Color.parseColor("#AA2222")); statusText?.text = "EQ DIPATENI - Suara balik normal." }
        }
        m.addView(eqBtn)
        val muteBtn = Button(this).apply{ text = "MUTE"; setBackgroundColor(Color.parseColor("#332200")); setTextColor(Color.parseColor("#FF8C00")); textSize = 10f }
        muteBtn.setOnClickListener{
            muted = !muted
            try{
                if(muted){ audio?.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0); muteBtn.text = "UNMUTE" }
                else { val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15; audio?.setStreamVolume(AudioManager.STREAM_MUSIC, (lastVol * max / 100), 0); muteBtn.text = "MUTE" }
            }catch(e: Exception){}
        }
        m.addView(muteBtn)
        val resetBtn = Button(this).apply{ text = "RESET FLAT"; setBackgroundColor(Color.parseColor("#222222")); setTextColor(Color.WHITE); textSize = 10f }
        resetBtn.setOnClickListener{
            try{ val n = eq?.numberOfBands ?: 0; for(b in 0 until n) eq?.setBandLevel(b.toShort(), 0) }catch(e: Exception){}
            for(s in eqL) s.aturNilai(12)
            for(s in eqR) s.aturNilai(12)
            for(i in EqService.levels.indices) EqService.levels[i] = 0
        }
        m.addView(resetBtn)
        return m
    }
}

class FaderTegak(ctx: Context) : View(ctx) {
    var nilai = 12
    var onGeser: ((Int) -> Unit)? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init{ layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, 150, 1f) }
    fun aturNilai(v: Int){ nilai = v; invalidate() }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val cx = width/2f
        p.color = Color.parseColor("#333333"); p.style = Paint.Style.FILL
        c.drawRoundRect(RectF(cx-4f, 8f, cx+4f, height-8f), 4f, 4f, p)
        p.color = Color.parseColor("#FF8C00"); p.style = Paint.Style.FILL
        val y = height - 8f - (nilai/24f)*(height-16f)
        c.drawRoundRect(RectF(cx-4f, y, cx+4f, height-8f), 4f, 4f, p)
        p.color = Color.parseColor("#E0E0E0")
        c.drawRoundRect(RectF(cx-13f, y-10f, cx+13f, y+10f), 5f, 5f, p)
        p.color = Color.parseColor("#888888"); p.strokeWidth = 2f; p.style = Paint.Style.STROKE
        c.drawLine(cx-9f, y, cx+9f, y, p)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if(e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE){
            val v = (24 - ((e.y - 8f)/(height-16f)*24f)).toInt()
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
    init{ layoutParams = LinearLayout.LayoutParams(68,68) }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val cx = width/2f; val cy = height/2f; val r = width/2f - 6f
        p.color = Color.parseColor("#2A2A2E"); p.style = Paint.Style.FILL; c.drawCircle(cx,cy,r,p)
        p.color = Color.parseColor("#555555"); p.style = Paint.Style.STROKE; p.strokeWidth = 2f; c.drawCircle(cx,cy,r,p)
        val ang = Math.toRadians((-135.0 + value*270.0))
        val x2 = (cx + Math.sin(ang)*r*0.75f).toFloat(); val y2 = (cy - Math.cos(ang)*r*0.75f).toFloat()
        p.color = Color.parseColor("#FF8C00"); p.strokeWidth = 5f; p.strokeCap = Paint.Cap.ROUND; c.drawLine(cx,cy,x2,y2,p)
        p.color = Color.WHITE; p.style = Paint.Style.FILL; c.drawCircle(cx,cy,6f,p)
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
