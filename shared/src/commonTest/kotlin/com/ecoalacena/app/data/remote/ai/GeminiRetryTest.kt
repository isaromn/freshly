package com.ecoalacena.app.data.remote.ai

import com.ecoalacena.app.core.i18n.EnglishStrings
import com.ecoalacena.app.presentation.util.toGeminiUserMessage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class GeminiRetryTest {

    @Test
    fun aBusyGeminiIsAskedAgainAndTheScanWorks() = runTest {
        var requests = 0
        val scanner = scannerAnswering { requests++; if (requests == 1) HttpStatusCode.ServiceUnavailable else HttpStatusCode.OK }

        val result = scanner.analyzeImage(byteArrayOf(1, 2, 3))

        assertTrue(result.isSuccess)
        assertEquals(2, requests)
    }

    @Test
    fun whenGeminiStaysBusyTheUserIsToldToTryAgainSoon() = runTest {
        var requests = 0
        val scanner = scannerAnswering { requests++; HttpStatusCode.ServiceUnavailable }

        val error = scanner.analyzeImage(byteArrayOf(1, 2, 3)).exceptionOrNull()

        assertIs<GeminiException.Api>(error)
        assertEquals(1 + GEMINI_RETRY_DELAYS_MILLIS.size, requests)
        assertEquals(EnglishStrings.geminiBusy, error.toGeminiUserMessage(EnglishStrings, fallback = "fallback"))
    }

    @Test
    fun otherErrorsAreNotRetried() = runTest {
        var requests = 0
        val scanner = scannerAnswering { requests++; HttpStatusCode.BadRequest }

        scanner.analyzeImage(byteArrayOf(1, 2, 3))

        assertEquals(1, requests)
    }

    private fun scannerAnswering(status: () -> HttpStatusCode): GeminiVisionService {
        val engine = MockEngine {
            val code = status()
            val body = if (code == HttpStatusCode.OK) {
                """{"candidates":[{"content":{"parts":[{"text":"{\"items\":[]}"}]}}]}"""
            } else {
                """{"error":{"code":${code.value},"message":"busy"}}"""
            }
            respond(body, code, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(geminiJson) } }
        return GeminiVisionService(client, GeminiConfig(apiKey = "key"))
    }
}
