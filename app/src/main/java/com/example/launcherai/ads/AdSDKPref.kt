package com.example.launcherai.ads

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class AdSDKPref(
    context: Context, pref_name: String,
    mode: Int
) {

    private val m_csPref: SharedPreferences = context.getSharedPreferences(pref_name, mode)

    fun getString(key: String, defaultValue: String): String {
        return m_csPref.getString(key, defaultValue) ?: defaultValue
    }

    fun putString(key: String, value: String) {
        m_csPref.edit(commit = true) { putString(key, value) }
    }

    fun getBoolean(key: String?, defaultValue: Boolean): Boolean {
        return this.m_csPref.getBoolean(key, defaultValue)
    }

    fun putBoolean(key: String?, defaultValue: Boolean) {
        this.m_csPref.edit {
            putBoolean(key, defaultValue)
        }
    }

    fun getInt(key: String?, defaultValue: Int): Int {
        return this.m_csPref.getInt(key, defaultValue)
    }

    fun putInt(key: String?, defaultValue: Int) {
        this.m_csPref.edit {
            putInt(key, defaultValue)
        }
    }

    fun getLong(key: String?, defaultValue: Long): Long {
        return this.m_csPref.getLong(key, defaultValue)
    }

    fun putLong(key: String?, defaultValue: Long) {
        this.m_csPref.edit {
            putLong(key, defaultValue)
        }
    }

    companion object {
        private const val PREF_NAME = "djMusic_pref"
        private const val MODE_PRIVATE = 0

        val remoteConfig = listOf(
            NATIVE_SPLASH,
            INTER_SPLASH,

            NATIVE_LANGUAGE_1,
            NATIVE_LANGUAGE_2,

            NATIVE_ONBOARDING_1,
            NATIVE_ONBOARDING_FULL_1,
            NATIVE_ONBOARDING_FULL_2,
            NATIVE_ONBOARDING_4,

            IN_APP_INTER,
            IN_APP_NATIVE,
            IN_APP_BANNER,

            OPEN_APP_RESUME,
            INTER_CLICK_COUNT,

            REWARD_AD_ALL,
        )


        const val SESSION_COUNT = "session_count"
        const val API_KEY = "api_key"



        const val OPEN_APP_RESUME = "open_app_resume"

        const val INTER_SPLASH = "inter_splash"
        const val NATIVE_SPLASH = "native_splash"

        const val NATIVE_LANGUAGE_1 = "native_language_1"
        const val NATIVE_LANGUAGE_2 = "native_language_2"

        const val NATIVE_ONBOARDING_1 = "native_onboarding_1"
        const val NATIVE_ONBOARDING_FULL_1 = "native_onboarding_full_1"
        const val NATIVE_ONBOARDING_FULL_2 = "native_onboarding_full_2"
        const val NATIVE_ONBOARDING_4 = "native_onboarding_4"

        const val IN_APP_INTER = "in_app_inter"

        const val IN_APP_NATIVE = "in_app_native"
        const val IN_APP_BANNER = "in_app_banner"

        const val INTER_CLICK_COUNT = "inter_click_count"
        const val REWARD_AD_ALL = "reward_ad_all"

        fun getInstance(context: Context): AdSDKPref {
            return AdSDKPref(context, PREF_NAME, MODE_PRIVATE)
        }

    }

}
