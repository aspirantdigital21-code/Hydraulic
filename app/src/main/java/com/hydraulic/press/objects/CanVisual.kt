package com.hydraulic.press.objects

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Scene
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.ResourceLoader
import com.hydraulic.press.engine.MaterialLibrary
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Independent object renderer; no press geometry changes. */
class CanVisual(context:Context,private val engine:Engine,private val scene:Scene,materials:MaterialLibrary):ObjectVisual {
    private val loader=AssetLoader(engine,materials.provider,EntityManager.get())
    private val resources=ResourceLoader(engine,true)
    private val data=context.assets.open("models/can.glb").use { it.readBytes() }
    private val buffer=ByteBuffer.allocateDirect(data.size).order(ByteOrder.nativeOrder()).apply { put(data); flip() }
    private val asset=checkNotNull(loader.createAsset(buffer)) { "Invalid can GLB" }
    private val manager=engine.renderableManager
    private val entities=asset.renderableEntities
    private val instances=entities.map { manager.getInstance(it) }
    private val weights=FloatArray(4)
    private var shown=false
    private var last=-1f
    init {
        resources.loadResources(asset); asset.releaseSourceData()
        check(instances.isNotEmpty() && instances.all { it!=0 }) { "No can renderable" }
        for(i in instances) { manager.setCastShadows(i,true); manager.setReceiveShadows(i,true) }
    }
    override fun show(visible:Boolean,compressionMm:Float) {
        if(visible!=shown) {
            if(visible) scene.addEntities(entities) else scene.removeEntities(entities)
            shown=visible
        }
        if(!visible || last==compressionMm) return
        last=compressionMm
        val q=(compressionMm/560f).coerceIn(0f,.985f)
        weights.fill(0f)
        when {
            q<=.04f -> weights[0]=q/.04f
            q<=.38f -> { val t=(q-.04f)/.34f; weights[0]=1f-t; weights[1]=t }
            q<=.82f -> { val t=(q-.38f)/.44f; weights[1]=1f-t; weights[2]=t }
            else -> { val t=(q-.82f)/.165f; weights[2]=1f-t; weights[3]=t }
        }
        for(i in instances) manager.setMorphWeights(i,weights,0)
    }
    override fun close() {
        if(shown) scene.removeEntities(entities)
        loader.destroyAsset(asset); resources.destroy(); loader.destroy()
    }
}
