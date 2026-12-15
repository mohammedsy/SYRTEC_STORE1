package com.ajyad.admin

import android.app.Activity
import android.app.KeyguardManager

/**
 * The optional lock: the phone's own PIN, pattern or fingerprint before the
 * panel shows, at each start and after 5 minutes away. Kept in memory only,
 * so nothing from outside the app (an intent, an extra) can mark it unlocked.
 */
object AppLock {
    const val REQUEST_UNLOCK = 102
    private const val LOCK_AFTER = 5L * 60 * 1000

    @Volatile private var unlockedAt = 0L
    @Volatile private var awaySince = 0L

    /** Call when the app's screen goes to the background. */
    fun wentAway() {
        if (unlockedAt != 0L) awaySince = System.currentTimeMillis()
    }

    fun markUnlocked() {
        unlockedAt = System.currentTimeMillis()
        awaySince = 0L
    }

    /** True when the screen must ask for the phone's lock before showing. */
    fun needed(activity: Activity): Boolean {
        if (!StoreConfig.lockEnabled(activity)) return false
        if (!activity.getSystemService(KeyguardManager::class.java).isDeviceSecure) return false
        if (unlockedAt == 0L) return true
        return awaySince != 0L && System.currentTimeMillis() - awaySince > LOCK_AFTER
    }

    /** Shows the phone's lock screen; the answer comes to onActivityResult(REQUEST_UNLOCK). */
    @Suppress("DEPRECATION")
    fun ask(activity: Activity): Boolean {
        val keyguard = activity.getSystemService(KeyguardManager::class.java)
        val intent = keyguard.createConfirmDeviceCredentialIntent(
            activity.getString(R.string.app_name),
            activity.getString(R.string.unlock_body),
        ) ?: return false
        activity.startActivityForResult(intent, REQUEST_UNLOCK)
        return true
    }
}
