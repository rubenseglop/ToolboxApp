package com.ruben.utilidades

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openScanner = intent.getBooleanExtra(EXTRA_OPEN_SCANNER, false)
        setContent { UtilidadesTheme { AppRoot(openScannerInitially = openScanner) } }
    }
    companion object { const val EXTRA_OPEN_SCANNER = "com.ruben.utilidades.OPEN_SCANNER" }
}

private enum class Tool(val label: String, val icon: ImageVector) {
    Lupa("Lupa", Icons.Filled.ZoomIn),
    Escaner("Escáner QR", Icons.Filled.QrCodeScanner),
    Linterna("Linterna", Icons.Filled.FlashlightOn),
    Brujula("Brújula", Icons.Filled.Explore),
    Nivel("Nivel", Icons.Filled.Straighten),
    Conversor("Conversor", Icons.Filled.SwapHoriz),
    Metales("Detector de metales", Icons.Filled.Sensors),
    Sonometro("Sonómetro", Icons.Filled.GraphicEq),
    Nfc("NFC Tools", Icons.Filled.Nfc),
    Bluetooth("Bluetooth Tools", Icons.Filled.Bluetooth),
    Wifi("Radar WiFi", Icons.Filled.Wifi),
    Battery("Mi batería", Icons.Filled.BatteryFull),
    Salud("Salud del dispositivo", Icons.Filled.MonitorHeart),
}

@Composable
private fun AppRoot(openScannerInitially: Boolean = false) {
    val context = LocalContext.current
    var selected by rememberSaveable { mutableIntStateOf(if (openScannerInitially) 1 else -1) }
    val tools = Tool.entries
    val current = tools.getOrNull(selected)
    Scaffold(topBar = {
        Row(
            Modifier
                .fillMaxWidth()
                // La cabecera personalizada no aplica insets automáticamente.
                // Reservamos el área de la barra de estado para evitar que
                // el título y el control de actualizaciones choquen con el reloj.
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (current != null) IconButton(onClick = { selected = -1 }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Volver al inicio")
            }
            Text(current?.label ?: "Utilidades", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            ToolboxUpdateControl(context)
        }
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (current == null) ToolHome(tools) { selected = it }
            else when (current) {
                Tool.Lupa -> MagnifierScreen()
                Tool.Escaner -> ScannerScreen()
                Tool.Linterna -> TorchScreen()
                Tool.Brujula -> CompassScreen()
                Tool.Nivel -> LevelScreen()
                Tool.Conversor -> ConverterScreen()
                Tool.Metales -> MetalDetectorScreen()
                Tool.Sonometro -> SonometerScreen()
                Tool.Nfc -> NfcToolsScreen()
                Tool.Bluetooth -> BluetoothToolsScreen()
                Tool.Wifi -> WifiToolsScreen()
                Tool.Battery -> BatteryScreen()
                Tool.Salud -> DeviceHealthScreen()
            }
        }
    }
}

@Composable
private fun ToolHome(tools: List<Tool>, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("¿Qué necesitas?", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(tools) { index, tool ->
                Card(onClick = { onSelect(index) }, modifier = Modifier.fillMaxWidth().height(116.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(tool.icon, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text(tool.label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilidadesTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}
