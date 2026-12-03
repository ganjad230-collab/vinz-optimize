package com.vinz.optimize

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val tvRam = findViewById<TextView>(R.id.tvRam)
        val btnBoost = findViewById<Button>(R.id.btnBoost)
        val btnFFMax = findViewById<Button>(R.id.btnFFMax)
        val btnFFBiasa = findViewById<Button>(R.id.btnFFBiasa)
        val etKey = findViewById<EditText>(R.id.etKey)
        val btnAktivasi = findViewById<Button>(R.id.btnAktivasi)

        fun updateRam() {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            tvRam.text = "RAM: ${(memInfo.totalMem - memInfo.availMem) / (1024 * 1024)} MB / ${memInfo.totalMem / (1024 * 1024)} MB"
        }

        updateRam()

        btnBoost.setOnClickListener {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            am.killBackgroundProcesses("com.dts.freefiremax")
            am.killBackgroundProcesses("com.dts.freefireth")
            
            val thumbDir = File("/sdcard/DCIM/.thumbnails")
            if (thumbDir.exists()) thumbDir.walkBottomUp().forEach { if (it.isFile) it.delete() }
            
            System.gc()
            updateRam()
            Toast.makeText(this, "HP Dibersihkan!", Toast.LENGTH_SHORT).show()
        }

        btnFFMax.setOnClickListener {
            val intent = packageManager.getLaunchIntentForPackage("com.dts.freefiremax")
            if (intent != null) startActivity(intent) else Toast.makeText(this, "FF MAX tidak terinstall", Toast.LENGTH_SHORT).show()
        }

        btnFFBiasa.setOnClickListener {
            val intent = packageManager.getLaunchIntentForPackage("com.dts.freefireth")
            if (intent != null) startActivity(intent) else Toast.makeText(this, "FF Biasa tidak terinstall", Toast.LENGTH_SHORT).show()
        }

        btnAktivasi.setOnClickListener {
            val key = etKey.text.toString()
            if (key.isEmpty()) {
                Toast.makeText(this, "Masukkan key!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            lifecycleScope.launch {
                val isValid = validateKey(key)
                if (isValid) {
                    Toast.makeText(this@MainActivity, "Lisensi Valid! Fitur Terbuka.", Toast.LENGTH_LONG).show()
                    btnBoost.isEnabled = true 
                } else {
                    Toast.makeText(this@MainActivity, "Key tidak valid.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private suspend fun validateKey(key: String): Boolean = withContext(Dispatchers.IO) {
        val supabaseUrl = "https://ppwcuzlifdzideswowqq.supabase.co"
        val supabaseKey = "sb_publishable_8UGzqrMHLraHA13S0PtgEg_cxlxnfix"
        try {
            val url = URL("$supabaseUrl/rest/v1/orders?license_key=eq.$key&select=status")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("apikey", supabaseKey)
            conn.setRequestProperty("Authorization", "Bearer $supabaseKey")
            
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(conn.inputStream))
                val response = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) response.append(line)
                reader.close()
                
                val jsonArray = JSONArray(response.toString())
                if (jsonArray.length() > 0) {
                    return@withContext jsonArray.getJSONObject(0).getString("status") == "approved"
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
        return@withContext false
    }
}
