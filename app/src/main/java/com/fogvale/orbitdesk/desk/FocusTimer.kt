package com.fogvale.orbitdesk.desk

/**
 * Pure countdown logic for the focus timer window.
 *
 * A running timer stores its end time, not a tick count, so it keeps counting while the
 * Timer window is closed and does not drift when UI frames are late. Callers pass the clock.
 */
data class FocusTimer(
    val totalSeconds: Int = 25 * 60,
    val pausedSeconds: Int = totalSeconds,
    val endsAtMillis: Long? = null,
) {
    val isIdle: Boolean get() = endsAtMillis == null && pausedSeconds == totalSeconds

    fun remainingSeconds(nowMillis: Long): Int {
        val end = endsAtMillis ?: return pausedSeconds
        if (end <= nowMillis) return 0
        val maxMillis = totalSeconds.toLong() * 1000L
        val diff = end - nowMillis
        if (diff < 0L || diff >= maxMillis) return totalSeconds
        return ((diff + 999L) / 1000L).coerceIn(0L, totalSeconds.toLong()).toInt()
    }

    fun finished(nowMillis: Long): Boolean = remainingSeconds(nowMillis) == 0
    fun running(nowMillis: Long): Boolean = endsAtMillis != null && !finished(nowMillis)

    /** Resets an expired or out-of-range countdown back to idle so Desk never shows a stuck 00:00. */
    fun reconcile(nowMillis: Long): FocusTimer {
        val end = endsAtMillis
        if (end != null) {
            val maxMillis = totalSeconds.toLong() * 1000L
            val diff = end - nowMillis
            if (end <= nowMillis || diff < 0L || diff > maxMillis) return reset()
        } else if (pausedSeconds == 0) {
            return reset()
        }
        return this
    }

    fun start(nowMillis: Long) =
        if (endsAtMillis != null || finished(nowMillis)) this else copy(endsAtMillis = nowMillis + pausedSeconds * 1000L)

    fun pause(nowMillis: Long) = copy(pausedSeconds = remainingSeconds(nowMillis), endsAtMillis = null)
    fun reset() = FocusTimer(totalSeconds)

    /** Remaining time as mm:ss. */
    fun label(nowMillis: Long): String {
        val left = remainingSeconds(nowMillis)
        return "%02d:%02d".format(left / 60, left % 60)
    }

    /** One-line form for SharedPreferences: total, paused seconds and end time (empty when paused). */
    fun encode(): String = "$totalSeconds,$pausedSeconds,${endsAtMillis ?: ""}"

    companion object {
        /** Reads [encode] output; anything malformed gives a fresh timer, never a crash. */
        fun decode(raw: String?, nowMillis: Long? = null): FocusTimer {
            val parts = raw?.split(',') ?: return FocusTimer()
            if (parts.size != 3) return FocusTimer()
            val total = parts[0].toIntOrNull()?.takeIf { it > 0 } ?: return FocusTimer()
            val paused = parts[1].toIntOrNull()?.takeIf { it in 0..total } ?: return FocusTimer()
            val endsAt = if (parts[2].isEmpty()) null else parts[2].toLongOrNull() ?: return FocusTimer()
            val timer = FocusTimer(total, paused, endsAt)
            return if (nowMillis != null) timer.reconcile(nowMillis) else timer
        }
    }
}
