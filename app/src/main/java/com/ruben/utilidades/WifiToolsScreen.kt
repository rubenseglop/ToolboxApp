package com.ruben.utilidades

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private data class WifiNetwork(val ssid: String, val bssid: String, val frequency: Int, val level: Int)

@Suppress("DEPRECATION")
@Composable
fun WifiToolsScreen() {
    val context = LocalContext.current
    val wifi = remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    var currentSsid by remember { mutableStateOf("—") }
    var ip by remember { mutableStateOf("—") }
    var gateway by remember { mutableStateOf("—") }
    var frequency by remember { mutableStateOf("—") }
    var linkSpeed by remember { mutableStateOf("—") }
    var networks by remember { mutableStateOf<List<WifiNetwork>>(emptyList()) }
    var message by remember { mutableStateOf("La búsqueda de redes está sujeta a los límites de Android.") }
    val permissions = remember {
        if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.NEARBY_WIFI_DEVICES)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (permissions.all { result[it] == true || ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) scan()
        else message = "Concede los permisos para consultar redes cercanas."
    }
    fun refresh() {
        val info = wifi.connectionInfo
        currentSsid = info?.ssid?.removeSurrounding("\"")?.takeIf { it != "<unknown ssid>" } ?: "No disponible"
        ip = info?.ipAddress?.let { "%d.%d.%d.%d".format(it and 255, it shr 8 and 255, it shr 16 and 255, it shr 24 and 255) } ?: "—"
        gateway = wifi.dhcpInfo?.gateway?.let { "%d.%d.%d.%d".format(it and 255, it shr 8 and 255, it shr 16 and 255, it shr 24 and 255) } ?: "—"
        frequency = if (Build.VERSION.SDK_INT >= 21 && info != null && info.frequency > 0) "${info.frequency} MHz" else "—"
        linkSpeed = info?.linkSpeed?.takeIf { it > 0 }?.let { "$it Mbps" } ?: "—"
    }
    fun scan() {
        refresh()
        val ok = runCatching { wifi.startScan() }.getOrDefault(false)
        val results = runCatching { wifi.scanResults }.getOrDefault(emptyList())
        networks = results.map { WifiNetwork(it.SSID.ifBlank { "(red oculta)" }, it.BSSID ?: "—", it.frequency, it.level) }.sortedByDescending { it.level }
        message = if (ok) "Escaneo solicitado. Android puede limitar su frecuencia; vuelve a intentarlo más tarde." else "Android no ha permitido un nuevo escaneo. Se muestran los últimos resultados disponibles."
    }
    LaunchedEffect(Unit) { refresh() }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Wi-Fi Tools", style = MaterialTheme.typography.headlineSmall)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Conexión actual", style = MaterialTheme.typography.titleMedium)
                WifiLine("Red (SSID)", currentSsid)
                WifiLine("Dirección IP", ip)
                WifiLine("Puerta de enlace", gateway)
                WifiLine("Frecuencia", frequency)
                WifiLine("Velocidad de enlace", linkSpeed)
            }
        }
        Button(onClick = {
            val allowed = permissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
            if (allowed) scan() else permission.launch(permissions)
        }, modifier = Modifier.fillMaxWidth()) { Text("Buscar redes Wi-Fi") }
        Text(message, style = MaterialTheme.typography.bodySmall)
        Text("Redes detectadas: ${networks.size}", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(networks, key = { it.bssid }) { network ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(network.ssid, style = MaterialTheme.typography.titleSmall)
                        Text("${network.frequency} MHz · ${network.level} dBm · ${network.bssid}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Text("Android limita el escaneo Wi-Fi y puede ocultar el SSID o los resultados si la ubicación está desactivada. La app no cambia la configuración ni se conecta a redes automáticamente.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WifiLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
