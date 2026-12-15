package com.funnelbase.kmp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.Instant

/** A value's type is decided once, in shared code, so both platforms send the same one. */
class ValuesTest {

    @Test
    fun eachKotlinTypeKeepsItsWireType() {
        val typed = mapOf(
            "symbol" to "AAPL",
            "quantity" to 3,
            "volume" to 9_000_000_000L,
            "price" to 412.8,
            "pro" to true,
            "small" to 7.toShort(),
            "unsigned" to 5u,
        ).typed()

        assertEquals(Value.Text("AAPL"), typed["symbol"])
        assertEquals(Value.Integer(3), typed["quantity"])
        assertEquals(Value.Integer(9_000_000_000L), typed["volume"])
        assertEquals(Value.Decimal(412.8), typed["price"])
        assertEquals(Value.Flag(true), typed["pro"])
        assertEquals(Value.Integer(7), typed["small"])
        assertEquals(Value.Integer(5), typed["unsigned"])
    }

    @Test
    fun aNumberThatIsOneIsNotAYes() {
        val typed = mapOf("integer" to 1, "decimal" to 1.0, "flag" to true, "zero" to 0, "no" to false).typed()

        assertEquals(Value.Integer(1), typed["integer"])
        assertEquals(Value.Decimal(1.0), typed["decimal"])
        assertEquals(Value.Flag(true), typed["flag"])
        assertEquals(Value.Integer(0), typed["zero"])
        assertEquals(Value.Flag(false), typed["no"])
    }

    @Test
    fun aFloatIsTheNumberThatWasWritten() {
        assertEquals(Value.Decimal(0.1), mapOf("rate" to 0.1f).typed()["rate"])
    }

    @Test
    fun aNullIsLeftOut() {
        val typed = mapOf("symbol" to "AAPL", "note" to null).typed()

        assertEquals(setOf("symbol"), typed.keys)
        assertFalse("note" in typed)
    }

    @Test
    fun anythingElseIsSentAsItsText() {
        val typed = mapOf("side" to Side.BUY, "tags" to listOf("a", "b")).typed()

        assertEquals(Value.Text("BUY"), typed["side"])
        assertEquals(Value.Text("[a, b]"), typed["tags"])
    }

    // The two date shapes.

    @Test
    fun aCalendarDayStaysADayAndReadsAsYearMonthDay() {
        val day = AnalyticsDay(2026, 11, 3)

        assertEquals(Value.Day(day), mapOf("plan_renews_on" to day).typed()["plan_renews_on"])
        assertEquals("2026-11-03", day.toString())
        assertEquals("0987-01-09", AnalyticsDay(987, 1, 9).toString())
        // Nothing is normalised: a day that does not exist is sent as written.
        assertEquals("2026-02-30", AnalyticsDay(2026, 2, 30).toString())
    }

    @Test
    fun aMomentIsCarriedToTheMillisecond() {
        val moment = Instant.parse("2026-11-03T09:00:00.123456Z")

        assertEquals(Value.Moment(1_793_696_400_123), mapOf("viewed_at" to moment).typed()["viewed_at"])
        assertEquals(
            Value.Moment(1_793_696_400_000),
            mapOf("viewed_at" to Instant.parse("2026-11-03T12:00:00+03:00")).typed()["viewed_at"],
        )
    }

    private enum class Side { BUY }
}
