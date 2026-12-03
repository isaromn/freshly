package com.ecoalacena.app.presentation.settings

import com.ecoalacena.app.domain.model.AlertLead
import com.ecoalacena.app.domain.model.NotificationSettings

/** Which Gemini API key the AI features use. */
enum class GeminiKeySource {
    /** None: Demo Mode and offline recipes only. */
    NONE,

    /** The key the app was built with (local development). */
    BUILT_IN,

    /** The key the user saved in Settings. */
    USER,
}

data class SettingsState(
    val isLoading: Boolean = true,
    val settings: NotificationSettings = NotificationSettings(),
    val geminiKeySource: GeminiKeySource = GeminiKeySource.NONE,
    /** What is typed in the key field (never filled with the saved key). */
    val geminiKeyDraft: String = "",
)

sealed interface SettingsIntent {
    data class NotificationsToggled(val enabled: Boolean) : SettingsIntent
    data class LeadSelected(val lead: AlertLead) : SettingsIntent
    data class AlertHourSelected(val hour: Int) : SettingsIntent
    data class HouseholdUpdatesToggled(val enabled: Boolean) : SettingsIntent
    data object SendTestAlert : SettingsIntent
    data class GeminiKeyChanged(val text: String) : SettingsIntent
    data object SaveGeminiKey : SettingsIntent
    data object RemoveGeminiKey : SettingsIntent

    /** The answer of the system permission dialog the screen opened after [SettingsEffect.RequestPermission]. */
    data class PermissionResult(val granted: Boolean) : SettingsIntent
}

sealed interface SettingsEffect {
    /** Ask the system for permission to notify, then send [SettingsIntent.PermissionResult]. */
    data object RequestPermission : SettingsEffect
    data class ShowMessage(val message: String) : SettingsEffect
}
