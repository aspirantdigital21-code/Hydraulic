package com.hydraulic.press.objects

import com.hydraulic.press.fx.ParticleSystem
import kotlin.math.max

enum class FruitSpec(val file:String,val height:Float,val radius:Float,val rupture:Float,val peak:Float) {
    MELON("melon",440f,.225f,.18f,8f),
    ORANGE("orange",320f,.165f,.25f,5f)
}

/** Quasi-static fruit compression; CPU state, no fluid or tissue FEM. */
class Fruit(val spec:FruitSpec):Crushable {
    override val id=spec.file
    override val heightMm=spec.height
    override val maxCompressionMm=heightMm*.94f
    private var displacement=0f
    private var plastic=0f
    private var ruptured=false
    private var age=0f
    private val particles=ParticleSystem(spec)
    override val compressionMm get()=max(displacement,plastic)
    override val state get()=when {
        ruptured && compressionMm>=heightMm*.86f -> CrushState.POST_CRUSH
        ruptured && age<.3f -> CrushState.FRACTURED
        ruptured -> CrushState.CRUMPLING
        displacement>.01f -> CrushState.ELASTIC
        else -> CrushState.PRE_CRUSH
    }
    override val debris get()=particles.snapshot()
    override fun spawn() { displacement=0f; plastic=0f; ruptured=false; age=0f; particles.clear() }
    override fun forceAt(displacementMm:Float):Float {
        val d=displacementMm.coerceIn(0f,maxCompressionMm)
        if(d<=plastic) return 0f
        val q=d/heightMm
        return if(!ruptured && q<=spec.rupture) spec.peak*q/spec.rupture
        else if(q<.85f) 1.2f+5f*q
        else 5.45f+234.55f*((q-.85f)/.09f).coerceIn(0f,1f).let { it*it*it }
    }
    override fun loadTo(displacementMm:Float) {
        displacement=displacementMm.coerceIn(0f,maxCompressionMm)
        if(!ruptured && displacement>=heightMm*spec.rupture) {
            ruptured=true; particles.burst(); age=0f
        }
        if(ruptured) plastic=max(plastic,(displacement-2f).coerceAtLeast(heightMm*spec.rupture-2f))
    }
    override fun update(force:Float,dt:Float) {
        if(ruptured) { age+=dt; particles.step(dt,.7305f+(heightMm-displacement)/1000f) }
    }
    override fun clearDebris() { particles.clear() }
    override fun cleanup() { spawn() }
}
