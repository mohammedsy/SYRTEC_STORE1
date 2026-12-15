package com.ajyad.admin

import android.content.Context
import android.net.Uri

/**
 * The store this app works with, chosen on the phone (Settings screen) and
 * kept across restarts. The build's SERVER_URL is only the suggested default.
 */
object StoreConfig {
    private const val PREFS = "ajyad"
    private const val KEY_URL = "store_url"
    private const val KEY_LOCK = "app_lock"

    /** The chosen store, as "https://host[:port]", or null before the first setup. */
    fun url(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_URL, null)

    fun host(context: Context): String = url(context)?.let { Uri.parse(it).host } ?: ""

    fun save(context: Context, url: String, lock: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_URL, url)
            .putBoolean(KEY_LOCK, lock)
            .apply()
    }

    fun lockEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOCK, false)

    /**
     * What the user typed, as the store's origin: "ajiad.alabbasco.com" or
     * "https://ajiad.alabbasco.com/admin" both give "https://ajiad.alabbasco.com".
     * Only https; no user names, paths or odd characters. Null when not valid.
     */
    fun normalize(input: String): String? {
        var text = input.trim()
        if (text.isEmpty()) return null
        if (!text.contains("://")) text = "https://$text"

        val uri = Uri.parse(text)
        if (uri.scheme?.lowercase() != "https") return null
        if (uri.userInfo != null) return null

        val host = uri.host?.lowercase() ?: return null
        if (!Regex("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$").matches(host)) return null

        val port = if (uri.port in 1..65535 && uri.port != 443) ":${uri.port}" else ""
        return "https://$host$port"
    }
}
