package com.example.launcherai.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivitySelectLanguageBinding
import com.example.launcherai.databinding.ItemLanguageOptionBinding

class SelectLanguageActivity : AppCompatActivity() {

    data class LanguageItem(
        val name: String,
        val tag: String,
        val flagRes: Int
    )

    private lateinit var binding: ActivitySelectLanguageBinding
    private var selectedTag: String = "en-US"

    private val languages = listOf(
        LanguageItem("English (US)", "en-US", R.drawable.ic_flag_us),
        LanguageItem("English (UK)", "en-GB", R.drawable.ic_flag_gb),
        LanguageItem("Arabic", "ar", R.drawable.ic_flag_sa),
        LanguageItem("Hindi", "hi", R.drawable.ic_flag_in),
        LanguageItem("Spanish", "es", R.drawable.ic_flag_es),
        LanguageItem("Indonesian", "id", R.drawable.ic_flag_id),
        LanguageItem("French", "fr", R.drawable.ic_flag_fr),
        LanguageItem("Turkish", "tr", R.drawable.ic_flag_tr),
        LanguageItem("Gujarati (IN)", "gu", R.drawable.ic_flag_in),
        LanguageItem("Italian", "it", R.drawable.ic_flag_it),
        LanguageItem("Vietnamese", "vi", R.drawable.ic_flag_vn),
        LanguageItem("Marathi (IN)", "mr", R.drawable.ic_flag_in),
        LanguageItem("Bengali (IN)", "bn", R.drawable.ic_flag_bd),
        LanguageItem("Portuguese", "pt", R.drawable.ic_flag_pt),
        LanguageItem("German", "de", R.drawable.ic_flag_de),
        LanguageItem("Japanese", "ja", R.drawable.ic_flag_jp),
        LanguageItem("Korean", "ko", R.drawable.ic_flag_kr),
        LanguageItem("Chinese", "zh", R.drawable.ic_flag_cn),
        LanguageItem("Russian", "ru", R.drawable.ic_flag_ru),
        LanguageItem("Polish", "pl", R.drawable.ic_flag_pl),
        LanguageItem("Dutch", "nl", R.drawable.ic_flag_nl)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySelectLanguageBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val bgDark = Color.parseColor("#0B0D12")
        window.statusBarColor = bgDark
        window.navigationBarColor = bgDark
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        selectedTag = prefs.getString(KEY_APP_LANGUAGE, "en-US") ?: "en-US"

        binding.btnBack.setOnClickListener { finish() }
        binding.btnDone.setOnClickListener {
            prefs.edit().putString(KEY_APP_LANGUAGE, selectedTag).apply()
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selectedTag))
            finish()
        }

        binding.rvLanguages.layoutManager = LinearLayoutManager(this)
        val adapter = LanguageAdapter()
        binding.rvLanguages.adapter = adapter
    }

    private fun makeRadioDrawable(checked: Boolean): Drawable {
        val density = resources.displayMetrics.density
        val sizePx = (22 * density).toInt()
        val strokePx = (1.5f * density).toInt().coerceAtLeast(1)
        val cyan = Color.parseColor("#06B6D4")
        val gray = Color.parseColor("#AEAEAE")
        val outer = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setSize(sizePx, sizePx)
            setColor(Color.TRANSPARENT)
            setStroke(strokePx, if (checked) cyan else gray)
        }
        if (!checked) return outer
        val inset = (5 * density).toInt()
        val inner = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(cyan)
        }
        return LayerDrawable(arrayOf(outer, inner)).apply {
            setLayerInset(1, inset, inset, inset, inset)
        }
    }

    inner class LanguageAdapter : RecyclerView.Adapter<LanguageAdapter.VH>() {

        inner class VH(val itemBinding: ItemLanguageOptionBinding) :
            RecyclerView.ViewHolder(itemBinding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val itemBinding = ItemLanguageOptionBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return VH(itemBinding)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = languages[position]
            val isSelected = item.tag == selectedTag
            val b = holder.itemBinding

            b.tvLanguageName.text = item.name
            b.ivFlag.setImageResource(item.flagRes)
            b.ivFlag.clipToOutline = true
            b.ivFlag.outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }

            b.cardLanguage.setCardBackgroundColor(
                Color.parseColor(if (isSelected) "#0B1E25" else "#1B1E27")
            )
            b.cardLanguage.strokeColor =
                Color.parseColor(if (isSelected) "#06B6D4" else "#2B2D36")
            b.ivRadio.setImageDrawable(makeRadioDrawable(isSelected))

            b.cardLanguage.setOnClickListener {
                if (selectedTag != item.tag) {
                    selectedTag = item.tag
                    notifyDataSetChanged()
                }
            }
        }

        override fun getItemCount(): Int = languages.size
    }

    companion object {
        const val KEY_APP_LANGUAGE = "key_app_language"
    }
}
