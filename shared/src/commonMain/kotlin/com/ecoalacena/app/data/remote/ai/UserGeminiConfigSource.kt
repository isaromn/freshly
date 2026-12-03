package com.ecoalacena.app.data.remote.ai

import com.ecoalacena.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * The key the user saved in Settings, or else the one the app was built with (`local.properties`,
 * environment variable or Info.plist). Release builds ship without a key, so users bring their own.
 */
class UserGeminiConfigSource(
    private val buildConfig: GeminiConfig,
    private val settings: SettingsRepository,
) : GeminiConfigSource {

    override suspend fun current(): GeminiConfig {
        val userKey = settings.observeGeminiApiKey().first().trim()
        return if (userKey.isEmpty()) buildConfig else buildConfig.copy(apiKey = userKey)
    }
}
