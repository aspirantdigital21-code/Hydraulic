package com.hydraulic.press.press

import com.hydraulic.press.objects.*

class HydraulicSim {
    enum class Motion { HOLD, PRESS, RETRACT }
    enum class State { READY, APPROACH, LOADING, HOLDING, RELIEF, RETRACTING, END_STOP }
    companion object {
        const val GAP_MM=644.5f
        const val BLOCK_HEIGHT_MM=320f
        const val MAX_COMPRESSION_MM=120f
        const val MAX_STROKE_MM=640f
        const val PISTON_AREA_M2=.008f
        const val HARD_MAX_FORCE_KN=240f
        const val STIFFNESS_KN_PER_MM=2f
    }
    data class Snapshot(
        val strokeMm:Float,val compressionMm:Float,val forceKn:Float,
        val pressureBar:Float,val pressurePsi:Float,val forceTons:Float,
        val speed:Float,val forceLimit:Float,val blockPresent:Boolean,
        val contact:Boolean,val relief:Boolean,val motion:Motion,val state:State,
        val objectKind:ObjectKind,val objectState:CrushState,val objectHeightMm:Float,
        val debris:List<Debris>
    )
    var speedMmPerSec=100f
        set(value) { field=value.coerceIn(30f,180f) }
    var maxForceKn=160f
        set(value) { field=value.coerceIn(20f,HARD_MAX_FORCE_KN) }
    private var stroke=0f
    private var velocity=0f
    private var motion=Motion.HOLD
    private var kind=ObjectKind.BLOCK
    private var obj:Crushable?=ObjectCatalog.create(kind)
    private var relief=false
    private var force=0f
    private val contactStroke get()=GAP_MM-(obj?.heightMm?:0f)
    private fun displacement(at:Float)=(at-contactStroke).coerceAtLeast(0f)
    private val endStroke get()=minOf(MAX_STROKE_MM,contactStroke+(obj?.maxCompressionMm?:0f))
    fun togglePress() {
        if(motion==Motion.PRESS) hold() else { motion=Motion.PRESS; relief=false }
    }
    fun hold() { motion=Motion.HOLD; velocity=0f }
    fun retract() { motion=Motion.RETRACT; relief=false }
    private fun home() { stroke=0f; velocity=0f; motion=Motion.HOLD; relief=false; force=0f }
    fun reset() { home(); obj?.spawn() }
    fun spawn(kind:ObjectKind) { obj?.cleanup(); this.kind=kind; obj=ObjectCatalog.create(kind); reset() }
    fun spawnBlock()=spawn(ObjectKind.BLOCK)
    fun clearBlock()=spawn(ObjectKind.EMPTY)
    fun clearDebris() { obj?.clearDebris() }
    fun step(dtSeconds:Float) {
        val dt=dtSeconds.coerceIn(0f,.05f)
        if(dt<=0f) return
        val o=obj
        if(force>maxForceKn && o!=null) {
            // Solve unloading in small increments, without deleting plastic deformation.
            val drop=180f*dt
            val low=(stroke-drop).coerceAtLeast(0f)
            if(o.forceAt(displacement(low))<=maxForceKn) {
                var lo=low; var hi=stroke
                repeat(16) { val mid=(lo+hi)/2f; if(o.forceAt(displacement(mid))<=maxForceKn) lo=mid else hi=mid }
                stroke=lo
            } else stroke=low
            force=o.forceAt(displacement(stroke))
            o.loadTo(displacement(stroke)); relief=true; hold()
            o.update(force,dt); return
        }
        val desired=when(motion) { Motion.HOLD -> 0f; Motion.PRESS -> speedMmPerSec; Motion.RETRACT -> -150f }
        val dv=700f*dt
        velocity+=(desired-velocity).coerceIn(-dv,dv)
        if(motion==Motion.PRESS) {
            val limit=if(o==null) MAX_STROKE_MM else endStroke
            val wanted=(stroke+velocity.coerceAtLeast(0f)*dt).coerceIn(0f,limit)
            if(o!=null) {
                // Sample the path to catch the first force barrier, including
                // the non-monotonic peak before shell buckling.
                var x=stroke
                val steps=kotlin.math.ceil((wanted-stroke)/.20f).toInt().coerceAtLeast(1)
                for(i in 1..steps) {
                    val candidate=stroke+(wanted-stroke)*i/steps
                    val d=displacement(candidate)
                    val f=o.forceAt(d)
                    if(f>maxForceKn) {
                        var lo=x; var hi=candidate
                        repeat(12) { val mid=(lo+hi)/2f; if(o.forceAt(displacement(mid))>maxForceKn) hi=mid else lo=mid }
                        x=lo; force=o.forceAt(displacement(x)).coerceAtMost(maxForceKn)
                        o.loadTo(displacement(x)); relief=true; hold(); break
                    }
                    x=candidate; force=f; o.loadTo(d)
                }
                stroke=x
            } else { stroke=wanted; force=0f }
            if(stroke>=limit-.001f) { stroke=limit; relief=o!=null && force>=maxForceKn-.1f; hold() }
        } else if(motion==Motion.RETRACT) {
            stroke=(stroke+velocity.coerceAtMost(0f)*dt).coerceAtLeast(0f)
            val d=displacement(stroke)
            force=if(o!=null) minOf(force,o.forceAt(d)) else 0f
            o?.loadTo(d)
            if(stroke<=.001f) home() // preserve crushed shell on retract
        }
        o?.update(force,dt)
    }
    fun snapshot():Snapshot {
        val o=obj
        val bar=force*1000f/PISTON_AREA_M2/100_000f
        val c=o?.compressionMm?:0f
        val contact=o!=null && stroke>=contactStroke+c-.05f
        val state=when {
            motion==Motion.RETRACT -> State.RETRACTING
            relief -> State.RELIEF
            stroke>=(if(o==null) MAX_STROKE_MM else endStroke)-.001f -> State.END_STOP
            motion==Motion.PRESS && contact -> State.LOADING
            motion==Motion.PRESS -> State.APPROACH
            stroke<=.001f -> State.READY
            else -> State.HOLDING
        }
        return Snapshot(stroke,c,force,bar,bar*14.503774f,force/9.80665f,speedMmPerSec,maxForceKn,
            kind==ObjectKind.BLOCK,contact,relief,motion,state,kind,o?.state?:CrushState.PRE_CRUSH,(o?.heightMm?:0f)-c,o?.debris?:emptyList())
    }
}
