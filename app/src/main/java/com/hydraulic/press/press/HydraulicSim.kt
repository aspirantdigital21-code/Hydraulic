package com.hydraulic.press.press

import kotlin.math.abs

/**
 * CPU quasi-static hydraulic model, not a fluid solver.
 * Geometry is in millimetres; force is kN. The test block is a reversible
 * linear spring with a hard compression limit, not fracture physics.
 */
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
        val strokeMm:Float, val compressionMm:Float, val forceKn:Float,
        val pressureBar:Float, val pressurePsi:Float, val forceTons:Float,
        val speed:Float, val forceLimit:Float, val blockPresent:Boolean,
        val contact:Boolean, val relief:Boolean, val motion:Motion, val state:State
    )
    var speedMmPerSec=100f
        set(value) { field=value.coerceIn(30f,180f) }
    var maxForceKn=160f
        set(value) { field=value.coerceIn(20f,HARD_MAX_FORCE_KN) }
    private var stroke=0f
    private var velocity=0f
    private var motion=Motion.HOLD
    private var block=true
    private var relief=false
    private val contactStroke get()=GAP_MM-BLOCK_HEIGHT_MM
    private val compression get()=if(block) (stroke-contactStroke).coerceIn(0f,MAX_COMPRESSION_MM) else 0f
    private val force get()=compression*STIFFNESS_KN_PER_MM
    private val travelLimit get()=if(block) contactStroke+(maxForceKn/STIFFNESS_KN_PER_MM).coerceAtMost(MAX_COMPRESSION_MM) else MAX_STROKE_MM
    fun togglePress() {
        if(motion==Motion.PRESS) hold()
        else { motion=Motion.PRESS; relief=false }
    }
    fun hold() { motion=Motion.HOLD; velocity=0f }
    fun retract() { motion=Motion.RETRACT; relief=false }
    fun reset() { stroke=0f; velocity=0f; motion=Motion.HOLD; relief=false }
    fun spawnBlock() { reset(); block=true }
    fun clearBlock() { reset(); block=false }
    fun step(dtSeconds:Float) {
        val dt=dtSeconds.coerceIn(0f,.05f)
        if(dt<=0f) return
        // Lowering the relief setting unloads the ideal spring rather than
        // leaving telemetry above the selected force cap.
        if(block && stroke>travelLimit) {
            stroke=(stroke-180f*dt).coerceAtLeast(travelLimit)
            velocity=0f; motion=Motion.HOLD; relief=true
            return
        }
        val desired=when(motion) {
            Motion.HOLD -> 0f
            Motion.PRESS -> speedMmPerSec
            Motion.RETRACT -> -150f
        }
        val dv=700f*dt
        velocity+=(desired-velocity).coerceIn(-dv,dv)
        if(motion==Motion.PRESS) {
            stroke=(stroke+velocity.coerceAtLeast(0f)*dt).coerceIn(0f,travelLimit)
            if(stroke>=travelLimit-.001f) {
                stroke=travelLimit; relief=block; hold()
            }
        } else if(motion==Motion.RETRACT) {
            stroke=(stroke+velocity.coerceAtMost(0f)*dt).coerceAtLeast(0f)
            if(stroke<=.001f) reset()
        }
    }
    fun snapshot():Snapshot {
        val bar=force*1000f/PISTON_AREA_M2/100_000f
        val contact=block && stroke>=contactStroke-.001f
        val state=when {
            motion==Motion.RETRACT -> State.RETRACTING
            relief -> State.RELIEF
            !block && stroke>=MAX_STROKE_MM-.001f -> State.END_STOP
            motion==Motion.PRESS && contact -> State.LOADING
            motion==Motion.PRESS -> State.APPROACH
            stroke<=.001f -> State.READY
            else -> State.HOLDING
        }
        return Snapshot(stroke,compression,force,bar,bar*14.503774f,force/9.80665f,
            speedMmPerSec,maxForceKn,block,contact,relief,motion,state)
    }
}
