package com.funnelbase.demo.trading.ui.format

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Every number the user sees passes through here.
 *
 * Fixed to `en-US`/USD rather than the device locale: the instruments are S&P 500 constituents
 * priced in dollars, and formatting them with the phone's locale would render a US dollar
 * amount with European grouping — the digits would be right and the currency would be a lie.
 *
 * Written by hand rather than over a platform formatter: shared code has neither `NumberFormat`
 * nor `NSNumberFormatter`, and one fixed locale needs nothing a formatter knows.
 */
object Money {

    /** `$1,234.56`. */
    fun usd(value: Double): String =
        (if (value < 0) "-" else "") + "$" + fixed(abs(value), decimals = 2, grouped = true)

    /** `+$1,234.56` / `-$1,234.56` — always signed, because a change without a sign is ambiguous. */
    fun signedUsd(value: Double): String =
        (if (value >= 0) "+" else "-") + usd(abs(value))

    /** `+1.24%` / `-1.24%`. */
    fun signedPercent(value: Double): String =
        (if (value >= 0) "+" else "-") + fixed(abs(value), decimals = 2) + "%"

    /** `1,250` — quantities are whole shares, so no decimals. */
    fun quantity(value: Int): String =
        (if (value < 0) "-" else "") + group(abs(value.toLong()).toString())

    /** `12.4M`, `1.02B` — full digits would dominate a row that is mostly prices. */
    fun compact(value: Double): String = when {
        abs(value) >= 1_000_000_000_000 -> signed(value / 1_000_000_000_000, 2) + "T"
        abs(value) >= 1_000_000_000 -> signed(value / 1_000_000_000, 2) + "B"
        abs(value) >= 1_000_000 -> signed(value / 1_000_000, 1) + "M"
        abs(value) >= 1_000 -> signed(value / 1_000, 1) + "K"
        else -> signed(value, 0)
    }

    fun compactUsd(value: Double): String = "$" + compact(value)

    /** `3m ago`, `4h ago`, `2d ago`. */
    fun relativeTime(minutesAgo: Int): String = when {
        minutesAgo < 60 -> "${minutesAgo}m ago"
        minutesAgo < 60 * 24 -> "${minutesAgo / 60}h ago"
        else -> "${minutesAgo / (60 * 24)}d ago"
    }

    private fun signed(value: Double, decimals: Int): String =
        (if (value < 0) "-" else "") + fixed(abs(value), decimals)

    /** A non-negative number with exactly [decimals] places, rounded half up. */
    private fun fixed(value: Double, decimals: Int, grouped: Boolean = false): String {
        var scale = 1L
        repeat(decimals) { scale *= 10 }
        val scaled = (value * scale).roundToLong()
        val whole = (scaled / scale).toString().let { if (grouped) group(it) else it }
        if (decimals == 0) return whole
        return whole + "." + (scaled % scale).toString().padStart(decimals, '0')
    }

    /** `1234567` → `1,234,567`. */
    private fun group(digits: String): String =
        digits.reversed().chunked(3).joinToString(",").reversed()
}
