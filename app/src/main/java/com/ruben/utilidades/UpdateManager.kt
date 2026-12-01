package com.ruben.utilidades

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ToolboxUpdate(
    val version: String,
    val notes: String,
    val apkUrl: String
)

fun checkToolboxUpdate(currentVersion: String): ToolboxUpdate? {
    val connection = URL("https://api.github.com/repos/rubenseglop/ToolboxApp/releases/latest")
        .openConnection() as HttpURLConnection
    connection.connectTimeout = 12000
    connection.readTimeout = 15000
    connection.setRequestProperty("User-Agent", "Utilidades-Android")
    connection.setRequestProperty("Accept", "application/vnd.github+json")

    val json = try {
        val code = connection.responseCode
        if (code !in 200..299) {
            throw IllegalStateException("GitHub respondió HTTP $code")
        }
        JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    } finally {
        connection.disconnect()
    }

    val version = json.optString("tag_name").removePrefix("v").trim()
    if (version.isBlank() || compareVersions(version, currentVersion) <= 0) return null

    val assets = json.optJSONArray("assets") ?: return null
    var apkUrl = ""
    for (index in 0 until assets.length()) {
        val asset = assets.optJSONObject(index) ?: continue
        if (asset.optString("name").lowercase(Locale.ROOT).endsWith(".apk")) {
            apkUrl = asset.optString("browser_download_url")
            break
        }
    }
    if (apkUrl.isBlank()) {
        throw IllegalStateException("La última Release no contiene una APK.")
    }
    return ToolboxUpdate(version, json.optString("body"), apkUrl)
}

private fun compareVersions(first: String, second: String): Int {
    val left = first.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
    val right = second.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
    for (index in 0 until maxOf(left.size, right.size)) {
        val result = left.getOrElse(index) { 0 }.compareTo(right.getOrElse(index) { 0 })
        if (result != 0) return result
    }
    return 0
}

suspend fun installToolboxUpdate(context: Context, apkUrl: String, onProgress: (Long, Long) -> Unit = { _, _ -> }) {
    if (!context.packageManager.canRequestPackageInstalls()) {
        val settings = Intent(
            android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:" + context.packageName)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(settings)
        throw IllegalStateException(
            "Autoriza a Utilidades a instalar aplicaciones y vuelve a pulsar «Descargar e instalar»."
        )
    }

    val apk = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "toolboxapp/updates").apply { mkdirs() }
        val destination = File(folder, "utilidades-update.apk")
        val connection = URL(apkUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 60000
        connection.setRequestProperty("User-Agent", "Utilidades-Android")
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("Descarga HTTP $code")
            connection.inputStream.use { input ->
                destination.outputStream().use { output ->
                    val total = connection.contentLengthLong
                    var downloaded = 0L
                    var lastReported = 0L
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        if (downloaded - lastReported >= 256 * 1024L || (total > 0 && downloaded >= total)) {
                            onProgress(downloaded, total)
                            lastReported = downloaded
                        }
                    }
                    output.flush()
                }
            }
        } finally {
            connection.disconnect()
        }
        destination
    }

    val uri = FileProvider.getUriForFile(
        context,
        context.packageName + ".fileprovider",
        apk
    )
    val install = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(install)
}
