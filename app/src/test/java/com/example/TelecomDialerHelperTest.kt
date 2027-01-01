package com.example

import com.example.data.TelecomDialerHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelecomDialerHelperTest {

    @Test
    fun sanitizeForDial_preservesInternationalPlusAndDtmf() {
        assertEquals("+265991234567", TelecomDialerHelper.sanitizeForDial("+265 99 123-4567"))
        assertEquals("*123#", TelecomDialerHelper.sanitizeForDial("*123#"))
        assertEquals("+18005551212,123", TelecomDialerHelper.sanitizeForDial("+1 (800) 555-1212,123"))
    }

    @Test
    fun isValidDialNumber_rejectsBlankAndNonDialable() {
        assertFalse(TelecomDialerHelper.isValidDialNumber(""))
        assertFalse(TelecomDialerHelper.isValidDialNumber("+"))
        assertFalse(TelecomDialerHelper.isValidDialNumber(","))
        assertFalse(TelecomDialerHelper.isValidDialNumber("abc"))
        assertTrue(TelecomDialerHelper.isValidDialNumber("911"))
        assertTrue(TelecomDialerHelper.isValidDialNumber("+442079460958"))
        assertTrue(TelecomDialerHelper.isValidDialNumber("*#06#"))
    }

    @Test
    fun normalizeForMatch_matchesInternationalAndLocalVariants() {
        assertEquals(
            TelecomDialerHelper.normalizeForMatch("+1 (800) 555-1212"),
            TelecomDialerHelper.normalizeForMatch("800-555-1212"),
        )
        assertEquals("991234567", TelecomDialerHelper.normalizeForMatch("+265 991 234 567").takeLast(9))
    }

    @Test
    fun formatDuration_handlesSecondsMinutesHours() {
        assertEquals("0:00", TelecomDialerHelper.formatDuration(0))
        assertEquals("0:09", TelecomDialerHelper.formatDuration(9))
        assertEquals("2:14", TelecomDialerHelper.formatDuration(134))
        assertEquals("1:02:05", TelecomDialerHelper.formatDuration(3725))
    }
}
