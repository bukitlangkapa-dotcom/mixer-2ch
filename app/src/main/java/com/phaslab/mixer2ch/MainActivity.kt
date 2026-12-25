override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if(requestCode == 1001 && resultCode == Activity.RESULT_OK && data != null){
        try{
            // Kirim hasil izin e neng Service, ben Service sing nggawe MediaProjection e
            val it = Intent(this, CaptureService::class.java)
            it.putExtra("code", resultCode)
            it.putExtra("data", data)
            if(Build.VERSION.SDK_INT >= 26) startForegroundService(it) else startService(it)
            statusText?.text = "WES NANGKAP - Suara seko aplikasi opo ae diolah neng Mixer. Puter knop, langsung berubah."
        }catch(e: Exception){ statusText?.text = "Gagal nangkap: ${e.message}" }
    }
}
