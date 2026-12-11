package com.example.kmp.core.analytics

/**
 * Analytics event emitted by shared features. Hosts forward it to their own analytics stack.
 * Names are snake_case and stable (they are part of the public contract).
 */
public data class AnalyticsEvent(
    public val name: String,
    public val params: Map<String, String> = emptyMap(),
)

/** Host-provided analytics sink (Firebase, Mixpanel, os_log, ...). */
public fun interface AnalyticsTracker {
    public fun track(event: AnalyticsEvent)

    public companion object {
        /** Drops every event. */
        public val None: AnalyticsTracker = AnalyticsTracker { }
    }
}

/** Host-provided logger, so Kotlin logs end up in Logcat / os_log. */
public interface KmpLogger {
    public fun debug(tag: String, message: String)
    public fun error(tag: String, message: String, throwable: Throwable?)

    public companion object {
        public val None: KmpLogger = object : KmpLogger {
            override fun debug(tag: String, message: String) {}
            override fun error(tag: String, message: String, throwable: Throwable?) {}
        }
    }
}
