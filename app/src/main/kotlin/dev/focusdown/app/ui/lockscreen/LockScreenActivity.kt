package dev.focusdown.app.ui.lockscreen

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.focusdown.app.MainActivity
import dev.focusdown.app.R
import dev.focusdown.app.data.settings.SettingsRepository
import dev.focusdown.app.domain.model.TimerPhase
import dev.focusdown.app.service.FocusForegroundService
import dev.focusdown.app.ui.home.LockScreenSession
import dev.focusdown.app.ui.theme.FaceDownOssTheme

/**
 * The running timer, shown over the lock screen — like a music player's lock-screen controls.
 * [FocusForegroundService] opens it when the screen turns off mid-session (with the "Show on
 * lock screen" setting on and "Display over other apps" granted, which is what lets it open a
 * screen from the background). It closes itself when the session ends or the phone is
 * unlocked; "Open app" asks for the unlock and then opens the app.
 */
class LockScreenActivity : ComponentActivity() {

    private var service by mutableStateOf<FocusForegroundService?>(null)
    private var bound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = (binder as? FocusForegroundService.LocalBinder)?.service
            if (service == null) finish()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            finish()
        }
    }

    /** Unlocked: the app itself takes over from here. */
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        enableEdgeToEdge()

        // Flags 0: only attach to a session that's already running, never start the service.
        bound = bindService(Intent(this, FocusForegroundService::class.java), connection, 0)
        if (!bound) {
            finish()
            return
        }
        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        val settingsRepository = SettingsRepository(this)
        setContent {
            val settings by settingsRepository.settings.collectAsState(initial = null)
            val loaded = settings ?: return@setContent
            FaceDownOssTheme(settings = loaded) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    val svc = service ?: return@Surface
                    val phase by svc.engine.phase.collectAsState()
                    val pauseAllowed by svc.engine.pauseAllowed.collectAsState()
                    LaunchedEffect(phase) {
                        // The session is over — the result is waiting in the app.
                        if (phase is TimerPhase.Idle || phase is TimerPhase.Completed || phase is TimerPhase.Failed) finish()
                    }
                    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        Box(modifier = Modifier.weight(1f)) {
                            LockScreenSession(
                                phase = phase,
                                onPause = if (pauseAllowed) svc::pause else null,
                                onResume = svc::resume,
                                onGiveUp = svc::giveUp,
                                onEndSession = svc::endSession,
                            )
                        }
                        TextButton(
                            onClick = ::openApp,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 8.dp),
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.lock_screen_open_app))
                        }
                    }
                }
            }
        }
    }

    private fun openApp() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    startActivity(Intent(this@LockScreenActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    finish()
                }
            },
        )
    }

    override fun onDestroy() {
        if (bound) {
            runCatching { unregisterReceiver(unlockReceiver) }
            unbindService(connection)
            bound = false
        }
        super.onDestroy()
    }
}
