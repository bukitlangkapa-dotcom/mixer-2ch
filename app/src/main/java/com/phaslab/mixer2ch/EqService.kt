package com.phaslab.mixer2ch

import android.app.*
import android.content.Intent
import android.media.audiofx.*
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class EqService : Service() {
    companion object {
        var eq: Equalizer? = null
        var bass: BassBoost? = null
        var levels = IntArray(5){ 0 }
        var eqOn = true
        private var handler: Handler? = null
        private var jalan = false

        fun mulaiLoop(){
            if(jalan) return
            jalan = true
            handler = Handler(Looper.getMainLooper())
            val tugas = object : Runnable {
                override fun run(){
                    try{
                        if(eqOn){
                            var e = eq
                            if(e == null || !e.enabled){
                                try{ e?.release() }catch(ex: Exception){}
                                eq = Equalizer(0, 0)
                                e = eq
                                e?.enabled = true
                                try{
                                    bass?.release()
                                    bass = BassBoost(0, 0); bass?.enabled = true; bass?.setStrength(600)
                                }catch(ex: Exception){}
                            }
                            if(e != null && e.enabled){
                                for(b in 0 until e.numberOfBands){
                                    e.setBandLevel(b.toShort(), levels[b].coerceIn(-1500,1500).toShort())
                                }
                            }
                        }
                    }catch(ex: Exception){}
                    handler?.postDelayed(this, 500)
                }
            }
            handler?.post(tugas)
        }
        fun terapkan(){
            try{
                if(!eqOn) return
                val e = eq ?: return
                if(!e.enabled) e.enabled = true
                for(b in 0 until e.numberOfBands){
                    e.setBandLevel(b.toShort(), levels[b].coerceIn(-1500,1500).toShort())
                }
            }catch(ex: Exception){}
        }
        fun setAktif(on: Boolean){
            eqOn = on
            try{
                if(on){ eq?.enabled = true; bass?.enabled = true; terapkan() }
                else { eq?.enabled = false; bass?.enabled = false }
            }catch(e: Exception){}
        }
    }
    override fun onCreate(){
        super.onCreate()
        try{ eq = Equalizer(0, 0); eq?.enabled = true; bass = BassBoost(0, 0); bass?.enabled = true; bass?.setStrength(600) }catch(e: Exception){}
        mulaiLoop()
        val chId = "eq_global"
        if(Build.VERSION.SDK_INT >= 26){
            val ch = NotificationChannel(chId, "EQ Global", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val notif = NotificationCompat.Builder(this, chId)
            .setContentTitle("Mixer 2CH - EQ Aktif")
            .setContentText("Ngolah suara seko aplikasi opo ae")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
        startForeground(1, notif)
    }
    override fun onBind(i: Intent?): IBinder? { return null }
}
