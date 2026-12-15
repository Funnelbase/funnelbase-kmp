package com.funnelbase.demo.trading.data

import com.funnelbase.demo.trading.platform.Preferences
import com.funnelbase.demo.trading.platform.preferences
import kotlinx.datetime.LocalDate

/**
 * The only thing this app persists: who is signed in (and on which plan), and which symbols they
 * favourited.
 *
 * The platform's own small store underneath (`SharedPreferences`, `NSUserDefaults`). Two keys read
 * once at startup do not need a coroutine API or another dependency, and the SDKs next door make
 * the same call for the same reason.
 */
class SessionStore internal constructor(private val preferences: Preferences) {

    constructor() : this(preferences(NAME))

    var username: String?
        get() = preferences.getString(KEY_USERNAME)
        set(value) = preferences.putString(KEY_USERNAME, value)

    /**
     * The day the signed-in account's pro plan next renews, or null on the free plan. Kept so a
     * relaunch's re-identify sends the same day the sign-in did (`AppState.identify`).
     */
    var planRenewsOn: LocalDate?
        get() = preferences.getString(KEY_PLAN_RENEWS_ON)?.let(LocalDate::parse)
        set(value) = preferences.putString(KEY_PLAN_RENEWS_ON, value?.toString())

    var favourites: Set<String>
        get() = preferences.getStringSet(KEY_FAVOURITES) ?: emptySet()
        set(value) = preferences.putStringSet(KEY_FAVOURITES, value)

    /** True until the first sign-up or sign-in, so favourites can be seeded exactly once. */
    val isFirstRun: Boolean get() = !preferences.contains(KEY_FAVOURITES)

    fun clearUser() {
        username = null
        planRenewsOn = null
    }

    private companion object {
        const val NAME = "trade-demo"
        const val KEY_USERNAME = "username"
        const val KEY_FAVOURITES = "favourites"
        const val KEY_PLAN_RENEWS_ON = "plan_renews_on"
    }
}
