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
                    if (checking || installing) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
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
                                    installToolboxUpdate(context, available.apkUrl)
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
