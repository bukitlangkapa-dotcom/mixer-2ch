package com.phaslab.mixer2ch

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    var eqHidup = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val status = findViewById<TextView>(R.id.status)
        val eqBtn = findViewById<Button>(R.id.eqBtn)
        val tangkapBtn = findViewById<Button>(R.id.tangkapBtn)

        eqBtn.setOnClickListener {
            try {
                eqHidup = !eqHidup
                EqService.eqOn = eqHidup
                status.text = if (eqHidup) "EQ ON" else "EQ OFF"
                startService(Intent(this, EqService::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "EQ gagal: " + e.message, Toast.LENGTH_SHORT).show()
            }
        }

        tangkapBtn.setOnClickListener {
            try {
                val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                startActivityForResult(mpm.createScreenCaptureIntent(), 1001)
            } catch (e: Exception) {
                Toast.makeText(this, "Tangkap gagal: " + e.message, Toast.LENGTH_SHORT).show()
            }
        }

        fun pasang(seekId: Int, labelId: Int, index: Int, nama: String) {
            val s = findViewById<SeekBar>(seekId)
            val l = findViewById<TextView>(labelId)
            s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, u: Boolean) {
                    val db = p - 15
                    EqService.levels[index] = db
                    l.text = nama + " : " + db + " dB"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        pasang(R.id.sSub, R.id.lSub, 0, "SUB 60Hz")
        pasang(R.id.sLow, R.id.lLow, 1, "LOW 250Hz")
        pasang(R.id.sMid, R.id.lMid, 2, "MID 1kHz")
        pasang(R.id.sHigh, R.id.lHigh, 3, "HIGH 6kHz")
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK && data != null) {
            try {
                val i = Intent(this, CaptureService::class.java)
                i.putExtra("code", resultCode)
                i.putExtra("data", data)
                startForegroundService(i)
                Toast.makeText(this, "TANGKAP jalan", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Tangkap gagal: " + e.message, Toast.LENGTH_SHORT).show()
            }
        } else if (requestCode == 1001) {
            Toast.makeText(this, "Tangkap dibatalkan", Toast.LENGTH_SHORT).show()
        }
    }
}
