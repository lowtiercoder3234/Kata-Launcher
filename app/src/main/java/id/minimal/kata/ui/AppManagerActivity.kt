package id.minimal.kata.ui

import android.app.AlertDialog
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.minimal.kata.KataApplication
import id.minimal.kata.data.AppEntry
import id.minimal.kata.data.AppRepository
import id.minimal.kata.data.LauncherConfig
import id.minimal.kata.data.LauncherPreferences
import id.minimal.kata.util.L10n
import id.minimal.kata.util.UiUtils

/**
 * Simple minimalist manager screen for Hidden Apps, Custom App Labels, and Favorites.
 */
class AppManagerActivity : AppCompatActivity() {

    private lateinit var prefs: LauncherPreferences
    private lateinit var repo: AppRepository
    private lateinit var config: LauncherConfig
    private lateinit var l10n: L10n
    private lateinit var typeface: Typeface
    private var mode: String = MODE_HIDDEN

    private val entries = mutableListOf<AppEntry>()
    private lateinit var adapter: ManagerAdapter
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = (application as KataApplication).prefs
        repo = AppRepository(this, prefs)
        config = prefs.getConfig()
        l10n = L10n(config.language)
        typeface = UiUtils.resolveTypeface(config, prefs.customFontFile)
        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_HIDDEN

        val bgColor = if (config.themePreset.usesWallpaper) 0xFF0E0E10.toInt() else config.themePreset.bgColor
        window.decorView.setBackgroundColor(bgColor)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = config.themePreset.isLight
            isAppearanceLightNavigationBars = config.themePreset.isLight
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val padH = UiUtils.dp(this, 24)
            v.setPadding(padH + bars.left, bars.top + UiUtils.dp(this, 16), padH + bars.right, bars.bottom)
            insets
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiUtils.dp(this@AppManagerActivity, 14)
            }
        }

        val backBtn = TextView(this).apply {
            text = "←"
            textSize = 22f
            setTextColor(config.themePreset.textPrimary)
            setPadding(0, UiUtils.dp(this@AppManagerActivity, 4), UiUtils.dp(this@AppManagerActivity, 14), UiUtils.dp(this@AppManagerActivity, 4))
            setOnClickListener { finish() }
        }

        val title = TextView(this).apply {
            text = when (mode) {
                MODE_RENAMED -> l10n.managerRenamedTitle
                MODE_FAVORITES -> l10n.managerFavoritesTitle
                else -> l10n.managerHiddenTitle
            }
            this.typeface = this@AppManagerActivity.typeface
            textSize = 22f
            setTextColor(config.themePreset.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(backBtn)
        header.addView(title)

        if (mode == MODE_RENAMED) {
            val resetAll = TextView(this).apply {
                text = l10n.reset
                textSize = 13f
                setTextColor(config.accentColor)
                setOnClickListener {
                    AlertDialog.Builder(this@AppManagerActivity)
                        .setTitle(l10n.managerResetAllLabels)
                        .setPositiveButton(l10n.reset) { _, _ ->
                            prefs.getCustomLabels().keys.forEach { prefs.setCustomLabel(it, null) }
                            reload()
                        }
                        .setNegativeButton(l10n.cancel, null)
                        .show()
                }
            }
            header.addView(resetAll)
        }

        root.addView(header)

        emptyView = TextView(this).apply {
            text = l10n.managerEmpty
            this.typeface = this@AppManagerActivity.typeface
            textSize = 14f
            setTextColor(UiUtils.resolveSecondaryText(config))
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, UiUtils.dp(this@AppManagerActivity, 40), 0, 0)
        }
        root.addView(emptyView)

        val recycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@AppManagerActivity)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        adapter = ManagerAdapter()
        recycler.adapter = adapter
        root.addView(recycler)

        setContentView(root)
        reload()
    }

    private fun reload() {
        val all = repo.loadAllApps()
        entries.clear()
        when (mode) {
            MODE_HIDDEN -> entries.addAll(all.filter { it.isHidden })
            MODE_RENAMED -> {
                val labels = prefs.getCustomLabels()
                entries.addAll(all.filter { labels.containsKey(it.componentKey) })
            }
            MODE_FAVORITES -> {
                val favs = prefs.getFavorites()
                entries.addAll(favs.mapNotNull { key -> all.firstOrNull { it.componentKey == key } })
            }
        }
        emptyView.visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    private inner class ManagerAdapter : RecyclerView.Adapter<ManagerAdapter.VH>() {

        inner class VH(
            val root: LinearLayout,
            val titleTv: TextView,
            val subTv: TextView,
            val actionTv: TextView
        ) : RecyclerView.ViewHolder(root)

        override fun getItemCount(): Int = entries.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                val vp = UiUtils.dp(ctx, 14)
                setPadding(0, vp, 0, vp)
            }
            val textCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val titleTv = TextView(ctx).apply {
                typeface = this@AppManagerActivity.typeface
                textSize = 17f
                setTextColor(config.themePreset.textPrimary)
            }
            val subTv = TextView(ctx).apply {
                typeface = this@AppManagerActivity.typeface
                textSize = 12f
                setTextColor(UiUtils.resolveSecondaryText(config))
            }
            textCol.addView(titleTv)
            textCol.addView(subTv)

            val actionTv = TextView(ctx).apply {
                typeface = this@AppManagerActivity.typeface
                textSize = 13f
                setTextColor(config.accentColor)
                val hp = UiUtils.dp(ctx, 12)
                val vp = UiUtils.dp(ctx, 6)
                setPadding(hp, vp, hp, vp)
                background = UiUtils.roundedBg(
                    fillColor = config.themePreset.surfaceColor,
                    radiusDp = 8f,
                    context = ctx,
                    strokeColor = config.themePreset.dividerColor
                )
            }

            row.addView(textCol)
            row.addView(actionTv)
            return VH(row, titleTv, subTv, actionTv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val entry = entries[position]
            holder.titleTv.text = entry.displayLabel
            holder.subTv.text = if (mode == MODE_RENAMED) entry.originalLabel else entry.packageName
            holder.actionTv.text = when (mode) {
                MODE_HIDDEN -> l10n.unhideApp
                MODE_RENAMED -> l10n.reset
                MODE_FAVORITES -> "×"
                else -> l10n.reset
            }
            holder.actionTv.setOnClickListener {
                when (mode) {
                    MODE_HIDDEN -> prefs.setAppHidden(entry.componentKey, false)
                    MODE_RENAMED -> prefs.setCustomLabel(entry.componentKey, null)
                    MODE_FAVORITES -> prefs.toggleFavorite(entry.componentKey)
                }
                reload()
            }
        }
    }

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_HIDDEN = "hidden"
        const val MODE_RENAMED = "renamed"
        const val MODE_FAVORITES = "favorites"
    }
}
