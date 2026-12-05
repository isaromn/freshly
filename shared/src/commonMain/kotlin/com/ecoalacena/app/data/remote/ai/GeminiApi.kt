package com.ecoalacena.app.data.remote.ai

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.delay

private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
private const val MAX_ERROR_DETAILS = 300

/**
 * Waits before each new attempt when Gemini is busy. Its servers sometimes answer 503 ("This model is
 * currently experiencing high demand") for a moment, and the same request then works a second later.
 */
internal val GEMINI_RETRY_DELAYS_MILLIS = listOf(1_000L, 2_000L, 4_000L)

/** Server errors worth trying again: the request was fine, Gemini was busy or failed for a moment. */
private val RETRYABLE_STATUS_CODES = setOf(500, 502, 503, 504)

/**
 * Calls Gemini's `generateContent` endpoint and returns the text of the first answer.
 * Shared by every Gemini service so that error handling stays identical.
 *
 * @throws GeminiException.MissingApiKey if there is no key (nothing is sent).
 * @throws GeminiException.Network if Gemini cannot be reached.
 * @throws GeminiException.Api if Gemini answers with an HTTP error.
 * @throws GeminiException.Blocked if Gemini refuses the request.
 * @throws GeminiException.InvalidResponse if the answer is empty or not the expected envelope.
 *
 * When Gemini is busy (HTTP 500, 502, 503 or 504) the request is sent again after each of
 * [retryDelaysMillis], so a short spike in demand does not reach the user.
 */
internal suspend fun HttpClient.requestGeminiText(
    config: GeminiConfig,
    request: GeminiRequest,
    retryDelaysMillis: List<Long> = GEMINI_RETRY_DELAYS_MILLIS,
): String {
    if (config.apiKey.isBlank()) throw GeminiException.MissingApiKey()

    var response = sendGeminiRequest(config, request)
    for (delayMillis in retryDelaysMillis) {
        if (response.status.value !in RETRYABLE_STATUS_CODES) break
        delay(delayMillis)
        response = sendGeminiRequest(config, request)
    }

    if (!response.status.isSuccess()) {
        val details = response.bodyAsText().take(MAX_ERROR_DETAILS)
        throw GeminiException.Api(statusCode = response.status.value, details = details)
    }

    val envelope = try {
        response.body<GeminiGenerateContentResponse>()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        throw GeminiException.InvalidResponse("Unexpected answer from Gemini: ${error.message}", error)
    }

    envelope.promptFeedback?.blockReason?.let { reason -> throw GeminiException.Blocked(reason) }

    return envelope.candidates
        .firstOrNull()
        ?.content
        ?.parts
        ?.firstNotNullOfOrNull { it.text }
        ?: throw GeminiException.InvalidResponse("Gemini returned an empty response.")
}

private suspend fun HttpClient.sendGeminiRequest(config: GeminiConfig, request: GeminiRequest): HttpResponse =
    try {
        post("$GEMINI_BASE_URL/models/${config.model}:generateContent") {
            header("x-goog-api-key", config.apiKey)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        throw GeminiException.Network(error)
    }

/**
 * Decodes the JSON the model wrote (the structured output) into [T].
 *
 * @throws GeminiException.InvalidResponse if it does not match the expected schema.
 */
internal inline fun <reified T> decodeGeminiJson(text: String): T =
    try {
        geminiJson.decodeFromString<T>(text.stripJsonCodeFences())
    } catch (error: Exception) {
        throw GeminiException.InvalidResponse("Could not parse Gemini response: ${error.message}", error)
    }

/** Some models still wrap JSON in ```json fences despite the instructions. */
internal fun String.stripJsonCodeFences(): String =
    trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()
