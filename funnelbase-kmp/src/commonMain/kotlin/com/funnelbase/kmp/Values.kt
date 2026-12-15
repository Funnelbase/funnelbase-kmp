package com.funnelbase.kmp

import kotlin.time.Instant

/**
 * A property's or a trait's value with its type decided, once, here. The wire has four types and
 * the two native SDKs must be told the same one: left to each platform, a `1` could go out as a
 * number from Android and as `true` from iOS, where every number and boolean is an `NSNumber`.
 */
internal sealed interface Value {
    data class Text(val value: String) : Value
    data class Integer(val value: Long) : Value
    data class Decimal(val value: Double) : Value
    data class Flag(val value: Boolean) : Value
    /** A calendar day, sent as `YYYY-MM-DD`. */
    data class Day(val value: AnalyticsDay) : Value
    /** An exact moment, sent in UTC with `Z` to the millisecond. */
    data class Moment(val epochMillis: Long) : Value
}

/**
 * What a caller passed, as the values the native SDKs are handed. A null is left out, as both
 * SDKs do. Anything that is not a string, a number, a boolean or a date is sent as its
 * `toString()`, so a property the caller expected is not silently missing from the dashboard.
 */
internal fun Map<String, Any?>.typed(): Map<String, Value> = buildMap {
    for ((key, value) in this@typed) {
        put(
            key,
            when (value) {
                null -> continue
                is String -> Value.Text(value)
                is Boolean -> Value.Flag(value)
                is Byte -> Value.Integer(value.toLong())
                is Short -> Value.Integer(value.toLong())
                is Int -> Value.Integer(value.toLong())
                is Long -> Value.Integer(value)
                is UByte -> Value.Integer(value.toLong())
                is UShort -> Value.Integer(value.toLong())
                is UInt -> Value.Integer(value.toLong())
                // Through its text: `0.1f` widened directly is 0.10000000149011612.
                is Float -> Value.Decimal(value.toString().toDouble())
                is Double -> Value.Decimal(value)
                is AnalyticsDay -> Value.Day(value)
                is Instant -> Value.Moment(value.toEpochMilliseconds())
                else -> Value.Text(value.toString())
            },
        )
    }
}
