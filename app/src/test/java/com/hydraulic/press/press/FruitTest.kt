package com.hydraulic.press.press

import com.hydraulic.press.objects.*
import org.junit.Assert.*
import org.junit.Test

class FruitTest {
    @Test fun bothFruitsRuptureRetainPulpAndReset() {
        for(kind in listOf(ObjectKind.WATERMELON,ObjectKind.ORANGE)) {
            val s=HydraulicSim(); s.spawn(kind); s.togglePress()
            repeat(1200) { s.step(1f/60f) }
            val a=s.snapshot()
            assertEquals(CrushState.POST_CRUSH,a.objectState)
            assertTrue(a.forceKn<=160.01f)
            assertEquals(HydraulicSim.GAP_MM-a.strokeMm,a.objectHeightMm,.05f)
            assertEquals(68,a.debris.size)
            assertTrue(a.debris.take(24).all { it.scale>0f && it.y.isFinite() })
            assertTrue(a.debris.drop(56).any { it.scale>0f })
            s.retract(); repeat(1200) { s.step(1f/60f) }
            assertEquals(0f,s.snapshot().strokeMm,.01f)
            assertTrue(s.snapshot().compressionMm>0f)
            s.clearDebris(); assertTrue(s.snapshot().debris.isEmpty())
            assertEquals(CrushState.POST_CRUSH,s.snapshot().objectState)
            s.reset(); assertEquals(CrushState.PRE_CRUSH,s.snapshot().objectState)
        }
    }
    @Test fun elasticFruitRecoversBeforeRupture() {
        val f=Fruit(FruitSpec.MELON)
        f.loadTo(20f); assertEquals(CrushState.ELASTIC,f.state)
        f.loadTo(0f); assertEquals(0f,f.compressionMm,.001f)
        assertTrue(f.debris.isEmpty())
    }
}
