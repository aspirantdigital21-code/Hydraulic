package com.hydraulic.press.press

import com.hydraulic.press.objects.*
import org.junit.Assert.*
import org.junit.Test

class GlassBottleTest {
    @Test fun fractureOnlyAtThresholdAndPersist() {
        val b=GlassBottle()
        b.loadTo(2f); assertEquals(CrushState.ELASTIC,b.state); assertTrue(b.debris.isEmpty())
        b.loadTo(2.5f); assertEquals(CrushState.FRACTURED,b.state); assertEquals(64,b.debris.size)
        b.loadTo(0f); repeat(120) { b.update(0f,1f/60f) }
        assertEquals(CrushState.POST_CRUSH,b.state)
        assertTrue(b.debris.filter { !it.dust }.all { it.y>=-.005f && it.x.isFinite() })
        assertTrue(b.debris.filter { it.dust }.all { it.scale==0f })
        b.clearDebris(); assertTrue(b.debris.isEmpty()); assertEquals(CrushState.POST_CRUSH,b.state)
        b.spawn(); assertEquals(CrushState.PRE_CRUSH,b.state)
    }
    @Test fun hydraulicCycleRetainsFragments() {
        val s=HydraulicSim(); s.spawn(ObjectKind.GLASS); s.togglePress()
        repeat(1200) { s.step(1f/60f) }
        assertEquals(CrushState.POST_CRUSH,s.snapshot().objectState)
        assertEquals(64,s.snapshot().debris.size)
        assertTrue(s.snapshot().strokeMm<=640f)
        s.retract(); repeat(1200) { s.step(1f/60f) }
        assertEquals(0f,s.snapshot().strokeMm,.01f)
        assertEquals(64,s.snapshot().debris.size)
        s.reset(); assertTrue(s.snapshot().debris.isEmpty())
    }
}
