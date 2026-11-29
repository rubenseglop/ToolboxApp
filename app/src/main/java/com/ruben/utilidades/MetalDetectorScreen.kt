package com.ruben.utilidades

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

/** Detector orientativo basado en el magnetómetro integrado del teléfono. */
@Composable
fun MetalDetectorScreen() {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }
    if (sensor == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Este móvil no dispone de magnetómetro.", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text("El detector de metales necesita un sensor magnético. No se puede sustituir por la cámara.", textAlign = TextAlign.Center)
        }
        return
    }

    var strength by remember { mutableFloatStateOf(0f) }
    var baseline by remember { mutableFloatStateOf(0f) }
    var calibrated by remember { mutableStateOf(false) }

    DisposableEffect(sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]; val y = event.values[1]; val z = event.values[2]
                strength = sqrt(x*x + y*y + z*z)
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }

    val difference = if (calibrated) strength - baseline else 0f
    val alert = calibrated && difference > 12f
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Detector de metales", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(18.dp))
        Text(String.format(java.util.Locale.getDefault(), "%.1f µT", strength), style = MaterialTheme.typography.displayMedium)
        Text("Intensidad del campo magnético", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        LinearProgressIndicator(progress = { (strength / 150f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(18.dp))
        Text(when {
            alert -> "¡Variación magnética detectada!"
            calibrated -> "Campo estable"
            else -> "Coloca el móvil lejos de objetos metálicos y calibra"
        }, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
            color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(10.dp))
        Text(if (calibrated) String.format(java.util.Locale.getDefault(), "Variación: %+.1f µT", difference)
            else "Lectura inicial: " + String.format(java.util.Locale.getDefault(), "%.1f µT", strength),
            style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(24.dp))
        Button(onClick = { baseline = strength; calibrated = true }) { Text(if (calibrated) "Recalibrar" else "Calibrar ahora") }
        Spacer(Modifier.height(12.dp))
        Text("Acerca lentamente el móvil a un objeto. Los metales ferromagnéticos suelen producir cambios más claros. Es una detección orientativa: no identifica metales ni mide distancias y puede verse afectada por imanes, altavoces y otros campos magnéticos.",
            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
