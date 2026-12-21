# Kata Launcher

Launcher Android minimalis **text-only** (tanpa ikon aplikasi) yang dibangun dengan Kotlin dan AndroidX murni agar ringan, cepat, dan hemat baterai.

## Struktur Halaman Default

1. **Halaman Utama (Widget Home)** — halaman default saat tombol Home ditekan:
   - Canvas khusus **Android AppWidget** asli (`AppWidgetHost`) dengan grid yang dapat diatur kolom, tinggi sel, dan jaraknya.
   - Jam & tanggal minimalis bawaan (opsional, bisa dimatikan).
   - Strip **Aplikasi Favorit** text-only (opsional, orientasi horizontal atau vertikal).
   - Mode Edit Widget (tekan tahan widget atau area kosong): ubah lebar/tinggi sel (`colSpan × rowSpan`), geser urutan naik/turun, atau hapus widget.
   - Petunjuk kosong yang dapat disembunyikan untuk tampilan ultra-bersih.

2. **Halaman Kedua (Daftar Aplikasi Text-Only)**:
   - Daftar aplikasi murni berbasis tipografi (tanpa ikon).
   - Mendukung mode **1 kolom list** hingga **grid 2, 3, atau 4 kolom**.
   - Header huruf **A–Z** opsional (pada mode 1 kolom) dan **pembatas garis tipis**.
   - **Indeks alfabet** di sisi kanan untuk lompat cepat.
   - **Bilah pencarian** opsional (posisi Atas / Bawah / Sembunyikan) dengan fitur *auto-launch* saat hasil tinggal 1.
   - Shortcut tersembunyi: ketik `:settings` atau `:pengaturan` di kolom pencarian untuk membuka Pengaturan meski tombol Settings disembunyikan.
   - Tekan tahan nama aplikasi untuk: **Sematkan Favorit**, **Ubah Nama**, **Sembunyikan**, **Info Aplikasi**, dan **Hapus Instalasi**.

## Pengaturan Lengkap (`Pengaturan`)

Dilengkapi **kartu pratinjau langsung (Live Preview)** di bagian atas yang langsung berubah setiap kali opsi digeser atau dipilih:

- **Tata Letak**: Halaman default, arah geser (horizontal/vertikal), indikator halaman, status bar, jam & tanggal bawaan (24/12 jam), favorit di halaman utama, tombol pengaturan, petunjuk widget kosong, padding layar horizontal/vertikal.
- **Grid & Daftar Aplikasi**: Jumlah kolom aplikasi (1–4), jarak baris & kolom, header huruf A–Z, garis pembatas tipis, posisi pencarian, indeks alfabet, auto-buka hasil tunggal, auto-fokus keyboard saat geser.
- **Grid Widget**: Kolom grid widget (2–6), tinggi sel widget (48–128 dp), jarak antar widget (0–28 dp).
- **Font & Tipografi**: Pilihan font (`Sans-Serif`, `Sans Light`, `Sans Condensed`, `Serif`, `Monospace`, atau **file font kustom `.ttf`/`.otf`**), ketebalan font, ukuran teks aplikasi & jam, *letter spacing*, format huruf (normal / huruf kecil / HURUF BESAR), perataan (kiri / tengah / kanan), opasitas teks sekunder.
- **Tema & Warna**: `AMOLED Hitam`, `Midnight Slate`, `Forest Night`, `Pure Paper`, `Warm Sepia`, dan `Wallpaper (Transparan)` dengan slider *scrim*, serta 6 warna aksen.
- **Kelola Konten**: Tambah widget, hapus semua widget, kelola favorit, kelola aplikasi tersembunyi, kelola nama kustom aplikasi.
- **Sistem & Cadangan**: Jadikan launcher default, bahasa (Bahasa Indonesia / English), ekspor & impor konfigurasi JSON, reset semua pengaturan.

## Struktur Kode

```
kata-launcher/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── res/
│   │   ├── drawable/ic_launcher_kata.xml
│   │   └── values/{strings,themes}.xml
│   └── java/id/minimal/kata/
│       ├── KataApplication.kt
│       ├── data/
│       │   ├── LauncherConfig.kt        # Model data & enum opsi pengaturan
│       │   ├── LauncherPreferences.kt   # SharedPreferences + JSON backup/restore
│       │   └── AppRepository.kt         # Loader, launcher, info & uninstall aplikasi
│       ├── ui/
│       │   ├── MainActivity.kt          # ViewPager2 (Widget Home + App List) & AppWidgetHost
│       │   ├── SettingsActivity.kt      # Layar pengaturan lengkap + live preview
│       │   ├── WidgetPickerActivity.kt  # Pemilih widget dengan pencarian
│       │   ├── AppManagerActivity.kt    # Kelola favorit, tersembunyi, dan rename
│       │   ├── AppListAdapter.kt        # Adapter RecyclerView text-only 1–4 kolom
│       │   └── widget/
│       │       ├── WidgetGridContainer.kt    # Grid ViewGroup untuk widget + kontrol edit
│       │       └── AlphabetScrollerView.kt   # Indeks cepat A–Z
│       └── util/
│           ├── L10n.kt                  # Teks dwibahasa (ID / EN)
│           └── UiUtils.kt               # Tipografi, custom font, warna & dp helper
```

## Build & Install

Pastikan Android SDK terpasang (`local.properties` menunjuk ke `sdk.dir`), lalu jalankan:

```bash
gradle assembleDebug
```

File APK debug akan dihasilkan di:

```
app/build/outputs/apk/debug/app-debug.apk
```

Pasang ke perangkat Android dengan ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
