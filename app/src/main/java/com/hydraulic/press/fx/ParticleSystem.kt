package com.hydraulic.press.fx

import com.hydraulic.press.objects.Debris
import com.hydraulic.press.objects.FruitSpec
import kotlin.math.*
import kotlin.random.Random

/** Bounded ballistic pulp and juice sprites represented by small 3D meshes. */
class ParticleSystem(private val spec:FruitSpec) {
    companion object { const val PULP=24; const val JUICE=32; const val COUNT=PULP+JUICE }
    private data class Body(var x:Float,var y:Float,var z:Float,var vx:Float,var vy:Float,var vz:Float,
        var angle:Float,val juice:Boolean,val size:Float,val delay:Float,var active:Boolean=true,var age:Float=0f)
    private val bodies=ArrayList<Body>(COUNT)
    private val decals=DecalSystem()
    fun clear() { bodies.clear(); decals.clear() }
    fun burst() {
        clear()
        val rng=Random(if(spec==FruitSpec.MELON) 91 else 73)
        repeat(COUNT) { i ->
            val juice=i>=PULP
            val a=if(juice) (if(i%2==0) .55f else 3.1f)+(rng.nextFloat()-.5f)*1.05f else i*2.399963f
            val r=spec.radius*(.84f+rng.nextFloat()*.25f)
            val speed=(if(juice) 1.1f else .22f)+rng.nextFloat()*(if(juice) 2.0f else .75f)
            bodies.add(Body(r*cos(a),.75f+spec.height/1000f*(.12f+rng.nextFloat()*.3f),.10f+r*sin(a),
                speed*cos(a),.12f+rng.nextFloat()*.42f,speed*sin(a),a,juice,.55f+rng.nextFloat()*.75f,if(juice) rng.nextFloat()*.42f else rng.nextFloat()*.12f))
        }
        repeat(5) { i -> val a=i*2.399963f; val r=spec.radius*.9f; decals.add(r*cos(a),.10f+r*sin(a),a) }
    }
    fun step(dt:Float,ram:Float) {
        val h=dt.coerceIn(0f,.05f)/3f
        repeat(3) {
            for(b in bodies) {
                if(!b.active) continue
                b.age+=h; if(b.age<b.delay) continue
                b.vy-=9.81f*h
                b.x+=b.vx*h; b.y+=b.vy*h; b.z+=b.vz*h
                val r=if(b.juice) .006f else .018f
                val rad=hypot(b.x,b.z-.10f)
                val ground=when {
                    rad<.575f -> .7305f
                    abs(b.x)<.875f && abs(b.z-.03f)<.60f -> .555f
                    else -> -.005f
                }
                if(b.y<=ground+r) {
                    if(b.juice) { if(rad<.55f) decals.add(b.x,b.z,b.angle); b.active=false; continue }
                    b.y=ground+r; b.vy=if(abs(b.vy)<.22f) 0f else abs(b.vy)*.14f
                    b.vx*=.63f; b.vz*=.63f
                }
                if(rad<.50f+r && b.y+r>ram && b.y<ram+.10f) {
                    if(ram-ground<2*r) {
                        val a=if(rad>.001f) atan2(b.z-.10f,b.x) else b.angle
                        b.x=(.50f+r)*cos(a); b.z=.10f+(.50f+r)*sin(a)
                        b.vx=.35f*cos(a); b.vz=.35f*sin(a)
                    } else { b.y=ram-r; b.vy=-abs(b.vy)*.25f }
                }
                b.angle+=h*5f; b.vx*=.994f; b.vz*=.994f
                if(b.juice && b.age>1.6f) b.active=false
            }
        }
    }
    fun snapshot():List<Debris> {
        if(bodies.isEmpty()) return emptyList()
        return bodies.map { b->Debris(b.x,b.y,b.z,b.vx,b.vy,b.vz,b.angle,if(b.active && b.age>=b.delay) b.size else 0f,b.juice) }+decals.slots()
    }
}
