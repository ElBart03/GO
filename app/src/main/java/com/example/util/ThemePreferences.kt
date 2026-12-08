package com.example.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ThemePreferences {
    private const val PREFS_NAME = "go_scanner_prefs"
    private const val KEY_DARK_MODE = "goDarkMode"

    private val _isDarkMode = MutableStateFlow(false)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    @Volatile
    private var initialized = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun init(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val p = prefs(context)
                    _isDarkMode.value = p.getBoolean(KEY_DARK_MODE, false)
                    initialized = true
                }
            }
        }
    }

    fun hasLocalPreference(context: Context): Boolean {
        return prefs(context).contains(KEY_DARK_MODE)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _isDarkMode.value = enabled
        initialized = true
    }

    fun syncFromRemoteIfUnset(context: Context, remoteDarkMode: Boolean) {
        val p = prefs(context)
        if (!p.contains(KEY_DARK_MODE)) {
            p.edit().putBoolean(KEY_DARK_MODE, remoteDarkMode).apply()
            _isDarkMode.value = remoteDarkMode
            initialized = true
        }
    }
}
