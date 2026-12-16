package com.example.launcherai.gestures

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import androidx.annotation.StringRes
import com.example.launcherai.R
import com.example.launcherai.data.appdata.NamedAction


enum class NovaAction(val title: String, @StringRes val titleResId: Int) {
    NONE("None", R.string.hs_placement_none),
    APP_DRAWER("App drawer", R.string.setup_app_drawer),
    DEFAULT_SCREEN("Default page", R.string.nova_action_default_screen),
    GOTO_SCREEN("Jump to page", R.string.nova_action_goto_screen),
    EXPAND_STATUS_BAR("Expand notifications", R.string.nova_action_expand_status_bar),
    EXPAND_STATUS_SETTINGS_BAR("Expand quick settings", R.string.nova_action_expand_status_settings),
    TOGGLE_STATUS_BAR("Toggle notification bar", R.string.nova_action_toggle_status_bar),
    TOGGLE_DOCK("Toggle dock", R.string.nova_action_toggle_dock),
    SHOW_PREVIEWS("Desktop previews", R.string.nova_action_show_previews),
    RECENT_APPS("Recent apps", R.string.nova_action_recent_apps),
    APP_SEARCH("LauncherAI Search", R.string.nova_action_app_search),
    TEXT_SEARCH("Search", R.string.nova_action_text_search),
    VOICE_SEARCH("Voice search", R.string.nova_action_voice_search),
    ASSIST("Assistant", R.string.nova_action_assist),
    GOOGLE_LENS("Google Lens", R.string.nova_action_google_lens),
    GOOGLE_NOW("Google Discover", R.string.nova_action_google_now),
    NOVA_SETTINGS("LauncherAI Settings", R.string.nova_action_settings),
    SCREEN_OFF("Screen lock", R.string.nova_action_screen_off),
    FIRST_ITEM_IN_FOLDER("First item in folder", R.string.nova_action_first_item_in_folder),
    OPEN_FOLDER("Open folder", R.string.nova_action_open_folder);

    fun getTitle(context: Context): String = context.getString(titleResId)

    companion object {
        val PICKER_ACTIONS: List<NovaAction> = listOf(
            NONE,
            APP_DRAWER,
            DEFAULT_SCREEN,
            GOTO_SCREEN,
            EXPAND_STATUS_BAR,
            EXPAND_STATUS_SETTINGS_BAR,
            TOGGLE_STATUS_BAR,
            TOGGLE_DOCK,
            SHOW_PREVIEWS,
            RECENT_APPS,
            APP_SEARCH,
            TEXT_SEARCH,
            VOICE_SEARCH,
            ASSIST,
            GOOGLE_LENS,
            GOOGLE_NOW,
            NOVA_SETTINGS,
            SCREEN_OFF
        )

        val FOLDER_PICKER_ACTIONS: List<NovaAction> = listOf(
            NONE,
            OPEN_FOLDER,
            FIRST_ITEM_IN_FOLDER,
            APP_DRAWER,
            APP_SEARCH,
            EXPAND_STATUS_BAR,
            SCREEN_OFF,
            NOVA_SETTINGS
        )

        fun fromName(name: String?): NovaAction? {
            if (name.isNullOrBlank()) return null
            return entries.firstOrNull { it.name == name }
        }
    }
}

/**
 * All configurable gesture and hardware input slots in Nova Gestures & inputs.
 */
enum class GestureSlot(
    val prefKey: String,
    val title: String,
    @StringRes val titleResId: Int,
    val isButtonInput: Boolean = false
) {
    HOME_BUTTON("key_gesture_home_button_action", "Home button", R.string.gesture_home_button, isButtonInput = true),
    LONG_PRESS_MENU("key_gesture_long_menu_action", "Long-press Menu", R.string.gesture_long_press_menu, isButtonInput = true),
    SWIPE_UP("key_gesture_v2_swipe_up", "Swipe up", R.string.gesture_swipe_up),
    SWIPE_DOWN("key_gesture_v2_swipe_down", "Swipe down", R.string.gesture_swipe_down),
    SWIPE_LEFT("key_gesture_v2_swipe_left", "Swipe left", R.string.gesture_swipe_left),
    SWIPE_RIGHT("key_gesture_v2_swipe_right", "Swipe right", R.string.gesture_swipe_right),
    DOUBLE_TAP("key_gesture_v2_double_tap", "Double tap", R.string.gesture_double_tap),
    DOUBLE_TAP_SWIPE_UP("key_gesture_v2_double_tap_swipe_up", "Double tap + swipe up", R.string.gesture_double_tap_swipe_up),
    DOUBLE_TAP_SWIPE_DOWN("key_gesture_v2_double_tap_swipe_down", "Double tap + swipe down", R.string.gesture_double_tap_swipe_down),
    PINCH_IN("key_gesture_v2_pinch_in", "Pinch in", R.string.gesture_pinch_in),
    PINCH_OUT("key_gesture_v2_pinch_out", "Pinch out", R.string.gesture_pinch_out),
    TWO_FINGER_SWIPE_UP("key_gesture_v2_two_finger_swipe_up", "Two finger swipe up", R.string.gesture_two_finger_swipe_up),
    TWO_FINGER_SWIPE_DOWN("key_gesture_v2_two_finger_swipe_down", "Two finger swipe down", R.string.gesture_two_finger_swipe_down),
    ROTATE_CW("key_gesture_v2_rotate_cw", "Two finger rotation (clockwise)", R.string.gesture_rotate_cw),
    ROTATE_CCW("key_gesture_v2_rotate_ccw", "Two finger rotation (counterclockwise)", R.string.gesture_rotate_ccw);

    fun getTitle(context: Context): String = context.getString(titleResId)
}

enum class ScreenLockMethod(
    val title: String,
    val summary: String,
    @StringRes val titleResId: Int,
    @StringRes val summaryResId: Int
) {
    AUTO("Automatic", "Uses Accessibility on Android 9+ or Device Admin if enabled", R.string.screen_lock_auto_title, R.string.screen_lock_auto_summary),
    ACCESSIBILITY(
        "Accessibility",
        "Uses Accessibility service to lock without breaking fingerprint/biometric unlock (Android 9+)",
        R.string.screen_lock_accessibility_title,
        R.string.screen_lock_accessibility_summary
    ),
    DEVICE_ADMIN(
        "Device Admin",
        "Uses Device Admin force-lock API (may require PIN after lock on some devices)",
        R.string.screen_lock_device_admin_title,
        R.string.screen_lock_device_admin_summary
    ),
    TIMEOUT(
        "Timeout",
        "Turns screen timeout to minimum and dims screen until display sleeps",
        R.string.screen_lock_timeout_title,
        R.string.screen_lock_timeout_summary
    );

    fun getTitle(context: Context): String = context.getString(titleResId)
    fun getSummary(context: Context): String = context.getString(summaryResId)

    companion object {
        fun fromName(name: String?): ScreenLockMethod {
            return entries.firstOrNull { it.name == name } ?: AUTO
        }
    }
}



object GesturePreferences {
    const val PREFS_NAME = "workspace_prefs"
    const val KEY_HOME_BUTTON_ONLY_ON_DEFAULT = "key_gesture_home_button_only_on_default"
    const val KEY_SWIPE_DOWN_HAPTIC = "key_gesture_swipe_down_haptic"
    const val KEY_SWIPE_DOWN_LEGACY = "key_gesture_swipe_down_legacy"
    const val KEY_SCREEN_LOCK_METHOD = "key_screen_lock_method"
    const val KEY_SHOW_LONG_PRESS_MENU_FORCE = "key_gesture_show_long_menu_force"

    fun defaultActionFor(slot: GestureSlot): NamedAction {
        return when (slot) {
            GestureSlot.SWIPE_UP -> NamedAction.nova(NovaAction.APP_DRAWER)
            GestureSlot.SWIPE_DOWN -> NamedAction.nova(NovaAction.EXPAND_STATUS_BAR)
            else -> NamedAction.NONE
        }
    }

    fun getAction(prefs: SharedPreferences, slot: GestureSlot): NamedAction {
        val raw = prefs.getString(slot.prefKey, null)
        if (!raw.isNullOrBlank()) {
            return NamedAction.deserialize(raw)
        }
        // Migrate legacy v1 gesture keys seamlessly
        return when (slot) {
            GestureSlot.SWIPE_UP -> {
                val legacy = prefs.getString("key_gesture_swipe_up", null)
                if (!legacy.isNullOrBlank()) {
                    NamedAction.fromLegacyGestureAction(GestureAction.fromName(legacy, GestureAction.APP_DRAWER))
                } else {
                    defaultActionFor(slot)
                }
            }
            GestureSlot.SWIPE_DOWN -> {
                val legacy = prefs.getString("key_gesture_swipe_down", null)
                if (!legacy.isNullOrBlank()) {
                    NamedAction.fromLegacyGestureAction(GestureAction.fromName(legacy, GestureAction.EXPAND_NOTIFICATIONS))
                } else {
                    defaultActionFor(slot)
                }
            }
            GestureSlot.DOUBLE_TAP -> {
                val legacy = prefs.getString("key_gesture_double_tap", null)
                if (!legacy.isNullOrBlank()) {
                    NamedAction.fromLegacyGestureAction(GestureAction.fromName(legacy, GestureAction.NONE))
                } else {
                    NamedAction.NONE
                }
            }
            GestureSlot.PINCH_IN -> {
                val legacy = prefs.getString("key_gesture_pinch_in", null)
                if (!legacy.isNullOrBlank()) {
                    NamedAction.fromLegacyGestureAction(GestureAction.fromName(legacy, GestureAction.NONE))
                } else {
                    NamedAction.NONE
                }
            }
            GestureSlot.TWO_FINGER_SWIPE_UP -> {
                val legacy = prefs.getString("key_gesture_two_finger_swipe_up", null)
                if (!legacy.isNullOrBlank()) {
                    NamedAction.fromLegacyGestureAction(GestureAction.fromName(legacy, GestureAction.NONE))
                } else {
                    NamedAction.NONE
                }
            }
            GestureSlot.TWO_FINGER_SWIPE_DOWN -> {
                val legacy = prefs.getString("key_gesture_two_finger_swipe_down", null)
                if (!legacy.isNullOrBlank()) {
                    NamedAction.fromLegacyGestureAction(GestureAction.fromName(legacy, GestureAction.NONE))
                } else {
                    NamedAction.NONE
                }
            }
            else -> defaultActionFor(slot)
        }
    }

    fun setAction(prefs: SharedPreferences, slot: GestureSlot, action: NamedAction) {
        val editor = prefs.edit().putString(slot.prefKey, action.serialize())
        // Keep legacy keys in sync when applicable
        val legacyMirror = when {
            action.isNone -> GestureAction.NONE.name
            action.kind == NamedAction.Kind.NOVA_ACTION -> when (action.novaAction) {
                NovaAction.APP_DRAWER -> GestureAction.APP_DRAWER.name
                NovaAction.NOVA_SETTINGS -> GestureAction.SETTINGS.name
                NovaAction.EXPAND_STATUS_BAR -> GestureAction.EXPAND_NOTIFICATIONS.name
                NovaAction.EXPAND_STATUS_SETTINGS_BAR -> GestureAction.EXPAND_QUICK_SETTINGS.name
                NovaAction.APP_SEARCH -> GestureAction.SEARCH.name
                NovaAction.SCREEN_OFF -> GestureAction.LOCK_SCREEN.name
                else -> null
            }
            else -> null
        }
        val legacyKey = when (slot) {
            GestureSlot.SWIPE_UP -> "key_gesture_swipe_up"
            GestureSlot.SWIPE_DOWN -> "key_gesture_swipe_down"
            GestureSlot.DOUBLE_TAP -> "key_gesture_double_tap"
            GestureSlot.PINCH_IN -> "key_gesture_pinch_in"
            GestureSlot.TWO_FINGER_SWIPE_UP -> "key_gesture_two_finger_swipe_up"
            GestureSlot.TWO_FINGER_SWIPE_DOWN -> "key_gesture_two_finger_swipe_down"
            else -> null
        }
        if (legacyKey != null && legacyMirror != null) {
            editor.putString(legacyKey, legacyMirror)
        }
        editor.apply()
    }

    fun isHomeButtonOnlyOnDefault(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_HOME_BUTTON_ONLY_ON_DEFAULT, true)

    fun setHomeButtonOnlyOnDefault(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HOME_BUTTON_ONLY_ON_DEFAULT, enabled).apply()
    }

    fun isSwipeDownHaptic(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_SWIPE_DOWN_HAPTIC, true)

    fun setSwipeDownHaptic(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SWIPE_DOWN_HAPTIC, enabled).apply()
    }

    fun isSwipeDownLegacy(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_SWIPE_DOWN_LEGACY, false)

    fun setSwipeDownLegacy(prefs: SharedPreferences, enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SWIPE_DOWN_LEGACY, enabled).apply()
    }

    fun getScreenLockMethod(prefs: SharedPreferences): ScreenLockMethod =
        ScreenLockMethod.fromName(prefs.getString(KEY_SCREEN_LOCK_METHOD, ScreenLockMethod.AUTO.name))

    fun setScreenLockMethod(prefs: SharedPreferences, method: ScreenLockMethod) {
        prefs.edit().putString(KEY_SCREEN_LOCK_METHOD, method.name).apply()
    }

    fun isInfiniteScrollEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean("key_infinite_scroll", false)

    fun hasSystemLongPressMenuSetting(): Boolean {
        return try {
            Settings.System::class.java.getField("KEY_MENU_LONG_PRESS_ACTION")
            true
        } catch (_: NoSuchFieldException) {
            false
        }
    }

    fun shouldShowLongPressMenu(
        hasPermanentMenuKey: Boolean,
        hasSystemLongPressProp: Boolean,
        forceShow: Boolean
    ): Boolean {
        if (forceShow) return true
        return hasPermanentMenuKey && !hasSystemLongPressProp
    }

    fun findConfiguredSlot(prefs: SharedPreferences, target: NovaAction): GestureSlot? {
        return GestureSlot.entries.firstOrNull { slot ->
            val act = getAction(prefs, slot)
            act.kind == NamedAction.Kind.NOVA_ACTION && act.novaAction == target
        }
    }
}
