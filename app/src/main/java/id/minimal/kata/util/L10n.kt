package id.minimal.kata.util

import id.minimal.kata.data.AppLanguage

/**
 * Lightweight bilingual UI text helper (Bahasa Indonesia default + English).
 */
class L10n(private val lang: AppLanguage) {
    private val id get() = lang == AppLanguage.ID

    // Home / Widgets
    val emptyWidgetTitle get() = if (id) "Ruang widget kosong" else "Widget space is empty"
    val emptyWidgetHint get() = if (id) "Ketuk \"+ Tambah Widget\" atau tekan tahan layar ini.\nGeser untuk membuka daftar aplikasi." else "Tap \"+ Add Widget\" or long-press this screen.\nSwipe to open the app list."
    val addWidget get() = if (id) "+ Tambah Widget" else "+ Add Widget"
    val doneEditing get() = if (id) "Selesai" else "Done"
    val editWidgets get() = if (id) "Atur Widget" else "Edit Widgets"
    val settings get() = if (id) "Pengaturan" else "Settings"
    val openAppList get() = if (id) "Aplikasi →" else "Apps →"
    val removeWidget get() = if (id) "Hapus" else "Remove"
    val widgetWidth get() = if (id) "Lebar" else "Width"
    val widgetHeight get() = if (id) "Tinggi" else "Height"
    val moveUp get() = if (id) "Naik" else "Up"
    val moveDown get() = if (id) "Turun" else "Down"
    val homeOptionsTitle get() = if (id) "Halaman Utama" else "Home Screen"
    val favorites get() = if (id) "Favorit" else "Favorites"
    val widgetBindError get() = if (id) "Gagal menambahkan widget." else "Failed to add widget."
    val widgetMissing get() = if (id) "Widget tidak tersedia" else "Widget unavailable"

    // App List
    val searchHint get() = if (id) "Cari aplikasi..." else "Search apps..."
    val noAppsFound get() = if (id) "Tidak ada aplikasi ditemukan" else "No apps found"
    val pinFavorite get() = if (id) "Sematkan ke Favorit" else "Pin to Favorites"
    val unpinFavorite get() = if (id) "Hapus dari Favorit" else "Remove from Favorites"
    val renameApp get() = if (id) "Ubah Nama" else "Rename"
    val hideApp get() = if (id) "Sembunyikan" else "Hide App"
    val unhideApp get() = if (id) "Tampilkan Kembali" else "Unhide"
    val appInfo get() = if (id) "Info Aplikasi" else "App Info"
    val uninstall get() = if (id) "Hapus Instalasi" else "Uninstall"
    val renamePrompt get() = if (id) "Nama tampilan baru (kosongkan untuk reset)" else "New display name (leave empty to reset)"
    val save get() = if (id) "Simpan" else "Save"
    val cancel get() = if (id) "Batal" else "Cancel"
    val reset get() = if (id) "Reset" else "Reset"

    // Widget Picker
    val widgetPickerTitle get() = if (id) "Pilih Widget" else "Add Widget"
    val widgetSearchHint get() = if (id) "Cari widget atau aplikasi..." else "Search widget or app..."
    val noWidgetsFound get() = if (id) "Tidak ada widget ditemukan" else "No widgets found"

    // App Manager
    val managerHiddenTitle get() = if (id) "Aplikasi Tersembunyi" else "Hidden Apps"
    val managerRenamedTitle get() = if (id) "Nama Kustom Aplikasi" else "Custom App Labels"
    val managerFavoritesTitle get() = if (id) "Aplikasi Favorit" else "Favorite Apps"
    val managerEmpty get() = if (id) "Daftar kosong" else "List is empty"
    val managerResetAllLabels get() = if (id) "Reset semua nama" else "Reset all names"

    // Settings sections
    val settingsTitle get() = if (id) "Pengaturan" else "Settings"
    val previewTitle get() = if (id) "Pratinjau Tipografi" else "Typography Preview"
    val previewSampleApps get() = if (id) listOf("Kamera", "Catatan", "Pesan", "Kalender") else listOf("Camera", "Notes", "Messages", "Calendar")
    val sectionLayout get() = if (id) "TATA LETAK" else "LAYOUT"
    val sectionGrid get() = if (id) "GRID & DAFTAR APLIKASI" else "GRID & APP LIST"
    val sectionWidgetGrid get() = if (id) "GRID WIDGET" else "WIDGET GRID"
    val sectionTypography get() = if (id) "FONT & TIPOGRAFI" else "FONT & TYPOGRAPHY"
    val sectionTheme get() = if (id) "TEMA & WARNA" else "THEME & COLORS"
    val sectionManage get() = if (id) "KELOLA KONTEN" else "MANAGE CONTENT"
    val sectionSystem get() = if (id) "SISTEM & CADANGAN" else "SYSTEM & BACKUP"

    // Layout items
    val defaultPage get() = if (id) "Halaman default" else "Default page"
    val swipeDirection get() = if (id) "Arah geser halaman" else "Page swipe direction"
    val showPageIndicator get() = if (id) "Indikator halaman" else "Page indicator"
    val showStatusBar get() = if (id) "Tampilkan status bar" else "Show status bar"
    val showClock get() = if (id) "Jam bawaan di halaman widget" else "Built-in clock on widget page"
    val use24h get() = if (id) "Format jam 24 jam" else "24-hour clock format"
    val showDate get() = if (id) "Tampilkan tanggal" else "Show date"
    val showFavorites get() = if (id) "Aplikasi favorit di halaman utama" else "Favorite apps on home page"
    val favoritesOrientation get() = if (id) "Favorit berjajar horizontal" else "Horizontal favorites layout"
    val showSettingsBtn get() = if (id) "Tampilkan tombol Pengaturan" else "Show Settings button"
    val showSettingsBtnDesc get() = if (id) "Jika mati: tekan tahan layar utama atau ketik :settings" else "If off: long-press home screen or type :settings"
    val showWidgetHint get() = if (id) "Petunjuk saat widget kosong" else "Hint when no widgets placed"
    val padHorizontal get() = if (id) "Padding kiri/kanan" else "Horizontal padding"
    val padVertical get() = if (id) "Padding atas/bawah" else "Vertical padding"

    // Grid items
    val appColumns get() = if (id) "Kolom aplikasi" else "App columns"
    val appRowSpacing get() = if (id) "Jarak antar baris" else "Row spacing"
    val appColSpacing get() = if (id) "Jarak antar kolom" else "Column spacing"
    val alphaHeaders get() = if (id) "Header huruf A–Z" else "Alphabet headers A–Z"
    val appDividers get() = if (id) "Garis pembatas tipis" else "Hairline row dividers"
    val searchPos get() = if (id) "Posisi bilah pencarian" else "Search bar position"
    val alphaScroller get() = if (id) "Indeks alfabet di sisi kanan" else "Right-edge alphabet scroller"
    val autoLaunchSingle get() = if (id) "Auto-buka jika hasil cari 1" else "Auto-launch single search match"
    val autoFocusSearch get() = if (id) "Auto-fokus pencarian saat geser" else "Auto-focus search on swipe"

    val widgetColumns get() = if (id) "Kolom grid widget" else "Widget grid columns"
    val widgetRowHeight get() = if (id) "Tinggi sel widget" else "Widget row height"
    val widgetGap get() = if (id) "Jarak antar widget" else "Widget gap"

    // Typography items
    val fontFamily get() = if (id) "Jenis font" else "Font family"
    val pickCustomFont get() = if (id) "Pilih file font (.ttf / .otf)" else "Pick custom font (.ttf / .otf)"
    val customFontActive get() = if (id) "Aktif" else "Active"
    val customFontNone get() = if (id) "Belum dipilih" else "None selected"
    val fontWeight get() = if (id) "Ketebalan font" else "Font weight"
    val appTextSize get() = if (id) "Ukuran teks aplikasi" else "App text size"
    val clockTextSize get() = if (id) "Ukuran teks jam" else "Clock text size"
    val letterSpacing get() = if (id) "Jarak antar huruf" else "Letter spacing"
    val textCase get() = if (id) "Format huruf" else "Text case"
    val textAlign get() = if (id) "Perataan teks" else "Text alignment"
    val secondaryOpacity get() = if (id) "Opasitas teks sekunder" else "Secondary text opacity"

    // Theme items
    val themePreset get() = if (id) "Preset tema" else "Theme preset"
    val accentPreset get() = if (id) "Warna aksen" else "Accent color"
    val wallpaperScrim get() = if (id) "Kegelapan scrim wallpaper" else "Wallpaper scrim darkness"

    // Manage items
    val manageAddWidget get() = if (id) "Tambah widget ke halaman utama" else "Add widget to home page"
    val manageClearWidgets get() = if (id) "Hapus semua widget" else "Remove all widgets"
    val manageHidden get() = if (id) "Kelola aplikasi tersembunyi" else "Manage hidden apps"
    val manageRenamed get() = if (id) "Kelola nama kustom aplikasi" else "Manage custom app labels"
    val manageFavorites get() = if (id) "Kelola aplikasi favorit" else "Manage favorite apps"

    // System items
    val setDefaultLauncher get() = if (id) "Jadikan launcher default" else "Set as default launcher"
    val languageLabel get() = if (id) "Bahasa / Language" else "Language / Bahasa"
    val exportConfig get() = if (id) "Ekspor pengaturan (JSON)" else "Export settings (JSON)"
    val importConfig get() = if (id) "Impor pengaturan (JSON)" else "Import settings (JSON)"
    val resetAll get() = if (id) "Reset semua pengaturan" else "Reset all settings"
    val resetConfirm get() = if (id) "Semua pengaturan tampilan akan kembali ke default. Widget yang terpasang tetap disimpan." else "All layout, font, and theme settings will revert to defaults. Placed widgets are kept."
    val clearWidgetsConfirm get() = if (id) "Hapus semua widget dari halaman utama?" else "Remove all widgets from the home page?"
    val exportSuccess get() = if (id) "Konfigurasi berhasil diekspor." else "Configuration exported."
    val importSuccess get() = if (id) "Konfigurasi berhasil diimpor." else "Configuration imported."
    val importError get() = if (id) "File konfigurasi tidak valid." else "Invalid configuration file."
    val fontImportSuccess get() = if (id) "Font kustom diterapkan." else "Custom font applied."
    val fontImportError get() = if (id) "Gagal memuat file font." else "Failed to load font file."
    val resetDone get() = if (id) "Pengaturan direset ke default." else "Settings reset to defaults."
    val widgetsCleared get() = if (id) "Semua widget dihapus." else "All widgets removed."
    val colSuffix get() = if (id) "kolom" else "cols"
}
