package com.hydraulic.press.objects

import com.hydraulic.press.fx.ShardSystem
import kotlin.math.max

/** Threshold fracture of an enlarged empty bottle. No structural FEM. */
class GlassBottle:Crushable {
    override val id="glass"
    override val heightMm=580f
    override val maxCompressionMm=560f
    private val shards=ShardSystem()
    private var displacement=0f
    private var broken=false
    private var age=0f
    override val compressionMm get()=displacement
    override val state get()=when {
        broken && age>.65f -> CrushState.POST_CRUSH
        broken -> CrushState.FRACTURED
        displacement>.001f -> CrushState.ELASTIC
        else -> CrushState.PRE_CRUSH
    }
    override val debris get()=shards.snapshot()
    override fun spawn() { displacement=0f; broken=false; age=0f; shards.clear() }
    override fun forceAt(displacementMm:Float):Float {
        val d=displacementMm.coerceIn(0f,maxCompressionMm)
        return if(!broken) d.coerceAtMost(2.4f)*5f else if(d>540f) (d-540f)*.8f else 0f
    }
    override fun loadTo(displacementMm:Float) {
        displacement=displacementMm.coerceIn(0f,maxCompressionMm)
        if(!broken && displacement>=2.4f) { broken=true; shards.burst() }
    }
    override fun update(force:Float,dt:Float) {
        if(!broken) return
        age+=dt
        // Ram underside is bottle top minus applied displacement until retract.
        val ramBottom=.7305f+(heightMm-displacement)/1000f
        shards.step(dt,if(displacement<=0f) 1.375f else ramBottom)
    }
    override fun clearDebris() { shards.clear() }
    override fun cleanup() { spawn() }
}
