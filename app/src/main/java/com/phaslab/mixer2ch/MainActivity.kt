package com.phaslab.mixer2ch

import android.app.Activity
import android.os.Bundle
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val main = LinearLayout(this).apply{
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F0F10"))
            setPadding(20,20,20,20)
        }
        val judul = TextView(this).apply{
            text = "Mixer 2CH VERSI AMAN"
            setTextColor(Color.WHITE)
            textSize = 20f
        }
        main.addView(judul)
        val vol = SeekBar(this).apply{ max = 100; progress = 70 }
        main.addView(TextView(this).apply{ text = "Master Volume"; setTextColor(Color.WHITE) })
        main.addView(vol)
        val btn = Button(this).apply{ text = "L/R LINK" }
        main.addView(btn)
        setContentView(main)
    }
}
