package org.uyghurai.hyrplayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.uyghurai.hyrplayer.core.security.PinHashManager

class PinHashManagerTest {
    @Test
    fun pinHashingVerifiesCorrectPinAndRejectsWrongPin() {
        val hash = PinHashManager.hashPin("246810")
        assertTrue(PinHashManager.verifyPin("246810", hash))
        assertFalse(PinHashManager.verifyPin("000000", hash))
    }

    @Test
    fun lockoutEscalatesAfterFiveFailures() {
        assertEquals(0L, PinHashManager.lockoutSecondsForFailures(4))
        assertEquals(30L, PinHashManager.lockoutSecondsForFailures(5))
        assertEquals(120L, PinHashManager.lockoutSecondsForFailures(8))
    }
}
