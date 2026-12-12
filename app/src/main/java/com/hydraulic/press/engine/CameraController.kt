package com.hydraulic.press.engine

import android.view.MotionEvent
import com.google.android.filament.Camera
import kotlin.math.*

class CameraController(private val camera: Camera) {
    enum class Preset { OVERVIEW, CLOSE_UP, TOP_SIDE }
    private var yaw = 0.12
    private var pitch = 0.12
    private var distance = 8.6
    private var targetY = 1.48
    private var lastX = 0f
    private var lastY = 0f
    private var lastSpan = 0f
    private var width = 1
    private var height = 1
    fun resize(w: Int, h: Int) {
        width = w.coerceAtLeast(1); height = h.coerceAtLeast(1)
        camera.setProjection(38.0, width.toDouble()/height, 0.05, 40.0, Camera.Fov.VERTICAL)
    }
    fun preset(p: Preset) {
        when (p) {
            Preset.OVERVIEW -> { yaw=.12; pitch=.12; distance=8.6; targetY=1.48 }
            Preset.CLOSE_UP -> { yaw=.025; pitch=.055; distance=2.85; targetY=1.04 }
            Preset.TOP_SIDE -> { yaw=.62; pitch=.70; distance=4.7; targetY=.94 }
        }
        update()
    }
    private var shakeX=0.0
    private var shakeY=0.0
    fun shake(x:Double,y:Double) { shakeX=x; shakeY=y; update() }
    fun update() {
        val horizontal = distance*cos(pitch)
        camera.lookAt(horizontal*sin(yaw)+shakeX, targetY+distance*sin(pitch)+shakeY, horizontal*cos(yaw),
            shakeX,targetY+shakeY,0.0, 0.0,1.0,0.0)
    }
    private fun span(e: MotionEvent) = hypot(e.getX(0)-e.getX(1), e.getY(0)-e.getY(1))
    fun touch(e: MotionEvent): Boolean {
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { lastX=e.x; lastY=e.y; lastSpan=0f }
            MotionEvent.ACTION_POINTER_DOWN -> if(e.pointerCount>=2) lastSpan=span(e)
            MotionEvent.ACTION_MOVE -> {
                if(e.pointerCount>=2) {
                    val s=span(e)
                    if(lastSpan>8f && s>8f) distance=(distance*lastSpan/s).coerceIn(1.75,12.0)
                    lastSpan=s
                } else {
                    yaw=(yaw-(e.x-lastX)*.006).coerceIn(-1.35,1.35)
                    pitch=(pitch+(e.y-lastY)*.005).coerceIn(-.12,1.15)
                }
                lastX=e.x; lastY=e.y; update()
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val i=if(e.actionIndex==0) 1 else 0
                lastX=e.getX(i); lastY=e.getY(i); lastSpan=0f
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> lastSpan=0f
        }
        return true
    }
}
