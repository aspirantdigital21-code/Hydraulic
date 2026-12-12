package com.hydraulic.press.objects

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.Scene
import com.hydraulic.press.engine.MaterialLibrary
import com.hydraulic.press.press.HydraulicSim

interface ObjectVisual:AutoCloseable {
    fun show(visible:Boolean,compressionMm:Float)
}

/** Register future object visuals here; engine does not depend on their classes. */
class ObjectVisualCatalog(context:Context,engine:Engine,scene:Scene,materials:MaterialLibrary):AutoCloseable {
    private val visuals:Map<ObjectKind,ObjectVisual> = mapOf(ObjectKind.CAN to CanVisual(context,engine,scene,materials))
    fun apply(s:HydraulicSim.Snapshot) {
        visuals.forEach { (kind,visual)->visual.show(s.objectKind==kind,s.compressionMm) }
    }
    override fun close() { visuals.values.forEach { it.close() } }
}
