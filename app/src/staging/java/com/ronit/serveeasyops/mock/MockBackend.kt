package com.ronit.serveeasyops.mock

import android.content.Context
/** Staging talks to a real server, so there is nothing to start. */
object MockBackend {
    @Suppress("UNUSED_PARAMETER")
    fun start(context: Context) = Unit
}
