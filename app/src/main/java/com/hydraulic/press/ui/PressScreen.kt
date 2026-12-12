package com.hydraulic.press.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.hydraulic.press.engine.CameraController.Preset
import com.hydraulic.press.engine.FilamentView
import com.hydraulic.press.press.HydraulicSim
import com.hydraulic.press.objects.ObjectKind
import java.util.Locale

private val Panel=Color(0xD9182028)
private val Accent=Color(0xFFB9D8E3)
private fun n(v:Float,decimals:Int=0)=String.format(Locale.US,"%."+decimals+"f",v)

@Composable
private fun Metric(label:String,value:String,modifier:Modifier=Modifier) {
    Column(modifier.padding(horizontal=6.dp,vertical=3.dp)) {
        Text(label,color=Accent,fontSize=10.sp)
        Text(value,color=Color.White,fontSize=15.sp)
    }
}

@Composable
fun PressScreen(surface:FilamentView) {
    var selected by remember { mutableStateOf(Preset.OVERVIEW) }
    var settings by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(ObjectKind.WATERMELON) }
    val s=surface.telemetry
    val pressing=s.motion==HydraulicSim.Motion.PRESS
    MaterialTheme(colorScheme=darkColorScheme(primary=Accent)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF10151B))) {
            AndroidView(factory={surface},modifier=Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(10.dp)
                .background(Panel,RoundedCornerShape(12.dp)).padding(9.dp)) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                    Column {
                        Text("HYDRAULIC",color=Color.White,fontSize=17.sp)
                        Text("SIMULATION / PHASE 05",color=Accent,fontSize=10.sp)
                    }
                    Text(s.state.name.replace('_',' '),color=if(s.relief) Color(0xFFFFB86A) else Accent,fontSize=12.sp)
                }
                Row(Modifier.fillMaxWidth()) {
                    Metric("PRESSURE",n(s.pressureBar,1)+" bar",Modifier.weight(1f))
                    Metric("PRESSURE",n(s.pressurePsi)+" psi",Modifier.weight(1f))
                    Metric("STROKE",n(s.strokeMm)+" mm",Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth()) {
                    Metric("FORCE",n(s.forceKn,1)+" kN",Modifier.weight(1f))
                    Metric("FORCE",n(s.forceTons,1)+" t",Modifier.weight(1f))
                    Metric("COMPRESSION",if(s.objectKind!=ObjectKind.EMPTY) n(s.compressionMm)+" mm" else "Empty",Modifier.weight(1f))
                }
                Text(if(s.objectKind==ObjectKind.EMPTY) "Empty bed" else s.objectKind.label+" · "+s.objectState.name.replace('_',' ')+(if(s.objectKind==ObjectKind.GLASS) " · "+s.debris.count { !it.dust }+" shards" else ""),color=Accent,fontSize=11.sp)
                LinearProgressIndicator(progress={ (s.forceKn/s.forceLimit).coerceIn(0f,1f) },
                    modifier=Modifier.fillMaxWidth().height(4.dp),color=if(s.relief) Color(0xFFFFB86A) else Accent)
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(10.dp)
                .background(Panel,RoundedCornerShape(12.dp)).padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                if(settings) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        ObjectKind.entries.filter { it!=ObjectKind.EMPTY }.forEach { kind ->
                            FilterChip(selected=pick==kind,onClick={pick=kind},label={Text(kind.label,fontSize=12.sp)})
                        }
                    }
                    TextButton(onClick=surface::clearDebris,modifier=Modifier.height(32.dp)) { Text("Clear debris",fontSize=12.sp) }
                    Text("Max force: "+n(s.forceLimit)+" kN ("+n(s.forceLimit/9.80665f,1)+" t)",color=Accent,fontSize=12.sp)
                    Slider(value=s.forceLimit,onValueChange=surface::setMaxForce,valueRange=20f..240f,modifier=Modifier.height(36.dp))
                    Text("Press speed: "+n(s.speed)+" mm/s",color=Accent,fontSize=12.sp)
                    Slider(value=s.speed,onValueChange=surface::setSpeed,valueRange=30f..180f,modifier=Modifier.height(36.dp))
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        OutlinedButton(onClick={ surface.spawn(pick) },modifier=Modifier.weight(1f),contentPadding=PaddingValues(4.dp)) { Text("Spawn",fontSize=12.sp) }
                        OutlinedButton(onClick=surface::clearBlock,modifier=Modifier.weight(1f),contentPadding=PaddingValues(4.dp)) { Text("Clear object",fontSize=12.sp) }
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    listOf(Preset.OVERVIEW to "Overview",Preset.CLOSE_UP to "Close-up",Preset.TOP_SIDE to "Top/side").forEach { (p,label) ->
                        FilterChip(selected=selected==p,onClick={selected=p; surface.controls.preset(p)},label={Text(label,fontSize=11.sp)},modifier=Modifier.weight(1f))
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    Button(onClick=surface::togglePress,modifier=Modifier.weight(1.2f).height(48.dp),contentPadding=PaddingValues(4.dp),
                        colors=ButtonDefaults.buttonColors(containerColor=if(pressing) Color(0xFFFFB86A) else Accent,contentColor=Color(0xFF10151B))) {
                        Text(if(pressing) "HOLD" else "PRESS",fontSize=14.sp)
                    }
                    OutlinedButton(onClick=surface::retract,modifier=Modifier.weight(1f).height(48.dp),contentPadding=PaddingValues(4.dp)) { Text("RETRACT",fontSize=12.sp) }
                    OutlinedButton(onClick=surface::reset,modifier=Modifier.weight(.8f).height(48.dp),contentPadding=PaddingValues(4.dp)) { Text("RESET",fontSize=12.sp) }
                }
                TextButton(onClick={settings=!settings},modifier=Modifier.height(34.dp)) {
                    Text(if(settings) "Hide settings" else "Object / force / speed",fontSize=12.sp)
                }
            }
        }
    }
}
