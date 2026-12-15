package com.funnelbase.kmp

/**
 * A calendar day with no time and no zone: a plan's renewal day, a birthday. Sent as `YYYY-MM-DD`,
 * what a property or trait declared `date` in the catalog accepts.
 *
 * A [kotlin.time.Instant] is the other kind of date: an exact moment, sent in UTC with `Z`. Use
 * this type when the value is a day, so it does not shift by the device's offset on the way.
 *
 * Nothing is checked: `AnalyticsDay(2026, 2, 30)` is sent as written and refused by the server,
 * the same as a wrong type would be.
 */
public data class AnalyticsDay(val year: Int, val month: Int, val day: Int) {

    /** `YYYY-MM-DD`. */
    override fun toString(): String =
        "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
}
