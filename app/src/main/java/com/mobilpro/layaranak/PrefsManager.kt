package com.mobilpro.layaranak

import android.content.Context
import android.content.SharedPreferences

object PrefsManager {
    private const val PREF_NAME = "jaga_anak_prefs"
    private const val KEY_PIN = "parent_pin"
    private const val KEY_THRESHOLD = "distance_threshold"
    private const val KEY_SERVICE_ACTIVE = "service_active"
    private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"

    private const val DEFAULT_PIN = "1234"
    const val DEFAULT_THRESHOLD = 35 // Persentase lebar wajah/jarak terhadap lebar frame (20..60)

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getPin(context: Context): String =
        prefs(context).getString(KEY_PIN, DEFAULT_PIN) ?: DEFAULT_PIN

    fun setPin(context: Context, pin: String) {
        prefs(context).edit().putString(KEY_PIN, pin).apply()
    }

    fun getThreshold(context: Context): Int =
        prefs(context).getInt(KEY_THRESHOLD, DEFAULT_THRESHOLD)

    fun setThreshold(context: Context, threshold: Int) {
        prefs(context).edit().putInt(KEY_THRESHOLD, threshold).apply()
    }

    fun isServiceActive(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SERVICE_ACTIVE, false)

    fun setServiceActive(context: Context, active: Boolean) {
        prefs(context).edit().putBoolean(KEY_SERVICE_ACTIVE, active).apply()
    }

    fun isOnboardingCompleted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ONBOARDING_COMPLETED, false)

    fun setOnboardingCompleted(context: Context, completed: Boolean) {
        prefs(context).edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    }
}
