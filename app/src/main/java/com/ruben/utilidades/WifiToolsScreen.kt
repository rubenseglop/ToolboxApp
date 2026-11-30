package com.ruben.utilidades

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class WifiNetwork(val ssid: String, val bssid: String, val frequency: Int, val level: Int) {
    val quality get() = ((level + 100) * 2.2f).toInt().coerceIn(0, 100)
    val band get() = when { frequency >= 5925 -> "6 GHz"; frequency >= 4900 -> "5 GHz"; frequency > 0 -> "2,4 GHz"; else -> "—" }
}

@Suppress("DEPRECATION")
@Composable
fun WifiToolsScreen() {
    val context = LocalContext.current
    val wifi = remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    val scope = rememberCoroutineScope()
    var ssid by remember { mutableStateOf("—") }
    var ip by remember { mutableStateOf("—") }
    var gateway by remember { mutableStateOf("—") }
    var frequency by remember { mutableStateOf("—") }
    var speed by remember { mutableStateOf("—") }
    var rssi by remember { mutableIntStateOf(-100) }
    var networks by remember { mutableStateOf<List<WifiNetwork>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Pulsa Escanear para analizar las redes cercanas.") }
    val permissions = remember {
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.NEARBY_WIFI_DEVICES)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    fun refresh() {
        val info = wifi.connectionInfo
        ssid = info?.ssid?.removeSurrounding("\"")?.takeIf { it != "<unknown ssid>" } ?: "Red no identificada"
        ip = info?.ipAddress?.let { "%d.%d.%d.%d".format(it and 255, it shr 8 and 255, it shr 16 and 255, it shr 24 and 255) } ?: "—"
        gateway = wifi.dhcpInfo?.gateway?.let { "%d.%d.%d.%d".format(it and 255, it shr 8 and 255, it shr 16 and 255, it shr 24 and 255) } ?: "—"
        frequency = info?.frequency?.takeIf { it > 0 }?.let { it.toString() + " MHz" } ?: "—"
        speed = info?.linkSpeed?.takeIf { it > 0 }?.let { it.toString() + " Mbps" } ?: "—"
        rssi = info?.rssi?.takeIf { it in -100..0 } ?: -100
    }
    fun scan() {
        refresh()
        scanning = true
        message = "Buscando redes cercanas…"
        val accepted = runCatching { wifi.startScan() }.getOrDefault(false)
        scope.launch {
            delay(if (accepted) 1800 else 300)
            networks = runCatching { wifi.scanResults }.getOrDefault(emptyList()).map {
                WifiNetwork(it.SSID.ifBlank { "Red oculta" }, it.BSSID ?: "—", it.frequency, it.level)
            }.sortedByDescending { it.level }
            scanning = false
            message = if (networks.isEmpty()) "Sin resultados nuevos. Android puede limitar el escaneo o exigir ubicación activada."
                else "Análisis actualizado · " + networks.size + " redes encontradas"
            refresh()
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (permissions.all { result[it] == true || ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) scan()
        else message = "Necesitamos permiso de ubicación para leer las redes WiFi cercanas."
    }
    LaunchedEffect(Unit) { refresh() }
    val signal = if (rssi <= -100) 0 else ((rssi + 100) * 2.2f).toInt().coerceIn(0, 100)
    val quality = when { signal >= 80 -> "Excelente"; signal >= 60 -> "Muy buena"; signal >= 40 -> "Correcta"; signal > 0 -> "Débil"; else -> "Sin señal" }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val accentColor = MaterialTheme.colorScheme.primary

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Wifi, null, tint = accentColor)
            Spacer(Modifier.width(8.dp))
            Text("RADAR WIFI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("EN DIRECTO", style = MaterialTheme.typography.labelSmall, color = accentColor)
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SEÑAL DE TU CONEXIÓN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.size(172.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val sw = 13.dp.toPx()
                        drawArc(trackColor, -90f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = StrokeCap.Round))
                        drawArc(accentColor, -90f, 360f * signal / 100f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = StrokeCap.Round))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (rssi <= -100) "—" else rssi.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Text("dBm", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(quality, style = MaterialTheme.typography.titleSmall, color = accentColor)
                    }
                }
                Text(ssid, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(signal.toString() + "% de intensidad estimada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WifiMetric("FRECUENCIA", frequency, Modifier.weight(1f))
            WifiMetric("VELOCIDAD ENLACE", speed, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WifiMetric("DIRECCIÓN IP", ip, Modifier.weight(1f))
            WifiMetric("PUERTA DE ENLACE", gateway, Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Redes cercanas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(onClick = {
                val allowed = permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
                if (allowed) scan() else permission.launch(permissions)
            }, enabled = !scanning) {
                Icon(Icons.Filled.Refresh, null)
                Spacer(Modifier.width(5.dp))
                Text(if (scanning) "Buscando" else "Escanear")
            }
        }
        if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(networks, key = { it.bssid }) { network ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Wifi, null, tint = accentColor)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(network.ssid, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(network.band + " · " + network.frequency + " MHz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(network.level.toString() + " dBm", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.fillMaxWidth().height(7.dp).background(trackColor, CircleShape)) {
                            Box(Modifier.fillMaxWidth(network.quality / 100f).fillMaxHeight().background(accentColor, CircleShape))
                        }
                    }
                }
            }
            if (networks.isEmpty() && !scanning) item {
                Card(Modifier.fillMaxWidth()) { Text("Aquí aparecerán las redes detectadas, ordenadas por intensidad.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        Text("El escaneo depende del hardware, los permisos y las restricciones de Android. No nos conectamos ni modificamos ninguna red.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WifiMetric(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
