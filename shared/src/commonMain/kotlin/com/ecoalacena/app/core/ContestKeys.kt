package com.ecoalacena.app.core

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Temporary API keys for the Kotlin Multiplatform Contest judging period, so the project runs with its AI
 * features right after cloning, without any setup (a contest requirement). They are stored encoded instead
 * of as plain text and will be revoked after the contest. Keys in `local.properties` always take precedence.
 */
internal object ContestKeys {

    val geminiApiKey: String get() = decode(GEMINI)

    val unsplashAccessKey: String get() = decode(UNSPLASH)

    private val GEMINI = listOf(
        "ByNLMgpUK2N9",
        "JC0rGShEPTka",
        "RAIHGA47Nx8F",
        "DzJCPwZeWkgA",
        "Iy4tIRMnSxIW",
        "CStZOQBMFTc=",
    )

    private val UNSPLASH = listOf(
        "BzczR14NH3sa",
        "VhgCLVtrCT8o",
        "JjEEPzBGBQwt",
        "WgQmBzEGNBBE",
        "HTpAWjkhbA==",
    )

    private const val MASK = "Freshly-Kotlin-Multiplatform"

    @OptIn(ExperimentalEncodingApi::class)
    internal fun decode(parts: List<String>): String {
        val bytes = Base64.decode(parts.joinToString(""))
        return ByteArray(bytes.size) { i -> (bytes[i].toInt() xor MASK[i % MASK.length].code).toByte() }
            .decodeToString()
    }
}
