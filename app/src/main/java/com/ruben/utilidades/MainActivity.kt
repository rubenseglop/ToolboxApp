package com.ruben.utilidades

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openScanner = intent.getBooleanExtra(EXTRA_OPEN_SCANNER, false)
        setContent {
            UtilidadesTheme {
                AppRoot(openScannerInitially = openScanner)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_SCANNER = "com.ruben.utilidades.OPEN_SCANNER"
    }
}

private enum class Tool(val label: String, val icon: ImageVector) {
    Lupa("Lupa", Icons.Filled.ZoomIn),
    Escaner("Escáner QR", Icons.Filled.QrCodeScanner),
    Linterna("Linterna", Icons.Filled.FlashlightOn),
    Brujula("Brújula", Icons.Filled.Explore),
    Nivel("Nivel", Icons.Filled.Straighten),
    Conversor("Conversor", Icons.Filled.SwapHoriz),
}

@Composable
private fun AppRoot(openScannerInitially: Boolean = false) {
    val context = LocalContext.current
    var selected by rememberSaveable { mutableIntStateOf(if (openScannerInitially) 1 else 0) }
    val tools = Tool.entries

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Utilidades", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.weight(1f))
                ToolboxUpdateControl(context)
            }
        },
        bottomBar = {
            NavigationBar {
                tools.forEachIndexed { index, tool ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(tool.icon, contentDescription = tool.label) },
                        label = { Text(tool.label, maxLines = 1) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (tools[selected]) {
                Tool.Lupa -> MagnifierScreen()
                Tool.Escaner -> ScannerScreen()
                Tool.Linterna -> TorchScreen()
                Tool.Brujula -> CompassScreen()
                Tool.Nivel -> LevelScreen()
                Tool.Conversor -> ConverterScreen()
            }
        }
    }
}

@Composable
private fun UtilidadesTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}
