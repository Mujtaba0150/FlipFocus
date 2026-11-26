package dev.focusdown.app.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.LocalDate

/**
 * Today's date, and the new one once midnight passes (or the clock or time zone is changed),
 * so screens left open overnight move on to the new day.
 *
 * The system's minute tick, which only runs while the screen is on, catches the change as soon
 * as anything is looked at; the date-changed broadcast catches it at midnight itself.
 */
fun todayFlow(context: Context): Flow<LocalDate> = callbackFlow {
    trySend(LocalDate.now())
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(LocalDate.now())
        }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_TIME_TICK)
        addAction(Intent.ACTION_DATE_CHANGED)
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
    }
    val app = context.applicationContext
    // System broadcasts only; nothing outside the system can send these.
    ContextCompat.registerReceiver(app, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    awaitClose { app.unregisterReceiver(receiver) }
}.distinctUntilChanged()

/** Today's date for the screens, provided at the root from [todayFlow]. */
val LocalToday = staticCompositionLocalOf<LocalDate> { LocalDate.now() }
