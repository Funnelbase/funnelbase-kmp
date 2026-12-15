package com.funnelbase.kmp

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A tap can arrive before shared code has set its handler: the app was closed when it happened. */
class TapRelayTest {

    private val push = PushPayload(deliveryId = "d-1", runId = "r-1", deepLink = "trade://markets")
    private val seen = mutableListOf<Pair<String, String?>>()
    private val handler = PushTapHandler { payload, actionId -> seen += payload.deliveryId to actionId }

    @AfterTest
    fun clear() = TapRelay.clear()

    @Test
    fun aTapGoesStraightToAHandlerThatIsSet() {
        TapRelay.setHandler(handler)
        TapRelay.arrived(push, "view")

        assertEquals(listOf<Pair<String, String?>>("d-1" to "view"), seen)
    }

    @Test
    fun aTapBeforeAnyHandlerWaitsForTheFirstOneAndIsHandedOverOnce() {
        TapRelay.arrived(push, null)
        assertEquals(emptyList<Pair<String, String?>>(), seen)

        TapRelay.setHandler(handler)
        assertEquals(listOf<Pair<String, String?>>("d-1" to null), seen)

        TapRelay.setHandler(handler)
        assertEquals(1, seen.size, "not again for a handler set a second time")
    }

    @Test
    fun onlyTheLastWaitingTapIsKept() {
        TapRelay.arrived(push, null)
        TapRelay.arrived(push.copy(deliveryId = "d-2"), null)
        TapRelay.setHandler(handler)

        assertEquals(listOf<Pair<String, String?>>("d-2" to null), seen)
    }

    @Test
    fun clearingTheHandlerMakesTapsWaitAgain() {
        TapRelay.setHandler(handler)
        TapRelay.setHandler(null)
        TapRelay.arrived(push, null)
        assertEquals(emptyList<Pair<String, String?>>(), seen)

        TapRelay.setHandler(handler)
        assertEquals(1, seen.size)
    }

    @Test
    fun aButtonsLinkWinsOverTheMessages() {
        val withButton = push.copy(buttons = listOf(PushButton("view", "View", "trade://instrument/AAPL"), PushButton("later", "Later")))

        assertEquals("trade://instrument/AAPL", withButton.linkFor("view"))
        assertEquals("trade://markets", withButton.linkFor("later"))
        assertEquals("trade://markets", withButton.linkFor(null))
    }
}
