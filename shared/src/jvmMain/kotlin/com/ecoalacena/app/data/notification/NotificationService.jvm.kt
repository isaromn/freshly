package com.ecoalacena.app.data.notification

import com.ecoalacena.app.core.currentEpochMillis
import com.ecoalacena.app.domain.model.PantryItem
import com.ecoalacena.app.platform.DesktopTray
import java.util.Timer
import java.util.TimerTask
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.schedule

/**
 * Desktop notifications go to Notification Center on macOS and are messages of Freshly's tray
 * icon elsewhere (see [DesktopTray.showMessage]). A desktop app cannot wake itself up, so alerts are timers of the running app: closing
 * the window keeps Freshly in the menu bar or tray (see [DesktopTray]) and the alerts keep coming
 * until the user quits. `PantryAlerts.keepInSync` plans them again every time the app starts.
 */
actual class NotificationService(
    private val planner: ExpirationAlertPlanner,
) : ExpirationNotifier {

    private val timer = Timer("freshly-alerts", true)
    private val pending = ConcurrentHashMap<String, List<TimerTask>>()

    actual override suspend fun scheduleExpirationAlert(
        item: PantryItem,
        daysBefore: Int,
        alertHour: Int,
        notifyIfLate: Boolean,
    ) {
        cancelNotification(item.id)
        val now = currentEpochMillis()
        val alerts = planner.plan(item, daysBefore, alertHour, now, notifyIfLate)
        if (alerts.isEmpty()) return

        pending[item.id] = alerts.map { alert ->
            timer.schedule(delay = (alert.triggerAtMillis - now).coerceAtLeast(0)) {
                showInstantNotification(alert.title, alert.message)
            }
        }
    }

    actual override fun cancelNotification(itemId: String) {
        pending.remove(itemId)?.forEach { it.cancel() }
    }

    actual override fun showInstantNotification(title: String, message: String) {
        DesktopTray.showMessage(title, message)
    }

    actual override suspend fun requestPermission(): Boolean = DesktopTray.isSupported
}
