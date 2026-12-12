package com.hydraulic.press.engine

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.utils.KTX1Loader
import java.nio.ByteBuffer
import java.nio.ByteOrder

class IBL(context: Context, private val engine: Engine, private val scene: Scene) : AutoCloseable {
    private val bytes = context.assets.open("ibl/studio_ibl.ktx").use { it.readBytes() }
    private val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply {
        put(bytes)
        flip()
    }
    private val bundle = KTX1Loader.createIndirectLight(engine, buffer)
    private val light = checkNotNull(bundle.indirectLight) { "KTX IBL missing spherical harmonics" }
    private val cubemap = checkNotNull(bundle.cubemap) { "KTX IBL missing cubemap" }
    private val sky = Skybox.Builder().color(.009f,.012f,.016f,1f).build(engine)
    init { light.intensity=28_000f; scene.indirectLight=light; scene.skybox=sky }
    override fun close() {
        scene.indirectLight=null; scene.skybox=null
        engine.destroySkybox(sky); engine.destroyIndirectLight(light); engine.destroyTexture(cubemap)
    }
}
