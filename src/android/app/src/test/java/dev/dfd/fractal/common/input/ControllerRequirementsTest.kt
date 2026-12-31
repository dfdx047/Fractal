// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

package dev.dfd.fractal.common.input

import dev.dfd.fractal.nativeinterface.NativeInput.EmulatedControllerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ControllerRequirementsTest {
    @Test
    fun starFoxZeroRequiresGamePad() {
        val req = ControllerRequirements.isIncompatible(0x00050000101b0400L, EmulatedControllerType.PRO)
        assertNotNull(req)
        assertEquals(EmulatedControllerType.VPAD, req!!.recommendedControllerType)
        assertNull(ControllerRequirements.isIncompatible(0x00050000101b0400L, EmulatedControllerType.VPAD))
    }

    @Test
    fun wiiSportsClubRequiresWiimote() {
        val req = ControllerRequirements.isIncompatible(0x0005000010144e00L, EmulatedControllerType.VPAD)
        assertNotNull(req)
        assertEquals(EmulatedControllerType.WIIMOTE, req!!.recommendedControllerType)
        assertNull(ControllerRequirements.isIncompatible(0x0005000010144e00L, EmulatedControllerType.WIIMOTE))
    }

    @Test
    fun botwDoesNotBlockProController() {
        assertNull(ControllerRequirements.isIncompatible(0x00050000101c9400L, EmulatedControllerType.PRO))
        assertNotNull(ControllerRequirements.lookup(0x00050000101c9400L))
    }
}
