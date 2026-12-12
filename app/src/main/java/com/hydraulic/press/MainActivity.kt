package com.hydraulic.press

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.filament.utils.Utils
import com.hydraulic.press.engine.FilamentView
import com.hydraulic.press.ui.PressScreen

class MainActivity : ComponentActivity() {
    private lateinit var viewport: FilamentView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Utils.init()
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.attributes = window.attributes.apply { preferredRefreshRate=60f }
        viewport = FilamentView(this)
        setContent {
            val clean=viewport.cleanMode
            LaunchedEffect(clean) {
                val controller=WindowCompat.getInsetsController(window,window.decorView)
                controller.systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if(clean) controller.hide(WindowInsetsCompat.Type.systemBars()) else controller.show(WindowInsetsCompat.Type.systemBars())
            }
            PressScreen(viewport)
        }
    }
    override fun onResume() { super.onResume(); if (::viewport.isInitialized) viewport.start() }
    override fun onPause() { if (::viewport.isInitialized) viewport.stop(); super.onPause() }
    override fun onDestroy() { if (::viewport.isInitialized) viewport.close(); super.onDestroy() }
}
