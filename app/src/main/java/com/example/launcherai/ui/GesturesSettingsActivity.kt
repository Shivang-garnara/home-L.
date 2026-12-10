package com.example.launcherai.ui

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewConfiguration
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityGesturesSettingsBinding
import com.example.launcherai.gestures.GesturePreferences
import com.example.launcherai.gestures.GestureSlot
import com.example.launcherai.gestures.NamedAction
import com.example.launcherai.gestures.NovaAction
import com.example.launcherai.gestures.ScreenLockHelper

/**
 * Full Nova 8.9.9 Gestures & inputs settings screen:
 * - Button inputs (Home button + Only on main home page sub-toggle, conditional Long-press Menu)
 * - 11 desktop gestures (Swipe up/down/left/right, Double tap, Double tap + swipe up/down,
 *   Pinch in/out, Two finger swipe up/down, Two finger rotation CW/CCW)
 * - Conflict notice when Infinite Scroll disables Swipe left/right
 * - Contextual gear icons for Expand notifications (haptic + incremental mode) and Screen lock method
 */
class GesturesSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGesturesSettingsBinding
    private lateinit var prefs: SharedPreferences

    private val gestureSlots = listOf(
        GestureSlot.SWIPE_UP,
        GestureSlot.SWIPE_DOWN,
        GestureSlot.SWIPE_LEFT,
        GestureSlot.SWIPE_RIGHT,
        GestureSlot.DOUBLE_TAP,
        GestureSlot.DOUBLE_TAP_SWIPE_UP,
        GestureSlot.DOUBLE_TAP_SWIPE_DOWN,
        GestureSlot.PINCH_IN,
        GestureSlot.PINCH_OUT,
        GestureSlot.TWO_FINGER_SWIPE_UP,
        GestureSlot.TWO_FINGER_SWIPE_DOWN,
        GestureSlot.ROTATE_CW,
        GestureSlot.ROTATE_CCW
    )

    private val rowViews = mutableMapOf<GestureSlot, GestureRowHolder>()

    private val actionPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val slotKey = result.data!!.getStringExtra(ChooseActionActivity.EXTRA_SLOT_KEY) ?: return@registerForActivityResult
            val rawAction = result.data!!.getStringExtra(ChooseActionActivity.EXTRA_SELECTED_ACTION)
            val slot = GestureSlot.entries.firstOrNull { it.prefKey == slotKey } ?: return@registerForActivityResult
            val action = NamedAction.deserialize(rawAction)
            GesturePreferences.setAction(prefs, slot, action)
            refreshAll()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        val resolved = SettingsCardStyleHelper.resolve(this)
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = resolved.isLight,
            transparentBars = false,
            hideNavigationBar = true
        )
        binding = ActivityGesturesSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )

        prefs = getSharedPreferences(GesturePreferences.PREFS_NAME, Context.MODE_PRIVATE)
        binding.btnBack.setOnClickListener { finish() }

        buildGestureRows()
        applyTheme()
        setupStaticListeners()
        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        refreshAll()
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.accent)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)

        listOf(
            binding.tvSectionHomeActions,
            binding.tvSectionGestures,
            binding.tvSectionInputOptions,
            binding.tvHomeButtonTitle,
            binding.tvHomeOnlyDefaultTitle,
            binding.tvLongMenuTitle,
            binding.tvScreenLockMethodTitle,
            binding.tvForceShowLongMenuTitle
        ).forEach { it.setTextColor(resolved.textPrimary) }

        listOf(
            binding.tvHomeButtonSummary,
            binding.tvHomeOnlyDefaultDesc,
            binding.tvLongMenuSummary,
            binding.tvScreenLockMethodSummary,
            binding.tvForceShowLongMenuDesc
        ).forEach { it.setTextColor(resolved.textSecondary) }

        listOf(
            binding.rowHomeButton,
            binding.rowHomeOnlyDefault,
            binding.rowLongPressMenu,
            binding.rowScreenLockMethod,
            binding.rowForceShowLongMenu
        ).forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        }

        binding.swHomeOnlyDefault.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        binding.swForceShowLongMenu.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
        binding.btnHomeButtonGear.setColorFilter(resolved.accent)
        binding.btnLongMenuGear.setColorFilter(resolved.accent)
        binding.ivHomeButtonIcon.setColorFilter(resolved.accent)
        binding.ivScreenLockIcon.setColorFilter(resolved.accent)

        rowViews.values.forEach { holder ->
            holder.root.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
            holder.title.setTextColor(resolved.textPrimary)
            holder.summary.setTextColor(resolved.textSecondary)
            holder.icon.setColorFilter(resolved.accent)
            holder.gear.setColorFilter(resolved.accent)
        }
    }

    private fun buildGestureRows() {
        binding.containerGestureRows.removeAllViews()
        rowViews.clear()
        val inflater = LayoutInflater.from(this)

        for (slot in gestureSlots) {
            val rowView = inflater.inflate(R.layout.item_gesture_card, binding.containerGestureRows, false)
            val ivIcon = rowView.findViewById<ImageView>(R.id.ivRowIcon)
            val tvTitle = rowView.findViewById<TextView>(R.id.tvRowTitle)
            val tvSubtitle = rowView.findViewById<TextView>(R.id.tvRowSubtitle)
            val btnGear = rowView.findViewById<ImageButton>(R.id.btnRowGear)

            ivIcon.setImageResource(iconForSlot(slot))
            tvTitle.text = slot.title

            rowView.setOnClickListener { openActionPickerFor(slot) }

            rowViews[slot] = GestureRowHolder(rowView, tvTitle, tvSubtitle, ivIcon, btnGear)
            binding.containerGestureRows.addView(rowView)
        }
    }

    private fun setupStaticListeners() {
        binding.rowHomeButton.setOnClickListener { openActionPickerFor(GestureSlot.HOME_BUTTON) }
        binding.rowLongPressMenu.setOnClickListener { openActionPickerFor(GestureSlot.LONG_PRESS_MENU) }

        binding.swHomeOnlyDefault.setOnCheckedChangeListener { _, isChecked ->
            GesturePreferences.setHomeButtonOnlyOnDefault(prefs, isChecked)
        }
        binding.rowHomeOnlyDefault.setOnClickListener {
            if (binding.swHomeOnlyDefault.isEnabled) {
                binding.swHomeOnlyDefault.isChecked = !binding.swHomeOnlyDefault.isChecked
            }
        }

        binding.rowScreenLockMethod.setOnClickListener {
            ScreenLockHelper.showScreenLockMethodDialog(this) {
                refreshAll()
            }
        }

        binding.swForceShowLongMenu.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(GesturePreferences.KEY_SHOW_LONG_PRESS_MENU_FORCE, isChecked).apply()
            refreshAll()
        }
    }

    private fun openActionPickerFor(slot: GestureSlot) {
        val intent = ChooseActionActivity.createIntent(
            context = this,
            title = slot.title,
            slotKey = slot.prefKey,
            folderMode = false
        )
        actionPickerLauncher.launch(intent)
    }

    private fun refreshAll() {
        // 1. Button Inputs
        val homeAction = GesturePreferences.getAction(prefs, GestureSlot.HOME_BUTTON)
        binding.tvHomeButtonSummary.text = homeAction.displaySummary()
        configureGearButton(binding.btnHomeButtonGear, GestureSlot.HOME_BUTTON, homeAction)

        val homeHasAction = !homeAction.isNone
        binding.swHomeOnlyDefault.isEnabled = homeHasAction
        binding.rowHomeOnlyDefault.alpha = if (homeHasAction) 1.0f else 0.45f
        binding.swHomeOnlyDefault.setOnCheckedChangeListener(null)
        binding.swHomeOnlyDefault.isChecked = GesturePreferences.isHomeButtonOnlyOnDefault(prefs)
        binding.swHomeOnlyDefault.setOnCheckedChangeListener { _, isChecked ->
            GesturePreferences.setHomeButtonOnlyOnDefault(prefs, isChecked)
        }

        // Long-press Menu conditional visibility matching Nova SettingsGestures.A()
        val hasPermMenuKey = ViewConfiguration.get(this).hasPermanentMenuKey()
        val hasSysProp = GesturePreferences.hasSystemLongPressMenuSetting()
        val forceLongMenu = prefs.getBoolean(GesturePreferences.KEY_SHOW_LONG_PRESS_MENU_FORCE, false)
        binding.swForceShowLongMenu.setOnCheckedChangeListener(null)
        binding.swForceShowLongMenu.isChecked = forceLongMenu
        binding.swForceShowLongMenu.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(GesturePreferences.KEY_SHOW_LONG_PRESS_MENU_FORCE, isChecked).apply()
            refreshAll()
        }

        val showLongMenu = GesturePreferences.shouldShowLongPressMenu(
            hasPermanentMenuKey = hasPermMenuKey,
            hasSystemLongPressProp = hasSysProp,
            forceShow = forceLongMenu
        )
        binding.rowLongPressMenu.visibility = if (showLongMenu) View.VISIBLE else View.GONE
        val longMenuAction = GesturePreferences.getAction(prefs, GestureSlot.LONG_PRESS_MENU)
        binding.tvLongMenuSummary.text = longMenuAction.displaySummary()
        configureGearButton(binding.btnLongMenuGear, GestureSlot.LONG_PRESS_MENU, longMenuAction)

        // 2. Infinite scroll conflict with Swipe left/right (Nova w00.b)
        val infiniteScroll = GesturePreferences.isInfiniteScrollEnabled(prefs)
        binding.rowSwipeLeftRightConflict.visibility = if (infiniteScroll) View.VISIBLE else View.GONE

        for (slot in gestureSlots) {
            val holder = rowViews[slot] ?: continue
            if (infiniteScroll && (slot == GestureSlot.SWIPE_LEFT || slot == GestureSlot.SWIPE_RIGHT)) {
                holder.root.visibility = View.GONE
                continue
            }
            holder.root.visibility = View.VISIBLE
            val action = GesturePreferences.getAction(prefs, slot)
            holder.summary.text = action.displaySummary()
            configureGearButton(holder.gear, slot, action)
        }

        // 3. Screen lock method summary
        val method = GesturePreferences.getScreenLockMethod(prefs)
        val statusSuffix = when {
            ScreenLockHelper.isAccessibilityServiceRunning() -> " • Accessibility Active"
            ScreenLockHelper.isDeviceAdminActive(this) -> " • Device Admin Active"
            else -> ""
        }
        binding.tvScreenLockMethodSummary.text = "${method.title}$statusSuffix"
    }

    private fun configureGearButton(gear: ImageButton, slot: GestureSlot, action: NamedAction) {
        val isScreenLock = action.kind == NamedAction.Kind.NOVA_ACTION && action.novaAction == NovaAction.SCREEN_OFF
        val isSwipeDownExpand = slot == GestureSlot.SWIPE_DOWN &&
            action.kind == NamedAction.Kind.NOVA_ACTION &&
            action.novaAction == NovaAction.EXPAND_STATUS_BAR

        when {
            isScreenLock -> {
                gear.visibility = View.VISIBLE
                gear.setOnClickListener {
                    ScreenLockHelper.showScreenLockMethodDialog(this) { refreshAll() }
                }
            }
            isSwipeDownExpand -> {
                gear.visibility = View.VISIBLE
                gear.setOnClickListener { showExpandNotificationsOptionsDialog() }
            }
            else -> {
                gear.visibility = View.GONE
                gear.setOnClickListener(null)
            }
        }
    }

    private fun showExpandNotificationsOptionsDialog() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val dialog = android.app.Dialog(this)
        dialog.window?.requestFeature(android.view.Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))

        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            val pad = (20 * density).toInt()
            setPadding(pad, pad, pad, pad)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 16f * density
                setColor(resolved.cardFill)
                setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
            }
        }

        val tvTitle = TextView(this).apply {
            text = "Expand notifications"
            textSize = 18f
            setTextColor(resolved.textPrimary)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        root.addView(tvTitle)

        val items = listOf(
            "Haptic feedback" to GesturePreferences.isSwipeDownHaptic(prefs),
            "Legacy fling mode (wait for swipe release)" to GesturePreferences.isSwipeDownLegacy(prefs)
        )
        items.forEachIndexed { index, (label, initialChecked) ->
            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                val vPad = (10 * density).toInt()
                setPadding(0, vPad, 0, vPad)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { if (index == 0) topMargin = (10 * density).toInt() }
            }
            val cb = android.widget.CheckBox(this).apply {
                buttonDrawable = null
                background = SettingsCardStyleHelper.createCheckboxDrawable(this@GesturesSettingsActivity, resolved)
                isChecked = initialChecked
                val size = (22 * density).toInt()
                layoutParams = android.widget.LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (12 * density).toInt()
                }
                setOnCheckedChangeListener { _, isChecked ->
                    if (index == 0) GesturePreferences.setSwipeDownHaptic(prefs, isChecked)
                    else GesturePreferences.setSwipeDownLegacy(prefs, isChecked)
                }
            }
            val tv = TextView(this).apply {
                text = label
                textSize = 14f
                setTextColor(resolved.textPrimary)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            row.setOnClickListener { cb.isChecked = !cb.isChecked }
            row.addView(cb)
            row.addView(tv)
            root.addView(row)
        }

        val btnDone = TextView(this).apply {
            text = getString(android.R.string.ok)
            gravity = android.view.Gravity.CENTER
            textSize = 14f
            setTextColor(
                if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.65)
                    android.graphics.Color.BLACK else android.graphics.Color.WHITE
            )
            val vPad = (10 * density).toInt()
            setPadding(0, vPad, 0, vPad)
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 12f * density
                setColor(resolved.accent)
            }
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (14 * density).toInt() }
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(btnDone)

        dialog.setContentView(root)
        dialog.show()
        dialog.window?.let { w ->
            w.setLayout((resources.displayMetrics.widthPixels * 0.88).toInt(), android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.6f)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                try {
                    w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    w.attributes = w.attributes.apply { blurBehindRadius = (35 * density).toInt() }
                } catch (_: Throwable) {}
            }
        }
    }

    private fun iconForSlot(slot: GestureSlot): Int {
        return when (slot) {
            GestureSlot.HOME_BUTTON -> R.drawable.ic_settings_home
            GestureSlot.LONG_PRESS_MENU -> R.drawable.ic_settings
            GestureSlot.SWIPE_UP -> R.drawable.ic_swipe_up
            GestureSlot.SWIPE_DOWN -> R.drawable.ic_swipe_down
            GestureSlot.SWIPE_LEFT -> R.drawable.ic_swipe_left
            GestureSlot.SWIPE_RIGHT -> R.drawable.ic_swipe_right
            GestureSlot.DOUBLE_TAP -> R.drawable.ic_double_tap
            GestureSlot.DOUBLE_TAP_SWIPE_UP -> R.drawable.ic_double_tap_swipe
            GestureSlot.DOUBLE_TAP_SWIPE_DOWN -> R.drawable.ic_double_tap_swipe_down
            GestureSlot.PINCH_IN -> R.drawable.ic_pinch_in
            GestureSlot.PINCH_OUT -> R.drawable.ic_pinch_out
            GestureSlot.TWO_FINGER_SWIPE_UP -> R.drawable.ic_two_finger_swipe_up
            GestureSlot.TWO_FINGER_SWIPE_DOWN -> R.drawable.ic_two_finger_swipe_down
            GestureSlot.ROTATE_CW -> R.drawable.ic_two_finger_rotation_clockwise
            GestureSlot.ROTATE_CCW -> R.drawable.ic_two_finger_rotation_counterclokwise
        }
    }

    private data class GestureRowHolder(
        val root: View,
        val title: TextView,
        val summary: TextView,
        val icon: ImageView,
        val gear: ImageButton
    )
}
