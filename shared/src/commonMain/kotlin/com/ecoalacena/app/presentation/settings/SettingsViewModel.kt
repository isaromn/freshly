package com.ecoalacena.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecoalacena.app.core.i18n.AppStrings
import com.ecoalacena.app.core.i18n.currentStrings
import com.ecoalacena.app.data.notification.ExpirationNotifier
import com.ecoalacena.app.domain.model.NotificationSettings
import com.ecoalacena.app.domain.repository.SettingsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Notification preferences. Saving them is enough: `PantryAlerts.keepInSync` sees the change and
 * plans every alert again.
 */
class SettingsViewModel(
    private val settings: SettingsRepository,
    private val notifier: ExpirationNotifier,
    /** Whether the app was built with a Gemini key (local.properties, environment or Info.plist). */
    private val hasBuiltInGeminiKey: Boolean = false,
    private val strings: () -> AppStrings = ::currentStrings,
) : ViewModel() {

    private val geminiKeyDraft = MutableStateFlow("")

    val state: StateFlow<SettingsState> = combine(
        settings.observeNotificationSettings(),
        settings.observeGeminiApiKey(),
        geminiKeyDraft,
    ) { notifications, userKey, draft ->
        SettingsState(
            isLoading = false,
            settings = notifications,
            geminiKeySource = when {
                userKey.isNotBlank() -> GeminiKeySource.USER
                hasBuiltInGeminiKey -> GeminiKeySource.BUILT_IN
                else -> GeminiKeySource.NONE
            },
            geminiKeyDraft = draft,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsState())

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    /** What to do once the system answers the permission request. */
    private var afterPermission: PendingAction? = null

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.NotificationsToggled ->
                if (intent.enabled) askPermission(PendingAction.ENABLE) else update { it.copy(enabled = false) }

            is SettingsIntent.LeadSelected -> update { it.copy(lead = intent.lead) }
            is SettingsIntent.AlertHourSelected -> update { it.copy(alertHour = intent.hour) }
            is SettingsIntent.HouseholdUpdatesToggled -> update { it.copy(householdUpdates = intent.enabled) }
            SettingsIntent.SendTestAlert -> askPermission(PendingAction.TEST_ALERT)
            is SettingsIntent.PermissionResult -> onPermissionResult(intent.granted)
            is SettingsIntent.GeminiKeyChanged -> geminiKeyDraft.value = intent.text.trim()
            SettingsIntent.SaveGeminiKey -> saveGeminiKey()
            SettingsIntent.RemoveGeminiKey -> viewModelScope.launch {
                settings.saveGeminiApiKey("")
                _effects.trySend(SettingsEffect.ShowMessage(strings().geminiKeyRemoved))
            }
        }
    }

    private fun saveGeminiKey() {
        val key = geminiKeyDraft.value
        if (key.isBlank()) return
        viewModelScope.launch {
            settings.saveGeminiApiKey(key)
            // The field is emptied so the key is not left on screen.
            geminiKeyDraft.value = ""
            _effects.trySend(SettingsEffect.ShowMessage(strings().geminiKeySaved))
        }
    }

    private fun askPermission(action: PendingAction) {
        afterPermission = action
        _effects.trySend(SettingsEffect.RequestPermission)
    }

    private fun onPermissionResult(granted: Boolean) {
        val action = afterPermission ?: return
        afterPermission = null
        val texts = strings()

        if (!granted) {
            _effects.trySend(SettingsEffect.ShowMessage(texts.notificationsDenied))
            return
        }
        when (action) {
            PendingAction.ENABLE -> update { it.copy(enabled = true) }
            PendingAction.TEST_ALERT -> {
                notifier.showInstantNotification(texts.testAlertTitle, texts.testAlertBody)
                _effects.trySend(SettingsEffect.ShowMessage(texts.testAlertSent))
            }
        }
    }

    private fun update(change: (NotificationSettings) -> NotificationSettings) {
        val current = state.value.settings
        viewModelScope.launch { settings.saveNotificationSettings(change(current)) }
    }

    private enum class PendingAction { ENABLE, TEST_ALERT }
}
