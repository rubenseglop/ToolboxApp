package com.ruben.utilidades

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.Charset

@Composable
fun NfcToolsScreen() {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val adapter = remember { NfcAdapter.getDefaultAdapter(context) }
    val lifecycle = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var tagInfo by remember { mutableStateOf("Acerca una etiqueta NFC al teléfono.") }
    var writeText by remember { mutableStateOf("") }
    var pendingWrite by remember { mutableStateOf(false) }
    val latestPendingWrite by rememberUpdatedState(pendingWrite)
    val latestWriteText by rememberUpdatedState(writeText)
    var enabled by remember { mutableStateOf(adapter?.isEnabled == true) }

    DisposableEffect(lifecycle, adapter, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) enabled = adapter?.isEnabled == true
            if (event == Lifecycle.Event.ON_RESUME && adapter != null && activity != null && adapter.isEnabled) {
                val callback = NfcAdapter.ReaderCallback { tag ->
                    val result = runCatching {
                        if (latestPendingWrite) {
                            val record = NdefRecord.createTextRecord("es", latestWriteText)
                            val message = NdefMessage(arrayOf(record))
                            val ndef = Ndef.get(tag)
                            if (ndef != null) {
                                ndef.connect()
                                if (ndef.isWritable && ndef.maxSize >= message.toByteArray().size) ndef.writeNdefMessage(message) else throw IllegalStateException("Etiqueta no escribible o sin espacio")
                                ndef.close()
                            } else {
                                val formatable = NdefFormatable.get(tag) ?: throw IllegalStateException("Etiqueta no compatible con NDEF")
                                formatable.connect(); formatable.format(message); formatable.close()
                            }
                            "¡Etiqueta escrita correctamente!"
                        } else {
                            val tech = tag.techList.joinToString(", ") { it.substringAfterLast('.') }
                            val ndef = Ndef.get(tag)
                            val records = if (ndef != null) {
                                ndef.connect()
                                val msg = ndef.ndefMessage
                                ndef.close()
                                msg?.records?.joinToString("\n") { record ->
                                    val payload = record.payload
                                    if (record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT) && payload.isNotEmpty()) {
                                        val langLength = payload[0].toInt() and 0x3f
                                        String(payload, 1 + langLength, payload.size - 1 - langLength, Charset.forName("UTF-8"))
                                    } else String(payload, Charset.forName("UTF-8")).take(500)
                                } ?: "Etiqueta sin registros NDEF"
                            } else "No contiene NDEF"
                            "ID: " + tag.id.joinToString("") { "%02X".format(it) } + "\nTecnologías: $tech\nContenido:\n$records"
                        }
                    }.getOrElse { "Error NFC: ${it.message ?: "no se pudo leer/escribir"}" }
                    activity.runOnUiThread { tagInfo = result; if (latestPendingWrite) pendingWrite = false }
                }
                adapter.enableReaderMode(activity, callback, NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V, null)
            }
            if (event == Lifecycle.Event.ON_PAUSE && adapter != null && activity != null) adapter.disableReaderMode(activity)
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer); if (adapter != null && activity != null) adapter.disableReaderMode(activity) }
    }

    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("NFC Tools", style = MaterialTheme.typography.headlineSmall)
        Text(if (adapter == null) "Este teléfono no dispone de NFC." else if (!enabled) "Activa NFC en los ajustes del teléfono." else if (pendingWrite) "Acerca la etiqueta para escribir…" else "Lector preparado: acerca una etiqueta NFC.", textAlign = TextAlign.Center)
        Card(Modifier.fillMaxWidth()) { Text(tagInfo, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium) }
        OutlinedTextField(value = writeText, onValueChange = { writeText = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Texto que quieres escribir") }, minLines = 2)
        Button(onClick = { if (adapter?.isEnabled == true && writeText.isNotBlank()) { pendingWrite = true; tagInfo = "Acerca una etiqueta NFC compatible y escribible." } }, enabled = adapter?.isEnabled == true && writeText.isNotBlank() && !pendingWrite, modifier = Modifier.fillMaxWidth()) { Text("Escribir texto en etiqueta") }
        Text("La escritura requiere una etiqueta compatible, desbloqueada y con espacio disponible. No se modifican etiquetas automáticamente.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (adapter == null) Text("Puedes consultar la compatibilidad NFC en las especificaciones del móvil.", style = MaterialTheme.typography.bodySmall)
    }
}
