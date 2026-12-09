package com.tkb.timetable

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("tkb", Context.MODE_PRIVATE)

    /** 0 = theo hệ thống, 1 = sáng, 2 = tối */
    fun themeMode(c: Context): Int = sp(c).getInt("theme", 0)
    fun setThemeMode(c: Context, v: Int) = sp(c).edit().putInt("theme", v).apply()

    fun notifyEnabled(c: Context): Boolean = sp(c).getBoolean("notify", true)
    fun setNotify(c: Context, v: Boolean) = sp(c).edit().putBoolean("notify", v).apply()
}
