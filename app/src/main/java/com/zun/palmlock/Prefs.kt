package com.zun.palmlock

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("palmlock", Context.MODE_PRIVATE)

    fun get(c: Context, key: String, def: Boolean) = sp(c).getBoolean(key, def)

    fun put(c: Context, key: String, value: Boolean) {
        sp(c).edit().putBoolean(key, value).apply()
    }

    fun gestureEnabled(c: Context) = get(c, "gesture", true)
    fun doubleWave(c: Context) = get(c, "double", false)
    fun serviceOn(c: Context) = get(c, "service", false)
}
