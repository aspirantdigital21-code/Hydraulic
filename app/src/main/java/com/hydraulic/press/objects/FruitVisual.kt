package com.hydraulic.press.objects

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Scene
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.ResourceLoader
import com.hydraulic.press.engine.MaterialLibrary
import com.hydraulic.press.press.HydraulicSim
import com.hydraulic.press.fx.ParticleSystem
import com.hydraulic.press.fx.DecalSystem
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

class FruitVisual(context:Context,private val engine:Engine,private val scene:Scene,materials:MaterialLibrary,private val spec:FruitSpec):ObjectVisual {
    private val loader=AssetLoader(engine,materials.provider,EntityManager.get())
    private val resources=ResourceLoader(engine,true)
    private val bytes=context.assets.open("models/"+spec.file+".glb").use { it.readBytes() }
    private val buffer=ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply { put(bytes); flip() }
    private val asset=checkNotNull(loader.createAsset(buffer)) { "Invalid fruit GLB: "+spec.file }
    private val tm=engine.transformManager
    private fun named(name:String)=asset.getFirstEntityByName(name).also { check(it!=0) { "Missing fruit node: "+name } }
    private val whole=named("WholeFruit")
    private val wholeRenderable=engine.renderableManager.getInstance(whole)
    private val contactWeights=FloatArray(2)
    private val crushed=named("CrushedFruit")
    private val crushedRenderable=engine.renderableManager.getInstance(crushed)
    private val fractureWeights=FloatArray(3)
    private val pieces=IntArray(ParticleSystem.COUNT+DecalSystem.COUNT) { named("Effect"+it) }
    private val entities=intArrayOf(whole,crushed)+pieces
    private val instances=entities.map { tm.getInstance(it) }
    private val active=BooleanArray(entities.size)
    init {
        resources.loadResources(asset); asset.releaseSourceData()
        val rm=engine.renderableManager
        for(i in entities.indices) {
            val renderable=rm.getInstance(entities[i])
            if(renderable!=0) { rm.setCastShadows(renderable,i<2); rm.setReceiveShadows(renderable,true) }
        }
    }
    private fun setVisible(i:Int,on:Boolean) {
        if(active[i]==on) return
        if(on) scene.addEntity(entities[i]) else scene.removeEntity(entities[i])
        active[i]=on
    }
    private fun place(i:Int,x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,a:Float=0f) {
        val c=cos(a); val t=sin(a)
        tm.setTransform(instances[i],floatArrayOf(c*sx,0f,-t*sx,0f,0f,sy,0f,0f,t*sz,0f,c*sz,0f,x,y,z,1f))
    }
    override fun show(visible:Boolean,compressionMm:Float) {
        if(!visible) for(i in entities.indices) setVisible(i,false)
    }
    override fun apply(visible:Boolean,s:HydraulicSim.Snapshot) {
        if(!visible) { show(false,0f); return }
        val ruptured=s.objectState==CrushState.FRACTURED || s.objectState==CrushState.CRUMPLING || s.objectState==CrushState.POST_CRUSH
        val q=(s.compressionMm/spec.height).coerceIn(0f,.94f)
        val sy=1f-q
        setVisible(0,!ruptured); setVisible(1,ruptured)
        if(!ruptured) {
            val t=(q/spec.rupture).coerceIn(0f,1f)
            if(t<=.45f) { contactWeights[0]=t/.45f; contactWeights[1]=0f }
            else { val a=(t-.45f)/.55f; contactWeights[0]=1f-a; contactWeights[1]=a }
            engine.renderableManager.setMorphWeights(wholeRenderable,contactWeights,0)
            place(0,0f,.7305f,.10f,1f,1f,1f)
        } else {
            fractureWeights.fill(0f)
            when {
                q<=.48f -> fractureWeights[0]=((q-spec.rupture)/(.48f-spec.rupture)).coerceIn(0f,1f)
                q<=.72f -> { val t=(q-.48f)/.24f; fractureWeights[0]=1f-t; fractureWeights[1]=t }
                else -> { val t=((q-.72f)/.22f).coerceIn(0f,1f); fractureWeights[1]=1f-t; fractureWeights[2]=t }
            }
            engine.renderableManager.setMorphWeights(crushedRenderable,fractureWeights,0)
            place(1,0f,.7305f,.10f,1f,1f,1f)
        }
        for(i in pieces.indices) {
            val d=s.debris.getOrNull(i)
            val on=ruptured && d!=null && d.scale>.005f
            setVisible(i+2,on)
            if(on && d!=null) {
                val wet=i>=ParticleSystem.COUNT
                val stretch=if(i in ParticleSystem.PULP until ParticleSystem.COUNT) (1f+sqrt(d.vx*d.vx+d.vy*d.vy+d.vz*d.vz)*1.1f).coerceAtMost(4f) else 1f
                if(i in ParticleSystem.PULP until ParticleSystem.COUNT) {
                    val len=sqrt(d.vx*d.vx+d.vy*d.vy+d.vz*d.vz).coerceAtLeast(.001f)
                    val ux=d.vx/len; val uy=d.vy/len; val uz=d.vz/len
                    val horizontal=sqrt(ux*ux+uz*uz).coerceAtLeast(.001f)
                    val ax=uz/horizontal; val az=-ux/horizontal
                    val bx=-az*uy; val by=az*ux-ax*uz; val bz=ax*uy
                    val k=d.scale
                    tm.setTransform(instances[i+2],floatArrayOf(ax*k,0f,az*k,0f,ux*k*stretch,uy*k*stretch,uz*k*stretch,0f,bx*k,by*k,bz*k,0f,d.x,d.y,d.z,1f))
                } else place(i+2,d.x,d.y,d.z,d.scale,if(wet) 1f else d.scale,d.scale,d.angle)
            }
        }
    }
    override fun close() { show(false,0f); loader.destroyAsset(asset); resources.destroy(); loader.destroy() }
}
