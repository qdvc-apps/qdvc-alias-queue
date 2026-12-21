package qdvc.aliasqueue.android.app.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Date text for records. The clock, zone and locale are parameters (spec B13:
 * inject the clock) so "today", "yesterday" and midnight boundaries are testable.
 */
object DateFormatting {

    /**
     * "Today, 14:05", "Yesterday, 09:12", or "3 Dec 2026, 18:40". "Today" means the
     * calendar day in [zone], not the last 24 hours.
     */
    fun describe(
        epochMillis: Long,
        nowMillis: Long,
        zone: ZoneId,
        locale: Locale,
        is24Hour: Boolean,
    ): String {
        val then = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val time = then.format(
            DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
        )
        val day = then.toLocalDate()
        val dayText = when (day) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> day.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
        }
        return "$dayText, $time"
    }

    /** "2026-12-21", for file names. */
    fun isoDate(epochMillis: Long, zone: ZoneId): String =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toString()

    fun backupFileName(nowMillis: Long, zone: ZoneId): String =
        "qdvc-alias-queue-backup-${isoDate(nowMillis, zone)}.json"
}
