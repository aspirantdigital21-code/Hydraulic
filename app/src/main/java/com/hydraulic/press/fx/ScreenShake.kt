package com.hydraulic.press.fx

import com.hydraulic.press.engine.CameraController
import kotlin.math.sin
import kotlin.math.cos

class ScreenShake {
    private var amplitude=0f
    private var t=0f
    private var active=false
    fun trigger(strength:Float) { amplitude=maxOf(amplitude,strength); t=0f; active=true }
    fun reset() { amplitude=0f; t=0f; active=false }
    fun advance(dt:Float,camera:CameraController) {
        if(!active) return
        t+=dt
        amplitude=(amplitude-dt*.045f).coerceAtLeast(0f)
        if(amplitude==0f) { reset(); camera.shake(0.0,0.0); return }
        camera.shake(sin(t*90.0)*amplitude,cos(t*71.0)*amplitude*.6)
    }
}
