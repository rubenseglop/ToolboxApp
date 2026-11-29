package com.ruben.utilidades

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.pm.PackageManager
import android.os.Build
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

private data class NearbyBt(val name: String, val address: String, val rssi: Int)

@Composable
fun BluetoothToolsScreen() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(BluetoothManager::class.java) }
    val adapter = remember { manager?.adapter }
    var devices by remember { mutableStateOf<List<NearbyBt>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Pulsa buscar para localizar dispositivos BLE cercanos.") }
    var permissionGranted by remember { mutableStateOf(false) }
    val required = remember {
        if (Build.VERSION.SDK_INT >= 31) arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        permissionGranted = required.all { result[it] == true || ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (!permissionGranted) status = "Se necesitan permisos de dispositivos cercanos para buscar."
    }
    val callback = remember {
        object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val d = result.device
                val name = runCatching { d.name }.getOrNull() ?: result.scanRecord?.deviceName ?: "Dispositivo sin nombre"
                val item = NearbyBt(name, d.address ?: "—", result.rssi)
                devices = (devices.filterNot { it.address == item.address } + item).sortedByDescending { it.rssi }
            }
            override fun onScanFailed(errorCode: Int) { scanning = false; status = "No se pudo iniciar el escaneo (código $errorCode)." }
        }
    }
    DisposableEffect(adapter, scanning) {
        onDispose { if (scanning) runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) } }
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Bluetooth Tools", style = MaterialTheme.typography.headlineSmall)
        Text("Estado: " + when { adapter == null -> "No disponible"; adapter.isEnabled -> "Bluetooth activado"; else -> "Bluetooth desactivado" })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (adapter == null || !adapter.isEnabled) { status = "Activa Bluetooth desde los ajustes del teléfono."; return@Button }
                val allowed = required.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
                if (!allowed) permission.launch(required)
                else {
                    devices = emptyList()
                    status = "Buscando dispositivos Bluetooth Low Energy…"
                    runCatching { adapter.bluetoothLeScanner?.startScan(callback) }.onSuccess { scanning = true }.onFailure { status = it.message ?: "Error al buscar" }
                }
            }, enabled = !scanning) { Text("Buscar dispositivos") }
            OutlinedButton(onClick = { runCatching { adapter?.bluetoothLeScanner?.stopScan(callback) }; scanning = false; status = "Búsqueda detenida." }, enabled = scanning) { Text("Detener") }
        }
        Text(status, style = MaterialTheme.typography.bodySmall)
        Text("Dispositivos encontrados: ${devices.size}", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(devices, key = { it.address }) { device ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(device.name, style = MaterialTheme.typography.titleMedium)
                        Text(device.address, style = MaterialTheme.typography.bodySmall)
                        Text("Señal: ${device.rssi} dBm", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress = { ((device.rssi + 100f) / 70f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        Text("El escaneo detecta anuncios BLE; no todos los accesorios Bluetooth clásicos aparecen aquí. La conexión y el emparejamiento dependen del dispositivo y de Android.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
