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
        header.addView(TextView(this).apply{ text="  Preset: Flat / User  ▼  "; setText
