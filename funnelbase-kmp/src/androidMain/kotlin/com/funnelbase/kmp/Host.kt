package com.funnelbase.kmp

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.startup.Initializer
import java.lang.ref.WeakReference
import com.funnelbase.sdk.AnalyticsPush as SdkPush
import com.funnelbase.sdk.PushPayload as SdkPayload

/**
 * What shared code cannot hold on Android: the application context the SDK is started with, and
 * the Activity on screen, which is who Android lets ask for a permission.
 */
internal object Host {

    @Volatile
    var context: Context? = null
        private set

    @Volatile
    private var resumed: WeakReference<Activity>? = null

    val activity: Activity? get() = resumed?.get()

    /** The Activity resumed most recently and not destroyed since, on screen or behind another app. */
    @Volatile
    private var newest: WeakReference<Activity>? = null

    /** Safe to call more than once; only the first does anything. */
    fun attach(context: Context) {
        if (this.context != null) return
        synchronized(this) {
            if (this.context != null) return
            val application = context.applicationContext
            this.context = application
            (application as? Application)?.registerActivityLifecycleCallbacks(Activities)

            // Before any Activity exists, so the tap that started the process is not missed.
            SdkPush.setTapHandler { payload, actionId ->
                TapRelay.arrived(payload.toShared(), actionId)
                bringForward(application)
            }
        }
    }

    /**
     * Shows the app after a tap: the screen it is already on comes forward as it is, and a closed
     * app starts from its launcher Activity.
     *
     * The Android SDK would do this itself when told the tap was not handled, but it clears the
     * task and starts the launcher Activity again, which suits an app that reads the push from
     * the new Activity's intent. Shared code is handed the tap through a handler instead, and a
     * handler set by a screen that is about to be destroyed would lose it. So the screen is kept.
     *
     * @return whether the app was shown. False hands the job back to the Android SDK.
     */
    private fun bringForward(context: Context): Boolean {
        val alive = newest?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
        val intent = if (alive != null) {
            // The Activity the person last saw, itself: with both flags Android reuses the
            // instance instead of making a second one, wherever its task was started from.
            Intent(context, alive.javaClass)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        } else {
            context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return false
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private object Activities : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            resumed = WeakReference(activity)
            newest = resumed
        }

        override fun onActivityPaused(activity: Activity) {
            if (resumed?.get() === activity) resumed = null
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) {
            if (newest?.get() === activity) newest = null
        }
    }
}

internal fun SdkPayload.toShared(): PushPayload = PushPayload(
    deliveryId = deliveryId,
    runId = runId,
    title = title,
    body = body,
    imageUrl = imageUrl,
    deepLink = deepLink,
    collapseKey = collapseKey,
    buttons = buttons.map { PushButton(it.id, it.title, it.deepLink) },
    data = data,
)

/**
 * Run by App Startup before `Application.onCreate`. It starts nothing: the SDK starts when the app
 * calls [Analytics.initialize].
 */
public class FunnelbaseInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        Host.attach(context)
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}

/**
 * [Analytics.initialize] with a context, for an app that has removed App Startup's provider from
 * its manifest. Every other app calls `Analytics.initialize(config)`, from shared code or from
 * `Application.onCreate`.
 */
public fun Analytics.initialize(context: Context, config: AnalyticsConfig) {
    Host.attach(context)
    initialize(config)
}
