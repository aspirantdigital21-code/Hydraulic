package com.hydraulic.press.fx

import com.hydraulic.press.objects.Debris
import kotlin.math.*
import kotlin.random.Random

/** Bounded CPU ballistic debris. Coordinates and velocities in metres. */
class ShardSystem {
    companion object { const val SHARDS=48; const val DUST=16 }
    private data class Body(var x:Float,var y:Float,var z:Float,var vx:Float,var vy:Float,var vz:Float,
        var angle:Float,var spin:Float,val dust:Boolean,var age:Float=0f)
    private val bodies=ArrayList<Body>(SHARDS+DUST)
    fun clear() { bodies.clear() }
    fun burst() {
        clear()
        val random=Random(403)
        repeat(SHARDS+DUST) { i ->
            val a=i*2.399963f
            val y=.748f+(i%12)/11f*.54f
            val radius=if(y>1.18f) .055f else .12f
            val speed=if(i<SHARDS) .18f+random.nextFloat()*.85f else .5f+random.nextFloat()*1.4f
            bodies.add(Body(radius*cos(a),y,.10f+radius*sin(a),speed*cos(a),
                .25f+random.nextFloat()*.85f,speed*sin(a),a,(random.nextFloat()-.5f)*18f,i>=SHARDS))
        }
    }
    fun step(dt:Float,ramBottom:Float) {
        val d=dt.coerceIn(0f,.05f)
        repeat(3) {
            val h=d/3f
            for(b in bodies) {
                b.age+=h
                if(b.dust && b.age>=.85f) continue
                b.vy-= (if(b.dust) 2.0f else 9.81f)*h
                val oldY=b.y
                b.x+=b.vx*h; b.y+=b.vy*h; b.z+=b.vz*h
                val radius=if(b.dust) .004f else .045f
                val radial=hypot(b.x,b.z-.10f)
                val ground=when {
                    radial<.575f -> .7305f
                    abs(b.x)<.875f && abs(b.z-.03f)<.60f -> .555f
                    else -> -.005f
                }
                if(b.y<ground+radius && oldY>=ground-radius) {
                    b.y=ground+radius; b.vy=if(abs(b.vy)<.28f) 0f else abs(b.vy)*.28f
                    b.vx*=.64f; b.vz*=.64f; b.spin*=.72f
                } else if(b.y<ground+radius) {
                    b.y=ground+radius; b.vy=0f; b.vx*=.75f; b.vz*=.75f
                }
                if(radial<.50f+radius && b.y+radius>ramBottom && oldY<ramBottom+.08f) {
                    if(ramBottom-ground<radius*2f) {
                        val a=if(radial>.001f) atan2(b.z-.10f,b.x) else b.angle
                        b.x=(.50f+radius)*cos(a); b.z=.10f+(.50f+radius)*sin(a)
                        b.vx=cos(a)*.25f; b.vz=sin(a)*.25f
                    } else {
                        b.y=ramBottom-radius; b.vy=-abs(b.vy)*.4f
                    }
                }
                b.angle+=b.spin*h
                val drag=if(b.dust) .96f else .996f
                b.vx*=drag; b.vz*=drag
                if(abs(b.x)>3.5f || abs(b.z)>3.5f) { b.x=b.x.coerceIn(-3.5f,3.5f); b.z=b.z.coerceIn(-3.5f,3.5f); b.vx=0f; b.vz=0f }
            }
        }
    }
    fun snapshot():List<Debris> = bodies.map { b ->
        Debris(b.x,b.y,b.z,b.vx,b.vy,b.vz,b.angle,
            if(b.dust) (1f-b.age/.85f).coerceIn(0f,1f) else 1f,b.dust)
    }
}
