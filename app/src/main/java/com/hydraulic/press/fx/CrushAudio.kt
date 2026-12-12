package com.hydraulic.press.fx

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.hydraulic.press.objects.ObjectKind
import com.hydraulic.press.press.HydraulicSim

/** Local synthesized Foley assets; lifecycle-owned, no microphone or network. */
class CrushAudio(context:Context):AutoCloseable {
    private val pool=SoundPool.Builder().setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val loaded=mutableSetOf<Int>()
    private val samples=mutableMapOf<String,Int>()
    private var motor=0
    var enabled=true
        set(value) { field=value; if(!value) stop() }
    init {
        pool.setOnLoadCompleteListener { _,id,status->if(status==0) loaded.add(id) }
        for(name in listOf("motor","metal","glass","fruit","contact","relief")) {
            context.assets.openFd("audio/"+name+".wav").use { samples[name]=pool.load(it,1) }
        }
    }
    private fun play(name:String,volume:Float,loop:Int=0,rate:Float=1f):Int {
        if(!enabled) return 0
        val id=samples[name]?:return 0
        return if(id in loaded) pool.play(id,volume,volume,1,loop,rate.coerceIn(.5f,2f)) else 0
    }
    fun update(s:HydraulicSim.Snapshot) {
        val moving=s.motion!=HydraulicSim.Motion.HOLD
        if(!enabled || !moving) stop()
        else {
            val rate=(.87f+s.speed/600f+s.forceKn/1600f).coerceIn(.8f,1.4f)
            if(motor==0) motor=play("motor",.38f,-1,rate)
            else pool.setRate(motor,rate)
        }
    }
    fun contact() { play("contact",.48f) }
    fun relief() { play("relief",.40f) }
    fun crush(kind:ObjectKind) {
        when(kind) {
            ObjectKind.CAN -> play("metal",.80f)
            ObjectKind.GLASS -> play("glass",.78f)
            ObjectKind.WATERMELON,ObjectKind.ORANGE -> play("fruit",.75f)
            else -> play("contact",.4f)
        }
    }
    fun stop() { if(motor!=0) { pool.stop(motor); motor=0 } }
    override fun close() { stop(); pool.release(); loaded.clear() }
}
