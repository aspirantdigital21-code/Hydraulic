package com.hydraulic.press.engine

import android.content.Context
import com.hydraulic.press.press.HydraulicSim
import com.hydraulic.press.objects.ObjectKind
import com.hydraulic.press.objects.CrushState
import com.hydraulic.press.fx.Haptics
import com.hydraulic.press.fx.CrushAudio
import com.google.android.filament.View as FilamentRenderView
import android.view.GestureDetector
import android.view.MotionEvent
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
    private val audio=CrushAudio(context)
    var soundOn by mutableStateOf(true)
        private set
    var cleanMode by mutableStateOf(false)
        private set
    var highQuality by mutableStateOf(false)
        private set
    var fps by mutableStateOf(0)
        private set
    private var frameCount=0
    private var fpsStart=0L
    fun toggleSound() { soundOn=!soundOn; audio.enabled=soundOn }
    fun setClean(value:Boolean) { cleanMode=value }
    fun toggleQuality() { highQuality=!highQuality; configureQuality() }
    private fun configureQuality() {
        view.setAntiAliasing(FilamentRenderView.AntiAliasing.FXAA)
        view.setAmbientOcclusionOptions(FilamentRenderView.AmbientOcclusionOptions().apply {
            enabled=highQuality; radius=.20f; intensity=1.0f; resolution=.5f
            quality=if(highQuality) FilamentRenderView.QualityLevel.MEDIUM else FilamentRenderView.QualityLevel.LOW
        })
        view.setDynamicResolutionOptions(FilamentRenderView.DynamicResolutionOptions().apply {
            enabled=true; homogeneousScaling=true; minScale=if(highQuality) .65f else .50f
            maxScale=if(highQuality) 1f else .72f
        })
        view.setBloomOptions(FilamentRenderView.BloomOptions().apply {
            enabled=highQuality; strength=.045f; resolution=192; levels=4
        })
        view.setVignetteOptions(FilamentRenderView.VignetteOptions().apply {
            enabled=true; midPoint=.78f; feather=.85f
        })
    }
    private val cleanGestures=GestureDetector(context,object:GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e:MotionEvent)=true
        override fun onDoubleTap(e:MotionEvent):Boolean { if(cleanMode) togglePress(); return cleanMode }
        override fun onLongPress(e:MotionEvent) { if(cleanMode) setClean(false) }
    })
    private val shake=ScreenShake()
    private var lastTick=0L
    private var lastHud=0L
    private var lastContact=false
    private var lastRelief=false
    private var lastObjectState=CrushState.PRE_CRUSH
    fun refresh() { telemetry=sim.snapshot(); builder.applyState(telemetry) }
    fun togglePress() { sim.togglePress(); refresh() }
    fun retract() { sim.retract(); refresh() }
    fun reset() { audio.stop(); lastObjectState=CrushState.PRE_CRUSH; lastContact=false; lastRelief=false; sim.reset(); shake.reset(); controls.shake(0.0,0.0); refresh() }
    fun spawn(kind:ObjectKind) { audio.stop(); lastRelief=false; sim.spawn(kind); lastObjectState=CrushState.PRE_CRUSH; lastContact=false; refresh() }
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
            if(state.contact && !lastContact) { haptics.contact(); audio.contact(); shake.trigger(.008f) }
            if(state.relief && !lastRelief) { haptics.relief(); audio.relief(); shake.trigger(.014f) }
            if((state.objectState==CrushState.BUCKLED || state.objectState==CrushState.FRACTURED) && lastObjectState!=state.objectState) { haptics.relief(); audio.crush(state.objectKind); shake.trigger(.018f) }
            audio.update(state)
            lastObjectState=state.objectState
            lastContact=state.contact; lastRelief=state.relief
            shake.advance(dt,controls)
            builder.applyState(state)
            if(frameTimeNanos-lastHud>=100_000_000L) { telemetry=state; lastHud=frameTimeNanos }
            val swap=chain ?: return
            if(helper.isReadyToRender && renderer.beginFrame(swap,frameTimeNanos)) {
                renderer.render(view); renderer.endFrame()
                if(fpsStart==0L) fpsStart=frameTimeNanos
                frameCount++
                val span=frameTimeNanos-fpsStart
                if(span>=1_000_000_000L) { fps=(frameCount*1_000_000_000.0/span).toInt().coerceAtMost(60); frameCount=0; fpsStart=frameTimeNanos }
            }
        }
    }
    init {
        view.scene=scene; view.camera=camera
        camera.setExposure(16f,1f/125f,100f)
        configureQuality()
        controls.preset(CameraController.Preset.CLOSE_UP)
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
        setOnTouchListener { _, event -> if(cleanMode) cleanGestures.onTouchEvent(event); controls.touch(event) }
    }
    fun start() { if(!closed && !running) { running=true; nextFrame=0L; lastTick=0L; choreographer.postFrameCallback(frame) } }
    fun stop() { running=false; audio.stop(); frameCount=0; fpsStart=0L; sim.hold(); lastTick=0L; choreographer.removeFrameCallback(frame); telemetry=sim.snapshot() }
    override fun close() {
        if(closed) return
        stop(); closed=true; helper.detach()
        audio.close(); builder.close(); engine.destroyView(view); engine.destroyScene(scene); engine.destroyRenderer(renderer)
        engine.destroyCameraComponent(cameraEntity); EntityManager.get().destroy(cameraEntity); engine.destroy()
    }
}
