package app.still.focus

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Explicitly enabled, event-driven listener. It never starts at boot or launches an Activity over keyguard. */
class CheckInService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: CheckInController
    private lateinit var repository: StillRepository
    private lateinit var windows: WindowManager
    private lateinit var audio: AudioManager
    private var card: CheckInCardView? = null
    private var registered = false
    private var started = false
    private var removeAudioListener: (() -> Unit)? = null
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> hideOverlay()
                Intent.ACTION_USER_PRESENT -> onUnlocked()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        controller = CheckInController.get(this)
        repository = (application as StillApplication).repository
        windows = getSystemService(WindowManager::class.java)
        audio = getSystemService(AudioManager::class.java)
        controller.dismissOverlay = ::hideOverlay
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { controller.stop(); stopSelf(); return START_NOT_STICKY }
            ACTION_SNOOZE -> { controller.snooze(); if (started) updateNotification(); else stopSelf(); return START_NOT_STICKY }
        }
        if (!controller.options.value.enabled || !controller.isOverlayPermissionGranted()) {
            controller.fail("Allow Display over other apps and enable check-ins inside Still.")
            stopSelf(); return START_NOT_STICKY
        }
        try {
            ensureForeground()
            if (!started) {
                started = true
                ContextCompat.registerReceiver(this, screenReceiver, IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT)
                // USER_PRESENT comes from the privileged System UI UID on some versions.
                // Both actions are protected system broadcasts; ordinary apps cannot send them.
                }, ContextCompat.RECEIVER_EXPORTED)
                registered = true
                if (Build.VERSION.SDK_INT >= 31) {
                    val listener = AudioManager.OnModeChangedListener { if (it != AudioManager.MODE_NORMAL) hideOverlay() }
                    audio.addOnModeChangedListener(mainExecutor, listener)
                    removeAudioListener = { audio.removeOnModeChangedListener(listener) }
                }
                controller.markRunning()
                scope.launch { controller.options.collectLatest {
                    if (!it.enabled) { hideOverlay(); stopSelf() }
                    else { if (System.currentTimeMillis() < it.snoozedUntil) hideOverlay(); updateNotification() }
                } }
                scope.launch { repository.data.collectLatest { data ->
                    if (data != null && card != null) {
                        if (!safeToShow() || focusTasks(data.tasks).isEmpty()) hideOverlay() else card?.update(data)
                    }
                } }
            }
        } catch (_: Exception) {
            controller.fail("Android couldn't keep check-ins running. Open Still and try enabling them again.")
            hideOverlay(); stopSelf()
        }
        // Deliberately no silent restart after process termination or phone reboot.
        return START_NOT_STICKY
    }

    private fun ensureForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Unlock check-ins", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Shows when the optional unlock listener is running, with a way to stop it."
            setShowBadge(false)
        })
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIFICATION_ID, notification())
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(this, 10, Intent(this, MainActivity::class.java).apply {
            action = "app.still.focus.CHECK_IN"
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun command(action: String, requestCode: Int) = PendingIntent.getService(this, requestCode,
            Intent(this, CheckInService::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val opts = controller.options.value
        val line = if (System.currentTimeMillis() < opts.snoozedUntil) "Snoozed · next eligible unlock after the snooze ends"
            else if (opts.intervalMinutes == 0) "Every unlock · tap to manage"
            else "At most once every ${opts.intervalMinutes} minutes · tap to manage"
        return Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_still_mono)
            .setContentTitle("Still unlock check-ins are on").setContentText(line)
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE).setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(Notification.Action.Builder(null, "Snooze 15 min", command(ACTION_SNOOZE, 11)).build())
            .addAction(Notification.Action.Builder(null, "Turn off", command(ACTION_STOP, 12)).build())
            .build()
    }

    private fun updateNotification() {
        if (started) getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification())
    }

    private fun safeToShow(): Boolean {
        val keyguard = getSystemService(KeyguardManager::class.java)
        return controller.isOverlayPermissionGranted() && !keyguard.isKeyguardLocked && !keyguard.isDeviceLocked &&
            getSystemService(PowerManager::class.java).isInteractive && audio.mode == AudioManager.MODE_NORMAL && !controller.mainForeground
    }

    private fun onUnlocked() {
        if (card != null) return
        updateNotification()
        if (!controller.isOverlayPermissionGranted()) {
            controller.fail("Overlay permission was removed. Check-ins are now off."); stopSelf(); return
        }
        val data = repository.data.value ?: return
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (!CheckInPolicy.shouldShow(controller.options.value, System.currentTimeMillis(), controller.lastShownMillis,
                keyguard.isKeyguardLocked || keyguard.isDeviceLocked,
                getSystemService(PowerManager::class.java).isInteractive,
                audio.mode != AudioManager.MODE_NORMAL, controller.mainForeground, focusTasks(data.tasks).isNotEmpty())) return
        val view = CheckInCardView(this,
            onComplete = { id -> repository.change { current -> current.copy(tasks = current.tasks.map { if (it.id == id) it.copy(done = true) else it }) } },
            onContinue = ::hideOverlay, onSnooze = { controller.snooze() }, onDisable = { controller.stop() })
        view.update(data)
        try {
            // Overlay windows remain below Android's critical system windows. No keyguard flags or screen wake flags.
            windows.addView(view, WindowManager.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT).apply { title = "Still unlock check-in" })
            card = view
            view.requestFocus()
            controller.markShown(); controller.markVisible(true)
        } catch (_: Exception) {
            controller.fail("Android blocked the check-in window. Check overlay permission and your phone's background pop-up setting.")
            hideOverlay(); stopSelf()
        }
    }

    private fun hideOverlay() {
        val current = card ?: return
        card = null
        try { windows.removeViewImmediate(current) } catch (_: IllegalArgumentException) { /* Already removed by Android. */ }
        controller.markVisible(false)
    }

    override fun onDestroy() {
        hideOverlay()
        if (registered) unregisterReceiver(screenReceiver)
        removeAudioListener?.invoke()
        controller.dismissOverlay = null
        controller.markStopped()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "app.still.focus.checkin.START"
        const val ACTION_STOP = "app.still.focus.checkin.STOP"
        const val ACTION_SNOOZE = "app.still.focus.checkin.SNOOZE"
        private const val CHANNEL = "unlock_checkins"
        private const val NOTIFICATION_ID = 402
    }
}
