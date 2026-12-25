package com.phaslab.mixer2ch

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private var eqOn = true
    private lateinit var status: TextView
    private lateinit var eqBtn: Button
    private lateinit var tangkapBtn: Button
    private lateinit var sliders: List<SeekBar>
    private lateinit var labels: List<TextView>
    private val names = listOf("SUB", "LOW", "MID", "HIGH")
    private val freqs = listOf("60Hz", "250Hz", "1kHz", "6kHz")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        status = findViewById(R.id.status)
        eqBtn = findViewById(R.id.eqBtn)
        tangkapBtn = findViewById(R.id.tangkapBtn)
        sliders = listOf(findViewById(R.id.sSub), findViewById(R.id.sLow), findViewById(R.id.sMid), findViewById(R.id.sHigh))
        labels = listOf(findViewById(R.id.lSub), findViewById(R.id.lLow), findViewById(R.id.lMid), findViewById(R.id.lHigh))
        startService(Intent(this, EqService::class.java))
        status.text = "EQ JALAN - Ngintip Session YouTube / Memori"
        sliders.forEachIndexed { i, sb ->
            sb.max = 24
            sb.progress = 12
            labels[i].text = "${names[i]} ${freqs[i]} : 0 dB"
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    val db = p - 12
                    labels[i].text = "${names[i]} ${freqs[i]} : $db dB"
                    EqService.levels[i] = db
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        eqBtn.setOnClickListener {
            eqOn = !eqOn
            EqService.eqOn = eqOn
            eqBtn.text = if (eqOn) "EQ ON" else "EQ OFF"
            status.text = if (eqOn) "EQ JALAN - Ngintip Session" else "EQ OFF"
        }
        tangkapBtn.setOnClickListener {
            startService(Intent(this, EqService::class.java))
            tangkapBtn.text = "WES JALAN"
            status.text = "EQ JALAN - Ngintip Session YouTube / Memori"
        }
    }
}
