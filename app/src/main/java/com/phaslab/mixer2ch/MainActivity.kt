package com.phaslab.mixer2ch

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    private var audio: AudioManager? = null
    private var isPotrait = true
    private var statusText: TextView? = null
    private var vuText: TextView? = null
    private val bandMap = listOf(0, 1, 2, 4)
    private val namaEfek = listOf("SUB", "LOW", "MID", "HIGH")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try{
            val izin = mutableListOf<String>()
            if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) izin.add(android.Manifest.permission.RECORD_AUDIO)
            if(Build.VERSION.SDK_INT >= 33){
                if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) izin.add(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            if(izin.isNotEmpty()) requestPermissions(izin.toTypedArray(), 999)
        }catch(e: Exception){}
        isPotrait = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val scrollV = ScrollView(this).apply{ layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT); setBackgroundColor(Color.parseColor("#0F0F10")) }
        val main = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(6,6,6,6); layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) }
        main.addView(TextView(this).apply{ text = "Mixer 2CH - TECNO ANDROID 16"; setTextColor(Color.WHITE); textSize = 14f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER })
        statusText = TextView(this).apply{ text = "Siap - Pencet MULAI TANGKAP disik, baru puter knop"; setTextColor(Color.parseColor("#00FF88")); textSize = 11f; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#222222")); gravity = Gravity.CENTER }
        main.addView(statusText)
        val chL = makeChannel("CH L - LEFT")
        val mast = makeMaster()
        val chR = makeChannel("CH R - RIGHT")
        if(isPotrait){ main.addView(chL); main.addView(mast); main.addView(chR) }
        else {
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

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if(requestCode == 1001 && resultCode == Activity.RESULT_OK && data != null){
            try{
                val it = Intent(this, CaptureService::class.java)
                it.putExtra("code", resultCode)
                it.putExtra("data", data)
                if(Build.VERSION.SDK_INT >= 26) startForegroundService(it) else startService(it)
                statusText?.text = "WES NANGKAP - Suara seko aplikasi opo ae diolah neng Mixer. Puter knop, langsung berubah."
            }catch(e: Exception){ statusText?.text = "Gagal nangkap: ${e.message}" }
        }
    }

    private fun makeChannel(judul: String): LinearLayout {
        val col = LinearLayout(this).apply{ orientation = LinearLayout.VERTICAL; setPadding(8,8,8,8); setBackgroundColor(Color.parseColor("#17171A")) }
        col.addView(TextView(this).apply{ text = judul; setTextColor(Color.WHITE); textSize = 16f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER })
        for(i in namaEfek.indices){
            col.addView(TextView(this).apply{ text = namaEfek
