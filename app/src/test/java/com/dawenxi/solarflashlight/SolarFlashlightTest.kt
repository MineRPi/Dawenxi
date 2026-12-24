package com.dawenxi.solarflashlight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SolarFlashlightTest {

    @Test
    fun `solar mode respects switch and hysteresis`() {
        assertFalse(shouldLightTorch(switchOn = false, lux = 500f, threshold = 10f, currentlyLit = false))
        assertFalse(shouldLightTorch(switchOn = true, lux = null, threshold = 10f, currentlyLit = false))
        assertTrue(shouldLightTorch(switchOn = true, lux = 10f, threshold = 10f, currentlyLit = false))
        assertTrue(shouldLightTorch(switchOn = true, lux = 45f, threshold = 50f, currentlyLit = true))
        assertFalse(shouldLightTorch(switchOn = true, lux = 43.9f, threshold = 50f, currentlyLit = true))
    }

    @Test
    fun `crank mode charges on shake and drains at rest`() {
        val charged = stepCrankCharge(charge = 0f, shakeIntensity = 8f, dtSec = 0f)
        assertTrue(charged > 0.2f)
        val drained = stepCrankCharge(charge = charged, shakeIntensity = 0f, dtSec = 1f)
        assertTrue(drained < charged)
        assertFalse(shouldLightInCrank(charge = 0f, tick = 0))
        assertTrue(shouldLightInCrank(charge = 0.5f, tick = 0))
    }

    @Test
    fun `morse encoder generates valid SOS dot-dash pattern`() {
        val steps = encodeMorseTimeline("SOS", unitMs = 100L)
        val litDurations = steps.filter { it.on }.map { it.durationMs }
        assertEquals(listOf(100L, 100L, 100L, 300L, 300L, 300L, 100L, 100L, 100L), litDurations)
    }
}
