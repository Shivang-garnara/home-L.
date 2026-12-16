package com.example.launcherai.gestures

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.launcherai.R

/**
 * Nova-style 3-strategy Screen Lock engine (Accessibility, Device Admin, Timeout)
 * with Accessibility battery-optimization recovery dialog and Screen Lock Method chooser.
 */
object ScreenLockHelper {

    fun getDeviceAdminComponent(context: Context): ComponentName =
        ComponentName(context, LauncherDeviceAdminReceiver::class.java)

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return dpm.isAdminActive(getDeviceAdminComponent(context))
    }

    fun isAccessibilityServiceRunning(): Boolean = NovaAccessibilityService.instance != null

    fun isAccessibilityServiceEnabledInSettings(context: Context): Boolean {
        return try {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: ""
            val expected = "${context.packageName}/${NovaAccessibilityService::class.java.name}"
            val shortName = "${context.packageName}/.gestures.NovaAccessibilityService"
            enabled.contains(expected) || enabled.contains(shortName)
        } catch (_: Exception) {
            false
        }
    }

    fun lockScreen(context: Context) {
        val prefs = context.getSharedPreferences(GesturePreferences.PREFS_NAME, Context.MODE_PRIVATE)
        val method = GesturePreferences.getScreenLockMethod(prefs)

        when (method) {
            ScreenLockMethod.ACCESSIBILITY -> tryAccessibilityLock(context)
            ScreenLockMethod.DEVICE_ADMIN -> tryDeviceAdminLock(context)
            ScreenLockMethod.TIMEOUT -> launchTimeoutLock(context)
            ScreenLockMethod.AUTO -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isAccessibilityServiceRunning()) {
                    if (NovaAccessibilityService.lockScreen()) return
                }
                if (isDeviceAdminActive(context)) {
                    tryDeviceAdminLock(context)
                    return
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    isAccessibilityServiceEnabledInSettings(context) &&
                    !isAccessibilityServiceRunning()
                ) {
                    showAccessibilityBatteryOptDialog(context)
                    return
                }
                showScreenLockMethodDialog(context)
            }
        }
    }

    private fun tryAccessibilityLock(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            Toast.makeText(context, context.getString(R.string.accessibility_requires_android_9_toast), Toast.LENGTH_SHORT).show()
            showScreenLockMethodDialog(context)
            return
        }
        if (NovaAccessibilityService.lockScreen()) return

        if (isAccessibilityServiceEnabledInSettings(context)) {
            showAccessibilityBatteryOptDialog(context)
        } else {
            showEnableAccessibilityDialog(context)
        }
    }

    private fun tryDeviceAdminLock(context: Context) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val comp = getDeviceAdminComponent(context)
        if (dpm != null && dpm.isAdminActive(comp)) {
            try {
                dpm.lockNow()
                return
            } catch (_: SecurityException) {
            }
        }
        showEnableDeviceAdminDialog(context)
    }

    private fun launchTimeoutLock(context: Context) {
        val intent = Intent(context, ScreenTimeoutActivity::class.java)
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun showScreenLockMethodDialog(
        context: Context,
        onMethodSelected: ((ScreenLockMethod) -> Unit)? = null
    ) {
        val prefs = context.getSharedPreferences(GesturePreferences.PREFS_NAME, Context.MODE_PRIVATE)
        val available = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                add(ScreenLockMethod.ACCESSIBILITY)
            }
            add(ScreenLockMethod.DEVICE_ADMIN)
            add(ScreenLockMethod.TIMEOUT)
        }
        val current = GesturePreferences.getScreenLockMethod(prefs)
        val activity = context as? android.app.Activity
        val resolved = com.example.launcherai.ui.SettingsCardStyleHelper.resolve(context)
        val density = context.resources.displayMetrics.density
        val pad = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._16sdp)
        val gap = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._13sdp)

        val container = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = if (resolved.isDefaultDark) {
                androidx.core.content.ContextCompat.getDrawable(context, com.example.launcherai.R.drawable.bg_popup)?.mutate()
            } else {
                android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = context.resources.getDimension(com.intuit.sdp.R.dimen._14sdp)
                    setColor(resolved.cardFill or 0xFF000000.toInt())
                    setStroke(context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp), resolved.cardStroke)
                }
            }
        }

        val poppinsSemiBold = androidx.core.content.res.ResourcesCompat.getFont(context, com.example.launcherai.R.font.poppins_semi_bold)
        val poppinsMedium = androidx.core.content.res.ResourcesCompat.getFont(context, com.example.launcherai.R.font.poppins_medium)

        val tvTitle = android.widget.TextView(context).apply {
            text = "Screen lock method"
            textSize = 18f
            typeface = poppinsSemiBold
            gravity = android.view.Gravity.CENTER
            setTextColor(resolved.textPrimary)
            setPadding(0, 0, 0, gap)
        }
        container.addView(tvTitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity?.window?.decorView?.setRenderEffect(
                android.graphics.RenderEffect.createBlurEffect(10f, 10f, android.graphics.Shader.TileMode.CLAMP)
            )
        }

        val dialog = android.app.Dialog(context).apply {
            window?.apply {
                requestFeature(android.view.Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
            }
            setContentView(container)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    activity?.window?.decorView?.setRenderEffect(null)
                }
            }
        }

        val radioSize = (22 * density).toInt()
        val textGap = (14 * density).toInt()
        available.forEach { method ->
            val isSelected = method == current
            val desc = when (method) {
                ScreenLockMethod.ACCESSIBILITY -> "Device Admin permission may also be required to enable screen locking."
                ScreenLockMethod.DEVICE_ADMIN -> "Enable screen locking through Device Admin. Unlock requirements may vary by device."
                ScreenLockMethod.TIMEOUT -> "Set the shortest screen timeout and dim the display before sleep."
                ScreenLockMethod.AUTO -> method.summary
            }
            val row = android.widget.LinearLayout(context).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = gap }
                isClickable = true
                isFocusable = true
            }
            val ivRadio = android.widget.ImageView(context).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(radioSize, radioSize)
                setImageResource(
                    if (isSelected) com.example.launcherai.R.drawable.ic_radio_selected_cyan
                    else com.example.launcherai.R.drawable.ic_radio_unselected
                )
                if (isSelected) setColorFilter(resolved.accent) else setColorFilter(resolved.textSecondary)
            }
            val tvDesc = android.widget.TextView(context).apply {
                text = desc
                textSize = 15f
                typeface = poppinsMedium
                setTextColor(resolved.textPrimary)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    0,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { marginStart = textGap }
            }
            row.addView(ivRadio)
            row.addView(tvDesc)
            row.setOnClickListener {
                GesturePreferences.setScreenLockMethod(prefs, method)
                dialog.dismiss()
                onMethodSelected?.invoke(method)
                when (method) {
                    ScreenLockMethod.ACCESSIBILITY -> {
                        if (!isAccessibilityServiceRunning()) showEnableAccessibilityDialog(context)
                    }
                    ScreenLockMethod.DEVICE_ADMIN -> {
                        if (!isDeviceAdminActive(context)) showEnableDeviceAdminDialog(context)
                    }
                    ScreenLockMethod.TIMEOUT -> {
                        if (!Settings.System.canWrite(context)) {
                            launchTimeoutLock(context)
                        }
                    }
                    ScreenLockMethod.AUTO -> {}
                }
            }
            container.addView(row)
        }

        val btnCancel = android.widget.TextView(context).apply {
            text = context.getString(android.R.string.cancel)
            textSize = 17f
            typeface = poppinsMedium
            gravity = android.view.Gravity.CENTER
            setTextColor(androidx.core.content.ContextCompat.getColor(context, com.example.launcherai.R.color.white))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = context.resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
                setColor(resolved.accent)
            }
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._42sdp)
            )
            setOnClickListener { dialog.dismiss() }
        }
        container.addView(btnCancel)

        dialog.show()
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.88).toInt(),
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    fun showEnableAccessibilityDialog(context: Context) {
        showThemedActionDialog(
            context = context,
            title = "Enable Accessibility Service",
            message = "Screen lock uses Android's Accessibility performGlobalAction API so biometric unlock continues working. " +
                "LauncherAI does not monitor or read any app content.",
            positiveLabel = "Open Settings"
        ) {
            openAccessibilitySettings(context)
        }
    }

    private fun showAccessibilityBatteryOptDialog(context: Context) {
        showThemedActionDialog(
            context = context,
            title = "Accessibility",
            message = "LauncherAI's accessibility service is enabled but not running. This can be caused by system Battery optimization. " +
                "Set LauncherAI to 'Don't optimize' and toggle the Accessibility service off and back on.",
            positiveLabel = "Open Settings"
        ) {
            openAccessibilitySettings(context)
        }
    }

    private fun showEnableDeviceAdminDialog(context: Context) {
        showThemedActionDialog(
            context = context,
            title = "Screen lock",
            message = "Device Admin screen lock requires Device Admin privileges in order to lock the screen.",
            positiveLabel = "Enable"
        ) {
            try {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, getDeviceAdminComponent(context))
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Allows LauncherAI to lock your screen when triggering the Screen lock gesture."
                    )
                }
                if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(context, context.getString(R.string.unable_open_device_admin_toast), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showThemedActionDialog(
        context: Context,
        title: String,
        message: String,
        positiveLabel: String,
        onPositive: () -> Unit
    ) {
        val activity = context as? Activity
        val resolved = com.example.launcherai.ui.SettingsCardStyleHelper.resolve(context)
        val density = context.resources.displayMetrics.density
        val pad = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._16sdp)
        val gap = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._12sdp)

        val container = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = if (resolved.isDefaultDark) {
                androidx.core.content.ContextCompat.getDrawable(context, com.example.launcherai.R.drawable.bg_popup)?.mutate()
            } else {
                android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = context.resources.getDimension(com.intuit.sdp.R.dimen._14sdp)
                    setColor(resolved.cardFill or 0xFF000000.toInt())
                    setStroke(context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp), resolved.cardStroke)
                }
            }
        }

        val poppinsSemiBold = androidx.core.content.res.ResourcesCompat.getFont(context, com.example.launcherai.R.font.poppins_semi_bold)
        val poppinsMedium = androidx.core.content.res.ResourcesCompat.getFont(context, com.example.launcherai.R.font.poppins_medium)

        container.addView(android.widget.TextView(context).apply {
            text = title
            textSize = 18f
            typeface = poppinsSemiBold
            gravity = android.view.Gravity.CENTER
            setTextColor(resolved.textPrimary)
            setPadding(0, 0, 0, gap)
        })

        container.addView(android.widget.TextView(context).apply {
            text = message
            textSize = 14f
            typeface = poppinsMedium
            gravity = android.view.Gravity.CENTER
            setTextColor(resolved.textSecondary)
            setPadding(0, 0, 0, (16 * density).toInt())
        })

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity?.window?.decorView?.setRenderEffect(
                android.graphics.RenderEffect.createBlurEffect(10f, 10f, android.graphics.Shader.TileMode.CLAMP)
            )
        }

        val dialog = android.app.Dialog(context).apply {
            window?.apply {
                requestFeature(android.view.Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
            }
            setContentView(container)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    activity?.window?.decorView?.setRenderEffect(null)
                }
            }
        }

        val btnRadius = context.resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
        val btnStroke = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp)
        val btnHeight = context.resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._40sdp)

        val btnRow = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val btnCancel = android.widget.TextView(context).apply {
            text = context.getString(android.R.string.cancel)
            textSize = 15f
            typeface = poppinsMedium
            gravity = android.view.Gravity.CENTER
            setTextColor(resolved.textPrimary)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = btnRadius
                setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(resolved.accent, 32))
                setStroke(btnStroke, resolved.accent)
            }
            layoutParams = android.widget.LinearLayout.LayoutParams(0, btnHeight, 1f)
            setOnClickListener { dialog.dismiss() }
        }

        val btnPositive = android.widget.TextView(context).apply {
            text = positiveLabel
            textSize = 15f
            typeface = poppinsMedium
            gravity = android.view.Gravity.CENTER
            setTextColor(androidx.core.content.ContextCompat.getColor(context, com.example.launcherai.R.color.white))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = btnRadius
                setColor(resolved.accent)
            }
            layoutParams = android.widget.LinearLayout.LayoutParams(0, btnHeight, 1f).apply {
                marginStart = (14 * density).toInt()
            }
            setOnClickListener {
                dialog.dismiss()
                onPositive()
            }
        }

        btnRow.addView(btnCancel)
        btnRow.addView(btnPositive)
        container.addView(btnRow)

        dialog.show()
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.88).toInt(),
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    fun openAccessibilitySettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            Toast.makeText(context, context.getString(R.string.select_launcher_ai_toast), Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.unable_open_accessibility_settings_toast), Toast.LENGTH_SHORT).show()
        }
    }
}
