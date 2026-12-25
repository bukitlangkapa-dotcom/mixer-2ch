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
        head.addView(TextView(this).apply{ text = "Mixer 2CH\n2-CHANNEL STEREO EQUALIZER"; setTextColor(Color.WHITE); textSize = 16f; setTypeface(null, Typeface.BOLD) })
        head.addView(TextView(this).apply{ text = "  Preset: Flat / User  "; setTextColor(Color.WHITE); setBackgroundColor(Color.parseColor("#222222")); setPadding(12,8,12,8) })
        head.addView(TextView(this).apply{ text = "48 kHz / 24-bit\nACTIVE"; setTextColor(Color.parseColor("#FF8C00")); gravity = Gravity.END })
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
        col.addView(TextView(this).apply{ text = ch + "\n" + sub; setTextColor(Color.WHITE); textSize = 18f; setTypeface(null, Typeface.BOLD) })
        val eqWrap
