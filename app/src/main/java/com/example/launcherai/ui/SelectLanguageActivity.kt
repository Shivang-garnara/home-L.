package com.example.launcherai.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.LanguageItem
import com.example.launcherai.data.appdata.ResolvedStyle
import com.example.launcherai.databinding.ActivitySelectLanguageBinding
import com.example.launcherai.databinding.ItemLanguageOptionBinding

class SelectLanguageActivity : BaseActivity<ActivitySelectLanguageBinding>() {

    override fun shouldRequireInternet(): Boolean = false



    private var hasLanguageSelectionBeenMade = false
    private var isOpenedFromSettings = false
    private var selectedTag: String = ""

    private val languages = listOf(
        LanguageItem("English (US)", "en-US", R.drawable.ic_flag_us),
        LanguageItem("English (UK)", "en-GB", R.drawable.ic_flag_gb),
        LanguageItem("Arabic", "ar", R.drawable.ic_flag_sa),
        LanguageItem("Hindi", "hi", R.drawable.ic_flag_in),
        LanguageItem("Spanish", "es", R.drawable.ic_flag_es),
        LanguageItem("Indonesian", "id", R.drawable.ic_flag_id),
        LanguageItem("French", "fr", R.drawable.ic_flag_fr),
        LanguageItem("Turkish", "tr", R.drawable.ic_flag_tr),
        LanguageItem("Malay", "ms", R.drawable.ic_flag_malay),
        LanguageItem("Gujarati (IN)", "gu", R.drawable.ic_flag_in),
        LanguageItem("Italian", "it", R.drawable.ic_flag_it),
        LanguageItem("Vietnamese", "vi", R.drawable.ic_flag_vn),
        LanguageItem("Marathi (IN)", "mr", R.drawable.ic_flag_in),
        LanguageItem("Bengali (IN)", "bn", R.drawable.ic_flag_bd),
        LanguageItem("Persian", "fa", R.drawable.ic_flag_pe),
        LanguageItem("Romanian", "ro", R.drawable.ic_flag_ro),
        LanguageItem("Urdu", "ur", R.drawable.ic_flag_ur),
//        LanguageItem("Portuguese", "pt", R.drawable.ic_flag_pt),
//        LanguageItem("German", "de", R.drawable.ic_flag_de),
//        LanguageItem("Japanese", "ja", R.drawable.ic_flag_jp),
//        LanguageItem("Korean", "ko", R.drawable.ic_flag_kr),
//        LanguageItem("Chinese", "zh", R.drawable.ic_flag_cn),
//        LanguageItem("Russian", "ru", R.drawable.ic_flag_ru),
//        LanguageItem("Polish", "pl", R.drawable.ic_flag_pl),
//        LanguageItem("Dutch", "nl", R.drawable.ic_flag_nl)
    )

    override fun inflateBinding(inflater: LayoutInflater): ActivitySelectLanguageBinding {
        return ActivitySelectLanguageBinding.inflate(inflater)
    }

    override fun initView(savedInstanceState: Bundle?) {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.btnBack.imageTintList = null
        binding.btnBack.setColorFilter(resolved.accent)

        val isFirstRun = intent.getBooleanExtra("is_first_run", false)
        isOpenedFromSettings = intent.getBooleanExtra("is_from_settings", false) || !isFirstRun

        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        if (isOpenedFromSettings) {
            hasLanguageSelectionBeenMade = true
            selectedTag = prefs.getString(KEY_APP_LANGUAGE, "en-US") ?: "en-US"
            binding.btnBack.visibility = View.VISIBLE
            binding.btnDone.visibility = View.VISIBLE
            binding.layoutAdNativeLarge.visibility = View.GONE
        } else {
            selectedTag = ""
            binding.btnBack.visibility = View.GONE
            binding.btnDone.visibility = View.GONE
            binding.layoutAdNativeLarge.visibility = View.VISIBLE
            AdPresenter.showNativeLanguageOne(this, binding.layoutAdNativeLarge)
        }

        registerBackPressHandler()

        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnDone.setOnClickListener {
            if (selectedTag.isNotEmpty()) {
                prefs.edit().putString(KEY_APP_LANGUAGE, selectedTag).apply()
                val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                if (currentTag != selectedTag) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selectedTag))
                }
                if (!isOpenedFromSettings) {
                    val onboardingIntent = Intent(this, OnboardingActivity::class.java)
                    startActivity(onboardingIntent)
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                }
                finish()
            } else {
                Toast.makeText(this, getString(R.string.please_select_language), Toast.LENGTH_SHORT).show()
            }
        }

        binding.rvLanguages.layoutManager = LinearLayoutManager(this)
        binding.rvLanguages.adapter = LanguageAdapter()
    }

    private fun registerBackPressHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                InterManager.updateCount()
                finish()
            }
        })
    }

    private fun makeRadioDrawable(checked: Boolean, resolved: ResolvedStyle): Drawable {
        val density = resources.displayMetrics.density
        val sizePx = (18 * density).toInt()
        val strokePx = (1.5f * density).toInt().coerceAtLeast(1)
        val cyan = resolved.accent
        val gray = resolved.textSecondary
        val outer = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setSize(sizePx, sizePx)
            setColor(Color.TRANSPARENT)
            setStroke(strokePx, if (checked) cyan else gray)
        }
        if (!checked) return outer
        val inset = (4 * density).toInt()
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

            val resolved = SettingsCardStyleHelper.resolve(this@SelectLanguageActivity)
            b.tvLanguageName.text = item.name
            b.tvLanguageName.setTextColor(resolved.textPrimary)
            b.ivFlag.setImageResource(item.flagRes)
            b.ivFlag.clipToOutline = true
            b.ivFlag.outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }

            val selectedFill = androidx.core.graphics.ColorUtils.blendARGB(
                resolved.cardFill,
                resolved.accent,
                if (resolved.isLight) 0.14f else 0.18f
            )
            b.cardLanguage.setCardBackgroundColor(
                if (isSelected) selectedFill else resolved.cardFill
            )
            b.cardLanguage.strokeColor =
                if (isSelected) resolved.accent else resolved.cardStroke
            b.ivRadio.setImageDrawable(makeRadioDrawable(isSelected, resolved))

            b.cardLanguage.setOnClickListener {
                if (selectedTag != item.tag) {
                    selectedTag = item.tag
                    binding.btnDone.visibility = View.VISIBLE
                    notifyDataSetChanged()

                    if (!hasLanguageSelectionBeenMade && !isOpenedFromSettings) {
                        hasLanguageSelectionBeenMade = true
                        AdPresenter.showNativeLanguageTwo(this@SelectLanguageActivity, binding.layoutAdNativeLarge)
                    }
                }
            }
        }

        override fun getItemCount(): Int = languages.size
    }

    companion object {
        const val KEY_APP_LANGUAGE = "key_app_language"
    }
}
