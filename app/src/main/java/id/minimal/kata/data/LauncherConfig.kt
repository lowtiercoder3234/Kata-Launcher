package id.minimal.kata.data

enum class ThemePreset(
    val id: String,
    val labelId: String,
    val labelEn: String,
    val bgColor: Int,
    val surfaceColor: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val dividerColor: Int,
    val isLight: Boolean,
    val usesWallpaper: Boolean = false
) {
    AMOLED(
        id = "amoled",
        labelId = "AMOLED Hitam",
        labelEn = "AMOLED Black",
        bgColor = 0xFF000000.toInt(),
        surfaceColor = 0xFF111112.toInt(),
        textPrimary = 0xFFF2F2EE.toInt(),
        textSecondary = 0xFF8C8C88.toInt(),
        dividerColor = 0xFF222224.toInt(),
        isLight = false
    ),
    SLATE(
        id = "slate",
        labelId = "Midnight Slate",
        labelEn = "Midnight Slate",
        bgColor = 0xFF0F1216.toInt(),
        surfaceColor = 0xFF181D24.toInt(),
        textPrimary = 0xFFE6EAF0.toInt(),
        textSecondary = 0xFF8A95A5.toInt(),
        dividerColor = 0xFF262E38.toInt(),
        isLight = false
    ),
    FOREST(
        id = "forest",
        labelId = "Forest Night",
        labelEn = "Forest Night",
        bgColor = 0xFF0D1411.toInt(),
        surfaceColor = 0xFF16211C.toInt(),
        textPrimary = 0xFFE0EAE4.toInt(),
        textSecondary = 0xFF82968C.toInt(),
        dividerColor = 0xFF23322B.toInt(),
        isLight = false
    ),
    PAPER(
        id = "paper",
        labelId = "Pure Paper",
        labelEn = "Pure Paper",
        bgColor = 0xFFFFFFFF.toInt(),
        surfaceColor = 0xFFF3F3F1.toInt(),
        textPrimary = 0xFF141414.toInt(),
        textSecondary = 0xFF6B6B68.toInt(),
        dividerColor = 0xFFE2E2DF.toInt(),
        isLight = true
    ),
    SEPIA(
        id = "sepia",
        labelId = "Warm Sepia",
        labelEn = "Warm Sepia",
        bgColor = 0xFFF4EFE6.toInt(),
        surfaceColor = 0xFFEAE2D3.toInt(),
        textPrimary = 0xFF2B2520.toInt(),
        textSecondary = 0xFF7A6F63.toInt(),
        dividerColor = 0xFFD8CEBD.toInt(),
        isLight = true
    ),
    WALLPAPER(
        id = "wallpaper",
        labelId = "Wallpaper (Transparan)",
        labelEn = "Wallpaper (Transparent)",
        bgColor = 0x00000000,
        surfaceColor = 0xCC121214.toInt(),
        textPrimary = 0xFFF7F7F5.toInt(),
        textSecondary = 0xFFB8B8B4.toInt(),
        dividerColor = 0x33FFFFFF,
        isLight = false,
        usesWallpaper = true
    );

    companion object {
        fun fromId(id: String): ThemePreset = entries.firstOrNull { it.id == id } ?: AMOLED
    }
}

enum class AccentPreset(
    val id: String,
    val labelId: String,
    val labelEn: String,
    val colorDarkTheme: Int,
    val colorLightTheme: Int
) {
    MONO("mono", "Monokrom", "Monochrome", 0xFFF2F2EE.toInt(), 0xFF141414.toInt()),
    AMBER("amber", "Amber Hangat", "Warm Amber", 0xFFD4A373.toInt(), 0xFF9C6644.toInt()),
    SAGE("sage", "Hijau Sage", "Sage Green", 0xFF8AB19D.toInt(), 0xFF3E6B55.toInt()),
    ICE("ice", "Biru Es", "Ice Blue", 0xFF8DB4D8.toInt(), 0xFF2F6490.toInt()),
    ROSE("rose", "Dusty Rose", "Dusty Rose", 0xFFD99A9E.toInt(), 0xFF9C4A51.toInt()),
    TERRACOTTA("terracotta", "Terakota", "Terracotta", 0xFFD68C6B.toInt(), 0xFFA25233.toInt());

    fun resolve(isLight: Boolean): Int = if (isLight) colorLightTheme else colorDarkTheme

    companion object {
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: AMBER
    }
}

enum class FontFamilyOption(val id: String, val labelId: String, val labelEn: String) {
    SANS("sans", "Sans-Serif", "Sans-Serif"),
    SANS_LIGHT("sans_light", "Sans Light", "Sans Light"),
    SANS_CONDENSED("sans_condensed", "Sans Condensed", "Sans Condensed"),
    SERIF("serif", "Serif", "Serif"),
    MONO("mono", "Monospace", "Monospace"),
    CUSTOM("custom", "Font Kustom (.ttf/.otf)", "Custom Font (.ttf/.otf)");

    companion object {
        fun fromId(id: String): FontFamilyOption = entries.firstOrNull { it.id == id } ?: SANS_LIGHT
    }
}

enum class TextCaseOption(val id: String, val labelId: String, val labelEn: String) {
    NORMAL("normal", "Normal", "Normal"),
    LOWER("lower", "huruf kecil", "lowercase"),
    UPPER("upper", "HURUF BESAR", "UPPERCASE");

    fun transform(input: String): String = when (this) {
        NORMAL -> input
        LOWER -> input.lowercase()
        UPPER -> input.uppercase()
    }

    companion object {
        fun fromId(id: String): TextCaseOption = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class TextAlignOption(val id: String, val labelId: String, val labelEn: String, val gravity: Int) {
    LEFT("left", "Kiri", "Left", android.view.Gravity.START),
    CENTER("center", "Tengah", "Center", android.view.Gravity.CENTER_HORIZONTAL),
    RIGHT("right", "Kanan", "Right", android.view.Gravity.END);

    companion object {
        fun fromId(id: String): TextAlignOption = entries.firstOrNull { it.id == id } ?: LEFT
    }
}

enum class SearchPosition(val id: String, val labelId: String, val labelEn: String) {
    TOP("top", "Atas", "Top"),
    BOTTOM("bottom", "Bawah", "Bottom"),
    HIDDEN("hidden", "Sembunyikan", "Hidden");

    companion object {
        fun fromId(id: String): SearchPosition = entries.firstOrNull { it.id == id } ?: TOP
    }
}

enum class SwipeOrientation(val id: String, val labelId: String, val labelEn: String) {
    HORIZONTAL("horizontal", "Horizontal", "Horizontal"),
    VERTICAL("vertical", "Vertikal", "Vertical");

    companion object {
        fun fromId(id: String): SwipeOrientation = entries.firstOrNull { it.id == id } ?: HORIZONTAL
    }
}

enum class FontWeightOption(val id: String, val labelId: String, val labelEn: String, val weight: Int) {
    THIN("thin", "Tipis (300)", "Light (300)", 300),
    NORMAL("normal", "Normal (400)", "Regular (400)", 400),
    MEDIUM("medium", "Medium (500)", "Medium (500)", 500),
    BOLD("bold", "Tebal (700)", "Bold (700)", 700);

    companion object {
        fun fromId(id: String): FontWeightOption = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class DefaultPageOption(val index: Int, val id: String, val labelId: String, val labelEn: String) {
    WIDGETS(0, "widgets", "Halaman Widget", "Widget Page"),
    APPS(1, "apps", "Daftar Aplikasi", "App List");

    companion object {
        fun fromId(id: String): DefaultPageOption = entries.firstOrNull { it.id == id } ?: WIDGETS
    }
}

enum class AppLanguage(val id: String, val label: String) {
    ID("id", "Bahasa Indonesia"),
    EN("en", "English");

    companion object {
        fun fromId(id: String): AppLanguage = entries.firstOrNull { it.id == id } ?: ID
    }
}

data class LauncherConfig(
    // Language
    val language: AppLanguage = AppLanguage.ID,

    // Layout
    val defaultPage: DefaultPageOption = DefaultPageOption.WIDGETS,
    val swipeOrientation: SwipeOrientation = SwipeOrientation.HORIZONTAL,
    val showPageIndicator: Boolean = true,
    val showStatusBar: Boolean = true,
    val showClockHeader: Boolean = true,
    val use24HourClock: Boolean = true,
    val showDate: Boolean = true,
    val showFavoritesOnHome: Boolean = false,
    val favoritesHorizontal: Boolean = true,
    val showSettingsButton: Boolean = true,
    val showWidgetEmptyHint: Boolean = true,
    val screenPaddingHorizontalDp: Int = 24,
    val screenPaddingVerticalDp: Int = 20,

    // Grid & Spacing
    val appGridColumns: Int = 1,
    val appRowSpacingDp: Int = 14,
    val appColSpacingDp: Int = 12,
    val showAlphaHeaders: Boolean = true,
    val showAppDividers: Boolean = false,
    val searchPosition: SearchPosition = SearchPosition.BOTTOM,
    val showAlphaScroller: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
    val autoFocusSearchOnSwipe: Boolean = false,

    val widgetGridColumns: Int = 4,
    val widgetRowHeightDp: Int = 76,
    val widgetGapDp: Int = 10,

    // Typography & Font
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS_LIGHT,
    val customFontName: String = "",
    val fontWeight: FontWeightOption = FontWeightOption.NORMAL,
    val appTextSizeSp: Int = 20,
    val clockTextSizeSp: Int = 52,
    val letterSpacingPercent: Int = 2, // divided by 100 -> 0.02f (range -5..30)
    val textCase: TextCaseOption = TextCaseOption.NORMAL,
    val textAlign: TextAlignOption = TextAlignOption.LEFT,
    val secondaryOpacityPercent: Int = 65, // 35..100

    // Theme & Color
    val themePreset: ThemePreset = ThemePreset.AMOLED,
    val accentPreset: AccentPreset = AccentPreset.AMBER,
    val wallpaperScrimPercent: Int = 55 // 0..90
) {
    val letterSpacingEm: Float get() = letterSpacingPercent / 100f
    val accentColor: Int get() = accentPreset.resolve(themePreset.isLight)
}

data class PlacedWidget(
    val appWidgetId: Int,
    val providerComponent: String,
    val colSpan: Int,
    val rowSpan: Int,
    val order: Int
)

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val componentKey: String,
    val originalLabel: String,
    val displayLabel: String,
    val isFavorite: Boolean,
    val isHidden: Boolean
)
