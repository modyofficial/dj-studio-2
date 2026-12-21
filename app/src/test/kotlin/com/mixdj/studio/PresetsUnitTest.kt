package com.mixdj.studio

import com.mixdj.studio.core.Presets
import com.mixdj.studio.core.TrackAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetsUnitTest {
    @Test
    fun builtInPresetsAreRichAndSafe() {
        assertTrue(Presets.BUILT_IN.size >= 16)
        assertTrue(Presets.BUILT_IN.any { it.id == "8d_audio" })
        assertTrue(Presets.BUILT_IN.any { it.id == "slowed_reverb" })
        Presets.BUILT_IN.forEach { p ->
            assertTrue("rate out of range for ${p.id}", p.params.rate in 0.5..1.6)
            assertEquals(10, p.params.eqBands.size)
        }
    }

    @Test
    fun blendZeroReturnsNeutral() {
        val b = Presets.blendWithOriginal(Presets.find("8d_slowed").params, 0f)
        assertEquals(1.0, b.rate, 1e-6)
        assertEquals(0f, b.wet, 1e-6f)
        assertEquals(0f, b.spatial8dAmount, 1e-6f)
        assertEquals(0f, b.delayWet, 1e-6f)
        assertEquals(1f, b.stereoWidth, 1e-6f)
    }

    @Test
    fun camelotWheelMappingWorks() {
        val aMinor = TrackAnalysis(120.0, 2.0, 9, true, 0.8, 0.4, 0.1, -12.0, -1.0, 11.0, 180.0)
        assertEquals("A minor", aMinor.keyName)
        assertEquals("8A", aMinor.camelotCode)
    }
}
