package com.fasaldoc.app.data.preferences

import android.content.Context

class PreferencesManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("fasaldoc_preferences", Context.MODE_PRIVATE)

    fun getFarmerName(): String = prefs.getString(KEY_FARMER_NAME, "Farmer") ?: "Farmer"

    fun setFarmerName(name: String) {
        prefs.edit().putString(KEY_FARMER_NAME, name.ifBlank { "Farmer" }).apply()
    }

    fun getLanguage(): String = prefs.getString(KEY_LANGUAGE, "English") ?: "English"

    fun setLanguage(lang: String) {
        prefs.edit().putString(KEY_LANGUAGE, lang).apply()
    }

    fun isNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS, true)

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
    }

    fun isFirstLaunch(): Boolean = prefs.getBoolean(KEY_FIRST_LAUNCH, true)

    fun setFirstLaunch(isFirstLaunch: Boolean) {
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, isFirstLaunch).apply()
    }

    companion object {
        private const val KEY_FARMER_NAME = "farmer_name"
        private const val KEY_LANGUAGE = "selected_language"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_FIRST_LAUNCH = "is_first_launch"
    }
}
