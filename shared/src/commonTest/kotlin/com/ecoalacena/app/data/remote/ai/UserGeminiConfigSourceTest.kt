package com.ecoalacena.app.data.remote.ai

import com.ecoalacena.app.testing.FakeSettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class UserGeminiConfigSourceTest {

    private val settings = FakeSettingsRepository()

    @Test
    fun withoutAUserKeyTheBuiltInKeyIsUsed() = runTest {
        val source = UserGeminiConfigSource(GeminiConfig(apiKey = "built-in"), settings)

        assertEquals("built-in", source.current().apiKey)
    }

    @Test
    fun theKeySavedInSettingsWinsAndKeepsTheModel() = runTest {
        val source = UserGeminiConfigSource(GeminiConfig(apiKey = "", model = "some-model"), settings)

        settings.saveGeminiApiKey("  user-key  ")

        assertEquals(GeminiConfig(apiKey = "user-key", model = "some-model"), source.current())
    }

    @Test
    fun aKeySavedWhileTheAppRunsIsUsedOnTheNextRequest() = runTest {
        val source = UserGeminiConfigSource(GeminiConfig(apiKey = ""), settings)
        assertEquals("", source.current().apiKey)

        settings.saveGeminiApiKey("new-key")

        assertEquals("new-key", source.current().apiKey)
    }

    @Test
    fun theServicesSendTheKeySavedInSettings() = runTest {
        val sentKeys = mutableListOf<String?>()
        val client = HttpClient(MockEngine { request ->
            sentKeys += request.headers["x-goog-api-key"]
            respond("", HttpStatusCode.BadRequest)
        }) {
            install(ContentNegotiation) { json(geminiJson) }
        }
        val source = UserGeminiConfigSource(GeminiConfig(apiKey = ""), settings)
        val recipes = GeminiRecipeService(client, source)
        val scanner = GeminiVisionService(client, source)

        // Without a key nothing is sent.
        assertTrue(scanner.analyzeImage(byteArrayOf(1)).exceptionOrNull() is GeminiException.MissingApiKey)
        assertEquals(emptyList(), sentKeys)

        settings.saveGeminiApiKey("user-key")
        recipes.generateRecipe(listOf("- Milk: 1 l, expires in 2 days"))
        scanner.analyzeImage(byteArrayOf(1))

        assertEquals(listOf<String?>("user-key", "user-key"), sentKeys)
    }
}
