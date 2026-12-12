package com.hydraulic.press.press

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Scene
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.ResourceLoader
import com.hydraulic.press.engine.MaterialLibrary
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PressModel(context: Context, private val engine: Engine, private val scene: Scene, materials: MaterialLibrary) : AutoCloseable {
    private val loader=AssetLoader(engine,materials.provider,EntityManager.get())
    private val resources=ResourceLoader(engine,true)
    private val bytes=context.assets.open("models/press.glb").use { it.readBytes() }
    private val buffer=ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply { put(bytes); flip() }
    val asset=checkNotNull(loader.createAsset(buffer)) { "Press GLB invalid" }
    private val transforms=engine.transformManager
    private fun named(name:String):Int = asset.getFirstEntityByName(name).also { check(it!=0) { "Missing GLB node: $name" } }
    private val ram=transforms.getInstance(named("RamAssembly"))
    private val rod=transforms.getInstance(named("RamRod"))
    private val gauge=transforms.getInstance(named("GaugePivot"))
    private val blockEntity=named("TestBlock")
    private val block=transforms.getInstance(blockEntity)
    private var blockVisible=true
    private fun trs(x:Float,y:Float,z:Float,sx:Float=1f,sy:Float=1f,sz:Float=1f):FloatArray = floatArrayOf(sx,0f,0f,0f, 0f,sy,0f,0f, 0f,0f,sz,0f, x,y,z,1f)
    fun applyState(s:HydraulicSim.Snapshot) {
        val stroke=s.strokeMm/1000f
        transforms.setTransform(ram,trs(0f,-stroke,0f))
        transforms.setTransform(rod,trs(0f,1.85f+stroke/2f,.10f,sy=(.42f+stroke)/.42f))
        val a=Math.toRadians((140f-280f*(s.pressureBar/300f).coerceIn(0f,1f)).toDouble())
        val c=kotlin.math.cos(a).toFloat(); val n=kotlin.math.sin(a).toFloat()
        transforms.setTransform(gauge,floatArrayOf(c,n,0f,0f,-n,c,0f,0f,0f,0f,1f,0f,.68f,2.54f,.326f,1f))
        if(blockVisible!=s.blockPresent) {
            if(s.blockPresent) scene.addEntity(blockEntity) else scene.removeEntity(blockEntity)
            blockVisible=s.blockPresent
        }
        val h=(.32f-s.compressionMm/1000f).coerceAtLeast(.20f)
        val width=kotlin.math.sqrt(.32f/h)
        transforms.setTransform(block,trs(0f,.7305f+h/2f,.10f,width,h/.32f,width))
    }
    init {
        resources.loadResources(asset)
        asset.releaseSourceData()
        scene.addEntities(asset.entities)
        val manager=engine.renderableManager
        for(e in asset.entities) {
            val instance=manager.getInstance(e)
            if(instance!=0) { manager.setCastShadows(instance,true); manager.setReceiveShadows(instance,true) }
        }
    }
    override fun close() {
        scene.removeEntities(asset.entities)
        loader.destroyAsset(asset); resources.destroy(); loader.destroy()
    }
}
