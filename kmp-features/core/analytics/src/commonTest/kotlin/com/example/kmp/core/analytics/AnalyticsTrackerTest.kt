package com.example.kmp.core.analytics

import kotlin.test.Test
import kotlin.test.assertEquals

class AnalyticsTrackerTest {
    @Test
    fun trackerReceivesEventsUnchanged() {
        val received = mutableListOf<AnalyticsEvent>()
        val tracker = AnalyticsTracker { received += it }
        tracker.track(AnalyticsEvent("screen_view", mapOf("screen" to "list")))
        AnalyticsTracker.None.track(AnalyticsEvent("ignored"))
        assertEquals(listOf(AnalyticsEvent("screen_view", mapOf("screen" to "list"))), received)
    }
}
