package id.minimal.kata.ui

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import id.minimal.kata.KataApplication
import id.minimal.kata.data.AccentPreset
import id.minimal.kata.data.AppLanguage
import id.minimal.kata.data.DefaultPageOption
import id.minimal.kata.data.FontFamilyOption
import id.minimal.kata.data.FontWeightOption
import id.minimal.kata.data.LauncherConfig
import id.minimal.kata.data.LauncherPreferences
import id.minimal.kata.data.SearchPosition
import id.minimal.kata.data.SwipeOrientation
import id.minimal.kata.data.TextAlignOption
import id.minimal.kata.data.TextCaseOption
import id.minimal.kata.data.ThemePreset
import id.minimal.kata.util.L10n
import id.minimal.kata.util.UiUtils
import java.io.FileOutputStream

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: LauncherPreferences
    private lateinit var config: LauncherConfig
    private lateinit var l10n: L10n
    private lateinit var typeface: Typeface

    private lateinit var rootLayout: LinearLayout
    private lateinit var scrollView: ScrollView
    private lateinit var contentList: LinearLayout

    private val fontPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) importCustomFont(uri)
    }

    private val exportConfigLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(prefs.exportToJson().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, l10n.exportSuccess, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, l10n.importError, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val importConfigLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                if (text != null && prefs.importFromJson(text)) {
                    Toast.makeText(this, l10n.importSuccess, Toast.LENGTH_SHORT).show()
                    rebuildScreen(preserveScroll = false)
                } else {
                    Toast.makeText(this, l10n.importError, Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(this, l10n.importError, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        prefs = (application as KataApplication).prefs

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scrollView = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        contentList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val bottom = UiUtils.dp(this@SettingsActivity, 40)
            setPadding(0, 0, 0, bottom)
        }
        scrollView.addView(contentList)
        rootLayout.addView(scrollView)

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val padH = UiUtils.dp(this, 22)
            v.setPadding(padH + bars.left, bars.top + UiUtils.dp(this, 12), padH + bars.right, bars.bottom)
            insets
        }

        setContentView(rootLayout)
        rebuildScreen(preserveScroll = false)
    }

    private fun update(transform: (LauncherConfig) -> LauncherConfig) {
        prefs.updateConfig(transform)
        rebuildScreen(preserveScroll = true)
    }

    private fun rebuildScreen(preserveScroll: Boolean) {
        val scrollY = if (preserveScroll) scrollView.scrollY else 0
        config = prefs.getConfig()
        l10n = L10n(config.language)
        typeface = UiUtils.resolveTypeface(config, prefs.customFontFile)

        val bgColor = if (config.themePreset.usesWallpaper) 0xFF0E0E10.toInt() else config.themePreset.bgColor
        rootLayout.setBackgroundColor(bgColor)
        window.decorView.setBackgroundColor(bgColor)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = config.themePreset.isLight
            isAppearanceLightNavigationBars = config.themePreset.isLight
        }

        // Rebuild fixed header + scrollable content
        while (rootLayout.childCount > 1) rootLayout.removeViewAt(0)
        rootLayout.addView(buildHeader(), 0)

        contentList.removeAllViews()
        contentList.addView(buildLivePreviewCard())

        // --- SECTION: LAYOUT ---
        addSectionHeader(l10n.sectionLayout)
        addChoiceRow(
            title = l10n.defaultPage,
            value = label(config.defaultPage.labelId, config.defaultPage.labelEn),
            options = DefaultPageOption.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = DefaultPageOption.entries.indexOf(config.defaultPage)
        ) { idx ->
            update { it.copy(defaultPage = DefaultPageOption.entries[idx]) }
        }
        addChoiceRow(
            title = l10n.swipeDirection,
            value = label(config.swipeOrientation.labelId, config.swipeOrientation.labelEn),
            options = SwipeOrientation.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = SwipeOrientation.entries.indexOf(config.swipeOrientation)
        ) { idx ->
            update { it.copy(swipeOrientation = SwipeOrientation.entries[idx]) }
        }
        addToggleRow(l10n.showPageIndicator, null, config.showPageIndicator) { checked ->
            update { it.copy(showPageIndicator = checked) }
        }
        addToggleRow(l10n.showStatusBar, null, config.showStatusBar) { checked ->
            update { it.copy(showStatusBar = checked) }
        }
        addToggleRow(l10n.showClock, null, config.showClockHeader) { checked ->
            update { it.copy(showClockHeader = checked) }
        }
        if (config.showClockHeader) {
            addToggleRow(l10n.use24h, null, config.use24HourClock) { checked ->
                update { it.copy(use24HourClock = checked) }
            }
            addToggleRow(l10n.showDate, null, config.showDate) { checked ->
                update { it.copy(showDate = checked) }
            }
        }
        addToggleRow(l10n.showFavorites, null, config.showFavoritesOnHome) { checked ->
            update { it.copy(showFavoritesOnHome = checked) }
        }
        if (config.showFavoritesOnHome) {
            addToggleRow(l10n.favoritesOrientation, null, config.favoritesHorizontal) { checked ->
                update { it.copy(favoritesHorizontal = checked) }
            }
        }
        addToggleRow(l10n.showSettingsBtn, l10n.showSettingsBtnDesc, config.showSettingsButton) { checked ->
            update { it.copy(showSettingsButton = checked) }
        }
        addToggleRow(l10n.showWidgetHint, null, config.showWidgetEmptyHint) { checked ->
            update { it.copy(showWidgetEmptyHint = checked) }
        }
        addSliderRow(
            title = l10n.padHorizontal,
            valueText = "${config.screenPaddingHorizontalDp} dp",
            min = 8,
            max = 48,
            current = config.screenPaddingHorizontalDp,
            valueFormatter = { "$it dp" }
        ) { value ->
            update { it.copy(screenPaddingHorizontalDp = value) }
        }
        addSliderRow(
            title = l10n.padVertical,
            valueText = "${config.screenPaddingVerticalDp} dp",
            min = 8,
            max = 48,
            current = config.screenPaddingVerticalDp,
            valueFormatter = { "$it dp" }
        ) { value ->
            update { it.copy(screenPaddingVerticalDp = value) }
        }

        // --- SECTION: APP GRID & LIST ---
        addSectionHeader(l10n.sectionGrid)
        addChoiceRow(
            title = l10n.appColumns,
            value = "${config.appGridColumns} ${l10n.colSuffix}",
            options = (1..4).map { "$it ${l10n.colSuffix}" },
            selectedIndex = config.appGridColumns - 1
        ) { idx ->
            update { it.copy(appGridColumns = idx + 1) }
        }
        addSliderRow(
            title = l10n.appRowSpacing,
            valueText = "${config.appRowSpacingDp} dp",
            min = 0,
            max = 36,
            current = config.appRowSpacingDp,
            valueFormatter = { "$it dp" }
        ) { value ->
            update { it.copy(appRowSpacingDp = value) }
        }
        if (config.appGridColumns > 1) {
            addSliderRow(
                title = l10n.appColSpacing,
                valueText = "${config.appColSpacingDp} dp",
                min = 0,
                max = 28,
                current = config.appColSpacingDp,
                valueFormatter = { "$it dp" }
            ) { value ->
                update { it.copy(appColSpacingDp = value) }
            }
        } else {
            addToggleRow(l10n.alphaHeaders, null, config.showAlphaHeaders) { checked ->
                update { it.copy(showAlphaHeaders = checked) }
            }
            addToggleRow(l10n.appDividers, null, config.showAppDividers) { checked ->
                update { it.copy(showAppDividers = checked) }
            }
        }
        addChoiceRow(
            title = l10n.searchPos,
            value = label(config.searchPosition.labelId, config.searchPosition.labelEn),
            options = SearchPosition.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = SearchPosition.entries.indexOf(config.searchPosition)
        ) { idx ->
            update { it.copy(searchPosition = SearchPosition.entries[idx]) }
        }
        addToggleRow(l10n.alphaScroller, null, config.showAlphaScroller) { checked ->
            update { it.copy(showAlphaScroller = checked) }
        }
        addToggleRow(l10n.autoLaunchSingle, null, config.autoLaunchSingleMatch) { checked ->
            update { it.copy(autoLaunchSingleMatch = checked) }
        }
        addToggleRow(l10n.autoFocusSearch, null, config.autoFocusSearchOnSwipe) { checked ->
            update { it.copy(autoFocusSearchOnSwipe = checked) }
        }

        // --- SECTION: WIDGET GRID ---
        addSectionHeader(l10n.sectionWidgetGrid)
        addChoiceRow(
            title = l10n.widgetColumns,
            value = "${config.widgetGridColumns} ${l10n.colSuffix}",
            options = (2..6).map { "$it ${l10n.colSuffix}" },
            selectedIndex = (config.widgetGridColumns - 2).coerceIn(0, 4)
        ) { idx ->
            update { it.copy(widgetGridColumns = idx + 2) }
        }
        addSliderRow(
            title = l10n.widgetRowHeight,
            valueText = "${config.widgetRowHeightDp} dp",
            min = 48,
            max = 128,
            current = config.widgetRowHeightDp,
            valueFormatter = { "$it dp" }
        ) { value ->
            update { it.copy(widgetRowHeightDp = value) }
        }
        addSliderRow(
            title = l10n.widgetGap,
            valueText = "${config.widgetGapDp} dp",
            min = 0,
            max = 28,
            current = config.widgetGapDp,
            valueFormatter = { "$it dp" }
        ) { value ->
            update { it.copy(widgetGapDp = value) }
        }

        // --- SECTION: TYPOGRAPHY ---
        addSectionHeader(l10n.sectionTypography)
        addChoiceRow(
            title = l10n.fontFamily,
            value = label(config.fontFamily.labelId, config.fontFamily.labelEn),
            options = FontFamilyOption.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = FontFamilyOption.entries.indexOf(config.fontFamily)
        ) { idx ->
            val selected = FontFamilyOption.entries[idx]
            if (selected == FontFamilyOption.CUSTOM && !prefs.customFontFile.exists()) {
                fontPickerLauncher.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-opentype", "*/*"))
            } else {
                update { it.copy(fontFamily = selected) }
            }
        }
        val fontSub = if (prefs.customFontFile.exists() && config.customFontName.isNotEmpty()) {
            "${l10n.customFontActive}: ${config.customFontName}"
        } else {
            l10n.customFontNone
        }
        addActionRow(l10n.pickCustomFont, fontSub) {
            fontPickerLauncher.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-opentype", "*/*"))
        }
        addChoiceRow(
            title = l10n.fontWeight,
            value = label(config.fontWeight.labelId, config.fontWeight.labelEn),
            options = FontWeightOption.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = FontWeightOption.entries.indexOf(config.fontWeight)
        ) { idx ->
            update { it.copy(fontWeight = FontWeightOption.entries[idx]) }
        }
        addSliderRow(
            title = l10n.appTextSize,
            valueText = "${config.appTextSizeSp} sp",
            min = 12,
            max = 34,
            current = config.appTextSizeSp,
            valueFormatter = { "$it sp" }
        ) { value ->
            update { it.copy(appTextSizeSp = value) }
        }
        addSliderRow(
            title = l10n.clockTextSize,
            valueText = "${config.clockTextSizeSp} sp",
            min = 28,
            max = 84,
            current = config.clockTextSizeSp,
            valueFormatter = { "$it sp" }
        ) { value ->
            update { it.copy(clockTextSizeSp = value) }
        }
        addSliderRow(
            title = l10n.letterSpacing,
            valueText = String.format("%.2f em", config.letterSpacingEm),
            min = -5,
            max = 30,
            current = config.letterSpacingPercent,
            valueFormatter = { String.format("%.2f em", it / 100f) }
        ) { value ->
            update { it.copy(letterSpacingPercent = value) }
        }
        addChoiceRow(
            title = l10n.textCase,
            value = label(config.textCase.labelId, config.textCase.labelEn),
            options = TextCaseOption.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = TextCaseOption.entries.indexOf(config.textCase)
        ) { idx ->
            update { it.copy(textCase = TextCaseOption.entries[idx]) }
        }
        addChoiceRow(
            title = l10n.textAlign,
            value = label(config.textAlign.labelId, config.textAlign.labelEn),
            options = TextAlignOption.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = TextAlignOption.entries.indexOf(config.textAlign)
        ) { idx ->
            update { it.copy(textAlign = TextAlignOption.entries[idx]) }
        }
        addSliderRow(
            title = l10n.secondaryOpacity,
            valueText = "${config.secondaryOpacityPercent}%",
            min = 35,
            max = 100,
            current = config.secondaryOpacityPercent,
            valueFormatter = { "$it%" }
        ) { value ->
            update { it.copy(secondaryOpacityPercent = value) }
        }

        // --- SECTION: THEME & COLORS ---
        addSectionHeader(l10n.sectionTheme)
        addChoiceRow(
            title = l10n.themePreset,
            value = label(config.themePreset.labelId, config.themePreset.labelEn),
            options = ThemePreset.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = ThemePreset.entries.indexOf(config.themePreset)
        ) { idx ->
            update { it.copy(themePreset = ThemePreset.entries[idx]) }
        }
        addChoiceRow(
            title = l10n.accentPreset,
            value = label(config.accentPreset.labelId, config.accentPreset.labelEn),
            options = AccentPreset.entries.map { label(it.labelId, it.labelEn) },
            selectedIndex = AccentPreset.entries.indexOf(config.accentPreset)
        ) { idx ->
            update { it.copy(accentPreset = AccentPreset.entries[idx]) }
        }
        if (config.themePreset.usesWallpaper) {
            addSliderRow(
                title = l10n.wallpaperScrim,
                valueText = "${config.wallpaperScrimPercent}%",
                min = 0,
                max = 90,
                current = config.wallpaperScrimPercent,
                valueFormatter = { "$it%" }
            ) { value ->
                update { it.copy(wallpaperScrimPercent = value) }
            }
        }

        // --- SECTION: MANAGE CONTENT ---
        addSectionHeader(l10n.sectionManage)
        addActionRow(l10n.manageAddWidget, "${prefs.getPlacedWidgets().size} widget") {
            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_WIDGET_PICKER, true)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
        }
        addActionRow(l10n.manageFavorites, "${prefs.getFavorites().size}") {
            startActivity(Intent(this, AppManagerActivity::class.java).putExtra(AppManagerActivity.EXTRA_MODE, AppManagerActivity.MODE_FAVORITES))
        }
        addActionRow(l10n.manageHidden, "${prefs.getHiddenApps().size}") {
            startActivity(Intent(this, AppManagerActivity::class.java).putExtra(AppManagerActivity.EXTRA_MODE, AppManagerActivity.MODE_HIDDEN))
        }
        addActionRow(l10n.manageRenamed, "${prefs.getCustomLabels().size}") {
            startActivity(Intent(this, AppManagerActivity::class.java).putExtra(AppManagerActivity.EXTRA_MODE, AppManagerActivity.MODE_RENAMED))
        }
        addActionRow(l10n.manageClearWidgets, null, destructive = true) {
            AlertDialog.Builder(this)
                .setMessage(l10n.clearWidgetsConfirm)
                .setPositiveButton(l10n.removeWidget) { _, _ ->
                    prefs.savePlacedWidgets(emptyList())
                    Toast.makeText(this, l10n.widgetsCleared, Toast.LENGTH_SHORT).show()
                    rebuildScreen(preserveScroll = true)
                }
                .setNegativeButton(l10n.cancel, null)
                .show()
        }

        // --- SECTION: SYSTEM & BACKUP ---
        addSectionHeader(l10n.sectionSystem)
        addActionRow(l10n.setDefaultLauncher, null) {
            openHomeRoleSettings()
        }
        addChoiceRow(
            title = l10n.languageLabel,
            value = config.language.label,
            options = AppLanguage.entries.map { it.label },
            selectedIndex = AppLanguage.entries.indexOf(config.language)
        ) { idx ->
            update { it.copy(language = AppLanguage.entries[idx]) }
        }
        addActionRow(l10n.exportConfig, null) {
            exportConfigLauncher.launch("kata-launcher-config.json")
        }
        addActionRow(l10n.importConfig, null) {
            importConfigLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }
        addActionRow(l10n.resetAll, null, destructive = true) {
            AlertDialog.Builder(this)
                .setTitle(l10n.resetAll)
                .setMessage(l10n.resetConfirm)
                .setPositiveButton(l10n.reset) { _, _ ->
                    prefs.resetAllKeepWidgets()
                    UiUtils.invalidateCustomFontCache()
                    Toast.makeText(this, l10n.resetDone, Toast.LENGTH_SHORT).show()
                    rebuildScreen(preserveScroll = false)
                }
                .setNegativeButton(l10n.cancel, null)
                .show()
        }

        // Version footer
        val footer = TextView(this).apply {
            text = "Kata Launcher · v1.0.0"
            this.typeface = this@SettingsActivity.typeface
            textSize = 12f
            setTextColor(UiUtils.resolveSecondaryText(config))
            gravity = Gravity.CENTER
            setPadding(0, UiUtils.dp(this@SettingsActivity, 24), 0, UiUtils.dp(this@SettingsActivity, 8))
        }
        contentList.addView(footer)

        if (preserveScroll) {
            scrollView.post { scrollView.scrollTo(0, scrollY) }
        }
    }

    private fun buildHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiUtils.dp(this@SettingsActivity, 12)
            }
        }

        val backBtn = TextView(this).apply {
            text = "←"
            textSize = 22f
            setTextColor(config.themePreset.textPrimary)
            setPadding(0, UiUtils.dp(this@SettingsActivity, 6), UiUtils.dp(this@SettingsActivity, 14), UiUtils.dp(this@SettingsActivity, 6))
            setOnClickListener { finish() }
        }

        val titleTv = TextView(this).apply {
            text = l10n.settingsTitle
            this.typeface = this@SettingsActivity.typeface
            textSize = 24f
            setTextColor(config.themePreset.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        header.addView(backBtn)
        header.addView(titleTv)
        return header
    }

    private fun buildLivePreviewCard(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = UiUtils.dp(this@SettingsActivity, 16)
            setPadding(p, p, p, p)
            background = UiUtils.roundedBg(
                fillColor = config.themePreset.surfaceColor,
                radiusDp = 14f,
                context = this@SettingsActivity,
                strokeColor = config.themePreset.dividerColor
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = UiUtils.dp(this@SettingsActivity, 8)
            }
        }

        val caption = TextView(this).apply {
            text = l10n.previewTitle.uppercase()
            textSize = 10.5f
            letterSpacing = 0.14f
            setTextColor(config.accentColor)
            setPadding(0, 0, 0, UiUtils.dp(this@SettingsActivity, 8))
        }
        card.addView(caption)

        if (config.showClockHeader) {
            val clockSample = TextView(this).apply {
                text = if (config.use24HourClock) "09:41" else "9:41"
                UiUtils.applyTypography(this, config, typeface, (config.clockTextSizeSp * 0.58f).coerceIn(22f, 40f))
                gravity = config.textAlign.gravity
                setPadding(0, 0, 0, UiUtils.dp(this@SettingsActivity, 6))
            }
            card.addView(clockSample)
        }

        val cols = config.appGridColumns.coerceIn(1, 4)
        val samples = l10n.previewSampleApps
        var idx = 0
        while (idx < samples.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            for (c in 0 until cols) {
                val sampleText = samples.getOrNull(idx)
                val tv = TextView(this).apply {
                    text = if (sampleText != null) config.textCase.transform(sampleText) else ""
                    UiUtils.applyTypography(this, config, typeface, config.appTextSizeSp.toFloat())
                    gravity = config.textAlign.gravity
                    maxLines = 1
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    val vp = UiUtils.dp(this@SettingsActivity, (config.appRowSpacingDp / 4).coerceIn(2, 8))
                    setPadding(0, vp, UiUtils.dp(this@SettingsActivity, 6), vp)
                }
                row.addView(tv)
                idx++
            }
            card.addView(row)
            if (config.showAppDividers && cols == 1 && idx < samples.size) {
                card.addView(View(this).apply {
                    setBackgroundColor(config.themePreset.dividerColor)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                })
            }
        }
        return card
    }

    private fun addSectionHeader(text: String) {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 11.5f
            letterSpacing = 0.14f
            setTextColor(config.accentColor)
            setPadding(0, UiUtils.dp(this@SettingsActivity, 22), 0, UiUtils.dp(this@SettingsActivity, 8))
        }
        contentList.addView(tv)
    }

    private fun addDivider() {
        contentList.addView(View(this).apply {
            setBackgroundColor(config.themePreset.dividerColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
        })
    }

    private fun addToggleRow(
        title: String,
        subtitle: String?,
        checked: Boolean,
        onChanged: (Boolean) -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val vp = UiUtils.dp(this@SettingsActivity, 12)
            setPadding(0, vp, 0, vp)
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiUtils.dp(this@SettingsActivity, 12)
            }
        }
        textCol.addView(TextView(this).apply {
            text = title
            typeface = this@SettingsActivity.typeface
            textSize = 15.5f
            setTextColor(config.themePreset.textPrimary)
        })
        if (!subtitle.isNullOrBlank()) {
            textCol.addView(TextView(this).apply {
                text = subtitle
                typeface = this@SettingsActivity.typeface
                textSize = 12f
                setTextColor(UiUtils.resolveSecondaryText(config))
            })
        }

        val toggle = Switch(this).apply {
            isChecked = checked
            setOnCheckedChangeListener { _, isChecked -> onChanged(isChecked) }
        }
        row.setOnClickListener { toggle.isChecked = !toggle.isChecked }
        row.addView(textCol)
        row.addView(toggle)
        contentList.addView(row)
        addDivider()
    }

    private fun addChoiceRow(
        title: String,
        value: String,
        options: List<String>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val vp = UiUtils.dp(this@SettingsActivity, 14)
            setPadding(0, vp, 0, vp)
        }
        UiUtils.applyPressRippleFallback(row, config.themePreset.dividerColor)
        row.addView(TextView(this).apply {
            text = title
            typeface = this@SettingsActivity.typeface
            textSize = 15.5f
            setTextColor(config.themePreset.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiUtils.dp(this@SettingsActivity, 10)
            }
        })
        row.addView(TextView(this).apply {
            text = value
            typeface = this@SettingsActivity.typeface
            textSize = 13.5f
            setTextColor(config.accentColor)
        })
        row.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(options.toTypedArray(), selectedIndex) { dialog, which ->
                    dialog.dismiss()
                    onSelect(which)
                }
                .setNegativeButton(l10n.cancel, null)
                .show()
        }
        contentList.addView(row)
        addDivider()
    }

    private fun addSliderRow(
        title: String,
        valueText: String,
        min: Int,
        max: Int,
        current: Int,
        valueFormatter: (Int) -> String = { it.toString() },
        onCommit: (Int) -> Unit
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val vp = UiUtils.dp(this@SettingsActivity, 12)
            setPadding(0, vp, 0, vp)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleTv = TextView(this).apply {
            text = title
            typeface = this@SettingsActivity.typeface
            textSize = 15f
            setTextColor(config.themePreset.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val valueTv = TextView(this).apply {
            text = valueText
            typeface = this@SettingsActivity.typeface
            textSize = 13f
            setTextColor(config.accentColor)
        }
        top.addView(titleTv)
        top.addView(valueTv)

        val seek = SeekBar(this).apply {
            this.max = max - min
            progress = (current - min).coerceIn(0, max - min)
            setPadding(UiUtils.dp(this@SettingsActivity, 6), UiUtils.dp(this@SettingsActivity, 10), UiUtils.dp(this@SettingsActivity, 6), 0)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) valueTv.text = valueFormatter(min + progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    onCommit(min + (seekBar?.progress ?: 0))
                }
            })
        }
        box.addView(top)
        box.addView(seek)
        contentList.addView(box)
        addDivider()
    }

    private fun addActionRow(
        title: String,
        subtitle: String?,
        destructive: Boolean = false,
        onClick: () -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val vp = UiUtils.dp(this@SettingsActivity, 14)
            setPadding(0, vp, 0, vp)
        }
        UiUtils.applyPressRippleFallback(row, config.themePreset.dividerColor)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        col.addView(TextView(this).apply {
            text = title
            typeface = this@SettingsActivity.typeface
            textSize = 15.5f
            setTextColor(if (destructive) 0xFFE07A7A.toInt() else config.themePreset.textPrimary)
        })
        if (!subtitle.isNullOrBlank()) {
            col.addView(TextView(this).apply {
                text = subtitle
                typeface = this@SettingsActivity.typeface
                textSize = 12f
                setTextColor(UiUtils.resolveSecondaryText(config))
            })
        }
        row.addView(col)
        row.addView(TextView(this).apply {
            text = "›"
            textSize = 18f
            setTextColor(UiUtils.resolveSecondaryText(config))
        })
        row.setOnClickListener { onClick() }
        contentList.addView(row)
        addDivider()
    }

    private fun importCustomFont(uri: Uri) {
        try {
            val dest = prefs.customFontFile
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            // Validate font can be loaded cleanly by Android Typeface
            Typeface.createFromFile(dest)
            val displayName = resolveFileName(uri) ?: "custom.ttf"
            UiUtils.invalidateCustomFontCache()
            prefs.updateConfig {
                it.copy(fontFamily = FontFamilyOption.CUSTOM, customFontName = displayName)
            }
            Toast.makeText(this, l10n.fontImportSuccess, Toast.LENGTH_SHORT).show()
            rebuildScreen(preserveScroll = true)
        } catch (_: Exception) {
            if (prefs.customFontFile.exists()) prefs.customFontFile.delete()
            Toast.makeText(this, l10n.fontImportError, Toast.LENGTH_SHORT).show()
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun openHomeRoleSettings() {
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            try {
                val chooser = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                startActivity(chooser)
            } catch (_: Exception) {
            }
        }
    }

    private fun label(idText: String, enText: String): String {
        return if (config.language == AppLanguage.ID) idText else enText
    }
}
