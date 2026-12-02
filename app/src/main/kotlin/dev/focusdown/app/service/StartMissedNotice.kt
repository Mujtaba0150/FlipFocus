package dev.focusdown.app.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether to tell the person their session never began, because the phone wasn't put face
 * down in time. The service stops as soon as that happens, so this outlives it until the
 * Timer screen has shown the message.
 */
object StartMissedNotice {
    private val mutablePending = MutableStateFlow(false)
    val pending: StateFlow<Boolean> = mutablePending.asStateFlow()

    fun post() {
        mutablePending.value = true
    }

    fun dismiss() {
        mutablePending.value = false
    }
}
