package app.still.focus

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CheckInOptions(
    val enabled: Boolean = false,
    val intervalMinutes: Int = 0,
    val snoozedUntil: Long = 0L,
)

data class CheckInStatus(
    val running: Boolean = false,
    val overlayVisible: Boolean = false,
    val lastError: String? = null,
)

/** Pure decision policy; a wake event is not enough when keyguard is still present. */
object CheckInPolicy {
    fun shouldShow(
        options: CheckInOptions,
        nowMillis: Long,
        lastShownMillis: Long,
        locked: Boolean,
        interactive: Boolean,
        callActive: Boolean,
        mainForeground: Boolean,
        hasPendingTasks: Boolean,
    ): Boolean {
        if (!options.enabled || locked || !interactive || callActive || mainForeground || !hasPendingTasks) return false
        if (nowMillis < options.snoozedUntil) return false
        val interval = options.intervalMinutes.coerceAtLeast(0) * 60_000L
        // A backwards clock change must not suppress prompts indefinitely.
        return interval == 0L || lastShownMillis <= 0L || nowMillis < lastShownMillis || nowMillis - lastShownMillis >= interval
    }
}

/** Device-local opt-in is intentionally separate from portable task backups. */
class CheckInController private constructor(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("still_checkins", Context.MODE_PRIVATE)
    private val mutableOptions = MutableStateFlow(readOptions())
    private val mutableStatus = MutableStateFlow(CheckInStatus())
    val options: StateFlow<CheckInOptions> = mutableOptions.asStateFlow()
    val status: StateFlow<CheckInStatus> = mutableStatus.asStateFlow()
    @Volatile internal var mainForeground = false
        private set
    internal var dismissOverlay: (() -> Unit)? = null
    private var startPending = false

    private fun readOptions() = CheckInOptions(
        enabled = prefs.getBoolean("enabled", false),
        intervalMinutes = prefs.getInt("interval_minutes", 0).takeIf { it in setOf(0, 15, 30) } ?: 0,
        snoozedUntil = prefs.getLong("snoozed_until", 0L),
    )

    private fun save(value: CheckInOptions) {
        prefs.edit().putBoolean("enabled", value.enabled).putInt("interval_minutes", value.intervalMinutes)
            .putLong("snoozed_until", value.snoozedUntil).apply()
        mutableOptions.value = value
    }

    fun isOverlayPermissionGranted(): Boolean = Settings.canDrawOverlays(app)

    /** Explicit Enable clears snooze. Recovery after opening Still retains the existing choice. */
    fun start(): Boolean = startListener(clearSnooze = true)

    fun restoreIfEnabled(): Boolean {
        refreshPermission()
        if (!mainForeground || !options.value.enabled || status.value.running || startPending) return false
        return startListener(clearSnooze = false)
    }

    private fun startListener(clearSnooze: Boolean): Boolean {
        if (!isOverlayPermissionGranted()) {
            if (options.value.enabled || status.value.running) stop()
            mutableStatus.value = CheckInStatus(lastError = "Allow Display over other apps before turning on unlock check-ins.")
            return false
        }
        save(options.value.copy(enabled = true, snoozedUntil = if (clearSnooze) 0L else options.value.snoozedUntil))
        mutableStatus.value = status.value.copy(lastError = null)
        return try {
            startPending = true
            ContextCompat.startForegroundService(app, Intent(app, CheckInService::class.java).setAction(CheckInService.ACTION_START))
            true
        } catch (_: Exception) {
            startPending = false
            save(options.value.copy(enabled = false))
            mutableStatus.value = CheckInStatus(lastError = "Android couldn't start check-ins. Open Still and try again.")
            false
        }
    }

    fun stop() {
        startPending = false
        save(options.value.copy(enabled = false, snoozedUntil = 0L))
        dismissOverlay?.invoke()
        app.stopService(Intent(app, CheckInService::class.java))
        mutableStatus.value = CheckInStatus()
    }

    fun setIntervalMinutes(minutes: Int) {
        require(minutes in setOf(0, 15, 30)) { "Choose every unlock, 15 minutes, or 30 minutes." }
        save(options.value.copy(intervalMinutes = minutes))
    }

    fun snooze(minutes: Int = 15) {
        val bounded = minutes.coerceIn(1, 60)
        save(options.value.copy(snoozedUntil = System.currentTimeMillis() + bounded * 60_000L))
        dismissOverlay?.invoke()
    }

    /** Explicit UI action; restarts only if the service is no longer running. */
    fun resume() {
        save(options.value.copy(snoozedUntil = 0L))
        if (!status.value.running) start()
    }

    fun refreshPermission() {
        if (!isOverlayPermissionGranted() && (options.value.enabled || status.value.running)) {
            stop()
            mutableStatus.value = CheckInStatus(lastError = "Overlay permission was removed. Check-ins are now off.")
        } else if (options.value.snoozedUntil > 0L && System.currentTimeMillis() >= options.value.snoozedUntil) {
            save(options.value.copy(snoozedUntil = 0L))
        }
    }

    fun setMainForeground(foreground: Boolean) {
        mainForeground = foreground
        if (foreground) dismissOverlay?.invoke()
    }

    internal val lastShownMillis: Long get() = prefs.getLong("last_shown_at", 0L)
    internal fun markShown() { prefs.edit().putLong("last_shown_at", System.currentTimeMillis()).apply() }
    internal fun markRunning() { startPending = false; mutableStatus.value = CheckInStatus(running = true) }
    internal fun markVisible(visible: Boolean) { mutableStatus.value = status.value.copy(overlayVisible = visible) }
    internal fun markStopped() { startPending = false; mutableStatus.value = status.value.copy(running = false, overlayVisible = false) }
    internal fun fail(message: String) {
        startPending = false
        save(options.value.copy(enabled = false))
        mutableStatus.value = CheckInStatus(lastError = message)
    }

    companion object {
        @Volatile private var instance: CheckInController? = null
        fun get(context: Context): CheckInController = instance ?: synchronized(this) {
            instance ?: CheckInController(context).also { instance = it }
        }
    }
}
