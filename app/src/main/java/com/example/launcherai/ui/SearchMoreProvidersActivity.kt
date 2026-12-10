package com.example.launcherai.ui

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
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
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivitySearchMoreProvidersBinding
import java.util.Collections

/**
 * Dedicated "Search More Providers" screen matching Figma design.
 * Supports enabling/disabling search providers, drag-and-drop reordering,
 * DuckDuckGo privacy info, and adding custom search providers.
 */
class SearchMoreProvidersActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySearchMoreProvidersBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var adapter: ProvidersAdapter
    private lateinit var itemTouchHelper: ItemTouchHelper
    private val providers = mutableListOf<ProviderItem>()
    private var activeDialog: Dialog? = null

    data class ProviderItem(
        val name: String,
        var enabled: Boolean,
        val hasInfo: Boolean = false
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        binding = ActivitySearchMoreProvidersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val resolved = SettingsCardStyleHelper.resolve(this)
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = resolved.isLight,
            transparentBars = false,
            hideNavigationBar = true
        )
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        prefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        binding.btnBack.setOnClickListener { finish() }
        binding.btnAddProvider.setOnClickListener { showAddProviderDialog() }

        loadProviders()
        setupRecyclerView()
        applyTheme()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        adapter.notifyDataSetChanged()
    }

    override fun onDestroy() {
        activeDialog?.dismiss()
        activeDialog = null
        super.onDestroy()
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.textPrimary)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)

        val fabRadius = resources.getDimension(com.intuit.sdp.R.dimen._12sdp)
        binding.btnAddProvider.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = fabRadius
            setColor(resolved.accent)
        }
        val fabIconTint = if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) {
            Color.BLACK
        } else {
            Color.WHITE
        }
        binding.ivAddProvider.setColorFilter(fabIconTint)
    }

    private fun loadProviders() {
        providers.clear()
        val enabledSet = prefs.getStringSet(
            SearchSettingsActivity.KEY_SEARCH_PROVIDERS,
            SearchSettingsActivity.DEFAULT_PROVIDERS
        ) ?: SearchSettingsActivity.DEFAULT_PROVIDERS

        val customProviders = prefs.getStringSet(
            SearchSettingsActivity.KEY_CUSTOM_SEARCH_PROVIDERS,
            emptySet()
        ) ?: emptySet()

        val allKnown = (SearchSettingsActivity.ALL_PROVIDERS.toList() + customProviders).distinct()
        val savedOrderRaw = prefs.getString(SearchSettingsActivity.KEY_SEARCH_PROVIDERS_ORDER, null)
        val orderedNames = if (!savedOrderRaw.isNullOrBlank()) {
            val savedList = savedOrderRaw.split("|").filter { it.isNotBlank() && allKnown.contains(it) }
            val remaining = allKnown.filter { !savedList.contains(it) }
            savedList + remaining
        } else {
            allKnown
        }

        orderedNames.forEach { name ->
            providers.add(
                ProviderItem(
                    name = name,
                    enabled = enabledSet.contains(name),
                    hasInfo = name.equals("DuckDuckGo", ignoreCase = true)
                )
            )
        }
    }

    private fun saveProvidersState() {
        val enabledSet = providers.filter { it.enabled }.map { it.name }.toSet()
        val orderString = providers.joinToString("|") { it.name }
        prefs.edit()
            .putStringSet(SearchSettingsActivity.KEY_SEARCH_PROVIDERS, enabledSet)
            .putString(SearchSettingsActivity.KEY_SEARCH_PROVIDERS_ORDER, orderString)
            .apply()
    }

    private fun setupRecyclerView() {
        adapter = ProvidersAdapter()
        binding.rvProviders.layoutManager = LinearLayoutManager(this)
        binding.rvProviders.adapter = adapter

        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {
            override fun isLongPressDragEnabled(): Boolean = false

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false
                Collections.swap(providers, from, to)
                adapter.notifyItemMoved(from, to)
                saveProvidersState()
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
        }
        itemTouchHelper = ItemTouchHelper(callback)
        itemTouchHelper.attachToRecyclerView(binding.rvProviders)
    }

    private fun showInfoDialog(message: String) {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val infoView = LayoutInflater.from(this).inflate(R.layout.dialog_subgrid_info, null)
        val card = infoView.findViewById<LinearLayout>(R.id.cardSubgridInfo)
        val tvMessage = infoView.findViewById<TextView>(R.id.tvSubgridInfoMessage)
        val btnOk = infoView.findViewById<TextView>(R.id.btnSubgridInfoOk)

        card.background = createOpaqueDialogBackground(resolved)
        tvMessage.text = message
        tvMessage.setTextColor(resolved.textPrimary)
        btnOk.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
            setColor(resolved.accent)
        }
        btnOk.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.root.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }

        val dialog = Dialog(this).apply {
            window?.apply {
                requestFeature(Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
            }
            setContentView(infoView)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                activeDialog = null
            }
        }
        btnOk.setOnClickListener { dialog.dismiss() }
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.91).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showAddProviderDialog() {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_search_provider, null)
        val card = dialogView.findViewById<LinearLayout>(R.id.cardAddProvider)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvAddProviderTitle)
        val tvHelper = dialogView.findViewById<TextView>(R.id.tvAddProviderHelper)
        val etName = dialogView.findViewById<EditText>(R.id.etProviderName)
        val etUrl = dialogView.findViewById<EditText>(R.id.etProviderUrl)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnCancelAddProvider)
        val btnAdd = dialogView.findViewById<TextView>(R.id.btnConfirmAddProvider)

        card.background = createOpaqueDialogBackground(resolved)
        tvTitle.setTextColor(resolved.textPrimary)
        tvHelper.setTextColor(resolved.textSecondary)

        etUrl.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        etName.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        etName.setTextColor(resolved.textPrimary)
        etName.setHintTextColor(resolved.textSecondary)
        etUrl.setTextColor(resolved.textPrimary)
        etUrl.setHintTextColor(resolved.textSecondary)

        val btnRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(ColorUtils.setAlphaComponent(resolved.accent, 24))
            setStroke(
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                resolved.accent
            )
        }
        btnCancel.setTextColor(resolved.textPrimary)

        btnAdd.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(resolved.accent)
        }
        btnAdd.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        fun updateOkEnabled() {
            val ready = !etUrl.text.isNullOrBlank() && !etName.text.isNullOrBlank()
            btnAdd.isEnabled = ready
            btnAdd.alpha = if (ready) 1.0f else 0.45f
        }
        updateOkEnabled()

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateOkEnabled()
            }
            override fun afterTextChanged(s: Editable?) {}
        }
        etUrl.addTextChangedListener(watcher)
        etName.addTextChangedListener(watcher)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.root.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }

        val dialog = Dialog(this).apply {
            window?.apply {
                requestFeature(Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
            }
            setContentView(dialogView)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                activeDialog = null
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnAdd.setOnClickListener {
            val name = etName.text?.toString()?.trim().orEmpty()
            val url = etUrl.text?.toString()?.trim().orEmpty()
            if (name.isBlank()) {
                etName.error = getString(R.string.search_provider_name_hint)
                return@setOnClickListener
            }
            if (providers.none { it.name.equals(name, ignoreCase = true) }) {
                val customSet = (prefs.getStringSet(
                    SearchSettingsActivity.KEY_CUSTOM_SEARCH_PROVIDERS,
                    emptySet()
                ) ?: emptySet()).toMutableSet()
                customSet.add(name)
                prefs.edit()
                    .putStringSet(SearchSettingsActivity.KEY_CUSTOM_SEARCH_PROVIDERS, customSet)
                    .apply {
                        if (url.isNotBlank()) {
                            putString("key_custom_provider_url_$name", url)
                        }
                    }
                    .apply()

                providers.add(ProviderItem(name = name, enabled = true))
                saveProvidersState()
                adapter.notifyItemInserted(providers.lastIndex)
            }
            dialog.dismiss()
        }

        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun createOpaqueDialogBackground(
        resolved: SettingsCardStyleHelper.ResolvedStyle
    ): android.graphics.drawable.Drawable? {
        if (resolved.isDefaultDark) {
            return ContextCompat.getDrawable(this, R.drawable.bg_popup)?.mutate()
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._14sdp)
            setColor(resolved.cardFill or 0xFF000000.toInt())
            setStroke(
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                resolved.cardStroke
            )
        }
    }

    private inner class ProvidersAdapter : RecyclerView.Adapter<ProvidersAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val card: LinearLayout = view.findViewById(R.id.cardProviderRow)
            val ivIcon: ImageView = view.findViewById(R.id.ivProviderIcon)
            val tvName: TextView = view.findViewById(R.id.tvProviderName)
            val ivInfo: ImageView = view.findViewById(R.id.ivProviderInfo)
            val cbEnabled: CheckBox = view.findViewById(R.id.cbProvider)
            val ivDrag: ImageView = view.findViewById(R.id.ivDragHandle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_search_provider, parent, false)
            return ViewHolder(view)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = providers[position]
            val resolved = SettingsCardStyleHelper.resolve(this@SearchMoreProvidersActivity)

            holder.card.background = SettingsCardStyleHelper.createCardBackground(
                this@SearchMoreProvidersActivity,
                resolved
            )
            holder.tvName.text = item.name
            holder.tvName.setTextColor(resolved.textPrimary)

            holder.ivIcon.setImageResource(SearchSettingsActivity.getProviderIconRes(item.name))
            holder.ivIcon.clearColorFilter()

            holder.ivInfo.visibility = if (item.hasInfo) View.VISIBLE else View.GONE
            holder.ivInfo.setColorFilter(resolved.textPrimary)
            holder.ivInfo.setOnClickListener {
                showInfoDialog(getString(R.string.search_provider_duckduckgo_info))
            }

            holder.cbEnabled.setOnCheckedChangeListener(null)
            holder.cbEnabled.isChecked = item.enabled
            holder.cbEnabled.background = SettingsCardStyleHelper.createCheckboxDrawable(
                this@SearchMoreProvidersActivity,
                resolved
            )
            holder.cbEnabled.setOnCheckedChangeListener { _, isChecked ->
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    providers[pos].enabled = isChecked
                    saveProvidersState()
                }
            }
            holder.card.setOnClickListener {
                holder.cbEnabled.toggle()
            }

            holder.ivDrag.setColorFilter(resolved.textSecondary)
            holder.ivDrag.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    itemTouchHelper.startDrag(holder)
                }
                false
            }
        }

        override fun getItemCount(): Int = providers.size
    }
}
