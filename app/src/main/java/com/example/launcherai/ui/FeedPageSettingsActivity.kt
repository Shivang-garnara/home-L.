package com.example.launcherai.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.PopupMenu
import android.widget.SeekBar
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.launcherai.databinding.ActivityFeedPageSettingsBinding

/**
 * Nova Launcher-parity Feed page settings (Settings -> Feed page):
 * - Show before first page
 * - Colors (links to SurfaceStyleActivity for SurfaceId.LAUNCHER_AI)
 * - Layout: Frequently used apps, Frequently used shortcuts, Suggested shortcuts rows (1..4),
 *   Show Keyboard, Search bar (links to SearchBarSettingsActivity MODE_NOVA_NOW)
 * - Additional feed: None / Google, Transition animation (Page / Overlay),
 *   Theme (Follow Launcher mode / Light / Dark)
 * - Advanced: Edge swipe
 */
class FeedPageSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeedPageSettingsBinding
    private var isAdvancedExpanded = false

    private val prefs by lazy {
        getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeedPageSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        // Show before first page
        val showBefore = prefs.getBoolean(KEY_FEED_SHOW_BEFORE_FIRST, true)
        binding.switchShowBeforeFirstPage.isChecked = showBefore
        binding.rowShowBeforeFirstPage.setOnClickListener {
            binding.switchShowBeforeFirstPage.toggle()
        }
        binding.switchShowBeforeFirstPage.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_SHOW_BEFORE_FIRST, isChecked).apply()
        }

        // Colors -> SurfaceStyleActivity (LAUNCHER_AI)
        binding.rowFeedColors.setOnClickListener {
            startActivity(
                SurfaceStyleActivity.createIntent(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI)
            )
        }

        // Frequently used apps
        binding.switchFrequentApps.isChecked = prefs.getBoolean(KEY_FEED_FREQUENT_APPS, true)
        binding.rowFrequentApps.setOnClickListener { binding.switchFrequentApps.toggle() }
        binding.switchFrequentApps.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_FREQUENT_APPS, isChecked).apply()
        }

        // Frequently used shortcuts
        binding.switchFrequentShortcuts.isChecked = prefs.getBoolean(KEY_FEED_FREQUENT_SHORTCUTS, true)
        binding.rowFrequentShortcuts.setOnClickListener { binding.switchFrequentShortcuts.toggle() }
        binding.switchFrequentShortcuts.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_FREQUENT_SHORTCUTS, isChecked).apply()
        }

        // Suggested shortcuts rows (1..4)
        val rows = prefs.getInt(KEY_FEED_SHORTCUT_ROWS, 1).coerceIn(1, 4)
        binding.seekSuggestedRows.progress = rows - 1
        binding.tvSuggestedRowsValue.text = "$rows rows"
        binding.btnRowsMinus.setOnClickListener {
            val cur = prefs.getInt(KEY_FEED_SHORTCUT_ROWS, 1).coerceIn(1, 4)
            updateSuggestedRows((cur - 1).coerceIn(1, 4))
        }
        binding.btnRowsPlus.setOnClickListener {
            val cur = prefs.getInt(KEY_FEED_SHORTCUT_ROWS, 1).coerceIn(1, 4)
            updateSuggestedRows((cur + 1).coerceIn(1, 4))
        }
        binding.seekSuggestedRows.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) updateSuggestedRows((progress + 1).coerceIn(1, 4))
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Show Keyboard
        binding.switchShowKeyboard.isChecked = prefs.getBoolean(KEY_FEED_SHOW_KEYBOARD, false)
        binding.rowShowKeyboard.setOnClickListener { binding.switchShowKeyboard.toggle() }
        binding.switchShowKeyboard.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_SHOW_KEYBOARD, isChecked).apply()
        }

        // Search bar
        binding.rowFeedSearchBar.setOnClickListener {
            startActivity(
                Intent(this, SearchBarSettingsActivity::class.java).apply {
                    putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_NOVA_NOW)
                }
            )
        }

        // Additional feed
        binding.btnAdditionalFeed.setOnClickListener { anchor ->
            val options = arrayOf("None", "Google")
            val popup = PopupMenu(this, anchor)
            options.forEachIndexed { idx, label -> popup.menu.add(0, idx, idx, label) }
            popup.setOnMenuItemClickListener { item ->
                val chosen = options[item.itemId]
                prefs.edit().putString(KEY_FEED_ADDITIONAL_PROVIDER, chosen).apply()
                binding.tvAdditionalFeedValue.text = chosen
                true
            }
            popup.show()
        }

        // Transition animation
        binding.rowTransitionAnimation.setOnClickListener {
            val options = arrayOf("Page", "Overlay")
            val cur = prefs.getString(KEY_FEED_TRANSITION, "Page") ?: "Page"
            val curIdx = options.indexOf(cur).coerceAtLeast(0)
            AlertDialog.Builder(this)
                .setTitle("Transition animation")
                .setSingleChoiceItems(options, curIdx) { dialog, which ->
                    prefs.edit().putString(KEY_FEED_TRANSITION, options[which]).apply()
                    binding.tvTransitionAnimationValue.text = options[which]
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Theme
        binding.btnFeedTheme.setOnClickListener { anchor ->
            val options = arrayOf("Follow Launcher mode", "Light", "Dark")
            val popup = PopupMenu(this, anchor)
            options.forEachIndexed { idx, label -> popup.menu.add(0, idx, idx, label) }
            popup.setOnMenuItemClickListener { item ->
                val chosen = options[item.itemId]
                prefs.edit().putString(KEY_FEED_THEME, chosen).apply()
                binding.tvFeedThemeValue.text = chosen
                true
            }
            popup.show()
        }

        // Advanced collapsible
        binding.rowFeedAdvancedHeader.setOnClickListener {
            isAdvancedExpanded = !isAdvancedExpanded
            binding.layoutFeedAdvancedBody.visibility = if (isAdvancedExpanded) View.VISIBLE else View.GONE
            binding.ivFeedAdvancedChevron.rotation = if (isAdvancedExpanded) 180f else 0f
        }

        binding.switchEdgeSwipe.isChecked = prefs.getBoolean(KEY_FEED_EDGE_SWIPE, true)
        binding.rowEdgeSwipe.setOnClickListener { binding.switchEdgeSwipe.toggle() }
        binding.switchEdgeSwipe.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_EDGE_SWIPE, isChecked).apply()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSummaries()
    }

    private fun updateSuggestedRows(rows: Int) {
        prefs.edit().putInt(KEY_FEED_SHORTCUT_ROWS, rows).apply()
        binding.seekSuggestedRows.progress = rows - 1
        binding.tvSuggestedRowsValue.text = "$rows rows"
    }

    private fun refreshSummaries() {
        val style = SurfaceStyleConfig.loadSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI)
        binding.viewFeedColorsBadge.background = SurfacePreviewBadgeDrawable(
            surfaceColor = style.surfaceColor,
            textColor = style.effectiveTextColor(),
            accentColor = style.effectiveAccentColor(),
            showText = true
        )
        binding.tvAdditionalFeedValue.text = prefs.getString(KEY_FEED_ADDITIONAL_PROVIDER, "Google") ?: "Google"
        binding.tvTransitionAnimationValue.text = prefs.getString(KEY_FEED_TRANSITION, "Page") ?: "Page"
        binding.tvFeedThemeValue.text = prefs.getString(KEY_FEED_THEME, "Follow Launcher mode") ?: "Follow Launcher mode"
    }

    companion object {
        const val KEY_FEED_SHOW_BEFORE_FIRST = "key_feed_show_before_first_page"
        const val KEY_FEED_FREQUENT_APPS = "key_feed_frequent_apps"
        const val KEY_FEED_FREQUENT_SHORTCUTS = "key_feed_frequent_shortcuts"
        const val KEY_FEED_SHORTCUT_ROWS = "key_feed_shortcut_rows"
        const val KEY_FEED_SHOW_KEYBOARD = "key_feed_show_keyboard"
        const val KEY_FEED_ADDITIONAL_PROVIDER = "key_feed_additional_provider"
        const val KEY_FEED_TRANSITION = "key_feed_transition_animation"
        const val KEY_FEED_THEME = "key_feed_theme"
        const val KEY_FEED_EDGE_SWIPE = "key_feed_edge_swipe"
    }
}
