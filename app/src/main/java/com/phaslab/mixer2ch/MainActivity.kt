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
    private var isPotrait = true
    private var statusText: TextView? = null
    private var vuText: TextView? = null
    private val bandMap = listOf(0, 1, 2, 4)
    private val namaEfek = listOf("SUB", "LOW", "MID", "HIGH")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isPotrait = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try{
            val it = Intent(this, EqService::class.java)
            if(Build.VERSION.SDK_INT >= 26) startForegroundService(it) else startService(it)
        }catch(e: Exception){}
        try{
            eq = EqService.eq
            if(eq == null){ eq = Equalizer(0, 0); eq?.enabled = true }
        }catch(e: Exception){}
        val scrollV = ScrollView(this).apply{ layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT); setBackgroundColor(Color.parseColor("#0F0F10")) }
        val main = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(6,6,6,6); layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        main.addView(TextView(this).apply{ text = "Mixer 2CH - TECNO ANDROID 16"; setTextColor(Color.WHITE); textSize = 14f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER })
        statusText = TextView(this).apply{ text = "EQ GLOBAL AKTIF - SUB / LOW / MID / HIGH pisah L/R"; setTextColor(Color.parseColor("#00FF88")); textSize = 11f; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#222222")); gravity = Gravity.CENTER }
        main.addView(statusText)
        val chL = makeChannel("CH L - LEFT")
        val mast = makeMaster()
        val chR = makeChannel("CH R - RIGHT")
        if(isPotrait){
            main.addView(chL); main.addView(mast); main.addView(chR)
        } else {
            val row = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
            chL.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            mast.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.4f)
            chR.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(chL); row.addView(mast); row.addView(chR)
            main.addView(row)
        }
        scrollV.addView(main)
        setContentView(scrollV)
    }

    // Nek ono aplikasi liyo ngirim session anyar, langsung ditampani
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        try{
            val s = intent?.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0) ?: 0
            if(s != 0){
                eq = Equalizer(0, s)
                eq?.enabled = true
                statusText?.text = "OTOMATIS NYAMBUNG - Session: $s"
                EqService.terapkan()
            }
        }catch(e: Exception){}
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        EqService.setAktif(true)
        EqService.terapkan()
    }

    private fun makeChannel(judul: String): LinearLayout {
        val col = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#17171A")) }
        col.addView(TextView(this).apply{ text = judul; setTextColor(Color.WHITE); textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER })
        for(i in namaEfek.indices){
            col.addView(TextView(this).apply{ text = namaEfek[i]; setTextColor(Color.parseColor("#FF8C00")); textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(0,10,0,2) })
            val row = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            val freqBox = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            val freqLab = TextView(this).apply{ text = when(i){ 0 -> "40 Hz"; 1 -> "120 Hz"; 2 -> "1 kHz"; else -> "8 kHz" }; setTextColor(Color.WHITE); textSize = 11f; gravity = Gravity.CENTER }
            val knopFreq = KnopPuter(this)
            knopFreq.onPutar = { v ->
                freqLab.text = when(i){
                    0 -> "${(20 + v*80).toInt()} Hz"
                    1 -> "${(80 + v*320).toInt()} Hz"
                    2 -> "${(400 + v*2600).toInt()} Hz"
                    else -> "${(4 + v*12).toInt()} kHz"
                }
            }
            freqBox.addView(knopFreq)
            freqBox.addView(TextView(this).apply{ text = "FREQ"; setTextColor(Color.parseColor("#AAAAAA")); textSize = 10f; gravity = Gravity.CENTER })
            freqBox.addView(freqLab)
            val gainBox = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            val gainLab = TextView(this).apply{ text = "0 dB"; setTextColor(Color.parseColor("#FF8C00")); textSize = 11f; gravity = Gravity.CENTER }
            val knopGain = KnopPuter(this)
            knopGain.onPutar = { v ->
                val db = ((v - 0.5f) * 24).toInt()
                gainLab.text = if(db >= 0) "+$db dB" else "$db dB"
                vuText?.text = "$judul ${namaEfek[i]} : $db dB"
                try{
                    val band = bandMap[i]
                    val e = eq ?: EqService.eq
                    e?.setBandLevel(band.toShort(), (db*100).toShort())
                    EqService.levels[band] = db * 100
                    EqService.terapkan()
                }catch(e: Exception){}
            }
            gainBox.addView(knopGain)
            gainBox.addView(TextView(this).apply{ text = "GAIN"; setTextColor(Color.parseColor("#AAAAAA")); textSize = 10f; gravity = Gravity.CENTER })
            gainBox.addView(gainLab)
            row.addView(freqBox); row.addView(gainBox)
            col.addView(row)
        }
        col.addView(TextView(this).apply{ text = "DMS"; setTextColor(Color.parseColor("#00FF88")); textSize = 13f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(0,10,0,2) })
        val dmsBox = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL }
        val dmsLab = TextView(this).apply{ text = "50%"; setTextColor(Color.WHITE); textSize = 11f; gravity = Gravity.CENTER }
        val knopDms = KnopPuter(this)
        knopDms.onPutar = { v ->
            dmsLab.text = "${(v*100).toInt()}%"
            try{ EqService.bass?.setStrength((v*1000).toInt().toShort()) }catch(e: Exception){}
        }
        dmsBox.addView(knopDms)
        dmsBox.addView(TextView(this).apply{ text = "DMS LEVEL"; setTextColor(Color.parseColor("#AAAAAA")); textSize = 10f; gravity = Gravity.CENTER })
        dmsBox.addView(dmsLab)
        col.addView(dmsBox)
        col.addView(TextView(this).apply{ text = "VOLUME"; setTextColor(Color.WHITE); textSize = 11f; setPadding(0,10,0,2); gravity = Gravity.CENTER })
        val vol = SeekBar(this).apply{ max = 100; progress = 70 }
        vol.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean){
                try{
                    val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
                    audio?.setStreamVolume(AudioManager.STREAM_MUSIC, (p * max / 100), 0)
                }catch(e: Exception){}
            }
            override fun onStartTrackingTouch(s: SeekBar?){}
            override fun onStopTrackingTouch(s: SeekBar?){}
        })
        col.addView(vol)
        return col
    }

    private fun makeMaster(): LinearLayout {
        val m = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#1E1E22")); gravity = Gravity.CENTER_HORIZONTAL }
        m.addView(TextView(this).apply{ text = "MASTER"; setTextColor(Color.WHITE); textSize = 14f; setTypeface(null, Typeface.BOLD) })
        vuText = TextView(this).apply{ text = "L VU R - Siap"; setTextColor(Color.parseColor("#00FF88")); gravity = Gravity.CENTER; textSize = 11f }
        m.addView(vuText)
        // TOMBOL SAMBUNG - jembatan ben nyambung neng aplikasi opo ae
        val sambungBtn = Button(this).apply{ text = "SAMBUNGKAN KE MUSIK"; setBackgroundColor(Color.parseColor("#FF8C00")); setTextColor(Color.BLACK); textSize = 12f }
        sambungBtn.setOnClickListener{
            try{
                val session = intent?.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0) ?: 0
                if(session != 0){
                    eq = Equalizer(0, session)
                    eq?.enabled = true
                    statusText?.text = "WES NYAMBUNG - Session: $session - Sumber suara seko aplikasi liyo keolah."
                } else {
                    val i = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
                    i.putExtra(AudioEffect.EXTRA_AUDIO_SESSION, 0)
                    i.putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                    i.putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                    startActivityForResult(i, 123)
                    statusText?.text = "Nyambung ke sistem... pilih Mixer 2CH neng panel sing metu."
                }
                EqService.setAktif(true)
                EqService.terapkan()
            }catch(e: Exception){
                statusText?.text = "Gagal nyambung, coba setel musik disik baru pencet tombol iki."
            }
        }
        m.addView(sambungBtn)
        val eqBtn = Button(this).apply{ text = "EQ ON"; setBackgroundColor(Color.parseColor("#00AA55")); setTextColor(Color.WHITE); textSize = 12f }
        eqBtn.setOnClickListener{
            val on = !EqService.eqOn
            EqService.setAktif(on)
            try{ eq?.enabled = on }catch(e: Exception){}
            if(on){ eqBtn.text = "EQ ON"; eqBtn.setBackgroundColor(Color.parseColor("#00AA55")); statusText?.text = "EQ GLOBAL AKTIF - SUB / LOW / MID / HIGH pisah L/R" }
            else { eqBtn.text = "EQ OFF"; eqBtn.setBackgroundColor(Color.parseColor("#AA2222")); statusText?.text = "EQ DIPATENI - Suara balik normal." }
        }
        m.addView(eqBtn)
        val muteBtn = Button(this).apply{ text = "MUTE"; setBackgroundColor(Color.parseColor("#332200")); setTextColor(Color.parseColor("#FF8C00")); textSize = 12f }
        var muted = false
        muteBtn.setOnClickListener{
            muted = !muted
            try{ if(muted){ audio?.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0); muteBtn.text = "UNMUTE" } else { val max = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15; audio?.setStreamVolume(AudioManager.STREAM_MUSIC, (70 * max / 100), 0); muteBtn.text = "MUTE" } }catch(e: Exception){}
        }
        m.addView(muteBtn)
        val resetBtn = Button(this).apply{ text = "RESET FLAT"; setBackgroundColor(Color.parseColor("#222222")); setTextColor(Color.WHITE); textSize = 12f }
        resetBtn.setOnClickListener{
            try{ val n = eq?.numberOfBands ?: 0; for(b in 0 until n) eq?.setBandLevel(b.toShort(), 0) }catch(e: Exception){}
            for(i in EqService.levels.indices) EqService.levels[i] = 0
            statusText?.text = "RESET - Kabeh balik 0 dB"
        }
        m.addView(resetBtn)
        return m
    }
}

class KnopPuter(ctx: Context) : View(ctx) {
    var value = 0.5f
    var onPutar: ((Float) -> Unit)? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init{ layoutParams = LinearLayout.LayoutParams(90,90) }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val cx = width/2f; val cy = height/2f; val r = width/2f - 6f
        p.color = Color.parseColor("#2A2A2E"); p.style = Paint.Style.FILL; c.drawCircle(cx,cy,r,p)
        p.color = Color.parseColor("#555555"); p.style = Paint.Style.STROKE; p.strokeWidth = 2f; c.drawCircle(cx,cy,r,p)
        val ang = Math.toRadians((-135.0 + value*270.0))
        val x2 = (cx + Math.sin(ang)*r*0.75f).toFloat(); val y2 = (cy - Math.cos(ang)*r*0.75f).toFloat()
        p.color = Color.parseColor("#FF8C00"); p.strokeWidth = 6f; p.strokeCap = Paint.Cap.ROUND; c.drawLine(cx,cy,x2,y2,p)
        p.color = Color.WHITE; p.style = Paint.Style.FILL; c.drawCircle(cx,cy,7f,p)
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
