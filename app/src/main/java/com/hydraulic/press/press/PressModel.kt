package com.hydraulic.press.press

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Scene
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.ResourceLoader
import com.hydraulic.press.engine.MaterialLibrary
import java.nio.ByteBuffer

class PressModel(context: Context, engine: Engine, private val scene: Scene, materials: MaterialLibrary) : AutoCloseable {
    private val loader=AssetLoader(engine,materials.provider,EntityManager.get())
    private val resources=ResourceLoader(engine,true)
    val asset=checkNotNull(loader.createAsset(ByteBuffer.wrap(context.assets.open("models/press.glb").use { it.readBytes() }))) { "Press GLB invalid" }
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
