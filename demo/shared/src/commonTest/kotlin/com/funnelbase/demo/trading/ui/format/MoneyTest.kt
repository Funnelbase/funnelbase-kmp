package com.funnelbase.demo.trading.ui.format

import kotlin.test.assertEquals
import kotlin.test.Test

class MoneyTest {

    /**
     * Dollars with US grouping, whatever the device is set to: the formatter is written by hand
     * and reads no locale, so a phone set to tr-TR cannot render `$1.234,56`.
     */
    @Test
    fun `formats as en-US`() {
        assertEquals("$1,234.56", Money.usd(1234.56))
        assertEquals("$0.05", Money.usd(0.05))
        assertEquals("-$1,000,000.00", Money.usd(-1_000_000.0))
        assertEquals("1,250", Money.quantity(1250))
        assertEquals("999", Money.quantity(999))
    }

    @Test
    fun `changes always carry a sign`() {
        assertEquals("+$12.50", Money.signedUsd(12.5))
        assertEquals("-$12.50", Money.signedUsd(-12.5))
        // Zero reads as up, matching ChangeText treating >= 0 as a rise.
        assertEquals("+$0.00", Money.signedUsd(0.0))
        assertEquals("+1.24%", Money.signedPercent(1.2449))
        assertEquals("-1.24%", Money.signedPercent(-1.2449))
    }

    @Test
    fun `compact notation switches at each magnitude`() {
        assertEquals("7.8M", Money.compact(7_800_000.0))
        assertEquals("1.53B", Money.compact(1_530_000_000.0))
        assertEquals("1.53T", Money.compact(1_530_000_000_000.0))
        assertEquals("950", Money.compact(950.0))
    }

    @Test
    fun `relative time collapses into the right unit`() {
        assertEquals("11m ago", Money.relativeTime(11))
        assertEquals("2h ago", Money.relativeTime(125))
        assertEquals("3d ago", Money.relativeTime(60 * 24 * 3 + 5))
    }
}
