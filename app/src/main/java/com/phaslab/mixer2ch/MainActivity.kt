package com.phaslab.mixer2ch

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    private var statusText: TextView? = null
    private val bandMap = listOf(0, 1, 2, 4)
    private val namaEfek = listOf("SUB", "LOW", "MID", "HIGH")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val izin = mutableListOf<String>()
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) izin.add(android.Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) {
                if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) izin.add(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            if (izin.isNotEmpty()) requestPermissions(izin.toTypedArray(), 999)
        } catch (e: Exception) {}
        val scroll = ScrollView(this)
        val main = LinearLayout(this)
        main.orientation = LinearLayout.VERTICAL
        main.setPadding(16, 16, 16, 16)
        main.setBackgroundColor(Color.parseColor("#0F0F10"))
        val judul = TextView(this)
        judul.text = "Mixer 2CH - TECNO"
        judul.setTextColor(Color.WHITE)
        judul.textSize = 16f
        judul.gravity = Gravity.CENTER
        main.addView(judul)
        statusText = TextView(this)
        statusText!!.text = "Siap - Pencet MULAI TANGKAP disik"
        statusText!!.setTextColor(Color.parseColor("#00FF88"))
        statusText!!.gravity = Gravity.CENTER
        main.addView(statusText)
        val tangkapBtn = Button(this)
        tangkapBtn.text = "MULAI TANGKAP SUARA"
        tangkapBtn.setBackgroundColor(Color.parseColor("#FF8C00"))
        tangkapBtn.setOnClickListener {
            statusText!!.text = "NJALUK IZIN TANGKAP..."
            try {
                val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as android.media.projection.MediaProjectionManager
                val niat = mpm.createScreenCaptureIntent()
                startActivityForResult(niat, 1001)
                statusText!!.text = "POPUP WES METU - Pencet Mulai Sekarang"
            } catch (e: Exception) { statusText!!.text = "GAGAL TOMBOL: " + e.message }
        }
        main.addView(tangkapBtn)
        for (i in namaEfek.indices) {
            val lab = TextView(this)
            lab.text = namaEfek[i] + " : 0 dB"
            lab.setTextColor(Color.parseColor("#FF8C00"))
            lab.textSize = 14f
            main.addView(lab)
            val sb = SeekBar(this)
            sb.max = 24
            sb.progress = 12
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) {
                    val db = p - 12
                    lab.text = namaEfek[i] + " : " + db + " dB"
                    try {
                        val band = bandMap[i]
                        CaptureService.levels[band] = db * 100
                        CaptureService.terapkan()
                    } catch (e: Exception) {}
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            main.addView(sb)
        }
        val eqBtn = Button(this)
        eqBtn.text = "EQ ON"
        eqBtn.setBackgroundColor(Color.parseColor("#00AA55"))
        eqBtn.setOnClickListener {
            val on = !CaptureService.eqOn
            CaptureService.setAktif(on)
            if (on) { eqBtn.text = "EQ ON"; statusText!!.text = "EQ AKTIF - Tangkap wes jalan" } else { eqBtn.text = "EQ OFF"; statusText!!.text = "EQ OFF" }
        }
        main.addView(eqBtn)
        scroll.addView(main)
        setContentView(scroll)
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK && data != null) {
            try {
                val it = Intent(this, CaptureService::class.java)
                it.putExtra("code", resultCode)
                it.putExtra("data", data)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(it) else startService(it)
                statusText!!.text = "WES NANGKAP - Geser SUB / LOW / MID / HIGH"
            } catch (e: Exception) { statusText!!.text = "Gagal nangkap: " + e.message }
        }
    }
}
