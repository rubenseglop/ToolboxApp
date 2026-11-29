package com.ruben.utilidades

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.sqrt

@Composable
fun SonometerScreen() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var running by remember { mutableStateOf(false) }
    var db by remember { mutableFloatStateOf(0f) }
    var minimum by remember { mutableFloatStateOf(120f) }
    var maximum by remember { mutableFloatStateOf(0f) }
    var average by remember { mutableFloatStateOf(0f) }
    var count by remember { mutableIntStateOf(0) }

    LaunchedEffect(running, granted) {
        if (!running || !granted) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val rate = 44100
            val minBuffer = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            if (minBuffer <= 0) return@withContext
            val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuffer, 4096))
            try {
                if (recorder.state != AudioRecord.STATE_INITIALIZED) return@withContext
                val samples = ShortArray(2048)
                recorder.startRecording()
                while (isActive && running) {
                    val read = recorder.read(samples, 0, samples.size)
                    if (read > 0) {
                        var sum = 0.0
                        for (i in 0 until read) { val v = samples[i].toDouble() / 32768.0; sum += v * v }
                        val rms = sqrt(sum / read)
                        // Estimación orientativa basada en dBFS, no es un sonómetro calibrado.
                        val measured = (20.0 * log10(rms.coerceAtLeast(0.000001)) + 90.0).toFloat().coerceIn(0f, 120f)
                        withContext(Dispatchers.Main) {
                            db = measured
                            minimum = minOf(minimum, measured)
                            maximum = maxOf(maximum, measured)
                            count++
                            average += (measured - average) / count
                        }
                    }
                }
            } finally { try { recorder.stop() } catch (_: Exception) {}; recorder.release() }
        }
    }

    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Sonómetro", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(24.dp))
        Text(if (running) "%.1f".format(db) else "—", style = MaterialTheme.typography.displayLarge)
        Text("dB · estimación orientativa", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(20.dp))
        LinearProgressIndicator(progress = { (db / 120f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MeterStat("Mínimo", if (count > 0) minimum else 0f)
            MeterStat("Promedio", average)
            MeterStat("Máximo", maximum)
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = {
                if (!granted) permission.launch(Manifest.permission.RECORD_AUDIO)
                else { if (!running) { minimum = 120f; maximum = 0f; average = 0f; count = 0 }; running = !running }
            }) { Text(if (running) "Detener" else "Iniciar medición") }
            OutlinedButton(onClick = { minimum = 120f; maximum = 0f; average = 0f; count = 0 }) { Text("Reiniciar") }
        }
        Spacer(Modifier.height(18.dp))
        Text("La lectura depende del micrófono y del fabricante. No está calibrada y no sustituye un sonómetro profesional ni sirve como medición legal.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MeterStat(label: String, value: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("%.1f dB".format(value), style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
