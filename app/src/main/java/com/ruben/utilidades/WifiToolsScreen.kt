package com.ruben.utilidades

import android.Manifest
import android.graphics.Paint as NativePaint
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class WifiNetwork(val ssid:String,val bssid:String,val frequency:Int,val level:Int) {
    val quality get()=((level+100)*2.2f).toInt().coerceIn(0,100)
    val band get()=when { frequency>=5925->"6 GHz"; frequency>=4900->"5 GHz"; frequency>0->"2,4 GHz"; else->"—" }
    val channel get()=when {
        frequency in 2412..2472 -> (frequency-2407)/5
        frequency==2484 -> 14
        frequency in 5000..5900 -> (frequency-5000)/5
        frequency in 5955..7115 -> (frequency-5950)/5
        else -> 0
    }
}

@Suppress("DEPRECATION")
@Composable
fun WifiToolsScreen() {
    val context=LocalContext.current
    val wifi=remember { context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager }
    val scope=rememberCoroutineScope()
    var ssid by remember { mutableStateOf("—") }
    var ip by remember { mutableStateOf("—") }
    var gateway by remember { mutableStateOf("—") }
    var frequency by remember { mutableStateOf("—") }
    var speed by remember { mutableStateOf("—") }
    var rssi by remember { mutableIntStateOf(-100) }
    var networks by remember { mutableStateOf<List<WifiNetwork>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Pulsa Escanear para analizar el entorno.") }
    val permissions=remember {
        if(Build.VERSION.SDK_INT>=33) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.NEARBY_WIFI_DEVICES)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }
    fun refresh() {
        val info=wifi.connectionInfo
        ssid=info?.ssid?.removeSurrounding("\"")?.takeIf { it!="<unknown ssid>" } ?: "Red no identificada"
        ip=info?.ipAddress?.let { "%d.%d.%d.%d".format(it and 255,it shr 8 and 255,it shr 16 and 255,it shr 24 and 255) } ?: "—"
        gateway=wifi.dhcpInfo?.gateway?.let { "%d.%d.%d.%d".format(it and 255,it shr 8 and 255,it shr 16 and 255,it shr 24 and 255) } ?: "—"
        frequency=info?.frequency?.takeIf { it>0 }?.let { "$it MHz" } ?: "—"
        speed=info?.linkSpeed?.takeIf { it>0 }?.let { "$it Mbps" } ?: "—"
        rssi=info?.rssi?.takeIf { it in -100..0 } ?: -100
    }
    fun scan() {
        refresh(); scanning=true; message="Buscando redes cercanas…"
        val accepted=runCatching { wifi.startScan() }.getOrDefault(false)
        scope.launch {
            delay(if(accepted)1800 else 300)
            networks=runCatching { wifi.scanResults }.getOrDefault(emptyList()).map {
                WifiNetwork(it.SSID.ifBlank { "Red oculta" },it.BSSID ?: "—",it.frequency,it.level)
            }.distinctBy { it.bssid }.sortedByDescending { it.level }
            scanning=false
            message=if(networks.isEmpty()) "Sin resultados. Android puede limitar el escaneo o exigir ubicación activada."
                else "Análisis actualizado · ${networks.size} redes detectadas"
            refresh()
        }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if(permissions.all { result[it]==true || ContextCompat.checkSelfPermission(context,it)==PackageManager.PERMISSION_GRANTED }) scan()
        else message="Necesitamos permiso de ubicación para leer las redes WiFi cercanas."
    }
    LaunchedEffect(Unit) { refresh() }
    val signal=if(rssi<=-100)0 else ((rssi+100)*2.2f).toInt().coerceIn(0,100)
    val quality=when { signal>=80->"Excelente"; signal>=60->"Muy buena"; signal>=40->"Correcta"; signal>0->"Débil"; else->"Sin señal" }
    val accent=MaterialTheme.colorScheme.primary
    val track=MaterialTheme.colorScheme.surfaceVariant
    val muted=MaterialTheme.colorScheme.onSurfaceVariant
    val mediumSignal=MaterialTheme.colorScheme.tertiary
    val radarTransition = rememberInfiniteTransition(label = "wifi-radar")
    val sweepProgress by radarTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(2600), repeatMode = RepeatMode.Restart),
        label = "radar-sweep"
    )
    val pulseProgress by radarTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1400), repeatMode = RepeatMode.Restart),
        label = "radar-pulse"
    )
    // Animación independiente del espectro: barrido luminoso y respiración suave de las curvas.
    val spectrumSweepProgress by radarTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(3200), repeatMode = RepeatMode.Restart),
        label = "spectrum-sweep"
    )
    val spectrumPulse by radarTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1800), repeatMode = RepeatMode.Reverse),
        label = "spectrum-pulse"
    )
    // Fase continua para deformar las propias curvas del espectro.
    val spectrumWavePhase by radarTransition.animateFloat(
        initialValue = 0f, targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(animation = tween(2400), repeatMode = RepeatMode.Restart),
        label = "spectrum-wave"
    )
    val twoFour=networks.filter { it.frequency in 2400..2500 }
    val five=networks.count { it.frequency in 4900..5900 }
    val six=networks.count { it.frequency>=5925 }
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Filled.Wifi,null,tint=accent); Spacer(Modifier.width(8.dp))
            Text("RADAR WIFI",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f)); Text("ANÁLISIS LOCAL",style=MaterialTheme.typography.labelSmall,color=accent)
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.fillMaxWidth().padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("TU SEÑAL",style=MaterialTheme.typography.labelMedium,color=muted)
                        Text(ssid,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,maxLines=1)
                    }
                    Column(horizontalAlignment=Alignment.End) {
                        Text(if(rssi<=-100)"—" else "$rssi dBm",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=accent)
                        Text(quality,style=MaterialTheme.typography.labelSmall,color=muted)
                    }
                }
                Canvas(Modifier.fillMaxWidth().height(188.dp)) {
                    val cx=size.width/2; val cy=size.height/2; val radius=minOf(size.width*0.43f,size.height*0.46f)
                    for(i in 1..4) drawCircle(track,radius*i/4,Offset(cx,cy),style=Stroke(1.dp.toPx()))
                    drawLine(track,Offset(cx-radius,cy),Offset(cx+radius,cy),1.dp.toPx())
                    drawLine(track,Offset(cx,cy-radius),Offset(cx,cy+radius),1.dp.toPx())

                    // Barrido animado: movimiento visual del radar, no una medición de dirección.
                    val sweepAngle = sweepProgress * Math.PI.toFloat() / 180f
                    val sweepEnd = Offset(cx + cos(sweepAngle)*radius, cy + sin(sweepAngle)*radius)
                    drawLine(accent.copy(alpha=.10f), Offset(cx,cy), sweepEnd, 18.dp.toPx(), cap=StrokeCap.Round)
                    drawLine(accent.copy(alpha=.75f), Offset(cx,cy), sweepEnd, 1.8.dp.toPx(), cap=StrokeCap.Round)
                    drawCircle(accent.copy(alpha=.18f + .18f*pulseProgress), (7f + 5f*pulseProgress).dp.toPx(), Offset(cx,cy))
                    drawCircle(accent,4.dp.toPx(),Offset(cx,cy))

                    val labelPaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        textSize = 10.dp.toPx()
                        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
                        setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
                    }
                    networks.take(10).forEachIndexed { index,n ->
                        val angle=(index*137.5-90.0)*Math.PI/180.0
                        val distance=radius*(1f-n.quality/125f).coerceIn(0.18f,0.82f)
                        val x=cx+cos(angle).toFloat()*distance
                        val y=cy+sin(angle).toFloat()*distance
                        val c=when { n.level>=-55->accent; n.level>=-70->mediumSignal; else->muted }
                        drawCircle(c.copy(alpha=.20f), (13f + 3f*pulseProgress).dp.toPx(),Offset(x,y))
                        drawCircle(c,if(n.level>=-60)7.dp.toPx() else 5.dp.toPx(),Offset(x,y))
                        val label = n.ssid.take(15)
                        val canvas = drawContext.canvas.nativeCanvas
                        val labelX = (x + 9.dp.toPx()).coerceAtMost(size.width - 92.dp.toPx())
                        val labelY = (y - 7.dp.toPx()).coerceIn(12.dp.toPx(), size.height - 5.dp.toPx())
                        canvas.drawText(label, labelX, labelY, labelPaint)
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                    WifiLegend(accent,"Fuerte"); WifiLegend(mediumSignal,"Media"); WifiLegend(muted,"Débil")
                }
                Text("Cada punto representa una red detectada; más cerca del centro significa mejor señal.",style=MaterialTheme.typography.labelSmall,color=muted)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            WifiMetric("2,4 GHz",twoFour.size.toString(),Modifier.weight(1f))
            WifiMetric("5 GHz",five.toString(),Modifier.weight(1f))
            WifiMetric("6 GHz",six.toString(),Modifier.weight(1f))
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Espectro 2,4 GHz",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                        Text("Solapamiento aproximado por canal",style=MaterialTheme.typography.labelSmall,color=muted)
                    }
                    Text("${twoFour.size} redes",style=MaterialTheme.typography.labelMedium,color=accent)
                }
                if(twoFour.isNotEmpty()) {
                    Canvas(Modifier.fillMaxWidth().height(132.dp)) {
                        val left=12.dp.toPx(); val right=size.width-12.dp.toPx(); val top=8.dp.toPx(); val bottom=size.height-20.dp.toPx()
                        val plotW=right-left; val plotH=bottom-top
                        for(level in 0..4) {
                            val y=top+plotH*level/4
                            drawLine(track,Offset(left,y),Offset(right,y),1.dp.toPx())
                        }
                        for(ch in 1..13) {
                            val x=left+(ch-1)/12f*plotW
                            drawLine(track,Offset(x,bottom),Offset(x,bottom+3.dp.toPx()),1.dp.toPx())
                        }
                        twoFour.forEach { n ->
                            val ch=n.channel.coerceIn(1,13)
                            val center=left+(ch-1)/12f*plotW
                            val peak=(n.level+100f)/75f*plotH
                            val half=plotW*2.2f/12f
                            val path=Path()
                            // La envolvente se deforma suavemente: la altura sigue anclada al RSSI real.
                            val phase = spectrumWavePhase + (n.channel * 0.47f) + (n.bssid.hashCode() % 17) * 0.08f
                            val breathing = 1f + 0.075f * sin(phase)
                            val widthBreathing = 1f + 0.055f * sin(phase * 0.83f + 1.2f)
                            val animatedHalf = half * widthBreathing
                            val animatedPeak = peak * breathing
                            val steps = 32
                            for(step in 0..steps) {
                                val u = -1f + 2f * step / steps
                                val envelope = kotlin.math.sqrt((1f - u*u).coerceAtLeast(0f))
                                val ripple = 1f + 0.035f * sin(phase + u * 4.2f)
                                val x = center + u * animatedHalf
                                val y = bottom - animatedPeak * envelope * ripple
                                if(step == 0) path.moveTo(x,y) else path.lineTo(x,y)
                            }
                            path.lineTo(center+animatedHalf,bottom)
                            path.lineTo(center-animatedHalf,bottom)
                            path.close()
                            val color=when { n.level>=-55->accent; n.level>=-70->mediumSignal; else->muted }
                            drawPath(path,color.copy(alpha=.13f + .10f*spectrumPulse))
                            drawPath(path,color.copy(alpha=.78f + .22f*spectrumPulse),style=Stroke((1.45f + .35f*spectrumPulse).dp.toPx()))
                        }
                        // Barrido luminoso continuo del espectro (decorativo, no representa un escaneo nuevo).
                        val sweepX = left + spectrumSweepProgress * plotW
                        drawLine(
                            accent.copy(alpha=.16f),
                            Offset(sweepX,top),Offset(sweepX,bottom),
                            10.dp.toPx(),cap=StrokeCap.Round
                        )
                        drawLine(
                            accent.copy(alpha=.88f),
                            Offset(sweepX,top),Offset(sweepX,bottom),
                            1.6.dp.toPx(),cap=StrokeCap.Round
                        )
                        for(ch in 1..13) {
                            val x=left+(ch-1)/12f*plotW
                            drawCircle(muted,2.dp.toPx(),Offset(x,bottom+9.dp.toPx()))
                        }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text("Canal 1",style=MaterialTheme.typography.labelSmall,color=muted)
                        Text("6",style=MaterialTheme.typography.labelSmall,color=muted)
                        Text("11",style=MaterialTheme.typography.labelSmall,color=muted)
                        Text("13",style=MaterialTheme.typography.labelSmall,color=muted)
                    }
                } else Text("Aún no hay redes de 2,4 GHz. Pulsa Escanear para actualizar el análisis.",style=MaterialTheme.typography.bodySmall,color=muted)
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Redes detectadas",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                Text(message,style=MaterialTheme.typography.bodySmall,color=muted)
            }
            FilledTonalButton(onClick={
                val allowed=permissions.all { ContextCompat.checkSelfPermission(context,it)==PackageManager.PERMISSION_GRANTED }
                if(allowed)scan() else permission.launch(permissions)
            },enabled=!scanning) {
                Icon(Icons.Filled.Refresh,null); Spacer(Modifier.width(5.dp)); Text(if(scanning)"Buscando" else "Escanear")
            }
        }
        if(scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=16.dp)) {
            items(networks,key={it.bssid}) { network ->
                Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Filled.Wifi,null,tint=accent); Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(network.ssid,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.SemiBold,maxLines=1)
                                Text("${network.band} · canal ${if(network.channel>0)network.channel else "—"}",style=MaterialTheme.typography.labelSmall,color=muted)
                            }
                            Text("${network.level} dBm",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).background(track,CircleShape)) {
                            Box(Modifier.fillMaxWidth(network.quality/100f).fillMaxHeight().background(accent,CircleShape))
                        }
                    }
                }
            }
            if(networks.isEmpty()&&!scanning) item {
                Card(Modifier.fillMaxWidth()) { Text("Aquí aparecerán las redes cercanas, ordenadas por intensidad.",Modifier.padding(16.dp),color=muted) }
            }
        }
        Text("El análisis es pasivo: no nos conectamos ni modificamos ninguna red. Android puede limitar los escaneos.",style=MaterialTheme.typography.labelSmall,color=muted)
    }
}

@Composable
private fun WifiLegend(color:androidx.compose.ui.graphics.Color,label:String) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(8.dp).background(color,CircleShape))
        Text(label,style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun WifiMetric(title:String,value:String,modifier:Modifier=Modifier) {
    Card(modifier,shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(11.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
            Text("redes",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
