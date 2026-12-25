package com.phaslab.mixer2ch

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    lateinit var sliders: List<SeekBar>
    lateinit var labels: List<TextView>
    lateinit var status: TextView
    val names = listOf("SUB", "LOW", "MID", "HIGH")
    val freqs = listOf("60Hz", "250Hz", "1kHz", "6kHz")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)
        val eqBtn = findViewById<Button>(R.id.eqBtn)
        val tangkapBtn = findViewById<Button>(R.id.tangkapBtn)
        sliders = listOf(findViewById(R.id.sSub), findViewById(R.id.sLow), findViewById(R.id.sMid), findViewById(R.id.sHigh))
        labels = listOf(findViewById(R.id.lSub), findViewById(R.id.lLow), findViewById(R.id.lMid), findViewById(R.id.lHigh))
        startService(Intent(this, EqService::class.java))
        for (i in sliders.indices) {
            sliders[i].setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val db = progress - 15
                    labels[i].text = "${names[i]} ${freqs[i]} : $db dB"
                    EqService.levels[i] = db
                    CaptureService.levels[i] = db
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        eqBtn.setOnClickListener {
            EqService.eqOn = !EqService.eqOn
            CaptureService.eqOn = EqService.eqOn
            status.text = if (EqService.eqOn) "EQ ON" else "EQ OFF"
        }
        tangkapBtn.setOnClickListener {
            startService(Intent(this, CaptureService::class.java))
            status.text = "MODE TANGKAP"
        }
    }
}
