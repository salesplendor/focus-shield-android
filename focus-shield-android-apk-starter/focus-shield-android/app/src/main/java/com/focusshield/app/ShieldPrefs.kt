package com.focusshield.app

import android.content.Context

object ShieldPrefs {
    private const val PREF_NAME = "focus_shield_prefs"
    private const val KEY_DOMAINS = "blocked_domains"
    private const val KEY_PIN = "shield_pin"
    private const val KEY_ACTIVE = "shield_active"

    val defaultDomains = setOf(
        "pornhub.com",
        "xvideos.com",
        "xnxx.com",
        "redtube.com",
        "youporn.com"
    )

    fun getBlockedDomains(ctx: Context): MutableSet<String> {
        val sp = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val saved = sp.getStringSet(KEY_DOMAINS, null)
        return (saved ?: defaultDomains).toMutableSet()
    }

    fun saveBlockedDomains(ctx: Context, domains: Set<String>) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_DOMAINS, domains)
            .apply()
    }

    fun getPin(ctx: Context): String {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PIN, "") ?: ""
    }

    fun setPin(ctx: Context, pin: String) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PIN, pin)
            .apply()
    }

    fun isActive(ctx: Context): Boolean {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ACTIVE, false)
    }

    fun setActive(ctx: Context, active: Boolean) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVE, active)
            .apply()
    }
}
