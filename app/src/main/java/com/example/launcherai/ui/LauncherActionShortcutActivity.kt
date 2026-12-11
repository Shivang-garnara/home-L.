package com.example.launcherai.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.MainActivity
import com.example.launcherai.R
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.databinding.ActivityShortcutPickerBinding
import com.example.launcherai.gestures.NovaAction


class LauncherActionShortcutActivity : BaseActivity<ActivityShortcutPickerBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivityShortcutPickerBinding {
        return ActivityShortcutPickerBinding.inflate(inflater)
    }

    private data class ActionItem(
        val action: NovaAction,
        val title: String,
        val subtitle: String,
        val iconRes: Int
    )

    private val allItems = mutableListOf<ActionItem>()
    private val filteredItems = mutableListOf<ActionItem>()
    private lateinit var adapter: ActionAdapter

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.rootContainer,
            topInsetView = binding.headerContainer,
            bottomInsetView = binding.rvItems
        )

        binding.tvHeaderTitle.text = "Nova actions"
        binding.btnBack.setOnClickListener { finish() }

        binding.etSearch.hint = "Search actions..."
        adapter = ActionAdapter { item -> selectItem(item) }
        binding.rvItems.layoutManager = LinearLayoutManager(this)
        binding.rvItems.adapter = adapter

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim().orEmpty().lowercase()
                binding.btnClearSearch.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                filterList(q)
                binding.tvEmpty.visibility = if (filteredItems.isEmpty()) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnClearSearch.setOnClickListener { binding.etSearch.setText("") }

        loadActions()
    }

    private fun loadActions() {
        binding.progressLoading.visibility = View.GONE
        val actions = NovaAction.entries.filter { it != NovaAction.NONE }

        allItems.clear()
        allItems.addAll(actions.map { action ->
            ActionItem(
                action = action,
                title = action.title,
                subtitle = action.title,
                iconRes = R.drawable.ic_search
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

    private fun selectItem(item: ActionItem) {
        val launchIntent = Intent(this@LauncherActionShortcutActivity, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            putExtra(EXTRA_NOVA_ACTION, item.action.name)
        }

        val resultIntent = Intent().apply {
            putExtra(Intent.EXTRA_SHORTCUT_INTENT, launchIntent)
            putExtra(Intent.EXTRA_SHORTCUT_NAME, item.title)
            val icon = Intent.ShortcutIconResource.fromContext(
                this@LauncherActionShortcutActivity,
                item.iconRes
            )
            putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, icon)
        }

        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }

    private inner class ActionAdapter(
        private val onClick: (ActionItem) -> Unit
    ) : RecyclerView.Adapter<ActionAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivIcon: ImageView = view.findViewById(R.id.ivIcon)
            val tvTitle: TextView = view.findViewById(R.id.tvTitle)
            val tvSubtitle: TextView = view.findViewById(R.id.tvSubtitle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_shortcut_picker_row, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = filteredItems[position]
            holder.tvTitle.text = item.title
            holder.tvSubtitle.text = item.subtitle
            holder.ivIcon.setImageResource(item.iconRes)
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = filteredItems.size
    }

    companion object {
        const val EXTRA_NOVA_ACTION = "extra_nova_action"
    }
}
