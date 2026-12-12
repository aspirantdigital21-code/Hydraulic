package com.hydraulic.press.engine

import android.content.Context
import com.hydraulic.press.press.HydraulicSim
import com.hydraulic.press.objects.ObjectKind
import com.hydraulic.press.objects.CrushState
import com.hydraulic.press.fx.Haptics
import com.hydraulic.press.fx.ScreenShake
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.SwapChain
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper

class FilamentView(context: Context) : SurfaceView(context), AutoCloseable {
    private val engine=Engine.create(Engine.Backend.OPENGL)
    private val renderer=engine.createRenderer()
    private val scene=engine.createScene()
    private val view=engine.createView()
    private val cameraEntity=EntityManager.get().create()
    private val camera=engine.createCamera(cameraEntity)
    val controls=CameraController(camera)
    private val builder=SceneBuilder(context,engine,scene)
    private val helper=UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private var chain: SwapChain?=null
    private val choreographer=Choreographer.getInstance()
    private var running=false
    private var closed=false
    val sim=HydraulicSim().apply { spawn(ObjectKind.WATERMELON) }
    var telemetry by mutableStateOf(sim.snapshot())
        private set
    private val haptics=Haptics(context)
    private val shake=ScreenShake()
    private var lastTick=0L
    private var lastHud=0L
    private var lastContact=false
    private var lastRelief=false
    private var lastObjectState=CrushState.PRE_CRUSH
    fun refresh() { telemetry=sim.snapshot(); builder.applyState(telemetry) }
    fun togglePress() { sim.togglePress(); refresh() }
    fun retract() { sim.retract(); refresh() }
    fun reset() { sim.reset(); shake.reset(); controls.shake(0.0,0.0); refresh() }
    fun spawn(kind:ObjectKind) { sim.spawn(kind); lastObjectState=CrushState.PRE_CRUSH; lastContact=false; refresh() }
    fun clearDebris() { sim.clearDebris(); refresh() }
    fun clearBlock() { spawn(ObjectKind.EMPTY) }
    fun setSpeed(v:Float) { sim.speedMmPerSec=v; refresh() }
    fun setMaxForce(v:Float) { sim.maxForceKn=v; refresh() }
    private var nextFrame=0L
    private val frame=object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if(!running || closed) return
            choreographer.postFrameCallback(this)
            if(nextFrame==0L || frameTimeNanos-nextFrame>50_000_000L) nextFrame=frameTimeNanos
            if(frameTimeNanos+1_000_000L<nextFrame) return
            nextFrame+=16_666_667L
            val dt=if(lastTick==0L) 0f else ((frameTimeNanos-lastTick)/1_000_000_000.0).toFloat().coerceIn(0f,.05f)
            lastTick=frameTimeNanos
            sim.step(dt)
            val state=sim.snapshot()
            if(state.contact && !lastContact) { haptics.contact(); shake.trigger(.008f) }
            if(state.relief && !lastRelief) { haptics.relief(); shake.trigger(.014f) }
            if((state.objectState==CrushState.BUCKLED || state.objectState==CrushState.FRACTURED) && lastObjectState!=state.objectState) { haptics.relief(); shake.trigger(.018f) }
            lastObjectState=state.objectState
            lastContact=state.contact; lastRelief=state.relief
            shake.advance(dt,controls)
            builder.applyState(state)
            if(frameTimeNanos-lastHud>=100_000_000L) { telemetry=state; lastHud=frameTimeNanos }
            val swap=chain ?: return
            if(helper.isReadyToRender && renderer.beginFrame(swap,frameTimeNanos)) {
                renderer.render(view); renderer.endFrame()
            }
        }
    }
    init {
        view.scene=scene; view.camera=camera
        camera.setExposure(16f,1f/125f,100f)
        controls.preset(CameraController.Preset.OVERVIEW)
        helper.renderCallback=object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                chain?.let { engine.destroySwapChain(it) }
                chain=engine.createSwapChain(surface)
            }
            override fun onDetachedFromSurface() {
                chain?.let { engine.destroySwapChain(it); engine.flushAndWait() }
                chain=null
            }
            override fun onResized(w:Int,h:Int) {
                if(w>0 && h>0) { view.viewport=Viewport(0,0,w,h); controls.resize(w,h) }
            }
        }
        refresh()
        helper.attachTo(this)
        setOnTouchListener { _, event -> controls.touch(event) }
    }
    fun start() { if(!closed && !running) { running=true; nextFrame=0L; lastTick=0L; choreographer.postFrameCallback(frame) } }
    fun stop() { running=false; sim.hold(); lastTick=0L; choreographer.removeFrameCallback(frame); telemetry=sim.snapshot() }
    override fun close() {
        if(closed) return
        stop(); closed=true; helper.detach()
        builder.close(); engine.destroyView(view); engine.destroyScene(scene); engine.destroyRenderer(renderer)
        engine.destroyCameraComponent(cameraEntity); EntityManager.get().destroy(cameraEntity); engine.destroy()
    }
}
