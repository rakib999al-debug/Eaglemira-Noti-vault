package com.example.service

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lightweight, zero-polling tracker that determines whether any EagleMira Activity
 * is currently visible in the foreground.
 */
object AppForegroundTracker : Application.ActivityLifecycleCallbacks {

    private val startedActivities = AtomicInteger(0)

    val isInForeground: Boolean
        get() = startedActivities.get() > 0

    @Volatile
    private var onForegroundChangedListener: ((Boolean) -> Unit)? = null

    fun setOnForegroundChangedListener(listener: ((Boolean) -> Unit)?) {
        onForegroundChangedListener = listener
    }

    override fun onActivityStarted(activity: Activity) {
        val count = startedActivities.incrementAndGet()
        if (count == 1) {
            onForegroundChangedListener?.invoke(true)
        }
    }

    override fun onActivityStopped(activity: Activity) {
        val count = startedActivities.decrementAndGet().coerceAtLeast(0)
        if (count == 0) {
            startedActivities.set(0)
            onForegroundChangedListener?.invoke(false)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
