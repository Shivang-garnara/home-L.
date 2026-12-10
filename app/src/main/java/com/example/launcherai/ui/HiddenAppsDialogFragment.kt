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
import com.example.launcherai.data.model.AppInfo
import com.example.launcherai.icons.IconShapeMasker
import com.example.launcherai.util.AppManager
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Multi-select app picker dialog to hide/unhide applications from App Drawer
 * matching the dark Figma Hide Apps modal design.
 */
class HiddenAppsDialogFragment : DialogFragment() {

    private var initialHiddenPackages: Set<String> = emptySet()
    private val selectedPackages: MutableSet<String> = mutableSetOf()
    private var allApps: List<AppInfo> = emptyList()
    private var filteredApps: List<AppInfo> = emptyList()
    private var onSaveListener: ((Set<String>) -> Unit)? = null

    private lateinit var adapter: HideAppsAdapter
    private lateinit var tvCounter: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageView
    private lateinit var btnSelectAll: TextView
    private lateinit var btnDeselectAll: TextView
    private var primaryActionColor: Int = Color.WHITE
    private var mutedActionColor: Int = Color.parseColor("#AEAEAE")

    fun setInitialData(
        hiddenPackages: Set<String>,
        apps: List<AppInfo>? = null,
        onSave: (Set<String>) -> Unit
    ) {
        this.initialHiddenPackages = hiddenPackages
        this.selectedPackages.clear()
        this.selectedPackages.addAll(hiddenPackages)
        if (!apps.isNullOrEmpty()) {
            this.allApps = apps.sortedBy { it.label.lowercase(Locale.ROOT) }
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
        val view = inflater.inflate(R.layout.dialog_hide_apps, container, false)
        val ctx = requireContext()
        val resolved = SettingsCardStyleHelper.resolve(ctx)
        val density = resources.displayMetrics.density

        val card = view.findViewById<LinearLayout>(R.id.cardHideAppsDialog)
        val tvTitle = view.findViewById<TextView>(R.id.tvHideAppsDialogTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvHideAppsDialogSubtitle)
        val searchBar = view.findViewById<LinearLayout>(R.id.llHideAppsSearchBar)
        val ivSearchIcon = view.findViewById<ImageView>(R.id.ivHideAppsSearchIcon)
        val rv = view.findViewById<RecyclerView>(R.id.rvHideApps)
        tvCounter = view.findViewById(R.id.tvHideAppsCounter)
        tvEmpty = view.findViewById(R.id.tvHideAppsEmpty)
        etSearch = view.findViewById(R.id.etHideAppsSearch)
        btnClearSearch = view.findViewById(R.id.btnClearHideAppsSearch)
        btnSelectAll = view.findViewById(R.id.btnSelectAllApps)
        btnDeselectAll = view.findViewById(R.id.btnDeselectAllApps)
        val btnCancel = view.findViewById<TextView>(R.id.btnHideAppsCancel)
        val btnApply = view.findViewById<TextView>(R.id.btnHideAppsApply)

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

        btnApply.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }
        btnApply.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        adapter = HideAppsAdapter(
            apps = filteredApps,
            selected = selectedPackages,
            resolved = resolved,
            onItemToggled = { pkg ->
                if (selectedPackages.contains(pkg)) {
                    selectedPackages.remove(pkg)
                } else {
                    selectedPackages.add(pkg)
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
                allApps = loaded.sortedBy { it.label.lowercase(Locale.ROOT) }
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

        btnClearSearch.setOnClickListener {
            etSearch.setText("")
        }

        btnSelectAll.setOnClickListener {
            filteredApps.forEach { selectedPackages.add(it.packageName) }
            adapter.notifyDataSetChanged()
            updateCounter()
        }

        btnDeselectAll.setOnClickListener {
            filteredApps.forEach { selectedPackages.remove(it.packageName) }
            adapter.notifyDataSetChanged()
            updateCounter()
        }

        btnCancel.setOnClickListener {
            dismiss()
        }

        btnApply.setOnClickListener {
            val prefs = ctx.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putStringSet("key_hidden_packages", selectedPackages).apply()
            onSaveListener?.invoke(selectedPackages)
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
        val count = selectedPackages.size
        tvCounter.text = if (count == 1) {
            getString(R.string.hide_apps_count_one)
        } else {
            getString(R.string.hide_apps_count_many, count)
        }
        updateSelectActionColors()
    }

    private fun updateSelectActionColors() {
        val selectedInFiltered = filteredApps.count { selectedPackages.contains(it.packageName) }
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

    private class HideAppsAdapter(
        private var apps: List<AppInfo>,
        private val selected: MutableSet<String>,
        private val resolved: SettingsCardStyleHelper.ResolvedStyle,
        private val onItemToggled: (String) -> Unit
    ) : RecyclerView.Adapter<HideAppsAdapter.ViewHolder>() {

        fun updateList(newList: List<AppInfo>) {
            apps = newList
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = apps.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_hide_app, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val app = apps[position]
            val context = holder.itemView.context

            holder.card.background = SettingsCardStyleHelper.createCardBackground(context, resolved)
            holder.tvLabel.text = app.label
            holder.tvLabel.setTextColor(resolved.textPrimary)
            holder.tvPackage.text = app.packageName
            holder.tvPackage.setTextColor(resolved.textSecondary)

            holder.cbHide.background = SettingsCardStyleHelper.createCheckboxDrawable(context, resolved)
            holder.cbHide.isChecked = selected.contains(app.packageName)

            val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            val shape = prefs.getString("key_icon_shape", "Round") ?: "Round"
            val iconSizePx = (40f * context.resources.displayMetrics.density).toInt()
            val rawIcon = app.icon ?: ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
            val masked = IconShapeMasker.createMaskedIcon(context, rawIcon, shape, 100, iconSizePx)
            holder.ivIcon.setImageDrawable(masked)

            holder.itemView.setOnClickListener {
                val newState = !holder.cbHide.isChecked
                holder.cbHide.isChecked = newState
                onItemToggled(app.packageName)
            }
        }

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: View = view.findViewById(R.id.cardHideAppItem)
            val ivIcon: ImageView = view.findViewById(R.id.ivHideAppIcon)
            val tvLabel: TextView = view.findViewById(R.id.tvHideAppLabel)
            val tvPackage: TextView = view.findViewById(R.id.tvHideAppPackage)
            val cbHide: CheckBox = view.findViewById(R.id.cbHideApp)
        }
    }

    companion object {
        const val TAG = "HiddenAppsDialogFragment"

        fun newInstance(
            hiddenPackages: Set<String>,
            apps: List<AppInfo>? = null,
            onSave: (Set<String>) -> Unit
        ): HiddenAppsDialogFragment {
            return HiddenAppsDialogFragment().apply {
                setInitialData(hiddenPackages, apps, onSave)
            }
        }
    }
}
