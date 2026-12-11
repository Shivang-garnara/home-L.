package com.example.launcherai.ui

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.data.appdata.ResolvedStyle
import com.example.launcherai.data.model.AppInfo
import com.example.launcherai.data.model.DrawerFolderHelper
import com.example.launcherai.icons.IconShapeMasker
import com.example.launcherai.util.AppManager
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Multi-select app picker dialog for App Drawer Folders (Nova GroupAppListActivity parity).
 * Styled to match the dark Figma folder app picker modal with search pill, card rows, and Save/Cancel.
 */
class FolderAppsPickerDialogFragment : DialogFragment() {

    private var folderTitle: String = "Folder"
    private val selectedKeys: MutableSet<String> = mutableSetOf()
    private var allApps: List<AppInfo> = emptyList()
    private var filteredApps: List<AppInfo> = emptyList()
    private var onSaveListener: ((List<AppInfo>) -> Unit)? = null

    private lateinit var adapter: FolderAppsAdapter
    private lateinit var tvCounter: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageView
    private lateinit var btnSelectAll: TextView
    private lateinit var btnDeselectAll: TextView
    private var primaryActionColor: Int = Color.WHITE
    private var mutedActionColor: Int = Color.parseColor("#AEAEAE")

    fun setInitialData(
        title: String,
        preselectedKeys: Set<String>,
        apps: List<AppInfo>? = null,
        onSave: (List<AppInfo>) -> Unit
    ) {
        this.folderTitle = title
        this.selectedKeys.clear()
        this.selectedKeys.addAll(preselectedKeys)
        if (!apps.isNullOrEmpty()) {
            this.allApps = apps.filter { !it.isFolder }.sortedBy { it.label.lowercase(Locale.ROOT) }
            this.filteredApps = this.allApps
        }
        this.onSaveListener = onSave
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.apply {
            requestFeature(Window.FEATURE_NO_TITLE)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.5f)
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.dialog_folder_apps_picker, container, false)
        val ctx = requireContext()
        val resolved = SettingsCardStyleHelper.resolve(ctx)
        val density = resources.displayMetrics.density

        val card = view.findViewById<LinearLayout>(R.id.cardFolderAppsPicker)
        val tvTitle = view.findViewById<TextView>(R.id.tvFolderAppsTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvFolderAppsSubtitle)
        val searchBar = view.findViewById<LinearLayout>(R.id.llFolderAppsSearchBar)
        val ivSearchIcon = view.findViewById<ImageView>(R.id.ivFolderAppsSearchIcon)
        val rv = view.findViewById<RecyclerView>(R.id.rvFolderApps)
        tvCounter = view.findViewById(R.id.tvFolderAppsCounter)
        tvEmpty = view.findViewById(R.id.tvFolderAppsEmpty)
        etSearch = view.findViewById(R.id.etFolderAppsSearch)
        btnClearSearch = view.findViewById(R.id.btnClearFolderAppsSearch)
        btnSelectAll = view.findViewById(R.id.btnSelectAllApps)
        btnDeselectAll = view.findViewById(R.id.btnDeselectAllApps)
        val btnCancel = view.findViewById<TextView>(R.id.btnFolderAppsCancel)
        val btnSave = view.findViewById<TextView>(R.id.btnFolderAppsSave)

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(if (resolved.isDefaultDark) Color.parseColor("#1B1E27") else resolved.cardFill)
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }

        tvTitle.text = folderTitle
        tvTitle.setTextColor(resolved.textPrimary)
        tvSubtitle.text = getString(R.string.folder_apps_subtitle, folderTitle)
        tvSubtitle.setTextColor(resolved.textSecondary)

        searchBar.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 500f * density
            setColor(
                if (resolved.isDefaultDark) Color.parseColor("#252A36")
                else ColorUtils.setAlphaComponent(resolved.textPrimary, 16)
            )
        }
        ivSearchIcon.setColorFilter(resolved.textSecondary)
        btnClearSearch.setColorFilter(resolved.textSecondary)
        etSearch.setTextColor(resolved.textPrimary)
        etSearch.setHintTextColor(resolved.textSecondary)

        primaryActionColor = resolved.textPrimary
        mutedActionColor = resolved.textSecondary
        tvCounter.setTextColor(resolved.textPrimary)
        tvEmpty.setTextColor(resolved.textSecondary)

        val cancelFill = if (resolved.isDefaultDark && !resolved.hasCustomAccent) {
            Color.parseColor("#173C49")
        } else {
            ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 28 else 42)
        }
        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(cancelFill)
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.accent)
        }
        btnCancel.setTextColor(resolved.textPrimary)

        btnSave.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }
        btnSave.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        adapter = FolderAppsAdapter(
            apps = filteredApps,
            selectedKeys = selectedKeys,
            resolved = resolved,
            onItemToggled = { key ->
                if (selectedKeys.contains(key)) {
                    selectedKeys.remove(key)
                } else {
                    selectedKeys.add(key)
                }
                updateCounter()
            }
        )

        rv.layoutManager = LinearLayoutManager(ctx)
        rv.adapter = adapter

        updateCounter()

        if (allApps.isEmpty()) {
            lifecycleScope.launch {
                val loaded = AppManager.getInstalledApps(ctx)
                allApps = loaded.filter { !it.isFolder }.sortedBy { it.label.lowercase(Locale.ROOT) }
                filterApps(etSearch.text.toString())
            }
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString().orEmpty()
                btnClearSearch.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filterApps(query)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClearSearch.setOnClickListener { etSearch.setText("") }

        btnSelectAll.setOnClickListener {
            filteredApps.forEach { selectedKeys.add(DrawerFolderHelper.componentKey(it.packageName, it.activityName)) }
            adapter.notifyDataSetChanged()
            updateCounter()
        }

        btnDeselectAll.setOnClickListener {
            filteredApps.forEach { selectedKeys.remove(DrawerFolderHelper.componentKey(it.packageName, it.activityName)) }
            adapter.notifyDataSetChanged()
            updateCounter()
        }

        btnCancel.setOnClickListener { dismiss() }

        btnSave.setOnClickListener {
            val chosen = allApps.filter { app ->
                DrawerFolderHelper.componentKey(app.packageName, app.activityName) in selectedKeys ||
                    app.packageName in selectedKeys
            }
            onSaveListener?.invoke(chosen)
            dismiss()
        }

        return view
    }

    private fun filterApps(query: String) {
        val trimmed = query.trim().lowercase(Locale.ROOT)
        filteredApps = if (trimmed.isEmpty()) {
            allApps
        } else {
            allApps.filter {
                it.label.lowercase(Locale.ROOT).contains(trimmed) ||
                    it.packageName.lowercase(Locale.ROOT).contains(trimmed)
            }
        }
        adapter.updateList(filteredApps)
        tvEmpty.visibility = if (filteredApps.isEmpty() && allApps.isNotEmpty()) View.VISIBLE else View.GONE
        updateSelectActionColors()
    }

    private fun updateCounter() {
        val count = selectedKeys.size
        tvCounter.text = if (count == 1) {
            getString(R.string.folder_apps_selected_one)
        } else {
            getString(R.string.folder_apps_selected_many, count)
        }
        updateSelectActionColors()
    }

    private fun updateSelectActionColors() {
        val selectedInFiltered = filteredApps.count {
            val key = DrawerFolderHelper.componentKey(it.packageName, it.activityName)
            selectedKeys.contains(key) || selectedKeys.contains(it.packageName)
        }
        val allSelected = filteredApps.isNotEmpty() && selectedInFiltered == filteredApps.size
        val noneSelected = selectedInFiltered == 0
        val poppinsSemiBold = androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.poppins_semi_bold)
        val poppinsRegular = androidx.core.content.res.ResourcesCompat.getFont(requireContext(), R.font.poppins_regular)

        btnSelectAll.setTextColor(if (allSelected) mutedActionColor else primaryActionColor)
        btnSelectAll.typeface = if (allSelected) poppinsRegular else poppinsSemiBold

        btnDeselectAll.setTextColor(if (noneSelected) mutedActionColor else primaryActionColor)
        btnDeselectAll.typeface = if (noneSelected) poppinsRegular else poppinsSemiBold
    }

    override fun onStart() {
        super.onStart()
        val density = resources.displayMetrics.density
        dialog?.window?.let { window ->
            window.setLayout(
                (resources.displayMetrics.widthPixels - (32f * density).toInt()),
                (resources.displayMetrics.heightPixels * 0.80).toInt()
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply { blurBehindRadius = 24 }
                    window.setBackgroundBlurRadius(12)
                } catch (_: Throwable) {
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val activityContent = activity?.window?.decorView?.findViewById<View>(android.R.id.content)
                activityContent?.setRenderEffect(
                    RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
                )
            } catch (_: Throwable) {
            }
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val activityContent = activity?.window?.decorView?.findViewById<View>(android.R.id.content)
                activityContent?.setRenderEffect(null)
            } catch (_: Throwable) {
            }
        }
        super.onDismiss(dialog)
    }

    private class FolderAppsAdapter(
        private var apps: List<AppInfo>,
        private val selectedKeys: MutableSet<String>,
        private val resolved: ResolvedStyle,
        private val onItemToggled: (String) -> Unit
    ) : RecyclerView.Adapter<FolderAppsAdapter.ViewHolder>() {

        fun updateList(newList: List<AppInfo>) {
            apps = newList
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = apps.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_folder_app_pick, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val app = apps[position]
            val context = holder.itemView.context
            val key = DrawerFolderHelper.componentKey(app.packageName, app.activityName)

            holder.card.background = SettingsCardStyleHelper.createCardBackground(context, resolved)
            holder.tvLabel.text = app.label
            holder.tvLabel.setTextColor(resolved.textPrimary)
            holder.tvPackage.text = app.packageName
            holder.tvPackage.setTextColor(resolved.textSecondary)

            holder.cbApp.background = SettingsCardStyleHelper.createCheckboxDrawable(context, resolved)
            val isChecked = selectedKeys.contains(key) || selectedKeys.contains(app.packageName)
            holder.cbApp.isChecked = isChecked

            val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            val shape = prefs.getString("key_icon_shape", "Round") ?: "Round"
            val iconSizePx = (40f * context.resources.displayMetrics.density).toInt()
            val rawIcon = app.icon ?: ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
            val masked = IconShapeMasker.createMaskedIcon(context, rawIcon, shape, 100, iconSizePx)
            holder.ivIcon.setImageDrawable(masked)

            holder.itemView.setOnClickListener {
                val nowChecked = !holder.cbApp.isChecked
                holder.cbApp.isChecked = nowChecked
                if (!nowChecked && selectedKeys.contains(app.packageName) && !selectedKeys.contains(key)) {
                    selectedKeys.remove(app.packageName)
                }
                onItemToggled(key)
            }
        }

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: View = view.findViewById(R.id.cardFolderAppItem)
            val ivIcon: ImageView = view.findViewById(R.id.ivFolderAppIcon)
            val tvLabel: TextView = view.findViewById(R.id.tvFolderAppLabel)
            val tvPackage: TextView = view.findViewById(R.id.tvFolderAppPackage)
            val cbApp: CheckBox = view.findViewById(R.id.cbFolderApp)
        }
    }

    companion object {
        const val TAG = "FolderAppsPickerDialog"

        fun newInstance(
            title: String,
            preselectedKeys: Set<String>,
            apps: List<AppInfo>? = null,
            onSave: (List<AppInfo>) -> Unit
        ): FolderAppsPickerDialogFragment {
            return FolderAppsPickerDialogFragment().apply {
                setInitialData(title, preselectedKeys, apps, onSave)
            }
        }
    }
}
