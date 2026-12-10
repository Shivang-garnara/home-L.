package com.example.launcherai.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.data.model.AppInfo
import com.example.launcherai.data.model.DrawerFolderHelper
import com.example.launcherai.data.model.SmartCategoryHelper
import com.example.launcherai.icons.FolderIconRenderer
import kotlinx.coroutines.launch

/**
 * Manage App Drawer Folders (Nova Launcher's DrawerTabSetupActivity / "Drawer groups" parity).
 * Allows creating folders in the app drawer, picking apps with checkboxes, toggling whether member apps
 * stay in the main drawer, renaming, sorting, and deleting drawer folders.
 */
class DrawerGroupsActivity : AppCompatActivity() {

    private val viewModel: WorkspaceViewModel by viewModels {
        WorkspaceViewModel.Factory(application)
    }

    private lateinit var rvGroups: RecyclerView
    private lateinit var emptyLayout: View
    private lateinit var tvCount: TextView
    private lateinit var adapter: DrawerGroupAdapter
    private var activePopup: PopupWindow? = null

    private var currentFolders: List<WorkspaceFolderResolvedItem> = emptyList()
    private var currentInstalledApps: List<AppInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = false,
            transparentBars = false,
            hideNavigationBar = true
        )
        setContentView(R.layout.activity_drawer_groups)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = findViewById(android.R.id.content),
            topInsetView = findViewById(R.id.headerContainer),
            bottomInsetView = null
        )

        rvGroups = findViewById(R.id.rvDrawerGroups)
        emptyLayout = findViewById(R.id.layoutDrawerGroupsEmpty)
        tvCount = findViewById(R.id.tvDrawerFoldersCount)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnAddDrawerFolder).setOnClickListener {
            showCreateDrawerFolderDialog()
        }

        adapter = DrawerGroupAdapter(
            onFolderClick = { folder -> showSelectAppsPicker(folder) },
            onMenuClick = { folder, anchor -> showFolderOptionsMenu(folder, anchor) }
        )
        rvGroups.layoutManager = LinearLayoutManager(this)
        rvGroups.adapter = adapter

        applyTheme()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.installedApps.collect { apps ->
                        currentInstalledApps = apps
                    }
                }
                launch {
                    viewModel.drawerFolders.collect { folders ->
                        currentFolders = folders
                        adapter.submitList(folders)
                        emptyLayout.visibility = if (folders.isEmpty()) View.VISIBLE else View.GONE
                        tvCount.text = if (folders.size == 1) {
                            getString(R.string.drawer_groups_count_one)
                        } else {
                            getString(R.string.drawer_groups_count_many, folders.size)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        adapter.notifyDataSetChanged()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density

        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = resolved.isLight,
            transparentBars = false,
            hideNavigationBar = true
        )
        @Suppress("DEPRECATION")
        window.statusBarColor = resolved.surface
        @Suppress("DEPRECATION")
        window.navigationBarColor = resolved.surface

        findViewById<View>(R.id.rootDrawerGroups).setBackgroundColor(resolved.surface)
        findViewById<View>(R.id.headerContainer).setBackgroundColor(resolved.surface)
        findViewById<ImageButton>(R.id.btnBack).setColorFilter(resolved.textPrimary)
        findViewById<TextView>(R.id.tvDrawerGroupsTitle).setTextColor(resolved.textPrimary)
        findViewById<TextView>(R.id.tvFoldersSectionHeader).setTextColor(resolved.textPrimary)
        tvCount.setTextColor(resolved.textPrimary)
        findViewById<TextView>(R.id.tvDrawerGroupsEmptyTitle).setTextColor(resolved.textPrimary)
        findViewById<TextView>(R.id.tvDrawerGroupsEmptyDesc).setTextColor(resolved.textSecondary)

        val addBtn = findViewById<View>(R.id.btnAddDrawerFolder)
        addBtn.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 10f * density
            setColor(resolved.accent)
        }
        val onAccentColor = if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        findViewById<View>(R.id.flAddFolderIconBg).background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(onAccentColor)
        }
        findViewById<TextView>(R.id.tvAddDrawerFolder).setTextColor(onAccentColor)
    }

    private fun showCreateDrawerFolderDialog() {
        DrawerFolderDialogHelper.showFolderEditorDialog(
            context = this,
            initialTitle = "",
            initialKeepInMainDrawer = false,
            installedApps = currentInstalledApps,
            isEditing = false,
            onSave = { title, keepInMain, categoryId, autoAddNewApps ->
                val preselectedKeys = if (categoryId != null) {
                    currentInstalledApps
                        .filter { !it.isFolder && SmartCategoryHelper.matchesCategory(it, categoryId) }
                        .map { DrawerFolderHelper.componentKey(it.packageName, it.activityName) }
                        .toSet()
                } else {
                    emptySet()
                }
                viewModel.createDrawerFolder(
                    title = title,
                    keepAppsInMainDrawer = keepInMain,
                    initialApps = emptyList(),
                    categoryId = categoryId,
                    autoAddNewApps = autoAddNewApps
                ) { newFolderId ->
                    runOnUiThread {
                        val dialog = FolderAppsPickerDialogFragment.newInstance(
                            title = title,
                            preselectedKeys = preselectedKeys,
                            apps = currentInstalledApps
                        ) { chosen ->
                            viewModel.setDrawerFolderApps(newFolderId, chosen)
                        }
                        dialog.show(supportFragmentManager, FolderAppsPickerDialogFragment.TAG)
                    }
                }
            }
        )
    }

    private fun showEditDrawerFolderDialog(folder: WorkspaceFolderResolvedItem) {
        val keepInMain = folder.entity.cellX == 1
        val initialCategoryId = SmartCategoryHelper.decodeCategoryId(folder.entity.packageName)
        val initialAutoAdd = SmartCategoryHelper.isAutoAddEnabled(folder.entity)
        DrawerFolderDialogHelper.showFolderEditorDialog(
            context = this,
            initialTitle = folder.title,
            initialKeepInMainDrawer = keepInMain,
            initialCategoryId = initialCategoryId,
            initialAutoAddNewApps = initialAutoAdd,
            installedApps = currentInstalledApps,
            isEditing = true,
            onSave = { newTitle, newKeepInMain, newCategoryId, newAutoAdd ->
                viewModel.updateDrawerFolder(
                    folderId = folder.entity.id,
                    title = newTitle,
                    keepAppsInMainDrawer = newKeepInMain,
                    categoryId = newCategoryId,
                    autoAddNewApps = newAutoAdd,
                    updateCategoryConfig = true
                )
            },
            onDelete = {
                confirmDeleteFolder(folder)
            }
        )
    }

    private fun showSelectAppsPicker(folder: WorkspaceFolderResolvedItem) {
        val preselected = folder.children.map {
            DrawerFolderHelper.componentKey(it.appInfo.packageName, it.appInfo.activityName)
        }.toSet()
        val dialog = FolderAppsPickerDialogFragment.newInstance(
            title = folder.title,
            preselectedKeys = preselected,
            apps = currentInstalledApps
        ) { chosen ->
            viewModel.setDrawerFolderApps(folder.entity.id, chosen)
        }
        dialog.show(supportFragmentManager, FolderAppsPickerDialogFragment.TAG)
    }

    private fun showFolderOptionsMenu(folder: WorkspaceFolderResolvedItem, anchor: View) {
        val optSelect = getString(R.string.drawer_groups_option_select_apps)
        val optEdit = getString(R.string.drawer_groups_option_edit_folder)
        val optSort = getString(R.string.drawer_groups_option_sort)
        val optDelete = getString(R.string.drawer_groups_option_delete)
        val options = arrayOf(optSelect, optEdit, optSort, optDelete)

        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, anchor, options) { chosen ->
            when (chosen) {
                optSelect -> showSelectAppsPicker(folder)
                optEdit -> showEditDrawerFolderDialog(folder)
                optSort -> viewModel.sortFolderAppsAlphabetically(folder.entity.id)
                optDelete -> confirmDeleteFolder(folder)
            }
        }
    }

    private fun confirmDeleteFolder(folder: WorkspaceFolderResolvedItem) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_delete_drawer_folder, null)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density

        val card = dialogView.findViewById<View>(R.id.cardDeleteDrawerFolder)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDeleteFolderTitle)
        val tvMessage = dialogView.findViewById<TextView>(R.id.tvDeleteFolderMessage)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnDeleteFolderCancel)
        val btnDelete = dialogView.findViewById<TextView>(R.id.btnDeleteFolderConfirm)

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(if (resolved.isDefaultDark) Color.parseColor("#1B1E27") else resolved.cardFill)
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }
        tvTitle.setTextColor(resolved.textPrimary)
        tvMessage.setTextColor(resolved.textSecondary)

        val redColor = Color.parseColor("#F54848")
        val cancelFill = if (resolved.isLight) Color.argb(32, 245, 72, 72) else Color.parseColor("#3D1F28")
        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(cancelFill)
            setStroke((1f * density).toInt().coerceAtLeast(1), redColor)
        }
        btnCancel.setTextColor(if (resolved.isLight) redColor else Color.WHITE)

        btnDelete.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(redColor)
        }
        btnDelete.setTextColor(Color.WHITE)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val activityContent = window.decorView.findViewById<View>(android.R.id.content)
        val applyActivityBlur = {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(
                    android.graphics.RenderEffect.createBlurEffect(10f, 10f, android.graphics.Shader.TileMode.CLAMP)
                )
            }
        }
        applyActivityBlur()
        dialog.setOnShowListener { applyActivityBlur() }
        dialog.setOnDismissListener {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(null)
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnDelete.setOnClickListener {
            viewModel.deleteDrawerFolder(folder.entity.id)
            dialog.dismiss()
        }

        dialog.show()
        dialog.window?.let { w ->
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.5f)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                try {
                    w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    w.attributes = w.attributes.apply { blurBehindRadius = 24 }
                    w.setBackgroundBlurRadius(12)
                } catch (_: Throwable) {
                }
            }
            w.setLayout(
                (resources.displayMetrics.widthPixels - (32f * density).toInt()),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private class DrawerGroupAdapter(
        private val onFolderClick: (WorkspaceFolderResolvedItem) -> Unit,
        private val onMenuClick: (WorkspaceFolderResolvedItem, View) -> Unit
    ) : RecyclerView.Adapter<DrawerGroupAdapter.ViewHolder>() {

        private var folders: List<WorkspaceFolderResolvedItem> = emptyList()

        fun submitList(list: List<WorkspaceFolderResolvedItem>) {
            folders = list
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = folders.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_drawer_group, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val folder = folders[position]
            val context = holder.itemView.context
            val resolved = SettingsCardStyleHelper.resolve(context)

            holder.card.background = SettingsCardStyleHelper.createCardBackground(context, resolved)
            holder.tvTitle.text = folder.title
            holder.tvTitle.setTextColor(resolved.textPrimary)
            holder.tvSubtitle.setTextColor(resolved.textSecondary)
            holder.btnMenu.setColorFilter(resolved.textPrimary)

            val childDrawables = folder.children.mapNotNull { it.appInfo.icon }
            val sizePx = (44f * context.resources.displayMetrics.density).toInt()
            holder.ivIcon.setImageDrawable(
                FolderIconRenderer.renderFolderIconFromPrefs(context, childDrawables, targetSizePx = sizePx)
            )

            val categoryBadge = SmartCategoryHelper.decodeCategory(folder.entity.packageName)?.let { cat ->
                if (SmartCategoryHelper.isAutoAddEnabled(folder.entity)) "Smart (${cat.defaultTitle}), " else "${cat.defaultTitle}, "
            }.orEmpty()
            val appsText = if (folder.children.isEmpty()) {
                "Empty"
            } else {
                val names = folder.children.take(4).joinToString(", ") { it.appInfo.label }
                if (folder.children.size > 4) "$names +${folder.children.size - 4}" else names
            }
            val visibilityHint = if (folder.entity.cellX == 1) " • Also in main drawer" else ""
            holder.tvSubtitle.text = "$categoryBadge$appsText$visibilityHint"

            holder.itemView.setOnClickListener { onFolderClick(folder) }
            holder.btnMenu.setOnClickListener { onMenuClick(folder, it) }
        }

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: View = view.findViewById(R.id.cardDrawerGroup)
            val ivIcon: ImageView = view.findViewById(R.id.ivGroupFolderIcon)
            val tvTitle: TextView = view.findViewById(R.id.tvGroupTitle)
            val tvSubtitle: TextView = view.findViewById(R.id.tvGroupSubtitle)
            val btnMenu: ImageView = view.findViewById(R.id.btnGroupMenu)
        }
    }
}
