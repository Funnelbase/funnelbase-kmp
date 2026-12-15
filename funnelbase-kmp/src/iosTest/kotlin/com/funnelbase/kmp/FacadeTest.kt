@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.funnelbase.kmp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * That the iOS SDK is really linked and called: these run Swift code from the Swift package. What
 * the SDK then sends is its own tests' business, and an app's (docs/sdk-kmp.md).
 */
class FacadeTest {

    @Test
    fun everyTypedValueIsHandedToTheFacade() {
        val values = mapOf(
            "symbol" to "AAPL",
            "quantity" to 3,
            "price" to 412.8,
            "pro" to true,
            "plan_renews_on" to AnalyticsDay(2026, 11, 3),
            "viewed_at" to kotlin.time.Instant.parse("2026-11-03T09:00:00.123Z"),
            "note" to null,
        ).typed().forSdk()

        assertEquals(6, values.count)
    }

    @Test
    fun aCallBeforeInitializeIsDroppedByTheSdkAndDoesNotCrash() {
        Analytics.track("instrument_viewed", mapOf("symbol" to "AAPL"))
        Analytics.screen("Markets")
        Analytics.flush()
        Analytics.topics.set("promotions", subscribed = false)

        assertNull(Analytics.push.registeredToken())
    }
}
