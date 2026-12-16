package com.example.launcherai.widgets

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.data.appdata.AppWidgetGroup
import com.example.launcherai.data.appdata.Header
import com.example.launcherai.data.appdata.TableRow
import com.example.launcherai.data.appdata.WidgetModel
import com.example.launcherai.data.appdata.WidgetTableRow
import com.example.launcherai.dragndrop.DragView
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Nova Launcher-style Categorized & Searchable AppWidget Picker (WidgetsFullSheet equivalent).
 * Features:
 *  - Dynamically discovers all installed widget providers across user profiles.
 *  - Groups installed widgets by owning Application with App Icon, Label, and widget count badge.
 *  - Collapsible / expandable accordion sections.
 *  - Real-time search filtering across application names and widget labels with automatic expansion.
 *  - Real preview imagery, dimensions, configurable indicator, and description.
 *  - Graceful empty states and non-blocking asynchronous loading indicator.
 *  - Standard mode (bb.b): tap plays reference scale bounce animation (k0) and displays instructional Toast; long-press drags to workspace.
 *  - Tap-select mode (TapSelectWidgetsBottomSheet): tap directly selects and places widget.
 */
class WidgetPickerDialog(
    context: Context,
    private val initialProviders: List<AppWidgetProviderInfo>? = null,
    val isTapSelectMode: Boolean = true,
    private val onProviderSelected: (AppWidgetProviderInfo, spanX: Int, spanY: Int) -> Unit
) : BottomSheetDialog(context, R.style.Theme_LauncherAI) {

    private val dialogScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var adapter: GroupedWidgetAdapter
    private val appGroups = mutableListOf<AppWidgetGroup>()
    private var activeToast: Toast? = null

    enum class BuiltInAction {
        SEARCH_BAR_WIDGET,
        SHORTCUT_LAUNCHER_ACTION,
        SHORTCUT_ACTIVITY,
        SHORTCUT_APPS_OR_FOLDER
    }

    var onStartWidgetDrag: ((widget: WidgetModel, previewBitmap: Bitmap, rawX: Float, rawY: Float) -> Unit)? = null
    var onStartShortcutDrag: ((widget: WidgetModel, previewBitmap: Bitmap, builtInAction: BuiltInAction?, resolveInfo: android.content.pm.ResolveInfo?, rawX: Float, rawY: Float) -> Unit)? = null
    var onShortcutSelected: ((android.content.pm.ResolveInfo) -> Unit)? = null
    var onBuiltInItemSelected: ((BuiltInAction) -> Unit)? = null
    var onDragMoveListener: ((Float, Float) -> Unit)? = null
    var onDragEndListener: ((Float, Float) -> Unit)? = null
    var onDragCancelListener: (() -> Unit)? = null
    var isDraggingWidget: Boolean = false
        private set

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (isDraggingWidget) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    onDragMoveListener?.invoke(ev.rawX, ev.rawY)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    isDraggingWidget = false
                    onDragEndListener?.invoke(ev.rawX, ev.rawY)
                    dismiss()
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    isDraggingWidget = false
                    onDragCancelListener?.invoke()
                    dismiss()
                    return true
                }
            }
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    fun startInteractiveWidgetDrag(widget: WidgetModel, previewBitmap: Bitmap, rawX: Float, rawY: Float) {
        isDraggingWidget = true
        try {
            val sheet = findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            sheet?.animate()?.translationY(sheet.height.toFloat())?.alpha(0f)?.setDuration(180)?.start()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window?.attributes = window?.attributes?.apply { blurBehindRadius = 0 }
            }
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        onStartWidgetDrag?.invoke(widget, previewBitmap, rawX, rawY)
    }

    fun startInteractiveShortcutDrag(
        widget: WidgetModel,
        previewBitmap: Bitmap,
        builtInAction: BuiltInAction?,
        resolveInfo: android.content.pm.ResolveInfo?,
        rawX: Float,
        rawY: Float
    ) {
        isDraggingWidget = true
        try {
            val sheet = findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            sheet?.animate()?.translationY(sheet.height.toFloat())?.alpha(0f)?.setDuration(180)?.start()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window?.attributes = window?.attributes?.apply { blurBehindRadius = 0 }
            }
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        } catch (e: Exception) {
            e.printStackTrace()
        }
        onStartShortcutDrag?.invoke(widget, previewBitmap, builtInAction, resolveInfo, rawX, rawY)
    }



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_widget_picker)
        val resolved = com.example.launcherai.ui.SettingsCardStyleHelper.resolve(context)
        val density = context.resources.displayMetrics.density
        findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
            sheet.background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadii = floatArrayOf(20f * density, 20f * density, 20f * density, 20f * density, 0f, 0f, 0f, 0f)
                setColor(resolved.surface)
            }
        }
        window?.let { w ->
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.5f)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                try {
                    w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    w.attributes = w.attributes.apply { blurBehindRadius = (16 * density).toInt() }
                } catch (_: Throwable) {}
            }
        }

        behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_COLLAPSED
        behavior.skipCollapsed = false
        behavior.peekHeight = (220 * density).toInt()
        behavior.maxHeight = (context.resources.displayMetrics.heightPixels * 0.85).toInt()

        findViewById<ImageView>(R.id.ivWidgetHeaderIcon)?.setColorFilter(resolved.accent)
        findViewById<TextView>(R.id.tvWidgetHeaderTitle)?.setTextColor(resolved.textPrimary)
        findViewById<View>(R.id.viewDragHandle)?.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 2f * density
            setColor(resolved.textSecondary)
        }
        findViewById<View>(R.id.layoutWidgetSearchBar)?.background =
            com.example.launcherai.ui.SettingsCardStyleHelper.createCardBackground(context, resolved)

        val rv = findViewById<RecyclerView>(R.id.rvWidgetProviders)
        val etSearch = findViewById<EditText>(R.id.etWidgetSearch)
        etSearch?.setTextColor(resolved.textPrimary)
        etSearch?.setHintTextColor(resolved.textSecondary)
        val btnClearSearch = findViewById<ImageView>(R.id.btnClearWidgetSearch)
        val tvSearchEmpty = findViewById<TextView>(R.id.tvWidgetSearchEmpty)
        val layoutLoading = findViewById<View>(R.id.layoutWidgetLoading)
        val layoutNoWidgets = findViewById<View>(R.id.layoutNoWidgetsEmpty)

        adapter = GroupedWidgetAdapter { widget ->
            hideKeyboard(etSearch)
            dismiss()
            onProviderSelected(widget.providerInfo, widget.spanX, widget.spanY)
        }

        rv?.layoutManager = LinearLayoutManager(context)
        rv?.adapter = adapter
        rv?.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING && etSearch?.hasFocus() == true) {
                    hideKeyboard(etSearch)
                }
            }
        })

        etSearch?.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                hideKeyboard(v)
                true
            } else {
                false
            }
        }

        etSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim() ?: ""
                btnClearSearch?.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                adapter.submitGroups(appGroups, query)
                val isEmpty = adapter.itemCount == 0 && appGroups.isNotEmpty()
                tvSearchEmpty?.visibility = if (isEmpty) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClearSearch?.setOnClickListener {
            etSearch?.setText("")
        }

        loadWidgets(layoutLoading, layoutNoWidgets, rv, etSearch)
    }

    private fun hideKeyboard(view: View?) {
        val target = view ?: currentFocus ?: return
        target.clearFocus()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(target.windowToken, 0)
    }

    /**
     * Loads and discovers widget providers asynchronously on Dispatchers.IO.
     */
    private fun loadWidgets(
        layoutLoading: View?,
        layoutNoWidgets: View?,
        rv: RecyclerView?,
        etSearch: EditText?
    ) {
        layoutLoading?.visibility = View.VISIBLE
        layoutNoWidgets?.visibility = View.GONE
        rv?.visibility = View.GONE

        dialogScope.launch {
            val loadedGroups = withContext(Dispatchers.IO) {
                val app = context.applicationContext as? com.example.launcherai.LauncherApplication
                val gridConfig = app?.repository?.getGridConfig()
                    ?: com.example.launcherai.data.repository.WorkspaceGridConfig()

                WidgetDiscoveryHelper.loadGroupsFromSystem(
                    context = context,
                    rawProviders = initialProviders,
                    gridCols = gridConfig.cols,
                    gridRows = gridConfig.rows
                )
            }

            layoutLoading?.visibility = View.GONE
            appGroups.clear()
            val (_, otherGroups) = loadedGroups.partition { it.packageName == context.packageName }
            appGroups.addAll(otherGroups)

            if (appGroups.isEmpty()) {
                layoutNoWidgets?.visibility = View.VISIBLE
                rv?.visibility = View.GONE
            } else {
                layoutNoWidgets?.visibility = View.GONE
                rv?.visibility = View.VISIBLE
                adapter.submitGroups(appGroups, etSearch?.text?.toString()?.trim() ?: "")
            }
        }
    }

    fun expandGroup(appNameOrPkg: String) {
        val group = appGroups.find {
            it.appName.equals(appNameOrPkg, ignoreCase = true) ||
            it.packageName.equals(appNameOrPkg, ignoreCase = true)
        }
        if (group != null) {
            group.isExpanded = true
            val query = findViewById<EditText>(R.id.etWidgetSearch)?.text?.toString()?.trim() ?: ""
            if (::adapter.isInitialized) {
                adapter.submitGroups(appGroups, query)
                val targetIndex = adapter.findHeaderIndex(group)
                if (targetIndex >= 0) {
                    val rv = findViewById<RecyclerView>(R.id.rvWidgetProviders)
                    rv?.post {
                        rv.scrollToPosition(targetIndex)
                    }
                }
            }
        }
    }

    fun tapWidget(appNameOrPkg: String, index: Int = 0) {
        val group = appGroups.find {
            it.appName.equals(appNameOrPkg, ignoreCase = true) ||
            it.packageName.equals(appNameOrPkg, ignoreCase = true)
        }
        val widget = group?.widgets?.getOrNull(index) ?: return
        activeToast?.cancel()
        val t = Toast.makeText(context, "Touch & hold to move a widget.", Toast.LENGTH_SHORT)
        t.show()
        activeToast = t
    }

    fun longPressWidget(appNameOrPkg: String, index: Int = 0) {
        selectWidget(appNameOrPkg, index)
    }

    fun selectWidget(appNameOrPkg: String, index: Int = 0) {
        val group = appGroups.find {
            it.appName.equals(appNameOrPkg, ignoreCase = true) ||
            it.packageName.equals(appNameOrPkg, ignoreCase = true)
        }
        val widget = group?.widgets?.getOrNull(index)
        if (widget != null) {
            activeToast?.cancel()
            dismiss()
            onProviderSelected(widget.providerInfo, widget.spanX, widget.spanY)
        }
    }

    override fun onStop() {
        super.onStop()
        dialogScope.cancel()
    }

    private inner class GroupedWidgetAdapter(
        private val onWidgetSelected: (WidgetModel) -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private val displayItems = mutableListOf<Any>()
        private var currentQuery: String = ""
        private var isBuiltInExpanded: Boolean = false

        fun submitGroups(groups: List<AppWidgetGroup>, query: String) {
            currentQuery = query
            displayItems.clear()

            val appTitle = context.getString(R.string.app_name)
            if (query.isEmpty() ||
                appTitle.contains(query, ignoreCase = true) ||
                "Search bar".contains(query, ignoreCase = true) ||
                "Shortcut".contains(query, ignoreCase = true)
            ) {
                displayItems.add("LAUNCHER_BUILT_IN")
            }

            for (group in groups) {
                if (query.isEmpty()) {
                    displayItems.add(Header(group))
                    if (group.isExpanded) {
                        val packedRows = WidgetDiscoveryHelper.packWidgetsIntoRows(group.widgets)
                        packedRows.forEach { displayItems.add(TableRow(it)) }
                    }
                } else {
                    val appMatches = group.appName.contains(query, ignoreCase = true)
                    val matchingWidgets = group.widgets.filter {
                        appMatches || it.label.contains(query, ignoreCase = true)
                    }

                    if (matchingWidgets.isNotEmpty()) {
                        // Automatically expand group in search mode so matching widgets are directly visible
                        val packedRows = WidgetDiscoveryHelper.packWidgetsIntoRows(matchingWidgets)
                        displayItems.add(Header(group.copy(isExpanded = true, widgets = matchingWidgets)))
                        packedRows.forEach { displayItems.add(TableRow(it)) }
                    }
                }
            }
            notifyDataSetChanged()
        }

        fun findHeaderIndex(group: AppWidgetGroup): Int {
            return displayItems.indexOfFirst {
                it is Header && (it.group.packageName == group.packageName || it.group.appName == group.appName)
            }
        }

        override fun getItemViewType(position: Int): Int {
            return when (val item = displayItems[position]) {
                is String -> VIEW_TYPE_LAUNCHER_BUILT_IN
                is Header -> VIEW_TYPE_HEADER
                is TableRow -> VIEW_TYPE_TABLE_ROW
                else -> VIEW_TYPE_HEADER
            }
        }

        override fun getItemCount(): Int = displayItems.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return when (viewType) {
                VIEW_TYPE_LAUNCHER_BUILT_IN -> LauncherBuiltInViewHolder(android.widget.LinearLayout(parent.context))
                VIEW_TYPE_HEADER -> HeaderViewHolder(inflater.inflate(R.layout.item_widget_app_header, parent, false))
                else -> TableRowViewHolder(inflater.inflate(R.layout.item_widget_table_row, parent, false))
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val item = displayItems[position]) {
                is String -> (holder as LauncherBuiltInViewHolder).bind()
                is Header -> (holder as HeaderViewHolder).bind(item.group)
                is TableRow -> (holder as TableRowViewHolder).bind(item.row)
            }
        }

        inner class LauncherBuiltInViewHolder(private val card: android.widget.LinearLayout) : RecyclerView.ViewHolder(card) {
            fun bind() {
                val ctx = card.context
                val d = ctx.resources.displayMetrics.density
                val resolved = com.example.launcherai.ui.SettingsCardStyleHelper.resolve(ctx)
                card.removeAllViews()
                card.orientation = android.widget.LinearLayout.VERTICAL
                card.layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = (16 * d).toInt()
                    marginEnd = (16 * d).toInt()
                    bottomMargin = (10 * d).toInt()
                }
                val hPad = (16 * d).toInt()
                val vPad = (14 * d).toInt()
                card.setPadding(hPad, vPad, hPad, vPad)
                card.background = com.example.launcherai.ui.SettingsCardStyleHelper.createCardBackground(ctx, resolved)

                // Header row
                val headerRow = android.widget.LinearLayout(ctx).apply {
                    orientation = android.widget.LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                val ivApp = ImageView(ctx).apply {
                    setImageResource(R.mipmap.ic_launcher)
                    val s = (42 * d).toInt()
                    layoutParams = android.widget.LinearLayout.LayoutParams(s, s)
                    clipToOutline = true
                    outlineProvider = object : android.view.ViewOutlineProvider() {
                        override fun getOutline(v: View, o: android.graphics.Outline) {
                            o.setRoundRect(0, 0, v.width, v.height, 6f * d)
                        }
                    }
                }
                val titleCol = android.widget.LinearLayout(ctx).apply {
                    orientation = android.widget.LinearLayout.VERTICAL
                    layoutParams = android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = (12 * d).toInt()
                        marginEnd = (12 * d).toInt()
                    }
                }
                titleCol.addView(TextView(ctx).apply {
                    text = ctx.getString(R.string.app_name)
                    textSize = 16f
                    setTextColor(resolved.textPrimary)
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                })
                titleCol.addView(TextView(ctx).apply {
                    text = "1 widget, 3 shortcuts"
                    textSize = 12f
                    setTextColor(resolved.textSecondary)
                })
                val ivChevron = ImageView(ctx).apply {
                    setImageResource(R.drawable.ic_chevron_down)
                    setColorFilter(resolved.accent)
                    rotation = if (isBuiltInExpanded) 180f else 0f
                    val s = (20 * d).toInt()
                    layoutParams = android.widget.LinearLayout.LayoutParams(s, s)
                }
                headerRow.addView(ivApp)
                headerRow.addView(titleCol)
                headerRow.addView(ivChevron)
                headerRow.setOnClickListener {
                    isBuiltInExpanded = !isBuiltInExpanded
                    notifyItemChanged(adapterPosition)
                }
                card.addView(headerRow)

                if (isBuiltInExpanded) {
                    val divider = View(ctx).apply {
                        setBackgroundColor(resolved.cardStroke)
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (1 * d).toInt().coerceAtLeast(1)
                        ).apply {
                            topMargin = (14 * d).toInt()
                            bottomMargin = (14 * d).toInt()
                        }
                    }
                    card.addView(divider)

                    // Search bar 4 x 1 widget preview
                    val widgetContainer = android.widget.LinearLayout(ctx).apply {
                        orientation = android.widget.LinearLayout.VERTICAL
                        gravity = android.view.Gravity.CENTER_HORIZONTAL
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        setOnClickListener {
                            dismiss()
                            onBuiltInItemSelected?.invoke(BuiltInAction.SEARCH_BAR_WIDGET)
                        }
                        setOnLongClickListener {
                            val ownProvider = android.appwidget.AppWidgetManager.getInstance(ctx)
                                .installedProviders
                                .firstOrNull { it.provider.packageName == ctx.packageName }
                            if (ownProvider != null && onStartWidgetDrag != null) {
                                val model = WidgetModel(
                                    providerInfo = ownProvider,
                                    label = "Search bar",
                                    appName = ctx.getString(R.string.app_name),
                                    spanX = 4,
                                    spanY = 1,
                                    minWidthDp = 240,
                                    minHeightDp = 44,
                                    previewDrawable = null,
                                    isConfigurable = ownProvider.configure != null,
                                    description = null,
                                    packageName = ctx.packageName
                                )
                                val previewBitmap = DragView.createBitmapFromView(this)
                                startInteractiveWidgetDrag(model, previewBitmap, 0f, 0f)
                            } else {
                                dismiss()
                                onBuiltInItemSelected?.invoke(BuiltInAction.SEARCH_BAR_WIDGET)
                            }
                            true
                        }
                    }
                    val pill = android.widget.LinearLayout(ctx).apply {
                        orientation = android.widget.LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        val pH = (14 * d).toInt()
                        setPadding(pH, 0, pH, 0)
                        background = android.graphics.drawable.GradientDrawable().apply {
                            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                            cornerRadius = 500f * d
                            setColor(Color.WHITE)
                        }
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (44 * d).toInt()
                        )
                    }
                    pill.addView(ImageView(ctx).apply {
                        setImageResource(R.drawable.ic_bar_logo_google_g)
                        val s = (22 * d).toInt()
                        layoutParams = android.widget.LinearLayout.LayoutParams(s, s)
                    })
                    pill.addView(View(ctx).apply {
                        layoutParams = android.widget.LinearLayout.LayoutParams(0, 1, 1f)
                    })
                    pill.addView(ImageView(ctx).apply {
                        setImageResource(R.drawable.ic_bar_voice_search)
                        val s = (22 * d).toInt()
                        layoutParams = android.widget.LinearLayout.LayoutParams(s, s)
                    })
                    widgetContainer.addView(pill)
                    widgetContainer.addView(TextView(ctx).apply {
                        text = "Search bar"
                        textSize = 15f
                        setTextColor(resolved.textPrimary)
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        gravity = android.view.Gravity.CENTER
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = (8 * d).toInt() }
                    })
                    widgetContainer.addView(TextView(ctx).apply {
                        text = "4 x 1"
                        textSize = 12f
                        setTextColor(resolved.textSecondary)
                        gravity = android.view.Gravity.CENTER
                    })
                    card.addView(widgetContainer)

                    // 3 Shortcuts row
                    val shortcutsRow = android.widget.LinearLayout(ctx).apply {
                        orientation = android.widget.LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = (16 * d).toInt() }
                    }
                    val shortcuts = listOf(
                        Triple(ctx.getString(R.string.app_name), R.drawable.ic_apps_drawer, BuiltInAction.SHORTCUT_LAUNCHER_ACTION),
                        Triple("Activity", R.drawable.ic_settings, BuiltInAction.SHORTCUT_ACTIVITY),
                        Triple("Apps or fol..", R.drawable.ic_settings_folders, BuiltInAction.SHORTCUT_APPS_OR_FOLDER)
                    )
                    shortcuts.forEach { (label, iconRes, action) ->
                        var downRawX = 0f
                        var downRawY = 0f
                        val boxSize = (48 * d).toInt()
                        val box = android.widget.FrameLayout(ctx).apply {
                            layoutParams = android.widget.LinearLayout.LayoutParams(boxSize, boxSize)
                            background = android.graphics.drawable.GradientDrawable().apply {
                                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                                cornerRadius = 12f * d
                                setColor(resolved.surface)
                                setStroke((1 * d).toInt().coerceAtLeast(1), resolved.cardStroke)
                            }
                        }
                        val col = android.widget.LinearLayout(ctx).apply {
                            orientation = android.widget.LinearLayout.VERTICAL
                            gravity = android.view.Gravity.CENTER_HORIZONTAL
                            layoutParams = android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                            setOnTouchListener { _, event ->
                                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                                    downRawX = event.rawX
                                    downRawY = event.rawY
                                }
                                false
                            }
                            setOnClickListener {
                                dismiss()
                                onBuiltInItemSelected?.invoke(action)
                            }
                            setOnLongClickListener {
                                val model = WidgetModel(
                                    providerInfo = AppWidgetProviderInfo(),
                                    label = label,
                                    appName = ctx.getString(R.string.app_name),
                                    packageName = ctx.packageName,
                                    spanX = 1,
                                    spanY = 1,
                                    minWidthDp = 48,
                                    minHeightDp = 48,
                                    previewDrawable = null,
                                    description = "Shortcut",
                                    isConfigurable = true
                                )
                                val previewBitmap = DragView.createBitmapFromView(box)
                                startInteractiveShortcutDrag(model, previewBitmap, action, null, downRawX, downRawY)
                                true
                            }
                        }
                        val iconSize = (24 * d).toInt()
                        box.addView(ImageView(ctx).apply {
                            setImageResource(iconRes)
                            setColorFilter(resolved.textPrimary)
                            layoutParams = android.widget.FrameLayout.LayoutParams(iconSize, iconSize, android.view.Gravity.CENTER)
                        })
                        col.addView(box)
                        col.addView(TextView(ctx).apply {
                            text = label
                            textSize = 11f
                            setTextColor(resolved.textPrimary)
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                            maxLines = 1
                            gravity = android.view.Gravity.CENTER
                            layoutParams = android.widget.LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            ).apply { topMargin = (6 * d).toInt() }
                        })
                        col.addView(TextView(ctx).apply {
                            text = "Shortcut"
                            textSize = 11f
                            setTextColor(resolved.accent)
                            gravity = android.view.Gravity.CENTER
                        })
                        shortcutsRow.addView(col)
                    }
                    card.addView(shortcutsRow)
                }
            }
        }

        inner class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val ivIcon: ImageView = view.findViewById(R.id.ivAppGroupIcon)
            private val tvTitle: TextView = view.findViewById(R.id.tvAppGroupTitle)
            private val tvCount: TextView = view.findViewById(R.id.tvAppGroupCount)
            private val ivChevron: ImageView = view.findViewById(R.id.ivAppGroupChevron)

            fun bind(group: AppWidgetGroup) {
                val resolved = com.example.launcherai.ui.SettingsCardStyleHelper.resolve(itemView.context)
                val d = itemView.resources.displayMetrics.density
                itemView.background = com.example.launcherai.ui.SettingsCardStyleHelper.createCardBackground(itemView.context, resolved)
                (itemView.layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
                    marginStart = (16 * d).toInt()
                    marginEnd = (16 * d).toInt()
                    bottomMargin = (10 * d).toInt()
                }
                tvTitle.setTextColor(resolved.textPrimary)
                tvCount.setTextColor(resolved.textSecondary)
                ivChevron.setColorFilter(resolved.accent)
                tvTitle.text = group.appName
                tvCount.text = "${group.widgets.size} ${if (group.widgets.size == 1) "widget" else "widgets"}"

                if (group.appIcon != null) {
                    ivIcon.setImageDrawable(group.appIcon)
                } else {
                    ivIcon.setImageResource(R.drawable.ic_apps_drawer)
                }

                ivChevron.rotation = if (group.isExpanded) 180f else 0f

                itemView.setOnClickListener {
                    if (currentQuery.isNotEmpty()) return@setOnClickListener
                    group.isExpanded = !group.isExpanded
                    submitGroups(appGroups, currentQuery)
                }
            }
        }

        inner class TableRowViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            private val cell1: View = view.findViewById(R.id.cellWidget1)
            private val ivPreview1: ImageView = view.findViewById(R.id.ivWidgetPreview1)
            private val tvLabel1: TextView = view.findViewById(R.id.tvWidgetLabel1)
            private val tvSpan1: TextView = view.findViewById(R.id.tvWidgetSpan1)

            private val cell2: View = view.findViewById(R.id.cellWidget2)
            private val ivPreview2: ImageView = view.findViewById(R.id.ivWidgetPreview2)
            private val tvLabel2: TextView = view.findViewById(R.id.tvWidgetLabel2)
            private val tvSpan2: TextView = view.findViewById(R.id.tvWidgetSpan2)

            fun bind(row: WidgetTableRow) {
                bindCell(cell1, ivPreview1, tvLabel1, tvSpan1, row.firstWidget)

                val second = row.secondWidget
                if (second != null) {
                    cell2.visibility = View.VISIBLE
                    bindCell(cell2, ivPreview2, tvLabel2, tvSpan2, second)
                } else {
                    cell2.visibility = View.GONE
                }
            }

            private fun playNovaBounceAnimation(view: View) {
                val animSet = AnimatorSet()
                val animUpX = ObjectAnimator.ofFloat(view, "scaleX", 1.0f, 1.2f).apply {
                    duration = 200
                    interpolator = DecelerateInterpolator()
                }
                val animUpY = ObjectAnimator.ofFloat(view, "scaleY", 1.0f, 1.2f).apply {
                    duration = 200
                    interpolator = DecelerateInterpolator()
                }
                val animDownX = ObjectAnimator.ofFloat(view, "scaleX", 1.2f, 1.0f).apply {
                    duration = 300
                    interpolator = BounceInterpolator()
                }
                val animDownY = ObjectAnimator.ofFloat(view, "scaleY", 1.2f, 1.0f).apply {
                    duration = 300
                    interpolator = BounceInterpolator()
                }
                animSet.play(animUpX).with(animUpY)
                animSet.play(animDownX).with(animDownY).after(animUpX)
                animSet.start()
            }

            private fun bindCell(
                container: View,
                ivPreview: ImageView,
                tvLabel: TextView,
                tvSpan: TextView,
                widget: WidgetModel
            ) {
                tvLabel.text = widget.label
                tvSpan.text = "${widget.spanX} × ${widget.spanY}"

                if (widget.previewDrawable != null) {
                    ivPreview.setImageDrawable(widget.previewDrawable)
                } else {
                    ivPreview.setImageResource(R.drawable.ic_apps_drawer)
                }

                var downRawX = 0f
                var downRawY = 0f
                container.setOnTouchListener { _, event ->
                    if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                        downRawX = event.rawX
                        downRawY = event.rawY
                    }
                    false
                }

                if (widget.shortcutResolveInfo != null) {
                    container.setOnClickListener {
                        dismiss()
                        onShortcutSelected?.invoke(widget.shortcutResolveInfo)
                    }
                    container.setOnLongClickListener {
                        activeToast?.cancel()
                        if (onStartShortcutDrag != null) {
                            val previewBitmap = DragView.createBitmapFromView(container)
                            startInteractiveShortcutDrag(widget, previewBitmap, null, widget.shortcutResolveInfo, downRawX, downRawY)
                        } else {
                            dismiss()
                            onShortcutSelected?.invoke(widget.shortcutResolveInfo)
                        }
                        true
                    }
                    return
                }

                if (isTapSelectMode) {
                    // TapSelectWidgetsBottomSheet behavior: tap immediately adds to workspace
                    container.setOnClickListener {
                        dismiss()
                        onWidgetSelected(widget)
                    }
                } else {
                    // Standard WidgetsFullSheet (bb.b) behavior:
                    // Tap plays reference scale bounce (k0) and displays instructional Toast
                    container.setOnClickListener {
                        activeToast?.cancel()
                        playNovaBounceAnimation(container)
                        val t = Toast.makeText(container.context, R.string.touch_and_hold_move_widget_toast, Toast.LENGTH_SHORT)
                        t.show()
                        activeToast = t
                    }
                }

                // Long click initiates interactive drag-and-drop placement (g0 / PendingItemDragHelper)
                container.setOnLongClickListener {
                    activeToast?.cancel()
                    if (onStartWidgetDrag != null) {
                        val previewBitmap = DragView.createBitmapFromView(container)
                        startInteractiveWidgetDrag(widget, previewBitmap, downRawX, downRawY)
                    } else {
                        dismiss()
                        onWidgetSelected(widget)
                    }
                    true
                }
            }
        }
    }

    companion object {
        private const val VIEW_TYPE_HEADER = 0
        private const val VIEW_TYPE_TABLE_ROW = 1
        private const val VIEW_TYPE_LAUNCHER_BUILT_IN = 2
    }
}
