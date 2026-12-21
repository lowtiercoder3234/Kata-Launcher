package id.minimal.kata.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.minimal.kata.KataApplication
import id.minimal.kata.data.LauncherConfig
import id.minimal.kata.util.L10n
import id.minimal.kata.util.UiUtils
import kotlin.math.ceil

/**
 * Minimalist text-first Widget Picker allowing the user to search and add any
 * installed Android AppWidget to the Kata home widget grid.
 */
class WidgetPickerActivity : AppCompatActivity() {

    private data class WidgetItem(
        val info: AppWidgetProviderInfo,
        val appName: String,
        val widgetLabel: String,
        val defaultCols: Int,
        val defaultRows: Int
    )

    private lateinit var config: LauncherConfig
    private lateinit var l10n: L10n
    private lateinit var typeface: Typeface
    private val allWidgets = mutableListOf<WidgetItem>()
    private val filteredWidgets = mutableListOf<WidgetItem>()
    private lateinit var adapter: PickerAdapter
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = (application as KataApplication).prefs
        config = prefs.getConfig()
        l10n = L10n(config.language)
        typeface = UiUtils.resolveTypeface(config, prefs.customFontFile)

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
                bottomMargin = UiUtils.dp(this@WidgetPickerActivity, 14)
            }
        }

        val backBtn = TextView(this).apply {
            text = "←"
            textSize = 22f
            setTextColor(config.themePreset.textPrimary)
            setPadding(0, UiUtils.dp(this@WidgetPickerActivity, 4), UiUtils.dp(this@WidgetPickerActivity, 14), UiUtils.dp(this@WidgetPickerActivity, 4))
            setOnClickListener { finish() }
        }

        val title = TextView(this).apply {
            text = l10n.widgetPickerTitle
            this.typeface = this@WidgetPickerActivity.typeface
            textSize = 22f
            setTextColor(config.themePreset.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        header.addView(backBtn)
        header.addView(title)
        root.addView(header)

        val searchInput = EditText(this).apply {
            hint = l10n.widgetSearchHint
            this.typeface = this@WidgetPickerActivity.typeface
            textSize = 15f
            setTextColor(config.themePreset.textPrimary)
            setHintTextColor(UiUtils.resolveSecondaryText(config))
            isSingleLine = true
            background = UiUtils.roundedBg(
                fillColor = config.themePreset.surfaceColor,
                radiusDp = 12f,
                context = this@WidgetPickerActivity,
                strokeColor = config.themePreset.dividerColor
            )
            val hp = UiUtils.dp(this@WidgetPickerActivity, 14)
            val vp = UiUtils.dp(this@WidgetPickerActivity, 12)
            setPadding(hp, vp, hp, vp)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiUtils.dp(this@WidgetPickerActivity, 12)
            }
        }
        root.addView(searchInput)

        emptyView = TextView(this).apply {
            text = l10n.noWidgetsFound
            this.typeface = this@WidgetPickerActivity.typeface
            textSize = 14f
            setTextColor(UiUtils.resolveSecondaryText(config))
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, UiUtils.dp(this@WidgetPickerActivity, 32), 0, 0)
        }
        root.addView(emptyView)

        val recycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@WidgetPickerActivity)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        adapter = PickerAdapter()
        recycler.adapter = adapter
        root.addView(recycler)

        setContentView(root)
        loadInstalledWidgets()

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadInstalledWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val pm = packageManager
        val providers = try {
            manager.installedProviders
        } catch (_: Exception) {
            emptyList()
        }

        val gridCols = config.widgetGridColumns.coerceIn(2, 6)
        val rowHeightDp = config.widgetRowHeightDp.coerceAtLeast(48)

        allWidgets.clear()
        providers.forEach { info ->
            val appName = try {
                val ai = pm.getApplicationInfo(info.provider.packageName, 0)
                pm.getApplicationLabel(ai).toString()
            } catch (_: Exception) {
                info.provider.packageName
            }
            val label = try {
                info.loadLabel(pm)?.trim().orEmpty()
            } catch (_: Exception) {
                ""
            }.ifEmpty { appName }

            val cols = ceil(info.minWidth.toFloat() / (resources.displayMetrics.density * 72f))
                .toInt()
                .coerceIn(1, gridCols)
            val rows = ceil(info.minHeight.toFloat() / (resources.displayMetrics.density * rowHeightDp.toFloat()))
                .toInt()
                .coerceIn(1, 5)

            allWidgets.add(
                WidgetItem(
                    info = info,
                    appName = appName,
                    widgetLabel = label,
                    defaultCols = if (info.minWidth <= 0) gridCols else cols,
                    defaultRows = rows
                )
            )
        }

        allWidgets.sortWith(compareBy({ it.appName.lowercase() }, { it.widgetLabel.lowercase() }))
        filter("")
    }

    private fun filter(query: String) {
        val q = query.trim().lowercase()
        filteredWidgets.clear()
        if (q.isEmpty()) {
            filteredWidgets.addAll(allWidgets)
        } else {
            filteredWidgets.addAll(
                allWidgets.filter {
                    it.appName.lowercase().contains(q) || it.widgetLabel.lowercase().contains(q)
                }
            )
        }
        emptyView.visibility = if (filteredWidgets.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    private inner class PickerAdapter : RecyclerView.Adapter<PickerAdapter.VH>() {

        inner class VH(
            val root: LinearLayout,
            val appTv: TextView,
            val labelTv: TextView,
            val sizeTv: TextView
        ) : RecyclerView.ViewHolder(root)

        override fun getItemCount(): Int = filteredWidgets.size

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
            UiUtils.applyPressRippleFallback(row, config.themePreset.dividerColor)

            val textCol = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val labelTv = TextView(ctx).apply {
                typeface = this@WidgetPickerActivity.typeface
                textSize = 16f
                setTextColor(config.themePreset.textPrimary)
            }
            val appTv = TextView(ctx).apply {
                typeface = this@WidgetPickerActivity.typeface
                textSize = 12f
                setTextColor(UiUtils.resolveSecondaryText(config))
            }
            textCol.addView(labelTv)
            textCol.addView(appTv)

            val sizeTv = TextView(ctx).apply {
                typeface = this@WidgetPickerActivity.typeface
                textSize = 12f
                setTextColor(config.accentColor)
                val hp = UiUtils.dp(ctx, 10)
                val vp = UiUtils.dp(ctx, 5)
                setPadding(hp, vp, hp, vp)
                background = UiUtils.roundedBg(
                    fillColor = config.themePreset.surfaceColor,
                    radiusDp = 8f,
                    context = ctx,
                    strokeColor = config.themePreset.dividerColor
                )
            }

            row.addView(textCol)
            row.addView(sizeTv)
            return VH(row, appTv, labelTv, sizeTv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = filteredWidgets[position]
            holder.labelTv.text = item.widgetLabel
            holder.appTv.text = item.appName
            holder.sizeTv.text = "${item.defaultCols}×${item.defaultRows}"
            holder.root.setOnClickListener {
                val data = Intent().apply {
                    putExtra(EXTRA_PROVIDER_INFO, item.info)
                    putExtra(EXTRA_DEFAULT_COLS, item.defaultCols)
                    putExtra(EXTRA_DEFAULT_ROWS, item.defaultRows)
                }
                setResult(Activity.RESULT_OK, data)
                finish()
            }
        }
    }

    companion object {
        const val EXTRA_PROVIDER_INFO = "provider_info"
        const val EXTRA_DEFAULT_COLS = "default_cols"
        const val EXTRA_DEFAULT_ROWS = "default_rows"
    }
}
