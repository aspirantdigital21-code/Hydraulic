package com.hydraulic.press.fx

import com.hydraulic.press.objects.Debris
import kotlin.math.hypot

/** Persistent, bounded wet patches on anvil; geometry overlays, not real fluid. */
class DecalSystem {
    companion object { const val COUNT=12 }
    private val patches=ArrayList<Debris>(COUNT)
    fun clear() { patches.clear() }
    fun add(x:Float,z:Float,angle:Float) {
        if(patches.size>=COUNT || hypot(x,z-.10f)>.51f) return
        patches.add(Debris(x,.732f+patches.size*.00012f,z,0f,0f,0f,angle,.65f+(patches.size%4)*.12f,false))
    }
    fun slots():List<Debris> = List(COUNT) { patches.getOrNull(it)?:Debris(0f,0f,0f,0f,0f,0f,scale=0f) }
}
