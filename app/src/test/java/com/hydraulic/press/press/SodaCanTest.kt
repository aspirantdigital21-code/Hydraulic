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
        c.loadTo(440f); c.loadTo(0f)
        assertEquals(CrushState.POST_CRUSH,c.state)
        assertEquals(437f,c.compressionMm,.01f)
        c.spawn(); assertEquals(CrushState.PRE_CRUSH,c.state)
    }
    @Test fun pressReliefAndRetractKeepCanCrushed() {
        val s=HydraulicSim(); s.spawn(ObjectKind.CAN); s.maxForceKn=160f; s.togglePress(); run(s)
        val x=s.snapshot()
        assertTrue(x.forceKn<=160.01f)
        assertTrue(x.compressionMm>400f)
        assertTrue(x.relief)
        s.retract(); run(s)
        val y=s.snapshot()
        assertEquals(0f,y.strokeMm,.01f); assertEquals(0f,y.forceKn,.01f)
        assertTrue(y.compressionMm>390f)
        assertFalse(y.contact)
        s.reset(); assertEquals(0f,s.snapshot().compressionMm,.01f)
    }
}
