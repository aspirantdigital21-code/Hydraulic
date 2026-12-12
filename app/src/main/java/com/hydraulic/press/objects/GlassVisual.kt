package com.hydraulic.press.objects

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Scene
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.ResourceLoader
import com.hydraulic.press.engine.MaterialLibrary
import com.hydraulic.press.press.HydraulicSim
import com.hydraulic.press.fx.ShardSystem
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

class GlassVisual(context:Context,private val engine:Engine,private val scene:Scene,materials:MaterialLibrary):ObjectVisual {
    private val loader=AssetLoader(engine,materials.provider,EntityManager.get())
    private val resources=ResourceLoader(engine,true)
    private val bytes=context.assets.open("models/glass.glb").use { it.readBytes() }
    private val buffer=ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply { put(bytes); flip() }
    private val asset=checkNotNull(loader.createAsset(buffer)) { "Invalid glass GLB" }
    private val transforms=engine.transformManager
    private fun named(n:String)=asset.getFirstEntityByName(n).also { check(it!=0) { "Missing glass node: $n" } }
    private val bottle=named("Bottle")
    private val pieces=IntArray(ShardSystem.SHARDS+ShardSystem.DUST) { named("Fragment"+it) }
    private val bottleTransform=transforms.getInstance(bottle)
    private val pieceTransforms=pieces.map { transforms.getInstance(it) }
    private var bottleVisible=false
    private val active=BooleanArray(pieces.size)
    init {
        resources.loadResources(asset); asset.releaseSourceData()
        val rm=engine.renderableManager
        for(e in asset.renderableEntities) {
            val i=rm.getInstance(e)
            if(i!=0) { rm.setCastShadows(i,false); rm.setReceiveShadows(i,true) }
        }
    }
    override fun show(visible:Boolean,compressionMm:Float) {
        if(!visible) hide()
    }
    private fun hide() {
        if(bottleVisible) { scene.removeEntity(bottle); bottleVisible=false }
        for(i in pieces.indices) if(active[i]) { scene.removeEntity(pieces[i]); active[i]=false }
    }
    override fun apply(visible:Boolean,s:HydraulicSim.Snapshot) {
        if(!visible) { hide(); return }
        val intact=s.objectState!=CrushState.FRACTURED && s.objectState!=CrushState.POST_CRUSH
        if(intact!=bottleVisible) {
            if(intact) scene.addEntity(bottle) else scene.removeEntity(bottle)
            bottleVisible=intact
        }
        if(intact) {
            val sy=(1f-s.compressionMm/580f).coerceIn(.99f,1f)
            transforms.setTransform(bottleTransform,floatArrayOf(1f,0f,0f,0f,0f,sy,0f,0f,0f,0f,1f,0f,0f,.7305f,.10f,1f))
        }
        for(i in pieces.indices) {
            val d=s.debris.getOrNull(i)
            val on=!intact && d!=null && d.scale>.005f
            if(on!=active[i]) { if(on) scene.addEntity(pieces[i]) else scene.removeEntity(pieces[i]); active[i]=on }
            if(on && d!=null) {
                val a=d.angle; val b=a*.71f+i*.39f
                val c=cos(a); val t=sin(a); val cb=cos(b); val sb=sin(b); val k=d.scale
                transforms.setTransform(pieceTransforms[i],floatArrayOf(c*k,t*k,0f,0f,-t*cb*k,c*cb*k,sb*k,0f,t*sb*k,-c*sb*k,cb*k,0f,d.x,d.y,d.z,1f))
            }
        }
    }
    override fun close() { hide(); loader.destroyAsset(asset); resources.destroy(); loader.destroy() }
}
