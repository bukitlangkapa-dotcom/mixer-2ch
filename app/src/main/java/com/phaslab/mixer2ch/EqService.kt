package com.phaslab.mixer2ch

import android.app.*
import android.content.Intent
import android.media.audiofx.*
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class EqService : Service() {
    companion object {
        var eq: Equalizer? = null
        var bass: BassBoost? = null
        var loud: LoudnessEnhancer? = null
        var levels = IntArray(5){ 0 }
        var eqOn = true
        fun terapkan(){
            try{
                val e = eq ?: return
                if(!eqOn) return
                for(b in 0 until e.numberOfBands){
                    e.setBandLevel(b.toShort(), levels[b].toShort())
                }
            }catch(err: Exception){}
        }
        fun setAktif(on: Boolean){
            eqOn = on
            try{
                eq?.enabled = on
                bass?.enabled = on
                loud?.enabled = on
                if(on) terapkan()
            }catch(e: Exception){}
        }
    }
    override fun onCreate(){
        super.onCreate()
        try{
            eq = Equalizer(0, 0); eq?.enabled = true
            bass = BassBoost(0, 0); bass?.enabled = true; bass?.setStrength(500)
            loud = LoudnessEnhancer(0); loud?.enabled = true
        }catch(e: Exception){}
        val chId = "eq_global"
        if(Build.VERSION.SDK_INT >= 26){
            val ch = NotificationChannel(chId, "EQ Global", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val notif = NotificationCompat.Builder(this, chId)
            .setContentTitle("Mixer 2CH - EQ Global Aktif")
            .setContentText("Ngolah suara seko aplikasi opo ae")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
        startForeground(1, notif)
    }
    override fun onBind(i: Intent?): IBinder? { return null }
    override fun onDestroy(){ try{ eq?.release(); bass?.release(); loud?.release() }catch(e: Exception){}; super.onDestroy() }
}
