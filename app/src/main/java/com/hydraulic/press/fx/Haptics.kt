package com.hydraulic.press.fx

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class Haptics(context:Context) {
    @Suppress("DEPRECATION")
    private val vibrator:Vibrator? = if(Build.VERSION.SDK_INT>=31)
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    else context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private fun pulse(ms:Long,amplitude:Int) {
        val v=vibrator ?: return
        if(v.hasVibrator()) runCatching { v.vibrate(VibrationEffect.createOneShot(ms,amplitude)) }
    }
    fun contact()=pulse(30,100)
    fun relief()=pulse(65,170)
}
