package com.example.mobilepoc.host

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.kmp.core.analytics.AnalyticsEvent
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.analytics.KmpLogger

/**
 * Host-owned feature toggles (simulating remote config). Each host controls its own flags:
 * Android and iOS do not need to migrate the same features at the same time.
 */
data class FeatureFlags(
    val sharedCharacters: Boolean = true,
    val sharedEpisodes: Boolean = true,
)

enum class HostLanguage { English, PortugueseBR }

class HostState(context: Context) {
    private val prefs = context.getSharedPreferences("host", Context.MODE_PRIVATE)

    var flags by mutableStateOf(
        FeatureFlags(
            sharedCharacters = prefs.getBoolean(KEY_CHARACTERS, true),
            sharedEpisodes = prefs.getBoolean(KEY_EPISODES, true),
        ),
    )
        private set
    var darkTheme by mutableStateOf(prefs.getBoolean(KEY_DARK, false)); private set
    var accent by mutableStateOf(Accent.entries[prefs.getInt(KEY_ACCENT, 0)]); private set
    var language by mutableStateOf(HostLanguage.entries[prefs.getInt(KEY_LANGUAGE, 0)]); private set

    val analytics = HostAnalytics()

    fun updateFlags(newFlags: FeatureFlags) {
        flags = newFlags
        prefs.edit().putBoolean(KEY_CHARACTERS, newFlags.sharedCharacters).putBoolean(KEY_EPISODES, newFlags.sharedEpisodes).apply()
        analytics.track(AnalyticsEvent("host_flags_changed", mapOf("characters" to "${newFlags.sharedCharacters}", "episodes" to "${newFlags.sharedEpisodes}")))
    }

    fun updateDarkTheme(value: Boolean) { darkTheme = value; prefs.edit().putBoolean(KEY_DARK, value).apply() }
    fun updateAccent(value: Accent) { accent = value; prefs.edit().putInt(KEY_ACCENT, value.ordinal).apply() }
    fun updateLanguage(value: HostLanguage) { language = value; prefs.edit().putInt(KEY_LANGUAGE, value.ordinal).apply() }

    private companion object {
        const val KEY_CHARACTERS = "flag_shared_characters"
        const val KEY_EPISODES = "flag_shared_episodes"
        const val KEY_DARK = "dark"
        const val KEY_ACCENT = "accent"
        const val KEY_LANGUAGE = "language"
    }
}

enum class Accent(val argb: Long, val label: String) {
    Teal(0xFF00796B, "Teal"),
    Indigo(0xFF3949AB, "Indigo"),
    Orange(0xFFEF6C00, "Orange"),
}

/** Host analytics implementation: forwards shared-feature events to Logcat and an in-app log. */
class HostAnalytics : AnalyticsTracker, KmpLogger {
    val events = mutableStateListOf<AnalyticsEvent>()

    override fun track(event: AnalyticsEvent) {
        Log.d("HostAnalytics", "${event.name} ${event.params}")
        events.add(0, event)
        if (events.size > 100) events.removeAt(events.lastIndex)
    }

    override fun debug(tag: String, message: String) { Log.d("KMP/$tag", message) }
    override fun error(tag: String, message: String, throwable: Throwable?) { Log.e("KMP/$tag", message, throwable) }
}
