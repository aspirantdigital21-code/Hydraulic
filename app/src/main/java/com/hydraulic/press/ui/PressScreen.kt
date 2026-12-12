package com.hydraulic.press.ui

import androidx.activity.compose.BackHandler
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

private val Panel=Color(0xB914191D)
private val Accent=Color(0xFFD7DBD9)
private fun n(v:Float,decimals:Int=0)=String.format(Locale.US,"%."+decimals+"f",v)

@Composable
fun PressScreen(surface:FilamentView) {
    var selected by remember { mutableStateOf(Preset.OVERVIEW) }
    var settings by remember { mutableStateOf(false) }
    var pick by remember { mutableStateOf(ObjectKind.WATERMELON) }
    val s=surface.telemetry
    val pressing=s.motion==HydraulicSim.Motion.PRESS
    val clean=surface.cleanMode
    BackHandler(enabled=clean) { surface.setClean(false) }
    MaterialTheme(colorScheme=darkColorScheme(primary=Accent)) {
        Box(Modifier.fillMaxSize().background(Color(0xFF10151B))) {
            AndroidView(factory={surface},modifier=Modifier.fillMaxSize())
            if(!clean) {
                Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(8.dp)
                    .background(Panel,RoundedCornerShape(9.dp)).padding(8.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                        Text("HYDRAULIC  /  SIMULATION",fontSize=11.sp,color=Accent)
                        Text(surface.fps.toString()+" FPS",fontSize=10.sp,color=Accent)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(n(s.pressureBar,1)+" bar",fontSize=17.sp,color=Color.White)
                        Text(n(s.forceKn,1)+" kN",fontSize=17.sp,color=Color.White)
                        Text(n(s.strokeMm)+" mm",fontSize=17.sp,color=Color.White)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Text(n(s.pressurePsi)+" psi",fontSize=10.sp,color=Accent)
                        Text(n(s.forceTons,1)+" t",fontSize=10.sp,color=Accent)
                        Text("Crush "+n(s.compressionMm)+" mm",fontSize=10.sp,color=Accent)
                    }
                    Text(s.objectKind.label+" · "+s.objectState.name.replace('_',' ')+" / "+s.state.name.replace('_',' '),fontSize=11.sp,color=if(s.relief) Color(0xFFFFB86A) else Accent)
                    LinearProgressIndicator(progress={ (s.forceKn/s.forceLimit).coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth().height(3.dp))
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(8.dp)
                    .background(Panel,RoundedCornerShape(9.dp)).padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    if(settings) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            ObjectKind.entries.filter { it!=ObjectKind.EMPTY }.forEach { kind ->
                                FilterChip(selected=pick==kind,onClick={pick=kind},label={Text(kind.label,fontSize=12.sp)})
                            }
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick={surface.spawn(pick);settings=false},modifier=Modifier.weight(1f),contentPadding=PaddingValues(2.dp)) { Text("Spawn",fontSize=11.sp) }
                            OutlinedButton(onClick=surface::clearDebris,modifier=Modifier.weight(1f),contentPadding=PaddingValues(2.dp)) { Text("Debris",fontSize=11.sp) }
                            OutlinedButton(onClick=surface::clearBlock,modifier=Modifier.weight(1f),contentPadding=PaddingValues(2.dp)) { Text("Clear",fontSize=11.sp) }
                        }
                        Text("Force limit "+n(s.forceLimit)+" kN · Speed "+n(s.speed)+" mm/s",fontSize=11.sp,color=Accent)
                        Slider(value=s.forceLimit,onValueChange=surface::setMaxForce,valueRange=20f..240f,modifier=Modifier.height(32.dp))
                        Slider(value=s.speed,onValueChange=surface::setSpeed,valueRange=30f..180f,modifier=Modifier.height(32.dp))
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                            FilterChip(selected=surface.soundOn,onClick=surface::toggleSound,label={Text(if(surface.soundOn) "Sound on" else "Sound off",fontSize=11.sp)})
                            FilterChip(selected=surface.highQuality,onClick=surface::toggleQuality,label={Text(if(surface.highQuality) "Quality" else "Performance",fontSize=11.sp)})
                        }
                        Text("Clean mode: double tap to press/hold; long press or Back to restore HUD.",fontSize=10.sp,color=Accent)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        listOf(Preset.OVERVIEW to "Overview",Preset.CLOSE_UP to "Close-up",Preset.TOP_SIDE to "Top/side").forEach { (p,label) ->
                            FilterChip(selected=selected==p,onClick={selected=p;surface.controls.preset(p)},label={Text(label,fontSize=10.sp)},modifier=Modifier.weight(1f))
                        }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        Button(onClick=surface::togglePress,modifier=Modifier.weight(1.2f).height(42.dp),contentPadding=PaddingValues(3.dp),
                            colors=ButtonDefaults.buttonColors(containerColor=if(pressing) Color(0xFFFFB86A) else Accent,contentColor=Color(0xFF10151B))) {
                            Text(if(pressing) "HOLD" else "PRESS",fontSize=13.sp)
                        }
                        OutlinedButton(onClick=surface::retract,modifier=Modifier.weight(1f).height(42.dp),contentPadding=PaddingValues(3.dp)) { Text("RETRACT",fontSize=11.sp) }
                        OutlinedButton(onClick=surface::reset,modifier=Modifier.weight(.8f).height(42.dp),contentPadding=PaddingValues(3.dp)) { Text("RESET",fontSize=11.sp) }
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                        TextButton(onClick={settings=!settings},modifier=Modifier.height(34.dp)) { Text(if(settings) "Hide settings" else "Objects / Settings",fontSize=11.sp) }
                        TextButton(onClick={settings=false;surface.setClean(true)},modifier=Modifier.height(34.dp)) { Text("Clean view",fontSize=11.sp) }
                    }
                }
            }
        }
    }
}
