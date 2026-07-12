package dev.focusdown.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import dev.focusdown.app.MainActivity
import dev.focusdown.app.data.dnd.DoNotDisturbController
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.data.sensor.OrientationSensorSource
import dev.focusdown.app.domain.engine.FocusTimerEngine
import dev.focusdown.app.domain.model.SessionCategory
import dev.focusdown.app.domain.model.SessionConfig
import dev.focusdown.app.domain.model.TimerPhase
import kotlinx.coroutines.launch

/**
 * Owns the [FocusTimerEngine] for the lifetime of an actual focus session — not the
 * lifetime of the Activity. The caller starts this with
 * [android.content.Context.startForegroundService] the moment a session begins, so it
 * keeps running with the screen off or the app backgrounded, and only stops itself once
 * the session reaches [TimerPhase.Idle].
 *
 * Also bound: the Home screen's ViewModel binds to it while visible to observe [engine]'s
 * phase directly and forward user actions, but being *started* independently of that
 * binding is what lets a session outlive the UI going away.
 */
class FocusForegroundService : LifecycleService() {

    inner class LocalBinder : Binder() {
        val service: FocusForegroundService get() = this@FocusForegroundService
    }

    private val binder = LocalBinder()

    private val orientationSource by lazy { OrientationSensorSource(this) }
    private val dndController by lazy { DoNotDisturbController(this) }
    private val repository by lazy { SessionRepository(AppDatabase.getInstance(this)) }

    val engine: FocusTimerEngine by lazy {
        FocusTimerEngine(scope = lifecycleScope, orientationFlow = orientationSource.observe())
    }

    private var dndEnabledForSession = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        lifecycleScope.launch {
            engine.phase.collect { phase -> onPhaseChanged(phase) }
        }
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    /** Starts a session. The caller is expected to have already started this service in
     * the foreground — see `HomeViewModel` — so the run survives the Activity going away. */
    fun start(config: SessionConfig, category: SessionCategory) {
        dndEnabledForSession = config.dndEnabled
        engine.start(config, category)
    }

    fun giveUp() = engine.giveUp()

    fun endSession() = engine.endSession()

    private fun onPhaseChanged(phase: TimerPhase) {
        when (phase) {
            is TimerPhase.Idle -> {
                if (dndEnabledForSession) dndController.restore()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            is TimerPhase.Failed -> {
                if (dndEnabledForSession) dndController.restore()
                stopForeground(STOP_FOREGROUND_REMOVE)
                // Deliberately not recorded: a failed run is defined as "not logged" —
                // see FocusTimerEngine's docs on canFail.
            }

            is TimerPhase.Completed -> {
                if (dndEnabledForSession) dndController.restore()
                stopForeground(STOP_FOREGROUND_REMOVE)
                lifecycleScope.launch { repository.recordSession(phase.result) }
                // Stays alive (but not foreground) until the result screen is dismissed —
                // that dismissal calls giveUp(), landing in the Idle branch above, which is
                // what actually stops the service.
            }

            else -> {
                if (dndEnabledForSession) dndController.enable()
                startForeground(NOTIFICATION_ID, buildNotification(phase))
            }
        }
    }

    private fun buildNotification(phase: TimerPhase): Notification {
        val (title, text) = notificationContent(phase)
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm) // placeholder until a custom app icon exists
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun notificationContent(phase: TimerPhase): Pair<String, String> = when (phase) {
        is TimerPhase.WaitingToStart -> "Get ready" to "Flip your phone face down within ${phase.secondsLeft}s"
        is TimerPhase.Running -> "Focusing" to formatStopwatch(phase.elapsedSeconds)
        is TimerPhase.GracePeriod -> "Phone picked up" to "Put it back down within ${phase.graceSecondsLeft}s"
        else -> "Focus session" to "" // Idle/Failed/Completed never reach here; see onPhaseChanged.
    }

    private fun formatStopwatch(totalSeconds: Long): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d elapsed".format(minutes, seconds)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Focus sessions",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows the countdown while a focus session is active"
        }
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "focus_session"
        const val NOTIFICATION_ID = 1001
    }
}
