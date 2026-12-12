package com.hydraulic.press.press
import org.junit.Assert.*
import org.junit.Test

class HydraulicSimTest {
    private fun run(s:HydraulicSim,frames:Int=1200) { repeat(frames) { s.step(1f/60f) } }
    @Test fun forceLimitAndUnits() {
        val s=HydraulicSim(); s.maxForceKn=160f; s.togglePress(); run(s)
        val x=s.snapshot()
        assertEquals(160f,x.forceKn,.1f); assertEquals(200f,x.pressureBar,.1f)
        assertEquals(80f,x.compressionMm,.1f); assertTrue(x.relief)
        assertEquals(16.315f,x.forceTons,.02f)
    }
    @Test fun retractAndEmptyStop() {
        val s=HydraulicSim(); s.togglePress(); run(s); s.retract(); run(s)
        assertEquals(0f,s.snapshot().strokeMm,.01f)
        s.clearBlock(); s.togglePress(); run(s)
        assertEquals(640f,s.snapshot().strokeMm,.01f)
        assertEquals(0f,s.snapshot().forceKn,.01f)
        assertEquals(HydraulicSim.State.END_STOP,s.snapshot().state)
    }
    @Test fun holdAndLowerReliefLimit() {
        val s=HydraulicSim(); s.togglePress(); run(s,90); s.hold()
        val held=s.snapshot().strokeMm; run(s,120)
        assertEquals(held,s.snapshot().strokeMm,.01f)
        s.togglePress(); run(s); s.maxForceKn=40f; run(s)
        assertEquals(40f,s.snapshot().forceKn,.1f)
        s.reset(); assertEquals(0f,s.snapshot().compressionMm,.01f)
    }
}
