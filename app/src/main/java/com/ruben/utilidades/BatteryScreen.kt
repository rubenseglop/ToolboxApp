package com.ruben.utilidades

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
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
private data class BatteryPoint(val level:Int)

@Suppress("DEPRECATION")
@Composable
fun BatteryScreen() {
    val context=LocalContext.current
    val manager=remember { context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager }
    var snapshot by remember { mutableStateOf<BatterySnapshot?>(null) }
    val history=remember { mutableStateListOf<BatteryPoint>() }
    fun read(intent:Intent?) {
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
        if(temperature>0f && (history.isEmpty() || history.last().level!=percent)) {
            history.add(BatteryPoint(percent))
            if(history.size>40)history.removeAt(0)
        }
    }
    DisposableEffect(context) {
        val receiver=object:BroadcastReceiver(){ override fun onReceive(ctx:Context?,intent:Intent?){ read(intent) } }
        val sticky=ContextCompat.registerReceiver(context,receiver,IntentFilter(Intent.ACTION_BATTERY_CHANGED),ContextCompat.RECEIVER_EXPORTED)
        read(sticky)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    LaunchedEffect(Unit) {
        while(true) {
            read(context.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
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
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Icon(Icons.Filled.BatteryFull,null,tint=accent); Spacer(Modifier.width(8.dp))
            Text("MI BATERÍA",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f)); Text(statusText.uppercase(),style=MaterialTheme.typography.labelSmall,color=accent)
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerHigh)){
            Column(Modifier.fillMaxWidth().padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Text("NIVEL DE CARGA",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.size(178.dp),contentAlignment=Alignment.Center){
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
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp)){
            Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                Text("Evolución reciente",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                Text("Muestras mientras esta pantalla está abierta",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                if(history.size>=2){
                    Canvas(Modifier.fillMaxWidth().height(84.dp)){
                        val step=size.width/(history.size-1).coerceAtLeast(1)
                        val path=Path()
                        history.forEachIndexed { index,point ->
                            val x=index*step; val y=size.height-point.level/100f*size.height
                            if(index==0)path.moveTo(x,y) else path.lineTo(x,y)
                        }
                        drawPath(path,accent,style=Stroke(3.dp.toPx(),cap=StrokeCap.Round))
                        history.forEachIndexed { index,point -> drawCircle(accent,4.dp.toPx(),Offset(index*step,size.height-point.level/100f*size.height)) }
                    }
                }else{
                    LinearProgressIndicator(progress={data.level/100f},modifier=Modifier.fillMaxWidth())
                    Text("La gráfica irá tomando forma con el tiempo.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp)){
            Row(Modifier.fillMaxWidth().padding(13.dp),verticalAlignment=Alignment.CenterVertically){
                Icon(Icons.Filled.Bolt,null,tint=accent); Spacer(Modifier.width(10.dp))
                Column{
                    Text("Diagnóstico honesto",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold)
                    Text("Android no expone en todos los móviles la capacidad real ni los ciclos de batería. No inventamos una cifra de salud: mostramos solo datos que el teléfono comunica.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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
