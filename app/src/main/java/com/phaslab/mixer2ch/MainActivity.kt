package com.phaslab.mixer2ch

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.core.content.ContextCompat
import kotlin.math.*

class MainActivity : Activity() {
    companion object {
        @Volatile var on = false
        @Volatile var volL = 1f
        @Volatile var volR = 1f
        @Volatile var limDb = -3f
        @Volatile var eqL = FloatArray(15){0f}
        @Volatile var eqR = FloatArray(15){0f}
    }
    private var linked = true
    private val freqsLabel = listOf("20","31","40","63","80","125","250","630","1K","1.6K","2.5K","4K","6.3K","10K","16K")
    private val knobNames = listOf("HPF","LPF","LF Gain","LF Freq","LMF Gain","LMF Q","LMF Freq","HMF Gain","HMF Q","HMF Freq","HF Gain","HF Freq")
    private val knobVals = listOf("20 Hz","20 kHz","0.0 dB","80 Hz","0.0 dB","0.0 dB","8.0 kHz","8.0 kHz","0.0 dB","2.5 kHz","0.0 dB","8.0 kHz")
    private val eqBarsL = mutableListOf<SeekBar>()
    private val eqBarsR = mutableListOf<SeekBar>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN
        val root = ScrollView(this).apply{ setBackgroundColor(Color.parseColor("#0F0F10")) }
        val main = LinearLayout(this).apply{ orientation=LinearLayout.VERTICAL; setPadding(16,12,16,12) }
        val header = LinearLayout(this).apply{ orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply{ text="Mixer 2CH\n2-CHANNEL STEREO EQUALIZER"; setTextColor(Color.WHITE); textSize=16f; setTypeface(null,Typeface.BOLD) })
        header.addView(TextView(this).apply{ text="Preset: Flat"; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#222222")); setPadding(16,8,16,8) })
        header.addView(TextView(this).apply{ text="48 kHz / 24-bit\nACTIVE"; setTextColor(Color.parseColor("#FF8C00")); gravity=Gravity.END })
        main.addView(header)
        val row = LinearLayout(this).apply{ orientation=LinearLayout.HORIZONTAL; gravity=Gravity.TOP }
        row.addView(makeChannel("CH L","LEFT",eqBarsL,true))
        row.addView(makeMaster())
        row.addView(makeChannel("CH R","RIGHT",eqBarsR,false))
        main.addView(row)
        root.addView(main)
        setContentView(root)
        on = true
        try{ ContextCompat.startForegroundService(this, Intent(this, CaptureService::class.java)) }catch(e:Exception){}
    }

    private fun makeChannel(ch:String, sub:String, list:MutableList<SeekBar>, isLeft:Boolean): LinearLayout {
        val col = LinearLayout(this).apply{ orientation=LinearLayout.VERTICAL; setPadding(10,10,10,10); setBackgroundColor(Color.parseColor("#17171A")) }
        col.addView(TextView(this).apply{ text="$ch\n$sub"; setTextColor(Color.WHITE); textSize=18f; setTypeface(null,Typeface.BOLD) })
        val eqRow = LinearLayout(this).apply{ orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        for(i in freqsLabel.indices){
            val v = LinearLayout(this).apply{ orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(2,0,2,0) }
            val sb = SeekBar(this).apply{ max=24; progress=12; rotation=270f; layoutParams=LinearLayout.LayoutParams(110,110) }
            sb.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar?,p:Int,f:Boolean){
                    val v2 = (p-12).toFloat()
                    if(isLeft) eqL[i]=v2 else eqR[i]=v2
                    if(linked){
                        if(isLeft){ eqR[i]=v2; if(eqBarsR.size> i) eqBarsR[i].progress=p }
                        else { eqL[i]=v2; if(eqBarsL.size> i) eqBarsL[i].progress=p }
                    }
                }
                override fun onStartTrackingTouch(s:SeekBar?){}
                override fun onStopTrackingTouch(s:SeekBar?){}
            })
            list.add(sb)
            val wrap = FrameLayout(this).apply{ layoutParams=LinearLayout.LayoutParams(38,130); addView(sb) }
            v.addView(wrap)
            v.addView(TextView(this).apply{ text=freqsLabel[i]; setTextColor(Color.parseColor("#AAAAAA")); textSize=8f; gravity=Gravity.CENTER })
            eqRow.addView(v)
        }
        col.addView(eqRow)
        for(r in 0..1){
            val kr = LinearLayout(this).apply{ orientation=LinearLayout.HORIZONTAL }
            for(c in 0..5){
                val idx = r*6+c
                val kv = LinearLayout(this).apply{ orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER; setPadding(4,6,4,6) }
                kv.addView(DialView(this))
                kv.addView(TextView(this).apply{ text=knobNames[idx]; setTextColor(Color.WHITE); textSize=8f; gravity=Gravity.CENTER })
                kv.addView(TextView(this).apply{ text=knobVals[idx]; setTextColor(Color.parseColor("#FF8C00")); textSize=7f; gravity=Gravity.CENTER })
                kr.addView(kv)
            }
            col.addView(kr)
        }
        val mv = LinearLayout(this).apply{ orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        mv.addView(TextView(this).apply{ text="Master Volume OUT ${if(isLeft)"L" else "R"}  "; setTextColor(Color.WHITE); textSize=11f })
        val vol = SeekBar(this).apply{ max=100; progress=70; layoutParams=LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1f) }
        vol.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(s:SeekBar?,p:Int,f:Boolean){ if(isLeft) volL=p/100f else volR=p/100f }
            override fun onStartTrackingTouch(s:SeekBar?){}
            override fun onStopTrackingTouch(s:SeekBar?){}
        })
        mv.addView(vol)
        mv.addView(TextView(this).apply{ text="  -3.0 dB"; setTextColor(Color.parseColor("#FF8C00")); setTypeface(null,Typeface.BOLD) })
        col.addView(mv)
        return col
    }

    private fun makeMaster(): LinearLayout {
        val m = LinearLayout(this).apply{ orientation=LinearLayout.VERTICAL; setPadding(10,10,10,10); setBackgroundColor(Color.parseColor("#1E1E22")); gravity=Gravity.CENTER_HORIZONTAL }
        val link = Button(this).apply{ text="L/R LINK"; setBackgroundColor(Color.parseColor("#FF8C00")); setTextColor(Color.BLACK) }
        link.setOnClickListener{ linked=!linked; link.text=if(linked)"L/R LINK" else "INDEP" }
        m.addView(TextView(this).apply{ text="INDEP  L/R LINK"; setTextColor(Color.WHITE); textSize=9f; gravity=Gravity.CENTER })
        m.addView(link)
        m.addView(TextView(this).apply{ text="CLIP\nPEAK\nSIG"; setTextColor(Color.parseColor("#FF4444")); textSize=11f; setTypeface(null,Typeface.BOLD) })
        m.addView(TextView(this).apply{ text="L  VU  R\n-6.2 dB\n-6.0 dB"; setTextColor(Color.parseColor("#00FF88")); gravity=Gravity.CENTER; textSize=10f })
        m.addView(TextView(this).apply{ text="MONITOR\nPHASE LAB"; setTextColor(Color.WHITE); gravity=Gravity.CENTER; textSize=10f })
        m.addView(Button(this).apply{ text="MUTE"; setBackgroundColor(Color.parseColor("#332200")); setTextColor(Color.parseColor("#FF8C00")) })
        return m
    }
}

class DialView(ctx: Context) : View(ctx) {
    var value = 0.5f
    private var lastAngle = 0.0
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintLine = Paint(Paint.ANTI_ALIAS_FLAG).apply{ color=Color.parseColor("#FF8C00"); strokeWidth=6f; strokeCap=Paint.Cap.ROUND }
    init{ layoutParams = LinearLayout.LayoutParams(110,110) }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if(width==0) return
        try{
            val cx = width/2f; val cy = height/2f; val r = width/2f - 8f
            paint.color = Color.parseColor("#2A2A2E"); paint.style = Paint.Style.FILL
            c.drawCircle(cx,cy,r,paint)
            paint.color = Color.parseColor("#555555"); paint.style = Paint.Style.STROKE; paint.strokeWidth=3f
            c.drawCircle(cx,cy,r,paint)
            val angle = Math.toRadians((-135.0 + value*270.0))
            val x2 = (cx + Math.sin(angle)*r*0.8f).toFloat()
            val y2 = (cy - Math.cos(angle)*r*0.8f).toFloat()
            c.drawLine(cx,cy,x2,y2,paintLine)
            paint.color = Color.WHITE; paint.style = Paint.Style.FILL
            c.drawCircle(cx,cy,6f,paint)
        }catch(e:Exception){}
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        try{
            when(e.action){
                MotionEvent.ACTION_DOWN -> { lastAngle = Math.atan2((e.x-width/2f).toDouble(), (-(e.y-height/2f)).toDouble()); return true }
                MotionEvent.ACTION_MOVE -> {
                    val ang = Math.atan2((e.x-width/2f).toDouble(), (-(e.y-height/2f)).toDouble())
                    var d = ang-lastAngle
                    if(d>Math.PI) d-=2*Math.PI; if(d<-Math.PI) d+=2*Math.PI
                    value = (value + (d/(Math.toRadians(270.0))).toFloat()).coerceIn(0f,1f)
                    lastAngle=ang; invalidate(); return true
                }
            }
        }catch(e:Exception){}
        return super.onTouchEvent(e)
    }
}
