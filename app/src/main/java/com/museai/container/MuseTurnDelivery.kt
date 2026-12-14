package com.museai.container

internal class MuseTurnFailure(message: String, val safeToRetry: Boolean) : IllegalStateException(message)

/** Once the click might have reached Muse, a missing acknowledgement is not permission to send again. */
internal class MuseTurnDelivery {
    var safeToRetry: Boolean = true
        private set

    fun beginSend() {
        check(safeToRetry) { "Cannot send a turn whose delivery is uncertain." }
        safeToRetry = false
    }

    fun observeSend(state: String?) {
        // These are the bridge's explicit, pre-click exits. Unknown or absent state stays unsafe.
        if (state == "unavailable" || state == "outside") safeToRetry = true
    }
}
