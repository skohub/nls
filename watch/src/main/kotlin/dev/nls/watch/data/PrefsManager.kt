package dev.nls.watch.data

import android.content.Context

object PrefsManager {
    private const val PREFS_NAME = "nls_prefs"

    private const val KEY_PHONE_CHECK_COMPLETE = "phone_check_complete"
    private const val KEY_TTL_HOURS = "ttl_hours"
    private const val KEY_BLOCKED_PACKAGES = "blocked_packages"

    const val DEFAULT_TTL_HOURS = 6

    fun isPhoneCheckComplete(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PHONE_CHECK_COMPLETE, false)

    fun markPhoneCheckComplete(context: Context) {
        prefs(context).edit().putBoolean(KEY_PHONE_CHECK_COMPLETE, true).apply()
    }

    fun getTtlHours(context: Context): Int =
        prefs(context).getInt(KEY_TTL_HOURS, DEFAULT_TTL_HOURS)

    fun setTtlHours(context: Context, hours: Int) {
        prefs(context).edit().putInt(KEY_TTL_HOURS, hours).apply()
    }

    fun getBlockedPackages(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_BLOCKED_PACKAGES, emptySet()) ?: emptySet()

    fun setBlockedPackages(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_BLOCKED_PACKAGES, packages).apply()
    }

    fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
