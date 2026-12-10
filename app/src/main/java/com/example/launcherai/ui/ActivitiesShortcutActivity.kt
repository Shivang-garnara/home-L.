package com.example.launcherai.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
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
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Modern built-in ACTION_CREATE_SHORTCUT activity matching Nova Launcher's "Activities" shortcut creator.
 * Lets the user search & pick any launchable app activity and place it as a 1x1 shortcut on the home screen.
 */
class ActivitiesShortcutActivity : AppCompatActivity() {

    private data class ActivityItem(
        val resolveInfo: ResolveInfo,
        val label: String,
        val activityName: String,
        val packageName: String,
        val icon: Drawable?
    )

    private val allItems = mutableListOf<ActivityItem>()
    private val filteredItems = mutableListOf<ActivityItem>()
    private lateinit var adapter: ActivityAdapter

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

        tvTitle.text = "Activities"
        btnBack.setOnClickListener { finish() }

        etSearch.hint = "Search activities..."
        adapter = ActivityAdapter { item -> selectItem(item) }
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

        loadActivities(progress, tvEmpty)
    }

    private fun loadActivities(progress: ProgressBar, tvEmpty: TextView) {
        progress.visibility = View.VISIBLE
        tvEmpty.visibility = View.GONE

        lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) {
                val pm = packageManager
                val mainIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
                val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, 0)
                }

                resolved.map { ri ->
                    val label = try { ri.loadLabel(pm).toString() } catch (_: Exception) { ri.activityInfo.name }
                    val icon = try { ri.loadIcon(pm) } catch (_: Exception) { null }
                    ActivityItem(
                        resolveInfo = ri,
                        label = label,
                        activityName = ri.activityInfo.name,
                        packageName = ri.activityInfo.packageName,
                        icon = icon
                    )
                }.sortedBy { it.label.lowercase() }
            }

            progress.visibility = View.GONE
            allItems.clear()
            allItems.addAll(items)
            filterList("")
            tvEmpty.visibility = if (filteredItems.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun filterList(query: String) {
        filteredItems.clear()
        if (query.isEmpty()) {
            filteredItems.addAll(allItems)
        } else {
            filteredItems.addAll(allItems.filter {
                it.label.lowercase().contains(query) ||
                it.activityName.lowercase().contains(query) ||
                it.packageName.lowercase().contains(query)
            })
        }
        adapter.notifyDataSetChanged()
    }

    private fun selectItem(item: ActivityItem) {
        val info = item.resolveInfo.activityInfo
        val shortcutIntent = Intent(Intent.ACTION_MAIN).apply {
            setClassName(info.packageName, info.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        @Suppress("DEPRECATION")
        val result = Intent().apply {
            putExtra(Intent.EXTRA_SHORTCUT_INTENT, shortcutIntent)
            putExtra(Intent.EXTRA_SHORTCUT_NAME, item.label)
            putExtra(
                Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                Intent.ShortcutIconResource.fromContext(
                    this@ActivitiesShortcutActivity,
                    R.mipmap.ic_launcher
                )
            )
        }
        setResult(Activity.RESULT_OK, result)
        finish()
    }

    private inner class ActivityAdapter(
        private val onItemClick: (ActivityItem) -> Unit
    ) : RecyclerView.Adapter<ActivityAdapter.ViewHolder>() {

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
            holder.tvTitle.text = item.label
            holder.tvSubtitle.text = "${item.packageName} / ${item.activityName.substringAfterLast('.')}"

            if (item.icon != null) {
                holder.ivIcon.setImageDrawable(item.icon)
            } else {
                holder.ivIcon.setImageResource(R.mipmap.ic_launcher)
            }

            holder.itemView.setOnClickListener { onItemClick(item) }
        }

        override fun getItemCount(): Int = filteredItems.size
    }
}
