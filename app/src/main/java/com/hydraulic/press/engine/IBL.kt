package com.hydraulic.press.engine

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.utils.KTX1Loader
import java.nio.ByteBuffer

class IBL(context: Context, private val engine: Engine, private val scene: Scene) : AutoCloseable {
    private val bundle = KTX1Loader.createIndirectLight(engine,
        ByteBuffer.wrap(context.assets.open("ibl/studio_ibl.ktx").use { it.readBytes() }))
    private val sky = Skybox.Builder().color(.035f,.043f,.055f,1f).build(engine)
    init { bundle.indirectLight.intensity=30_000f; scene.indirectLight=bundle.indirectLight; scene.skybox=sky }
    override fun close() {
        scene.indirectLight=null; scene.skybox=null
        engine.destroySkybox(sky); engine.destroyIndirectLight(bundle.indirectLight); engine.destroyTexture(bundle.cubemap)
    }
}
