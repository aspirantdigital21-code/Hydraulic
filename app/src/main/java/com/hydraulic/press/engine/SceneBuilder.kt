package com.hydraulic.press.engine

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.LightManager
import com.google.android.filament.Scene
import com.hydraulic.press.press.PressModel

class SceneBuilder(context: Context, private val engine: Engine, private val scene: Scene) : AutoCloseable {
    private val materials=MaterialLibrary(engine)
    private val model=PressModel(context,engine,scene,materials)
    private val ibl=IBL(context,engine,scene)
    private val lights=mutableListOf<Int>()
    init {
        directional(-.5f,-1f,-.75f, 70_000f, 1f,.95f,.89f,true)
        directional(.7f,-.3f,.65f, 18_000f, .76f,.88f,1f,false)
    }
    private fun directional(x:Float,y:Float,z:Float,lux:Float,r:Float,g:Float,b:Float,shadow:Boolean) {
        val e=EntityManager.get().create()
        val opts=LightManager.ShadowOptions().apply { mapSize=1024 }
        LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(x,y,z).color(r,g,b)
            .intensity(lux).castShadows(shadow).shadowOptions(opts).build(engine,e)
        scene.addEntity(e); lights.add(e)
    }
    override fun close() {
        lights.forEach { scene.removeEntity(it); engine.destroyEntity(it); EntityManager.get().destroy(it) }
        model.close(); ibl.close(); materials.close()
    }
}
