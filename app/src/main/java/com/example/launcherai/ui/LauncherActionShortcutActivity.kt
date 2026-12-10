package com.example.launcherai.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.MainActivity
import com.example.launcherai.R
import com.example.launcherai.gestures.NovaAction

/**
 * Modern built-in ACTION_CREATE_SHORTCUT activity matching Nova Launcher's "Nova action" shortcut creator.
 * Lets the user place any launcher action (App drawer, Settings, Search, Overview, etc.) as a 1x1 shortcut.
 */
class LauncherActionShortcutActivity : AppCompatActivity() {

    private data class ActionItem(
        val action: NovaAction,
        val title: String,
        val subtitle: String,
        val iconRes: Int
    )

    private val allItems = mutableListOf<ActionItem>()
    private val filteredItems = mutableListOf<ActionItem>()
    private lateinit var adapter: ActionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shortcut_picker)

        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = false,
            transparentBars = false,
            hideNavigationBar = false
        )

        val root = findViewById<View>(R.id.rootContainer)
        val header = findViewById<View>(R.id.headerContainer)
        val rv = findViewById<RecyclerView>(R.id.rvItems)
        val tvTitle = findViewById<TextView>(R.id.tvHeaderTitle)
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val btnClear = findViewById<ImageView>(R.id.btnClearSearch)
        val progress = findViewById<ProgressBar>(R.id.progressLoading)
        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = root,
            topInsetView = header,
            bottomInsetView = rv
        )

        tvTitle.text = "LauncherAI action"
        btnBack.setOnClickListener { finish() }

        etSearch.hint = "Search actions..."
        adapter = ActionAdapter { item -> selectItem(item) }
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim().orEmpty().lowercase()
                btnClear.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                filterList(q)
                tvEmpty.visibility = if (filteredItems.isEmpty()) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClear.setOnClickListener { etSearch.setText("") }

        loadActions(progress, tvEmpty)
    }

    private fun loadActions(progress: ProgressBar, tvEmpty: TextView) {
        progress.visibility = View.GONE
        tvEmpty.visibility = View.GONE

        val actions = NovaAction.entries.filter { it != NovaAction.NONE }
        allItems.clear()
        allItems.addAll(actions.map { action ->
            ActionItem(
                action = action,
                title = action.title,
                subtitle = "Launcher shortcut",
                iconRes = iconForNovaAction(action)
            )
        })
        filterList("")
    }

    private fun filterList(query: String) {
        filteredItems.clear()
        if (query.isEmpty()) {
            filteredItems.addAll(allItems)
        } else {
            filteredItems.addAll(allItems.filter {
                it.title.lowercase().contains(query) ||
                it.subtitle.lowercase().contains(query)
            })
        }
        adapter.notifyDataSetChanged()
    }

    private fun iconForNovaAction(action: NovaAction): Int {
        return when (action) {
            NovaAction.APP_DRAWER -> R.drawable.ic_apps_drawer
            NovaAction.NOVA_SETTINGS -> R.drawable.ic_settings
            NovaAction.EXPAND_STATUS_BAR, NovaAction.EXPAND_STATUS_SETTINGS_BAR, NovaAction.TOGGLE_STATUS_BAR -> R.drawable.ic_notifications
            NovaAction.APP_SEARCH, NovaAction.TEXT_SEARCH, NovaAction.VOICE_SEARCH -> R.drawable.ic_search
            NovaAction.SCREEN_OFF -> R.drawable.ic_screen_lock
            else -> R.mipmap.ic_launcher
        }
    }

    private fun selectItem(item: ActionItem) {
        val launchIntent = Intent(this@LauncherActionShortcutActivity, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            putExtra(EXTRA_NOVA_ACTION, item.action.name)
        }
        @Suppress("DEPRECATION")
        val result = Intent().apply {
            putExtra(Intent.EXTRA_SHORTCUT_INTENT, launchIntent)
            putExtra(Intent.EXTRA_SHORTCUT_NAME, item.title)
            putExtra(
                Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                Intent.ShortcutIconResource.fromContext(
                    this@LauncherActionShortcutActivity,
                    R.mipmap.ic_launcher
                )
            )
        }
        setResult(Activity.RESULT_OK, result)
        finish()
    }

    private inner class ActionAdapter(
        private val onItemClick: (ActionItem) -> Unit
    ) : RecyclerView.Adapter<ActionAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivIcon: ImageView = view.findViewById(R.id.ivIcon)
            val tvTitle: TextView = view.findViewById(R.id.tvTitle)
            val tvSubtitle: TextView = view.findViewById(R.id.tvSubtitle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_shortcut_picker_row, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = filteredItems[position]
            holder.tvTitle.text = item.title
            holder.tvSubtitle.text = item.subtitle
            holder.ivIcon.setImageResource(item.iconRes)
            holder.itemView.setOnClickListener { onItemClick(item) }
        }

        override fun getItemCount(): Int = filteredItems.size
    }

    companion object {
        const val EXTRA_NOVA_ACTION = "extra_nova_action"
    }
}
