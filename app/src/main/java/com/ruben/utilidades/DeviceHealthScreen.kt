package com.ruben.utilidades

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Locale

private data class DeviceHealthSnapshot(
    val totalRam: Long, val availableRam: Long,
    val totalStorage: Long, val freeStorage: Long,
    val batteryPercent: Int?, val batteryTemp: Float?,
    val thermalStatus: String
)

@Composable
fun DeviceHealthScreen() {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(readDeviceHealth(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            snapshot = readDeviceHealth(context)
            delay(3000)
        }
    }
    val s = snapshot
    val ramUsed = (s.totalRam - s.availableRam).coerceAtLeast(0)
    val storageUsed = (s.totalStorage - s.freeStorage).coerceAtLeast(0)
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("SALUD DEL DISPOSITIVO", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("${Build.MANUFACTURER} ${Build.MODEL}", style = MaterialTheme.typography.titleLarge)
        Text("Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        HealthMetric(Icons.Filled.Memory, "Memoria RAM", formatBytes(ramUsed) + " / " + formatBytes(s.totalRam),
            if (s.totalRam > 0) ramUsed.toFloat() / s.totalRam else 0f)
        HealthMetric(Icons.Filled.Storage, "Almacenamiento interno", formatBytes(storageUsed) + " / " + formatBytes(s.totalStorage),
            if (s.totalStorage > 0) storageUsed.toFloat() / s.totalStorage else 0f)
        HealthMetric(Icons.Filled.BatteryFull, "Batería", s.batteryPercent?.let { "$it %" } ?: "No disponible",
            (s.batteryPercent ?: 0) / 100f)
        HealthMetric(Icons.Filled.Thermostat, "Temperatura de batería",
            s.batteryTemp?.let { String.format(Locale.getDefault(), "%.1f °C", it) } ?: "No disponible", 0f, false)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(16.dp)) {
                Text("Estado térmico del sistema", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text(s.thermalStatus, style = MaterialTheme.typography.titleMedium,
                    color = if (s.thermalStatus.contains("crít", true) || s.thermalStatus.contains("severo", true))
                        MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                Text("Lectura proporcionada por Android. No se inventan temperaturas de CPU o GPU cuando el fabricante no las expone.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Actualización automática cada 3 segundos · sin permisos especiales ni servicios en segundo plano.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HealthMetric(icon: ImageVector, title: String, value: String, fraction: Float, showBar: Boolean = true) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row {
                androidx.compose.material3.Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 7.dp))
                Text(title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                Text(value, fontWeight = FontWeight.SemiBold)
            }
            if (showBar) LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun readDeviceHealth(context: Context): DeviceHealthSnapshot {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
    val stat = StatFs(context.filesDir.absolutePath)
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
    val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)?.takeIf { it > 0 }?.div(10f)
    val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val power = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        when (power.currentThermalStatus) {
            android.os.PowerManager.THERMAL_STATUS_NONE -> "Normal"
            android.os.PowerManager.THERMAL_STATUS_LIGHT -> "Ligero"
            android.os.PowerManager.THERMAL_STATUS_MODERATE -> "Moderado"
            android.os.PowerManager.THERMAL_STATUS_SEVERE -> "Severo"
            android.os.PowerManager.THERMAL_STATUS_CRITICAL -> "Crítico"
            android.os.PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergencia"
            else -> "Desconocido"
        }
    } else "No disponible en esta versión de Android"
    return DeviceHealthSnapshot(
        memory.totalMem, memory.availMem,
        stat.totalBytes, stat.availableBytes,
        if (level >= 0) (level * 100f / scale).toInt() else null,
        temp, thermal
    )
}

private fun formatBytes(bytes: Long): String {
    val gb = bytes / 1024.0 / 1024.0 / 1024.0
    return if (gb >= 1.0) String.format(Locale.getDefault(), "%.1f GB", gb)
    else String.format(Locale.getDefault(), "%.0f MB", bytes / 1024.0 / 1024.0)
}
