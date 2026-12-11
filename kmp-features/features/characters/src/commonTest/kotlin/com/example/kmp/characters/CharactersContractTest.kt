package com.example.kmp.characters

import com.example.kmp.characters.api.CharactersFeatureConfig
import com.example.kmp.characters.api.CharactersFeatureDependencies
import com.example.kmp.characters.api.CharactersFeatureEvent
import com.example.kmp.characters.api.CharactersStrings
import com.example.kmp.core.analytics.AnalyticsTracker
import com.example.kmp.core.analytics.KmpLogger
import com.example.kmp.core.designtokens.KmpThemeConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Guards the public contract hosts rely on (ADR-0004 / ADR-0008). */
class CharactersContractTest {
    @Test
    fun configDefaultsMatchSwiftConstructor() {
        val swift = CharactersFeatureConfig()
        val kotlin = CharactersFeatureConfig(apiBaseUrl = CharactersFeatureConfig.DEFAULT_BASE_URL)
        assertEquals(kotlin, swift)
        assertEquals("https://rickandmortyapi.com/api/", swift.apiBaseUrl)
        assertTrue(swift.showCloseButton)
        assertEquals("", swift.initialQuery)
        assertSame(CharactersStrings.English, swift.strings)
    }

    @Test
    fun localizationCanBeProvidedByHost() {
        assertNotEquals(CharactersStrings.English.title, CharactersStrings.PortugueseBR.title)
        val custom = CharactersStrings.English.copy(title = "Figuras")
        assertEquals("Figuras", CharactersFeatureConfig(strings = custom).strings.title)
    }

    @Test
    fun dependenciesDefaultLoggerIsNone() {
        val deps = CharactersFeatureDependencies(AnalyticsTracker.None, KmpThemeConfig())
        assertSame(KmpLogger.None, deps.logger)
    }

    @Test
    fun eventsAreValueObjects() {
        assertEquals(CharactersFeatureEvent.OpenEpisode(1), CharactersFeatureEvent.OpenEpisode(1))
        assertEquals(CharactersFeatureEvent.OpenNativeShare(1, "Rick"), CharactersFeatureEvent.OpenNativeShare(1, "Rick"))
    }
}
