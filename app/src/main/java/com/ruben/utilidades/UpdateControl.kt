package com.ruben.utilidades

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ToolboxUpdateControl(context: Context) {
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<ToolboxUpdate?>(null) }
    var status by remember { mutableStateOf("Comprobando actualizaciones…") }
    var checking by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }
    var downloadedBytes by remember { mutableStateOf(0L) }
    var totalBytes by remember { mutableStateOf(-1L) }
    var showDialog by remember { mutableStateOf(false) }

    suspend fun checkForUpdates() {
        checking = true
        status = "Comprobando actualizaciones…"
        try {
            update = withContext(Dispatchers.IO) {
                checkToolboxUpdate(BuildConfig.VERSION_NAME)
            }
            status = if (update == null) {
                "Utilidades está actualizada (v${BuildConfig.VERSION_NAME})."
            } else {
                "Hay una nueva versión disponible."
            }
            if (update != null) showDialog = true
        } catch (error: Exception) {
            status = "No se pudo comprobar: ${error.localizedMessage ?: "sin conexión"}"
        } finally {
            checking = false
        }
    }

    LaunchedEffect(Unit) {
        checkForUpdates()
    }

    IconButton(onClick = { showDialog = true }) {
        Icon(
            imageVector = Icons.Rounded.SystemUpdate,
            contentDescription = "Comprobar actualizaciones",
            tint = MaterialTheme.colorScheme.primary
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { if (!installing) showDialog = false },
            title = { Text("Actualizaciones") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(status)
                    update?.let { available ->
                        Text("Utilidades v${available.version}", style = MaterialTheme.typography.titleMedium)
                        if (available.notes.isNotBlank()) {
                            Text(available.notes.take(900), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (checking) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                    if (installing) {
                        if (totalBytes > 0) {
                            androidx.compose.material3.LinearProgressIndicator(progress = downloadProgress / 100f, modifier = Modifier.fillMaxWidth())
                            Text("${downloadProgress.toInt()} % · ${"%.1f".format(downloadedBytes / 1048576f)} / ${"%.1f".format(totalBytes / 1048576f)} MB", style = MaterialTheme.typography.bodySmall)
                        } else {
                            androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text("Descargando APK…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                if (update != null) {
                    TextButton(
                        enabled = !installing,
                        onClick = {
                            val available = update ?: return@TextButton
                            scope.launch {
                                installing = true
                                try {
                                    installToolboxUpdate(context, available.apkUrl) { downloaded, total ->
                                        scope.launch {
                                            downloadedBytes = downloaded
                                            totalBytes = total
                                            if (total > 0) downloadProgress = downloaded.toFloat() / total * 100f
                                        }
                                    }
                                    status = "APK descargada. Confirma la instalación en Android."
                                } catch (error: Exception) {
                                    status = error.localizedMessage ?: "No se pudo iniciar la instalación."
                                } finally {
                                    installing = false
                                }
                            }
                        }
                    ) {
                        Text(if (installing) "Preparando…" else "Descargar e instalar")
                    }
                } else {
                    TextButton(
                        enabled = !checking,
                        onClick = { scope.launch { checkForUpdates() } }
                    ) {
                        Text(if (checking) "Comprobando…" else "Comprobar de nuevo")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !installing,
                    onClick = { showDialog = false }
                ) {
                    Text("Cerrar")
                }
            }
        )
    }
}
