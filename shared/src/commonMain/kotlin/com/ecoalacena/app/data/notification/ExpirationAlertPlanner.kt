package com.ecoalacena.app.data.notification

import com.ecoalacena.app.core.MILLIS_PER_DAY
import com.ecoalacena.app.core.civilDateOf
import com.ecoalacena.app.core.i18n.AppStrings
import com.ecoalacena.app.core.i18n.currentStrings
import com.ecoalacena.app.core.wholeDaysBetween
import com.ecoalacena.app.domain.model.PantryItem
import com.ecoalacena.app.domain.model.displayName
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** One expiration alert, ready for the platform to schedule. */
data class ExpirationAlert(
    val itemId: String,
    val triggerAtMillis: Long,
    val title: String,
    val message: String,
)

/**
 * Decides when the alert of a pantry item arrives and what it says. Shared by every platform, so
 * Android, iOS and desktop alert at the same moment with the same words.
 *
 * Alerts arrive every day from the expiration day minus the lead days up to the expiration day
 * itself, at the chosen hour of the user's own time zone. A date picked by hand is stored as midnight UTC and means that calendar day; an
 * estimated date is an exact moment, whose day is the one on the user's clock.
 */
class ExpirationAlertPlanner(
    private val strings: () -> AppStrings = ::currentStrings,
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {

    /**
     * The alerts of [item], oldest first: empty when it should get none. See
     * [ExpirationNotifier.scheduleExpirationAlert]. Never more than [MAX_ALERTS_PER_ITEM].
     */
    @OptIn(ExperimentalTime::class)
    fun plan(
        item: PantryItem,
        daysBefore: Int,
        alertHour: Int,
        nowMillis: Long,
        notifyIfLate: Boolean,
    ): List<ExpirationAlert> {
        val expiration = item.expirationDate ?: return emptyList()
        val zone = timeZone()
        val expirationDay = if (expiration.mod(MILLIS_PER_DAY) == 0L) {
            civilDateOf(expiration).let { LocalDate(it.year, it.month, it.day) }
        } else {
            Instant.fromEpochMilliseconds(expiration).toLocalDateTime(zone).date
        }
        val today = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(zone).date
        if (expirationDay < today) return emptyList()

        val lead = daysBefore.coerceIn(0, MAX_ALERTS_PER_ITEM - 2)
        val alertTime = LocalTime(hour = alertHour.coerceIn(0, 23), minute = 0)
        val dailyTriggers = (lead downTo 0).map { daysLeft ->
            val day = expirationDay.minus(daysLeft, DateTimeUnit.DAY)
            LocalDateTime(day, alertTime).toInstant(zone).toEpochMilliseconds()
        }
        val upcoming = dailyTriggers.filter { it > nowMillis }
        // New food that missed its first alert hears about it right away, then gets the rest.
        val late = if (notifyIfLate && dailyTriggers.first() <= nowMillis) {
            listOf(nowMillis + LATE_ALERT_DELAY_MILLIS)
        } else {
            emptyList()
        }

        val texts = strings()
        return (late + upcoming).map { triggerAt ->
            // Counted like the pantry card, so the alert and the card the user opens say the same.
            val daysLeft = wholeDaysBetween(triggerAt, expiration).coerceAtLeast(0)
            ExpirationAlert(
                itemId = item.id,
                triggerAtMillis = triggerAt,
                title = texts.expirationAlertTitle(item.displayName(texts.language), daysLeft),
                message = texts.expirationAlertBody,
            )
        }
    }

    companion object {
        /** A late alert arrives a few seconds after the food is saved, not in the middle of it. */
        const val LATE_ALERT_DELAY_MILLIS = 5_000L

        /** One alert a day for the longest lead, plus a late one: platforms cancel this many ids. */
        const val MAX_ALERTS_PER_ITEM = 8
    }
}
