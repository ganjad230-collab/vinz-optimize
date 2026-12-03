package com.vinz.optimize

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFFF0000))) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF050505)) {
                    VinzOptimizeScreen()
                }
            }
        }
    }
}

@Composable
fun VinzOptimizeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var isPremium by remember { mutableStateOf(false) }
    var licenseKey by remember { mutableStateOf("") }
    var ramText by remember { mutableStateOf("Menghitung...") }
    var cacheText by remember { mutableStateOf("0 MB") }
    var statusMsg by remember { mutableStateOf("SYSTEM READY") }
    var isLoading by remember { mutableStateOf(false) }

    // --- ANIMASI UI ---
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.9f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow"
    )
    val rotateAngle by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "rotate"
    )
    val textAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse), label = "text_alpha"
    )

    fun updateStats() {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        ramText = "${(memInfo.totalMem - memInfo.availMem) / (1024 * 1024)} MB / ${memInfo.totalMem / (1024 * 1024)} MB"

        var cacheSize = 0L
        val paths = listOf(
            "/sdcard/Android/data/com.dts.freefiremax/cache",
            "/sdcard/Android/data/com.dts.freefireth/cache",
            "/sdcard/DCIM/.thumbnails"
        )
        paths.forEach { path ->
            val dir = File(path)
            if (dir.exists()) cacheSize += dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
        cacheText = "${cacheSize / (1024 * 1024)} MB"
    }

    LaunchedEffect(Unit) { updateStats() }

    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()
        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF050505), Color(0xFF1A0000), Color(0xFF050505)))))

        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // HEADER
            Text("V I N Z", color = Color(0xFFFF0000), fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 8.sp)
            Text("OPTIMIZE", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // BADGE STATUS
            Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (isPremium) Color(0xFFFF0000).copy(alpha = 0.2f) else Color(0xFF222222)).padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(if (isPremium) "PRO EDITION" else "FREE EDITION", color = if (isPremium) Color(0xFFFF4444) else Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // RADAR ICON
            Box(modifier = Modifier.size(180.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2.5f
                    val center = Offset(size.width / 2, size.height / 2)
                    drawCircle(color = Color(0xFFFF0000).copy(alpha = 0.1f), radius = radius, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
                    drawArc(color = Color(0xFFFF0000).copy(alpha = 0.8f), startAngle = rotateAngle, sweepAngle = 90f, useCenter = false, topLeft = Offset(center.x - radius, center.y - radius), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
                }
                Box(modifier = Modifier.size(110.dp).scale(glowScale).background(Brush.radialGradient(colors = listOf(Color(0xFFFF0000).copy(alpha = 0.3f), Color.Transparent))), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(56.dp), tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            // INFO RAM & CACHE
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("RAM", color = Color.Gray, fontSize = 12.sp)
                    Text(ramText, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CACHE", color = Color.Gray, fontSize = 12.sp)
                    Text(cacheText, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusMsg, color = Color(0xFFFF0000).copy(alpha = textAlpha), fontSize = 12.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)

            Spacer(modifier = Modifier.height(24.dp))

            // TOMBOL CLEANER (FREE)
            Button(
                onClick = {
                    statusMsg = "CLEANING..."
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                    am.killBackgroundProcesses("com.dts.freefiremax")
                    
                    listOf(
                        "/sdcard/Android/data/com.dts.freefiremax/cache",
                        "/sdcard/Android/data/com.dts.freefireth/cache",
                        "/sdcard/DCIM/.thumbnails"
                    ).forEach { path ->
                        val dir = File(path)
                        if (dir.exists()) dir.walkBottomUp().forEach { if (it.isFile) it.delete() }
                    }
                    System.gc()
                    
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        updateStats()
                        statusMsg = "CLEANED!"
                    }, 1500)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFFF0000).copy(alpha = 0.5f))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, tint = Color(0xFFFF0000), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("BERSIHKAN HP (GRATIS)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // TOMBOL PREMIUM (Turbo)
            Button(
                onClick = { Toast.makeText(context, "Fitur PRO membutuhkan lisensi.", Toast.LENGTH_SHORT).show() },
                enabled = isPremium,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (isPremium) Color(0xFFFF0000).copy(alpha = 0.15f) else Color(0xFF1A1A1A)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (isPremium) Color(0xFFFF0000).copy(alpha = 0.5f) else Color(0xFF333333))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = if (isPremium) Color(0xFFFF0000) else Color.Gray, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isPremium) "TURBO BOOST (PRO)" else "BUKA TURBO (PRO)", color = if (isPremium) Color.White else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- FITUR LAUNCH FREE FIRE ---
            Text("PILIH GAME", color = Color.Gray, fontSize = 12.sp, letterSpacing = 2.sp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tombol Launch FF MAX
                Button(
                    onClick = {
                        val intent = context.packageManager.getLaunchIntentForPackage("com.dts.freefiremax")
                        if (intent != null) {
                            context.startActivity(intent)
                        } else {
                            Toast.makeText(context, "Free Fire MAX tidak terinstall", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("FF MAX", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }

                // Tombol Launch FF Biasa
                Button(
                    onClick = {
                        val intent = context.packageManager.getLaunchIntentForPackage("com.dts.freefireth")
                        if (intent != null) {
                            context.startActivity(intent)
                        } else {
                            Toast.makeText(context, "Free Fire (Biasa) tidak terinstall", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f).height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("FF BIASA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // INPUT LISENSI
            if (!isPremium) {
                OutlinedTextField(
                    value = licenseKey,
                    onValueChange = { licenseKey = it },
                    label = { Text("License Key", color = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFF0000), unfocusedBorderColor = Color(0xFF333333),
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedContainerColor = Color(0xFF1A0000).copy(alpha = 0.5f), unfocusedContainerColor = Color(0xFF1A0000).copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        scope.launch {
                            isLoading = true
                            statusMsg = "VALIDATING..."
                            val isValid = validateLicenseAPI(licenseKey)
                            isLoading = false
                            if (isValid) {
                                isPremium = true
                                statusMsg = "PRO ACTIVATED!"
                                Toast.makeText(context, "Lisensi Valid.", Toast.LENGTH_SHORT).show()
                            } else {
                                statusMsg = "INVALID KEY"
                                Toast.makeText(context, "Key tidak valid.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black, strokeWidth = 2.dp)
                    else Text("AKTIFKAN PRO", color = Color(0xFF050505), fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ParticleBackground() {
    val particles = remember { List(50) { Particle(Random.nextFloat(), Random.nextFloat(), Random.nextFloat() * 0.003f + 0.001f, Random.nextFloat() * 4f + 1f) } }
    val time by rememberInfiniteTransition(label = "particles").animateFloat(0f, 1000f, infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart), label = "time")
    Canvas(modifier = Modifier.fillMaxSize()) {
        particles.forEach { p ->
            val y = (p.y - (time * p.speed)) % 1.0f
            val x = p.x + sin(y * 10f) * 0.03f
            drawCircle(color = Color(0xFFFF0000).copy(alpha = 0.2f), radius = p.size, center = Offset(x * size.width, y * size.height))
        }
    }
}
data class Particle(val x: Float, val y: Float, val speed: Float, val size: Float)

// --- FUNGSI VALIDASI LANGSUNG KE SUPABASE ---
suspend fun validateLicenseAPI(key: String): Boolean = withContext(Dispatchers.IO) {
    if (key.length < 5) return@withContext false
    
    val supabaseUrl = "https://ppwcuzlifdzideswowqq.supabase.co"
    val supabaseKey = "sb_publishable_8UGzqrMHLraHA13S0PtgEg_cxlxnfix"
    
    try {
        val url = URL("$supabaseUrl/rest/v1/orders?license_key=eq.$key&select=status")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("apikey", supabaseKey)
        conn.setRequestProperty("Authorization", "Bearer $supabaseKey")
        conn.connectTimeout = 5000
        conn.readTimeout = 5000

        if (conn.responseCode == HttpURLConnection.HTTP_OK) {
            val reader = BufferedReader(InputStreamReader(conn.inputStream))
            val response = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) { response.append(line) }
            reader.close()
            
            val jsonArray = JSONArray(response.toString())
            if (jsonArray.length() > 0) {
                val status = jsonArray.getJSONObject(0).getString("status")
                return@withContext status == "approved"
            }
        }
    } catch (e: Exception) { e.printStackTrace() }
    return@withContext false
}
