package com.ruben.utilidades

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private data class BatterySnapshot(val level:Int,val temperature:Float,val voltage:Float,val currentMa:Int?,val plugged:Boolean,val status:Int,val health:Int)
private data class BatteryPoint(val level:Int,val temperature:Float,val time:Long)

@Suppress("DEPRECATION")
@Composable
fun BatteryScreen() {
    val context=LocalContext.current
    val manager=remember { context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager }
    var snapshot by remember { mutableStateOf<BatterySnapshot?>(null) }
    val history=remember { mutableStateListOf<BatteryPoint>() }
    fun read(intent:Intent?,record:Boolean=false) {
        if(intent==null)return
        val level=intent.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)
        val scale=intent.getIntExtra(BatteryManager.EXTRA_SCALE,100).coerceAtLeast(1)
        val percent=(level*100f/scale).toInt().coerceIn(0,100)
        val temperature=intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,-1)/10f
        val voltage=intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1)/1000f
        val status=intent.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged=intent.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0
        val health=intent.getIntExtra(BatteryManager.EXTRA_HEALTH,BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val current=runCatching { manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) }.getOrNull()
            ?.takeIf { it!=Int.MIN_VALUE && it!=0 }?.let { kotlin.math.abs(it/1000) }
        snapshot=BatterySnapshot(percent,temperature,voltage,current,plugged,status,health)
        if(record && temperature>0f) {
            history.add(BatteryPoint(percent,temperature,System.currentTimeMillis()))
            if(history.size>120)history.removeAt(0)
        }
    }
    DisposableEffect(context) {
        val receiver=object:BroadcastReceiver(){ override fun onReceive(ctx:Context?,intent:Intent?){ read(intent) } }
        val sticky=ContextCompat.registerReceiver(context,receiver,IntentFilter(Intent.ACTION_BATTERY_CHANGED),ContextCompat.RECEIVER_EXPORTED)
        read(sticky,true)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    LaunchedEffect(Unit) {
        while(true) {
            read(context.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED)),true)
            delay(30000)
        }
    }
    val data=snapshot
    if(data==null){ Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){ CircularProgressIndicator() }; return }
    val charging=data.plugged || data.status==BatteryManager.BATTERY_STATUS_CHARGING || data.status==BatteryManager.BATTERY_STATUS_FULL
    val statusText=when(data.status){
        BatteryManager.BATTERY_STATUS_CHARGING->"Cargando"
        BatteryManager.BATTERY_STATUS_FULL->"Carga completa"
        BatteryManager.BATTERY_STATUS_DISCHARGING->"Descargando"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING->"Sin cargar"
        else->if(charging)"Conectada" else "En batería"
    }
    val healthText=when(data.health){
        BatteryManager.BATTERY_HEALTH_GOOD->"Buena"
        BatteryManager.BATTERY_HEALTH_OVERHEAT->"Sobrecalentada"
        BatteryManager.BATTERY_HEALTH_DEAD->"Agotada"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE->"Sobretensión"
        BatteryManager.BATTERY_HEALTH_COLD->"Fría"
        else->"No disponible"
    }
    val tempColor=when { data.temperature>=45f->MaterialTheme.colorScheme.error; data.temperature>=38f->MaterialTheme.colorScheme.tertiary; else->MaterialTheme.colorScheme.primary }
    val accent=MaterialTheme.colorScheme.primary
    val track=MaterialTheme.colorScheme.surfaceVariant
    val muted=MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Icon(Icons.Filled.BatteryFull,null,tint=accent); Spacer(Modifier.width(8.dp))
            Text("MI BATERÍA",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f)); Text(statusText.uppercase(),style=MaterialTheme.typography.labelSmall,color=accent)
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerHigh)){
            Column(Modifier.fillMaxWidth().padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text("NIVEL DE CARGA",style=MaterialTheme.typography.labelMedium,color=muted)
                Box(Modifier.size(166.dp),contentAlignment=Alignment.Center){
                    Canvas(Modifier.fillMaxSize()){
                        val sw=14.dp.toPx()
                        drawArc(track,-90f,360f,false,style=Stroke(sw,cap=StrokeCap.Round))
                        drawArc(accent,-90f,360f*data.level/100f,false,style=Stroke(sw,cap=StrokeCap.Round))
                    }
                    Column(horizontalAlignment=Alignment.CenterHorizontally){
                        Text(data.level.toString()+"%",style=MaterialTheme.typography.displayMedium,fontWeight=FontWeight.Bold)
                        Icon(if(charging)Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryFull,null,tint=accent,modifier=Modifier.size(26.dp))
                    }
                }
                Text(statusText,style=MaterialTheme.typography.titleMedium,color=accent,fontWeight=FontWeight.SemiBold)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            BatteryMetric("TEMPERATURA",if(data.temperature>0)"%.1f °C".format(data.temperature) else "—","Térmica",Modifier.weight(1f),tempColor)
            BatteryMetric("VOLTAJE",if(data.voltage>0)"%.2f V".format(data.voltage) else "—","Batería",Modifier.weight(1f))
        }
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            BatteryMetric("CORRIENTE",data.currentMa?.let { it.toString()+" mA" } ?: "—",if(charging)"Entrada estimada" else "Consumo estimado",Modifier.weight(1f))
            BatteryMetric("ESTADO",healthText,"Informado por Android",Modifier.weight(1f))
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp)){
            Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Histórico en directo",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                        Text("Una muestra cada 30 segundos · hasta 1 hora",style=MaterialTheme.typography.labelSmall,color=muted)
                    }
                    Text("${history.size} pts",style=MaterialTheme.typography.labelMedium,color=accent)
                }
                Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    BatteryLegend(accent,"Carga %")
                    BatteryLegend(tempColor,"Temperatura")
                }
                Canvas(Modifier.fillMaxWidth().height(148.dp)) {
                    val left=30.dp.toPx(); val right=size.width-8.dp.toPx()
                    val top=10.dp.toPx(); val bottom=size.height-22.dp.toPx()
                    val w=(right-left).coerceAtLeast(1f); val h=(bottom-top).coerceAtLeast(1f)
                    for(i in 0..4) {
                        val y=top+h*i/4
                        drawLine(track,Offset(left,y),Offset(right,y),1.dp.toPx())
                    }
                    if(history.isNotEmpty()) {
                        val points=history.toList()
                        val dx=if(points.size>1)w/(points.size-1) else 0f
                        val levelPath=Path()
                        val tempPath=Path()
                        points.forEachIndexed { index,p ->
                            val x=left+dx*index
                            val yLevel=bottom-(p.level/100f)*h
                            val yTemp=bottom-((p.temperature-20f)/30f).coerceIn(0f,1f)*h
                            if(index==0){ levelPath.moveTo(x,yLevel); tempPath.moveTo(x,yTemp) }
                            else { levelPath.lineTo(x,yLevel); tempPath.lineTo(x,yTemp) }
                        }
                        val fill=Path().apply {
                            addPath(levelPath)
                            lineTo(left+dx*(points.size-1),bottom)
                            lineTo(left,bottom)
                            close()
                        }
                        drawPath(fill,accent.copy(alpha=.10f))
                        drawPath(levelPath,accent,style=Stroke(3.dp.toPx(),cap=StrokeCap.Round))
                        drawPath(tempPath,tempColor,style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                        drawCircle(accent,4.dp.toPx(),Offset(left+dx*(points.size-1),bottom-(points.last().level/100f)*h))
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    Text("Hace 1 h",style=MaterialTheme.typography.labelSmall,color=muted)
                    Text("Ahora",style=MaterialTheme.typography.labelSmall,color=muted)
                }
                Text("El registro empieza al abrir esta pantalla. Se conserva mientras permanezca abierta; aún no ocupa almacenamiento ni se ejecuta en segundo plano.",style=MaterialTheme.typography.labelSmall,color=muted)
            }
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp)){
            Row(Modifier.fillMaxWidth().padding(13.dp),verticalAlignment=Alignment.CenterVertically){
                Icon(Icons.Filled.Bolt,null,tint=accent); Spacer(Modifier.width(10.dp))
                Column{
                    Text("Diagnóstico honesto",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
                    Text("Android no expone en todos los móviles la capacidad real ni los ciclos de batería. No inventamos una cifra de salud: mostramos solo datos que el teléfono comunica.",style=MaterialTheme.typography.bodySmall,color=muted)
                }
            }
        }
    }
}

@Composable
private fun BatteryLegend(color:androidx.compose.ui.graphics.Color,label:String) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(9.dp).background(color,RoundedCornerShape(3.dp)))
        Text(label,style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun BatteryMetric(title:String,value:String,subtitle:String,modifier:Modifier=Modifier,valueColor:androidx.compose.ui.graphics.Color=MaterialTheme.colorScheme.onSurface){
    Card(modifier,shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainer)){
        Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            Text(title,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=valueColor,maxLines=1)
            Text(subtitle,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2)
        }
    }
}
