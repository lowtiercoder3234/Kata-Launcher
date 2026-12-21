package id.minimal.kata.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LauncherPreferences(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val customFontFile: File
        get() = File(appContext.filesDir, CUSTOM_FONT_FILENAME)

    @Volatile
    var version: Long = prefs.getLong(KEY_VERSION, 1L)
        private set

    private fun bumpVersion() {
        val next = version + 1L
        version = next
        prefs.edit().putLong(KEY_VERSION, next).apply()
    }

    fun getConfig(): LauncherConfig {
        return LauncherConfig(
            language = AppLanguage.fromId(prefs.getString(KEY_LANGUAGE, AppLanguage.ID.id)!!),

            defaultPage = DefaultPageOption.fromId(prefs.getString(KEY_DEFAULT_PAGE, DefaultPageOption.WIDGETS.id)!!),
            swipeOrientation = SwipeOrientation.fromId(prefs.getString(KEY_SWIPE_ORIENTATION, SwipeOrientation.HORIZONTAL.id)!!),
            showPageIndicator = prefs.getBoolean(KEY_SHOW_PAGE_INDICATOR, true),
            showStatusBar = prefs.getBoolean(KEY_SHOW_STATUS_BAR, true),
            showClockHeader = prefs.getBoolean(KEY_SHOW_CLOCK_HEADER, true),
            use24HourClock = prefs.getBoolean(KEY_USE_24H_CLOCK, true),
            showDate = prefs.getBoolean(KEY_SHOW_DATE, true),
            showFavoritesOnHome = prefs.getBoolean(KEY_SHOW_FAV_HOME, false),
            favoritesHorizontal = prefs.getBoolean(KEY_FAV_HORIZONTAL, true),
            showSettingsButton = prefs.getBoolean(KEY_SHOW_SETTINGS_BTN, true),
            showWidgetEmptyHint = prefs.getBoolean(KEY_SHOW_WIDGET_HINT, true),
            screenPaddingHorizontalDp = prefs.getInt(KEY_PAD_H, 24).coerceIn(8, 48),
            screenPaddingVerticalDp = prefs.getInt(KEY_PAD_V, 20).coerceIn(8, 48),

            appGridColumns = prefs.getInt(KEY_APP_COLS, 1).coerceIn(1, 4),
            appRowSpacingDp = prefs.getInt(KEY_APP_ROW_SPACING, 14).coerceIn(0, 36),
            appColSpacingDp = prefs.getInt(KEY_APP_COL_SPACING, 12).coerceIn(0, 28),
            showAlphaHeaders = prefs.getBoolean(KEY_SHOW_ALPHA_HEADERS, true),
            showAppDividers = prefs.getBoolean(KEY_SHOW_APP_DIVIDERS, false),
            searchPosition = SearchPosition.fromId(prefs.getString(KEY_SEARCH_POS, SearchPosition.BOTTOM.id)!!),
            showAlphaScroller = prefs.getBoolean(KEY_SHOW_ALPHA_SCROLLER, true),
            autoLaunchSingleMatch = prefs.getBoolean(KEY_AUTO_LAUNCH_SINGLE, false),
            autoFocusSearchOnSwipe = prefs.getBoolean(KEY_AUTO_FOCUS_SEARCH, false),

            widgetGridColumns = prefs.getInt(KEY_WIDGET_COLS, 4).coerceIn(2, 6),
            widgetRowHeightDp = prefs.getInt(KEY_WIDGET_ROW_HEIGHT, 76).coerceIn(48, 128),
            widgetGapDp = prefs.getInt(KEY_WIDGET_GAP, 10).coerceIn(0, 28),

            fontFamily = FontFamilyOption.fromId(prefs.getString(KEY_FONT_FAMILY, FontFamilyOption.SANS_LIGHT.id)!!),
            customFontName = prefs.getString(KEY_CUSTOM_FONT_NAME, "") ?: "",
            fontWeight = FontWeightOption.fromId(prefs.getString(KEY_FONT_WEIGHT, FontWeightOption.NORMAL.id)!!),
            appTextSizeSp = prefs.getInt(KEY_APP_TEXT_SIZE, 20).coerceIn(12, 34),
            clockTextSizeSp = prefs.getInt(KEY_CLOCK_TEXT_SIZE, 52).coerceIn(28, 84),
            letterSpacingPercent = prefs.getInt(KEY_LETTER_SPACING, 2).coerceIn(-5, 30),
            textCase = TextCaseOption.fromId(prefs.getString(KEY_TEXT_CASE, TextCaseOption.NORMAL.id)!!),
            textAlign = TextAlignOption.fromId(prefs.getString(KEY_TEXT_ALIGN, TextAlignOption.LEFT.id)!!),
            secondaryOpacityPercent = prefs.getInt(KEY_SECONDARY_OPACITY, 65).coerceIn(35, 100),

            themePreset = ThemePreset.fromId(prefs.getString(KEY_THEME_PRESET, ThemePreset.AMOLED.id)!!),
            accentPreset = AccentPreset.fromId(prefs.getString(KEY_ACCENT_PRESET, AccentPreset.AMBER.id)!!),
            wallpaperScrimPercent = prefs.getInt(KEY_WALLPAPER_SCRIM, 55).coerceIn(0, 90)
        )
    }

    fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        val next = transform(getConfig())
        saveConfig(next)
    }

    fun saveConfig(c: LauncherConfig) {
        val nextVersion = version + 1L
        version = nextVersion
        prefs.edit()
            .putString(KEY_LANGUAGE, c.language.id)
            .putString(KEY_DEFAULT_PAGE, c.defaultPage.id)
            .putString(KEY_SWIPE_ORIENTATION, c.swipeOrientation.id)
            .putBoolean(KEY_SHOW_PAGE_INDICATOR, c.showPageIndicator)
            .putBoolean(KEY_SHOW_STATUS_BAR, c.showStatusBar)
            .putBoolean(KEY_SHOW_CLOCK_HEADER, c.showClockHeader)
            .putBoolean(KEY_USE_24H_CLOCK, c.use24HourClock)
            .putBoolean(KEY_SHOW_DATE, c.showDate)
            .putBoolean(KEY_SHOW_FAV_HOME, c.showFavoritesOnHome)
            .putBoolean(KEY_FAV_HORIZONTAL, c.favoritesHorizontal)
            .putBoolean(KEY_SHOW_SETTINGS_BTN, c.showSettingsButton)
            .putBoolean(KEY_SHOW_WIDGET_HINT, c.showWidgetEmptyHint)
            .putInt(KEY_PAD_H, c.screenPaddingHorizontalDp)
            .putInt(KEY_PAD_V, c.screenPaddingVerticalDp)
            .putInt(KEY_APP_COLS, c.appGridColumns)
            .putInt(KEY_APP_ROW_SPACING, c.appRowSpacingDp)
            .putInt(KEY_APP_COL_SPACING, c.appColSpacingDp)
            .putBoolean(KEY_SHOW_ALPHA_HEADERS, c.showAlphaHeaders)
            .putBoolean(KEY_SHOW_APP_DIVIDERS, c.showAppDividers)
            .putString(KEY_SEARCH_POS, c.searchPosition.id)
            .putBoolean(KEY_SHOW_ALPHA_SCROLLER, c.showAlphaScroller)
            .putBoolean(KEY_AUTO_LAUNCH_SINGLE, c.autoLaunchSingleMatch)
            .putBoolean(KEY_AUTO_FOCUS_SEARCH, c.autoFocusSearchOnSwipe)
            .putInt(KEY_WIDGET_COLS, c.widgetGridColumns)
            .putInt(KEY_WIDGET_ROW_HEIGHT, c.widgetRowHeightDp)
            .putInt(KEY_WIDGET_GAP, c.widgetGapDp)
            .putString(KEY_FONT_FAMILY, c.fontFamily.id)
            .putString(KEY_CUSTOM_FONT_NAME, c.customFontName)
            .putString(KEY_FONT_WEIGHT, c.fontWeight.id)
            .putInt(KEY_APP_TEXT_SIZE, c.appTextSizeSp)
            .putInt(KEY_CLOCK_TEXT_SIZE, c.clockTextSizeSp)
            .putInt(KEY_LETTER_SPACING, c.letterSpacingPercent)
            .putString(KEY_TEXT_CASE, c.textCase.id)
            .putString(KEY_TEXT_ALIGN, c.textAlign.id)
            .putInt(KEY_SECONDARY_OPACITY, c.secondaryOpacityPercent)
            .putString(KEY_THEME_PRESET, c.themePreset.id)
            .putString(KEY_ACCENT_PRESET, c.accentPreset.id)
            .putInt(KEY_WALLPAPER_SCRIM, c.wallpaperScrimPercent)
            .putLong(KEY_VERSION, nextVersion)
            .apply()
    }

    // --- Placed Widgets ---

    fun getPlacedWidgets(): List<PlacedWidget> {
        val raw = prefs.getString(KEY_WIDGETS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<PlacedWidget>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    PlacedWidget(
                        appWidgetId = obj.getInt("id"),
                        providerComponent = obj.optString("provider", ""),
                        colSpan = obj.optInt("colSpan", 4).coerceAtLeast(1),
                        rowSpan = obj.optInt("rowSpan", 2).coerceAtLeast(1),
                        order = obj.optInt("order", i)
                    )
                )
            }
            list.sortedBy { it.order }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePlacedWidgets(widgets: List<PlacedWidget>) {
        val arr = JSONArray()
        widgets.forEachIndexed { idx, w ->
            val obj = JSONObject()
                .put("id", w.appWidgetId)
                .put("provider", w.providerComponent)
                .put("colSpan", w.colSpan)
                .put("rowSpan", w.rowSpan)
                .put("order", idx)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_WIDGETS_JSON, arr.toString()).apply()
        bumpVersion()
    }

    // --- Favorites ---

    fun getFavorites(): List<String> {
        val raw = prefs.getString(KEY_FAVORITES_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun toggleFavorite(componentKey: String): Boolean {
        val current = getFavorites().toMutableList()
        val added = if (current.contains(componentKey)) {
            current.remove(componentKey)
            false
        } else {
            current.add(componentKey)
            true
        }
        saveFavorites(current)
        return added
    }

    fun saveFavorites(favorites: List<String>) {
        val arr = JSONArray()
        favorites.distinct().forEach { arr.put(it) }
        prefs.edit().putString(KEY_FAVORITES_JSON, arr.toString()).apply()
        bumpVersion()
    }

    // --- Hidden Apps ---

    fun getHiddenApps(): Set<String> {
        val raw = prefs.getString(KEY_HIDDEN_JSON, null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            val set = mutableSetOf<String>()
            for (i in 0 until arr.length()) set.add(arr.getString(i))
            set
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun setAppHidden(componentKey: String, hidden: Boolean) {
        val set = getHiddenApps().toMutableSet()
        if (hidden) set.add(componentKey) else set.remove(componentKey)
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        prefs.edit().putString(KEY_HIDDEN_JSON, arr.toString()).apply()
        bumpVersion()
    }

    // --- Renamed Apps ---

    fun getCustomLabels(): Map<String, String> {
        val raw = prefs.getString(KEY_LABELS_JSON, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.getString(k)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun setCustomLabel(componentKey: String, customLabel: String?) {
        val map = getCustomLabels().toMutableMap()
        if (customLabel.isNullOrBlank()) {
            map.remove(componentKey)
        } else {
            map[componentKey] = customLabel.trim()
        }
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_LABELS_JSON, obj.toString()).apply()
        bumpVersion()
    }

    // --- Export / Import Config JSON ---

    fun exportToJson(): String {
        val c = getConfig()
        return JSONObject()
            .put("schema", 1)
            .put("language", c.language.id)
            .put("defaultPage", c.defaultPage.id)
            .put("swipeOrientation", c.swipeOrientation.id)
            .put("showPageIndicator", c.showPageIndicator)
            .put("showStatusBar", c.showStatusBar)
            .put("showClockHeader", c.showClockHeader)
            .put("use24HourClock", c.use24HourClock)
            .put("showDate", c.showDate)
            .put("showFavoritesOnHome", c.showFavoritesOnHome)
            .put("favoritesHorizontal", c.favoritesHorizontal)
            .put("showSettingsButton", c.showSettingsButton)
            .put("showWidgetEmptyHint", c.showWidgetEmptyHint)
            .put("screenPaddingHorizontalDp", c.screenPaddingHorizontalDp)
            .put("screenPaddingVerticalDp", c.screenPaddingVerticalDp)
            .put("appGridColumns", c.appGridColumns)
            .put("appRowSpacingDp", c.appRowSpacingDp)
            .put("appColSpacingDp", c.appColSpacingDp)
            .put("showAlphaHeaders", c.showAlphaHeaders)
            .put("showAppDividers", c.showAppDividers)
            .put("searchPosition", c.searchPosition.id)
            .put("showAlphaScroller", c.showAlphaScroller)
            .put("autoLaunchSingleMatch", c.autoLaunchSingleMatch)
            .put("autoFocusSearchOnSwipe", c.autoFocusSearchOnSwipe)
            .put("widgetGridColumns", c.widgetGridColumns)
            .put("widgetRowHeightDp", c.widgetRowHeightDp)
            .put("widgetGapDp", c.widgetGapDp)
            .put("fontFamily", c.fontFamily.id)
            .put("fontWeight", c.fontWeight.id)
            .put("appTextSizeSp", c.appTextSizeSp)
            .put("clockTextSizeSp", c.clockTextSizeSp)
            .put("letterSpacingPercent", c.letterSpacingPercent)
            .put("textCase", c.textCase.id)
            .put("textAlign", c.textAlign.id)
            .put("secondaryOpacityPercent", c.secondaryOpacityPercent)
            .put("themePreset", c.themePreset.id)
            .put("accentPreset", c.accentPreset.id)
            .put("wallpaperScrimPercent", c.wallpaperScrimPercent)
            .put("favorites", JSONArray(getFavorites()))
            .put("hidden", JSONArray(getHiddenApps().toList()))
            .put("labels", JSONObject(getCustomLabels()))
            .toString(2)
    }

    fun importFromJson(raw: String): Boolean {
        return try {
            val obj = JSONObject(raw)
            val cur = getConfig()
            val updated = cur.copy(
                language = AppLanguage.fromId(obj.optString("language", cur.language.id)),
                defaultPage = DefaultPageOption.fromId(obj.optString("defaultPage", cur.defaultPage.id)),
                swipeOrientation = SwipeOrientation.fromId(obj.optString("swipeOrientation", cur.swipeOrientation.id)),
                showPageIndicator = obj.optBoolean("showPageIndicator", cur.showPageIndicator),
                showStatusBar = obj.optBoolean("showStatusBar", cur.showStatusBar),
                showClockHeader = obj.optBoolean("showClockHeader", cur.showClockHeader),
                use24HourClock = obj.optBoolean("use24HourClock", cur.use24HourClock),
                showDate = obj.optBoolean("showDate", cur.showDate),
                showFavoritesOnHome = obj.optBoolean("showFavoritesOnHome", cur.showFavoritesOnHome),
                favoritesHorizontal = obj.optBoolean("favoritesHorizontal", cur.favoritesHorizontal),
                showSettingsButton = obj.optBoolean("showSettingsButton", cur.showSettingsButton),
                showWidgetEmptyHint = obj.optBoolean("showWidgetEmptyHint", cur.showWidgetEmptyHint),
                screenPaddingHorizontalDp = obj.optInt("screenPaddingHorizontalDp", cur.screenPaddingHorizontalDp).coerceIn(8, 48),
                screenPaddingVerticalDp = obj.optInt("screenPaddingVerticalDp", cur.screenPaddingVerticalDp).coerceIn(8, 48),
                appGridColumns = obj.optInt("appGridColumns", cur.appGridColumns).coerceIn(1, 4),
                appRowSpacingDp = obj.optInt("appRowSpacingDp", cur.appRowSpacingDp).coerceIn(0, 36),
                appColSpacingDp = obj.optInt("appColSpacingDp", cur.appColSpacingDp).coerceIn(0, 28),
                showAlphaHeaders = obj.optBoolean("showAlphaHeaders", cur.showAlphaHeaders),
                showAppDividers = obj.optBoolean("showAppDividers", cur.showAppDividers),
                searchPosition = SearchPosition.fromId(obj.optString("searchPosition", cur.searchPosition.id)),
                showAlphaScroller = obj.optBoolean("showAlphaScroller", cur.showAlphaScroller),
                autoLaunchSingleMatch = obj.optBoolean("autoLaunchSingleMatch", cur.autoLaunchSingleMatch),
                autoFocusSearchOnSwipe = obj.optBoolean("autoFocusSearchOnSwipe", cur.autoFocusSearchOnSwipe),
                widgetGridColumns = obj.optInt("widgetGridColumns", cur.widgetGridColumns).coerceIn(2, 6),
                widgetRowHeightDp = obj.optInt("widgetRowHeightDp", cur.widgetRowHeightDp).coerceIn(48, 128),
                widgetGapDp = obj.optInt("widgetGapDp", cur.widgetGapDp).coerceIn(0, 28),
                fontFamily = FontFamilyOption.fromId(obj.optString("fontFamily", cur.fontFamily.id)),
                fontWeight = FontWeightOption.fromId(obj.optString("fontWeight", cur.fontWeight.id)),
                appTextSizeSp = obj.optInt("appTextSizeSp", cur.appTextSizeSp).coerceIn(12, 34),
                clockTextSizeSp = obj.optInt("clockTextSizeSp", cur.clockTextSizeSp).coerceIn(28, 84),
                letterSpacingPercent = obj.optInt("letterSpacingPercent", cur.letterSpacingPercent).coerceIn(-5, 30),
                textCase = TextCaseOption.fromId(obj.optString("textCase", cur.textCase.id)),
                textAlign = TextAlignOption.fromId(obj.optString("textAlign", cur.textAlign.id)),
                secondaryOpacityPercent = obj.optInt("secondaryOpacityPercent", cur.secondaryOpacityPercent).coerceIn(35, 100),
                themePreset = ThemePreset.fromId(obj.optString("themePreset", cur.themePreset.id)),
                accentPreset = AccentPreset.fromId(obj.optString("accentPreset", cur.accentPreset.id)),
                wallpaperScrimPercent = obj.optInt("wallpaperScrimPercent", cur.wallpaperScrimPercent).coerceIn(0, 90)
            )
            saveConfig(updated)

            obj.optJSONArray("favorites")?.let { arr ->
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) list.add(arr.getString(i))
                saveFavorites(list)
            }
            obj.optJSONArray("hidden")?.let { arr ->
                prefs.edit().putString(KEY_HIDDEN_JSON, arr.toString()).apply()
            }
            obj.optJSONObject("labels")?.let { labelsObj ->
                prefs.edit().putString(KEY_LABELS_JSON, labelsObj.toString()).apply()
            }
            bumpVersion()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resetAllKeepWidgets() {
        val widgetsRaw = prefs.getString(KEY_WIDGETS_JSON, null)
        prefs.edit().clear().apply()
        if (widgetsRaw != null) {
            prefs.edit().putString(KEY_WIDGETS_JSON, widgetsRaw).apply()
        }
        if (customFontFile.exists()) customFontFile.delete()
        bumpVersion()
    }

    companion object {
        private const val PREFS_NAME = "kata_launcher_prefs"
        private const val CUSTOM_FONT_FILENAME = "custom_font.ttf"

        private const val KEY_VERSION = "version"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_DEFAULT_PAGE = "default_page"
        private const val KEY_SWIPE_ORIENTATION = "swipe_orientation"
        private const val KEY_SHOW_PAGE_INDICATOR = "show_page_indicator"
        private const val KEY_SHOW_STATUS_BAR = "show_status_bar"
        private const val KEY_SHOW_CLOCK_HEADER = "show_clock_header"
        private const val KEY_USE_24H_CLOCK = "use_24h_clock"
        private const val KEY_SHOW_DATE = "show_date"
        private const val KEY_SHOW_FAV_HOME = "show_fav_home"
        private const val KEY_FAV_HORIZONTAL = "fav_horizontal"
        private const val KEY_SHOW_SETTINGS_BTN = "show_settings_btn"
        private const val KEY_SHOW_WIDGET_HINT = "show_widget_hint"
        private const val KEY_PAD_H = "pad_h"
        private const val KEY_PAD_V = "pad_v"

        private const val KEY_APP_COLS = "app_cols"
        private const val KEY_APP_ROW_SPACING = "app_row_spacing"
        private const val KEY_APP_COL_SPACING = "app_col_spacing"
        private const val KEY_SHOW_ALPHA_HEADERS = "show_alpha_headers"
        private const val KEY_SHOW_APP_DIVIDERS = "show_app_dividers"
        private const val KEY_SEARCH_POS = "search_pos"
        private const val KEY_SHOW_ALPHA_SCROLLER = "show_alpha_scroller"
        private const val KEY_AUTO_LAUNCH_SINGLE = "auto_launch_single"
        private const val KEY_AUTO_FOCUS_SEARCH = "auto_focus_search"

        private const val KEY_WIDGET_COLS = "widget_cols"
        private const val KEY_WIDGET_ROW_HEIGHT = "widget_row_height"
        private const val KEY_WIDGET_GAP = "widget_gap"

        private const val KEY_FONT_FAMILY = "font_family"
        private const val KEY_CUSTOM_FONT_NAME = "custom_font_name"
        private const val KEY_FONT_WEIGHT = "font_weight"
        private const val KEY_APP_TEXT_SIZE = "app_text_size"
        private const val KEY_CLOCK_TEXT_SIZE = "clock_text_size"
        private const val KEY_LETTER_SPACING = "letter_spacing"
        private const val KEY_TEXT_CASE = "text_case"
        private const val KEY_TEXT_ALIGN = "text_align"
        private const val KEY_SECONDARY_OPACITY = "secondary_opacity"

        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_ACCENT_PRESET = "accent_preset"
        private const val KEY_WALLPAPER_SCRIM = "wallpaper_scrim"

        private const val KEY_WIDGETS_JSON = "widgets_json"
        private const val KEY_FAVORITES_JSON = "favorites_json"
        private const val KEY_HIDDEN_JSON = "hidden_json"
        private const val KEY_LABELS_JSON = "labels_json"
    }
}
