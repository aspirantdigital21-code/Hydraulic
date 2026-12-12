package com.hydraulic.press.press

import com.hydraulic.press.objects.*
import org.junit.Assert.*
import org.junit.Test

class SodaCanTest {
    private fun run(s:HydraulicSim) { repeat(1800) { s.step(1f/60f) } }
    @Test fun shellBucklesAndKeepsFolds() {
        val c=SodaCan()
        c.loadTo(10f); assertEquals(CrushState.ELASTIC,c.state)
        c.loadTo(0f); assertEquals(0f,c.compressionMm,.001f)
        val peak=c.forceAt(22.4f)
        c.loadTo(23f)
        assertTrue(c.forceAt(24f)<peak)
        c.loadTo(550f); c.loadTo(0f)
        assertEquals(CrushState.POST_CRUSH,c.state)
        assertEquals(548.8f,c.compressionMm,.01f)
        c.spawn(); assertEquals(CrushState.PRE_CRUSH,c.state)
    }
    @Test fun fullForceLeavesThinCanWithoutSteelPenetration() {
        val s=HydraulicSim(); s.spawn(ObjectKind.CAN); s.maxForceKn=240f; s.togglePress(); run(s)
        val x=s.snapshot()
        assertTrue(x.objectHeightMm in 8f..10f)
        assertTrue(x.strokeMm<=HydraulicSim.MAX_STROKE_MM)
        assertEquals(x.objectHeightMm,HydraulicSim.GAP_MM-x.strokeMm,.02f)
        assertTrue(x.forceKn<=240.01f)
    }
    @Test fun pressReliefAndRetractKeepCanCrushed() {
        val s=HydraulicSim(); s.spawn(ObjectKind.CAN); s.maxForceKn=160f; s.togglePress(); run(s)
        val x=s.snapshot()
        assertTrue(x.forceKn<=160.01f)
        assertTrue(x.objectHeightMm in 8f..15f)
        assertEquals(x.objectHeightMm,HydraulicSim.GAP_MM-x.strokeMm,.02f)
        assertTrue(x.relief)
        s.retract(); run(s)
        val y=s.snapshot()
        assertEquals(0f,y.strokeMm,.01f); assertEquals(0f,y.forceKn,.01f)
        assertTrue(y.objectHeightMm in 8f..18f)
        assertFalse(y.contact)
        s.reset(); assertEquals(0f,s.snapshot().compressionMm,.01f)
    }
}
