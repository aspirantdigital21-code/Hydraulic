package com.hydraulic.press.objects

import kotlin.math.max

/** Tuned force-displacement model for an empty, enlarged aluminium prop.
 * Permanent folds are stored separately from reversible elastic deflection.
 */
class SodaCan:Crushable {
    override val id="can"
    override val heightMm=560f
    override val maxCompressionMm=459.2f
    private var plastic=0f
    private var displacement=0f
    private var buckled=false
    override val compressionMm get()=max(plastic,displacement)
    override val state get()=when {
        plastic>=maxCompressionMm*.94f -> CrushState.POST_CRUSH
        plastic>=heightMm*.38f -> CrushState.CRUMPLING
        buckled -> CrushState.BUCKLED
        displacement>0.01f -> CrushState.ELASTIC
        else -> CrushState.PRE_CRUSH
    }
    override val debris=emptyList<Debris>()
    override fun spawn() { plastic=0f; displacement=0f; buckled=false }
    override fun forceAt(displacementMm:Float):Float {
        val d=displacementMm.coerceIn(0f,maxCompressionMm)
        if(d<=plastic) return 0f
        if(!buckled && d<=22.4f) return d*.12f
        val t=d/heightMm
        val envelope=when {
            t<.38f -> .85f+1.5f*t
            t<.70f -> 1.42f+5f*(t-.38f)
            else -> 3.02f+310f*((t-.70f)/.12f).coerceIn(0f,1f).let { it*it*it }
        }
        return minOf(envelope,(d-plastic)*120f)
    }
    override fun loadTo(displacementMm:Float) {
        displacement=displacementMm.coerceIn(0f,maxCompressionMm)
        if(displacement>=22.4f) buckled=true
        if(buckled) plastic=max(plastic,(displacement-3f).coerceAtLeast(19.4f))
    }
    override fun update(force:Float,dt:Float) {
        // Rate-independent material: no creep. Displacement is supplied by ram.
    }
    override fun cleanup() { spawn() }
}
