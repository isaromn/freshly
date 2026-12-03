package com.ecoalacena.app.domain.repository

import com.ecoalacena.app.domain.model.NotificationSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    /** Emits the notification settings every time they change (the defaults when never saved). */
    fun observeNotificationSettings(): Flow<NotificationSettings>

    suspend fun saveNotificationSettings(settings: NotificationSettings)

    /** Emits the Gemini API key the user saved in Settings; empty when there is none. */
    fun observeGeminiApiKey(): Flow<String>

    /** Saves the user's Gemini API key on this device; an empty key removes it. */
    suspend fun saveGeminiApiKey(key: String)
}
