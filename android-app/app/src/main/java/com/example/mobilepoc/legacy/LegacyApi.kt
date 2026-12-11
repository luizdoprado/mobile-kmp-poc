package com.example.mobilepoc.legacy

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/**
 * "Legacy" native implementation that existed before the migration: plain HttpURLConnection +
 * kotlinx.serialization, owned by the Android app. Kept as rollback target behind the feature toggle.
 */
object LegacyApi {
    private const val BASE = "https://rickandmortyapi.com/api"
    internal val json = Json { ignoreUnknownKeys = true }

    @Serializable data class Info(val next: String? = null)
    @Serializable data class CharacterPage(val info: Info, val results: List<LegacyCharacter>)
    @Serializable data class LegacyCharacter(val id: Int, val name: String, val status: String, val species: String, val image: String)
    @Serializable data class EpisodePage(val info: Info, val results: List<LegacyEpisode>)
    @Serializable data class LegacyEpisode(val id: Int, val name: String, val episode: String, @SerialName("air_date") val airDate: String)

    suspend fun characters(page: Int): CharacterPage = get("$BASE/character?page=$page")
    suspend fun character(id: Int): LegacyCharacter = get("$BASE/character/$id")
    suspend fun episodes(page: Int): EpisodePage = get("$BASE/episode?page=$page")
    suspend fun episode(id: Int): LegacyEpisode = get("$BASE/episode/$id")

    private suspend inline fun <reified T> get(url: String): T = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
            json.decodeFromString<T>(connection.inputStream.bufferedReader().readText())
        } finally {
            connection.disconnect()
        }
    }
}
