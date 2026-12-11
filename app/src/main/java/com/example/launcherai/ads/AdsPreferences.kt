package com.vividnex.ai.photo.editor.ads

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class AdsPreferences private constructor(context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "parent_control_prefs"

        @Volatile
        private var INSTANCE: AdsPreferences? = null

        fun getInstance(context: Context): AdsPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AdsPreferences(context).also {
                    INSTANCE = it
                }
            }
        }

    }

    // =========================
    // STRING
    // =========================
    fun putString(key: String, value: String?) {
        sharedPreferences.edit { putString(key, value) }
    }

    fun getString(key: String, default: String? = null): String? {
        return sharedPreferences.getString(key, default)
    }

    // =========================
    // BOOLEAN
    // =========================
    fun putBoolean(key: String, value: Boolean) {
        sharedPreferences.edit { putBoolean(key, value) }
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean {
        return sharedPreferences.getBoolean(key, default)
    }

    // =========================
    // INT
    // =========================
    fun putInt(key: String, value: Int) {
        sharedPreferences.edit { putInt(key, value) }
    }

    fun getInt(key: String, default: Int = 0): Int {
        return sharedPreferences.getInt(key, default)
    }

    // =========================
    // LONG
    // =========================
    fun putLong(key: String, value: Long) {
        sharedPreferences.edit { putLong(key, value) }
    }

    fun getLong(key: String, default: Long = 0L): Long {
        return sharedPreferences.getLong(key, default)
    }

    // =========================
    // FLOAT
    // =========================
    fun putFloat(key: String, value: Float) {
        sharedPreferences.edit { putFloat(key, value) }
    }

    fun getFloat(key: String, default: Float = 0f): Float {
        return sharedPreferences.getFloat(key, default)
    }

    // =========================
    // REMOVE / CLEAR
    // =========================
    fun remove(key: String) {
        sharedPreferences.edit { remove(key) }
    }

    fun clearAll() {
        sharedPreferences.edit { clear() }
    }

    // =========================
    // CHECK
    // =========================
    fun contains(key: String): Boolean {
        return sharedPreferences.contains(key)
    }
}