package com.durus.app.core

/** Whether the app is on screen (some actions behave differently in the background). */
object AppVisibility {
    @Volatile var foreground: Boolean = false
}
