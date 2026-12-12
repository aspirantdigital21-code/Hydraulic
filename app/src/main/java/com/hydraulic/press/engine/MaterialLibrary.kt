package com.hydraulic.press.engine

import com.google.android.filament.Engine
import com.google.android.filament.gltfio.UbershaderProvider

/** Owns glTF PBR ubershaders. Authored material values live in press.glb. */
class MaterialLibrary(engine: Engine) : AutoCloseable {
    val provider = UbershaderProvider(engine)
    override fun close() { provider.destroyMaterials(); provider.destroy() }
}
