package com.hydraulic.press.engine

import android.content.Context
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
    private var nextFrame=0L
    private val frame=object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if(!running || closed) return
            choreographer.postFrameCallback(this)
            if(nextFrame==0L || frameTimeNanos-nextFrame>50_000_000L) nextFrame=frameTimeNanos
            if(frameTimeNanos+1_000_000L<nextFrame) return
            nextFrame+=16_666_667L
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
        helper.attachTo(this)
        setOnTouchListener { _, event -> controls.touch(event) }
    }
    fun start() { if(!closed && !running) { running=true; nextFrame=0L; choreographer.postFrameCallback(frame) } }
    fun stop() { running=false; choreographer.removeFrameCallback(frame) }
    override fun close() {
        if(closed) return
        stop(); closed=true; helper.detach()
        builder.close(); engine.destroyView(view); engine.destroyScene(scene); engine.destroyRenderer(renderer)
        engine.destroyCameraComponent(cameraEntity); EntityManager.get().destroy(cameraEntity); engine.destroy()
    }
}
