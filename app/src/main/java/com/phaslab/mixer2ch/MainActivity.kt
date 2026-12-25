package com.phaslab.mixer2ch

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private val knobNames = listOf("HPF","LPF","LF Gain","LF Freq","LMF Gain","LMF Q","LMF Freq","HMF Gain","HMF Q","HMF Freq","HF Gain","HF Freq")
    private val knobVals = listOf("20 Hz","20 kHz","0.0 dB","80 Hz","0.0 dB","1.0","800 Hz","0.0 dB","1.0","2.5 kHz","0.0 dB","8 kHz")
    private val freqs = listOf("20","31","40","63","80","125","250","630","1K","1.6K","2.5K","4K","6.3K","10K","16K")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this).apply{ setBackgroundColor(Color.parseColor("#0F0F10")) }
        val main = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(16,16,16,16) }

        main.addView(TextView(this).apply{
            text = "Mixer 2CH - PHASLAB"
            setTextColor(Color.WHITE)
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
        })
        main.addView(TextView(this).apply{
            text = "2-CHANNEL STEREO EQUALIZER - 48 kHz / 24-bit"
            setTextColor(Color.parseColor("#FF8C00"))
            textSize = 12f
        })

        main.addView(TextView(this).apply{ text = "CH L - LEFT"; setTextColor(Color.WHITE); textSize = 18f; setTypeface(null, Typeface.BOLD) })

        for(r in 0..1){
            val row = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            for(c in 0..5){
                val idx = r*6+c
                val col = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(6,8,6,8) }
                col.addView(KnopPuter(this))
                col.addView(TextView(this).apply{ text = knobNames[idx]; setTextColor(Color.WHITE); textSize = 9f; gravity = Gravity.CENTER })
                col.addView(TextView(this).apply{ text = knobVals[idx]; setTextColor(Color.parseColor("#FF8C00")); textSize = 8f; gravity = Gravity.CENTER })
                row.addView(col)
            }
            main.addView(row)
        }

        main.addView(TextView(this).apply{ text = "EQ 15 BAND"; setTextColor(Color.WHITE); textSize = 16f; setTypeface(null, Typeface.BOLD) })
        for(i in freqs.indices){
            val eqRow = LinearLayout(this).apply{ orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0,4,0,4) }
            eqRow.addView(TextView(this).apply{ text = freqs[i] + " Hz"; setTextColor(Color.WHITE); textSize = 11f })
            val sb = SeekBar(this).apply{ max = 24; progress = 12; layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
            eqRow.addView(sb)
            eqRow.addView(TextView(this).apply{ text = "0 dB"; setTextColor(Color.parseColor("#FF8C00")); textSize = 11f })
            main.addView(eqRow)
        }

        main.addView(TextView(this).apply{ text = "MASTER VOLUME"; setTextColor(Color.WHITE); textSize = 16f; setTypeface(null, Typeface.BOLD) })
        val vol = SeekBar(this).apply{ max = 100; progress = 70 }
        main.addView(vol)
        val linkBtn = Button(this).apply{ text = "L/R LINK - AKTIF"; setBackgroundColor(Color.parseColor("#FF8C00")); setTextColor(Color.BLACK) }
        var linked = true
        linkBtn.setOnClickListener{
            linked = !linked
            linkBtn.text = if(linked) "L/R LINK - AKTIF" else "L/R LINK - MATI"
        }
        main.addView(linkBtn)
        main.addView(Button(this).apply{ text = "MUTE"; setBackgroundColor(Color.parseColor("#332200")); setTextColor(Color.parseColor("#FF8C00")) })
        scroll.addView(main)
        setContentView(scroll)
    }
}

class KnopPuter(ctx: Context) : View(ctx) {
    var value = 0.5f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    init{ layoutParams = LinearLayout.LayoutParams(150,150) }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val cx = width/2f
        val cy = height/2f
        val r = width/2f - 8f
        p.color = Color.parseColor("#2A2A2E")
        p.style = Paint.Style.FILL
        c.drawCircle(cx,cy,r,p)
        p.color = Color.parseColor("#555555")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        c.drawCircle(cx,cy,r,p)
        val ang = Math.toRadians((-135.0 + value*270.0))
        val x2 = (cx + Math.sin(ang)*r*0.75f).toFloat()
        val y2 = (cy - Math.cos(ang)*r*0.75f).toFloat()
        p.color = Color.parseColor("#FF8C00")
        p.strokeWidth = 8f
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(cx,cy,x2,y2,p)
        p.color = Color.WHITE
        p.style = Paint.Style.FILL
        c.drawCircle(cx,cy,9f,p)
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if(e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE){
            try{
                val dx = e.x - width/2f
                val dy = e.y - height/2f
                var a = Math.toDegrees(Math.atan2(dx.toDouble(), (-dy).toDouble())).toFloat()
                var v = (a + 135f) / 270f
                if(v < 0f) v = 0f
                if(v > 1f) v = 1f
                if(e.action == MotionEvent.ACTION_DOWN || Math.abs(v - value) < 0.4f){
                    value = v
                    invalidate()
                }
            }catch(err: Exception){}
            return true
        }
        return super.onTouchEvent(e)
    }
}
