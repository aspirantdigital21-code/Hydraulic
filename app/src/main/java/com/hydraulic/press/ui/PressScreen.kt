package com.hydraulic.press.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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

@Composable
fun PressScreen(surface: FilamentView) {
    var selected by remember { mutableStateOf(Preset.OVERVIEW) }
    MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFFB9D8E3))) {
        Box(Modifier.fillMaxSize().background(Color(0xFF10151B))) {
            AndroidView(factory={surface},modifier=Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp)) {
                Text("HYDRAULIC", color=Color.White, fontSize=19.sp)
                Text("SIMULATION  /  PHASE 01", color=Color(0xFFB9D8E3),fontSize=11.sp)
            }
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text("Drag to orbit · Pinch to zoom", color=Color.White,fontSize=12.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    listOf(Preset.OVERVIEW to "Overview",Preset.CLOSE_UP to "Close-up",Preset.TOP_SIDE to "Top/side").forEach { (p,label) ->
                        FilterChip(selected=selected==p,onClick={selected=p; surface.controls.preset(p)},label={Text(label,fontSize=12.sp)})
                    }
                }
            }
        }
    }
}
