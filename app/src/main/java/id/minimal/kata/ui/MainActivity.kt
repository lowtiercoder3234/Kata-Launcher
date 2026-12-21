package id.minimal.kata.ui

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import id.minimal.kata.KataApplication
import id.minimal.kata.data.AppEntry
import id.minimal.kata.data.AppRepository
import id.minimal.kata.data.LauncherConfig
import id.minimal.kata.data.LauncherPreferences
import id.minimal.kata.data.PlacedWidget
import id.minimal.kata.data.SearchPosition
import id.minimal.kata.data.SwipeOrientation
import id.minimal.kata.ui.widget.AlphabetScrollerView
import id.minimal.kata.ui.widget.WidgetGridContainer
import id.minimal.kata.util.L10n
import id.minimal.kata.util.UiUtils

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: LauncherPreferences
    private lateinit var repo: AppRepository
    private lateinit var config: LauncherConfig
    private lateinit var l10n: L10n
    private lateinit var typeface: Typeface
    private var appliedPrefsVersion: Long = -1L

    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var appWidgetHost: AppWidgetHost
    private var pendingWidgetId: Int = -1
    private var pendingCols: Int = 4
    private var pendingRows: Int = 2
    private var isWidgetEditMode: Boolean = false

    private var allApps: List<AppEntry> = emptyList()
    private var currentSearchQuery: String = ""

    // Root views
    private lateinit var rootFrame: FrameLayout
    private lateinit var pager: ViewPager2
    private lateinit var pageIndicatorBar: LinearLayout
    private lateinit var dot0: View
    private lateinit var dot1: View

    // Page 0 (Widget Home)
    private lateinit var homeRoot: LinearLayout
    private lateinit var homeTopBar: LinearLayout
    private lateinit var homeEditBtn: TextView
    private lateinit var homeAddWidgetBtn: TextView
    private lateinit var homeSettingsBtn: TextView
    private lateinit var clockBlock: LinearLayout
    private lateinit var clockView: TextClock
    private lateinit var dateView: TextClock
    private lateinit var favoritesContainer: LinearLayout
    private lateinit var homeScroll: ScrollView
    private lateinit var homeScrollInner: LinearLayout
    private lateinit var widgetGrid: WidgetGridContainer
    private lateinit var emptyWidgetBox: LinearLayout
    private lateinit var emptyWidgetTitle: TextView
    private lateinit var emptyWidgetHint: TextView
    private lateinit var emptyAddBtn: TextView
    private lateinit var emptyAppsHintBtn: TextView

    // Page 1 (App List)
    private lateinit var appsRoot: LinearLayout
    private lateinit var searchBarTopSlot: FrameLayout
    private lateinit var searchBarBottomSlot: FrameLayout
    private lateinit var searchInput: EditText
    private lateinit var appsHeaderRow: LinearLayout
    private lateinit var appsSettingsBtn: TextView
    private lateinit var appsRecycler: RecyclerView
    private lateinit var alphaScroller: AlphabetScrollerView
    private lateinit var appsEmptyText: TextView
    private lateinit var appListAdapter: AppListAdapter
    private lateinit var appGridLayoutManager: GridLayoutManager

    private var currentSystemBarsInsets = intArrayOf(0, 0, 0, 0) // left, top, right, bottom
    private var currentImeBottom = 0

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshAppsAndUi()
        }
    }

    private val widgetPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        @Suppress("DEPRECATION")
        val info: AppWidgetProviderInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            data.getParcelableExtra(WidgetPickerActivity.EXTRA_PROVIDER_INFO, AppWidgetProviderInfo::class.java)
        } else {
            data.getParcelableExtra(WidgetPickerActivity.EXTRA_PROVIDER_INFO)
        }
        val cols = data.getIntExtra(WidgetPickerActivity.EXTRA_DEFAULT_COLS, config.widgetGridColumns)
        val rows = data.getIntExtra(WidgetPickerActivity.EXTRA_DEFAULT_ROWS, 2)
        if (info != null) {
            beginAddWidget(info, cols, rows)
        }
    }

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingWidgetId != -1) {
            val info = appWidgetManager.getAppWidgetInfo(pendingWidgetId)
            if (info != null) {
                configureOrPlaceWidget(pendingWidgetId, info, pendingCols, pendingRows)
            } else {
                cleanupPendingWidget()
            }
        } else {
            cleanupPendingWidget()
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingWidgetId != -1) {
            val info = appWidgetManager.getAppWidgetInfo(pendingWidgetId)
            finalizePlaceWidget(pendingWidgetId, info, pendingCols, pendingRows)
        } else {
            cleanupPendingWidget()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        prefs = (application as KataApplication).prefs
        repo = AppRepository(this, prefs)
        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)

        config = prefs.getConfig()
        l10n = L10n(config.language)
        typeface = UiUtils.resolveTypeface(config, prefs.customFontFile)
        appliedPrefsVersion = prefs.version

        buildUi()
        setContentView(rootFrame)
        applyConfiguration(jumpToDefault = true)
        registerPackageReceiver()
        setupBackNavigation()

        if (intent?.getBooleanExtra(EXTRA_OPEN_WIDGET_PICKER, false) == true) {
            intent.removeExtra(EXTRA_OPEN_WIDGET_PICKER)
            launchWidgetPicker()
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            appWidgetHost.startListening()
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        super.onStop()
        try {
            appWidgetHost.stopListening()
        } catch (_: Exception) {
        }
    }

    override fun onResume() {
        super.onResume()
        if (appliedPrefsVersion != prefs.version) {
            config = prefs.getConfig()
            l10n = L10n(config.language)
            typeface = UiUtils.resolveTypeface(config, prefs.customFontFile)
            appliedPrefsVersion = prefs.version
            applyConfiguration(jumpToDefault = false)
        } else {
            refreshAppsAndUi()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_WIDGET_PICKER, false)) {
            intent.removeExtra(EXTRA_OPEN_WIDGET_PICKER)
            pager.setCurrentItem(0, false)
            launchWidgetPicker()
            return
        }
        // Pressing Home returns cleanly to default page (Widget Home)
        isWidgetEditMode = false
        clearSearch()
        hideKeyboard()
        refreshWidgets()
        pager.setCurrentItem(config.defaultPage.index, true)
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun registerPackageReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(packageReceiver, filter)
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    isWidgetEditMode -> {
                        isWidgetEditMode = false
                        refreshWidgets()
                    }
                    currentSearchQuery.isNotEmpty() -> {
                        clearSearch()
                    }
                    pager.currentItem != config.defaultPage.index -> {
                        hideKeyboard()
                        pager.setCurrentItem(config.defaultPage.index, true)
                    }
                    // Launcher stays alive on default home screen
                }
            }
        })
    }

    private fun buildUi() {
        rootFrame = FrameLayout(this)

        pager = ViewPager2(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            offscreenPageLimit = 1
        }

        buildHomePage()
        buildAppsPage()

        pager.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount(): Int = 2
            override fun getItemViewType(position: Int): Int = position
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                val view = if (viewType == 0) homeRoot else appsRoot
                (view.parent as? ViewGroup)?.removeView(view)
                view.layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                return object : RecyclerView.ViewHolder(view) {}
            }
            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {}
        }

        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updatePageIndicator(position)
                if (position == 1 && config.autoFocusSearchOnSwipe && config.searchPosition != SearchPosition.HIDDEN) {
                    searchInput.post { focusSearchKeyboard() }
                } else if (position == 0) {
                    hideKeyboard()
                }
            }
        })

        pageIndicatorBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            )
        }
        dot0 = View(this)
        dot1 = View(this)
        pageIndicatorBar.addView(dot0)
        pageIndicatorBar.addView(dot1)

        rootFrame.addView(pager)
        rootFrame.addView(pageIndicatorBar)

        ViewCompat.setOnApplyWindowInsetsListener(rootFrame) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            currentSystemBarsInsets = intArrayOf(bars.left, bars.top, bars.right, bars.bottom)
            currentImeBottom = ime.bottom
            applyInsetsPadding()
            insets
        }
    }

    private fun buildHomePage() {
        homeRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isLongClickable = true
            setOnLongClickListener {
                showHomeContextDialog()
                true
            }
        }

        homeTopBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        }

        homeAddWidgetBtn = TextView(this).apply {
            setOnClickListener { launchWidgetPicker() }
        }
        homeEditBtn = TextView(this).apply {
            setOnClickListener {
                isWidgetEditMode = !isWidgetEditMode
                refreshWidgets()
            }
        }
        homeSettingsBtn = TextView(this).apply {
            text = "⋯"
            setOnClickListener { openSettings() }
        }

        homeTopBar.addView(homeAddWidgetBtn)
        homeTopBar.addView(homeEditBtn)
        homeTopBar.addView(spacer)
        homeTopBar.addView(homeSettingsBtn)

        // Optional built-in minimalist Clock & Date header
        clockBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        clockView = TextClock(this).apply {
            setOnClickListener { openClockApp() }
            setOnLongClickListener {
                showHomeContextDialog()
                true
            }
        }
        dateView = TextClock(this).apply {
            setOnClickListener { openCalendarApp() }
            setOnLongClickListener {
                showHomeContextDialog()
                true
            }
        }
        clockBlock.addView(clockView)
        clockBlock.addView(dateView)

        // Optional favorites text strip on Home
        favoritesContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        homeScroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        homeScrollInner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setOnLongClickListener {
                showHomeContextDialog()
                true
            }
        }

        widgetGrid = WidgetGridContainer(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            listener = object : WidgetGridContainer.WidgetActionListener {
                override fun onResize(widgetId: Int, newColSpan: Int, newRowSpan: Int) {
                    val list = prefs.getPlacedWidgets().map {
                        if (it.appWidgetId == widgetId) it.copy(colSpan = newColSpan, rowSpan = newRowSpan) else it
                    }
                    prefs.savePlacedWidgets(list)
                    refreshWidgets()
                }

                override fun onMove(widgetId: Int, delta: Int) {
                    val list = prefs.getPlacedWidgets().toMutableList()
                    val idx = list.indexOfFirst { it.appWidgetId == widgetId }
                    val target = idx + delta
                    if (idx != -1 && target in list.indices) {
                        val item = list.removeAt(idx)
                        list.add(target, item)
                        prefs.savePlacedWidgets(list)
                        refreshWidgets()
                    }
                }

                override fun onRemove(widgetId: Int) {
                    removeWidgetById(widgetId)
                }

                override fun onEnterEditMode() {
                    if (!isWidgetEditMode) {
                        isWidgetEditMode = true
                        refreshWidgets()
                    }
                }
            }
        }

        // Empty widget state
        emptyWidgetBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnLongClickListener {
                showHomeContextDialog()
                true
            }
        }
        emptyWidgetTitle = TextView(this).apply {
            gravity = Gravity.CENTER
        }
        emptyWidgetHint = TextView(this).apply {
            gravity = Gravity.CENTER
        }
        val emptyBtnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiUtils.dp(this@MainActivity, 18)
            }
        }
        emptyAddBtn = TextView(this).apply {
            setOnClickListener { launchWidgetPicker() }
        }
        emptyAppsHintBtn = TextView(this).apply {
            setOnClickListener { pager.setCurrentItem(1, true) }
        }
        emptyBtnRow.addView(emptyAddBtn)
        emptyBtnRow.addView(emptyAppsHintBtn)

        emptyWidgetBox.addView(emptyWidgetTitle)
        emptyWidgetBox.addView(emptyWidgetHint)
        emptyWidgetBox.addView(emptyBtnRow)

        homeScrollInner.addView(widgetGrid)
        homeScrollInner.addView(emptyWidgetBox)
        homeScroll.addView(homeScrollInner)

        homeRoot.addView(homeTopBar)
        homeRoot.addView(clockBlock)
        homeRoot.addView(favoritesContainer)
        homeRoot.addView(homeScroll)
    }

    private fun buildAppsPage() {
        appsRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        appsHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val backHomeHint = TextView(this).apply {
            text = "←"
            textSize = 18f
            setPadding(0, UiUtils.dp(this@MainActivity, 4), UiUtils.dp(this@MainActivity, 12), UiUtils.dp(this@MainActivity, 4))
            setOnClickListener { pager.setCurrentItem(0, true) }
            tag = "back_home"
        }
        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
        }
        appsSettingsBtn = TextView(this).apply {
            text = "⋯"
            setOnClickListener { openSettings() }
        }
        appsHeaderRow.addView(backHomeHint)
        appsHeaderRow.addView(spacer)
        appsHeaderRow.addView(appsSettingsBtn)

        searchBarTopSlot = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        searchBarBottomSlot = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        searchInput = EditText(this).apply {
            isSingleLine = true
            background = null
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    val q = s?.toString().orEmpty()
                    currentSearchQuery = q
                    if (q.trim().equals(":settings", ignoreCase = true) || q.trim().equals(":pengaturan", ignoreCase = true)) {
                        clearSearch()
                        openSettings()
                        return
                    }
                    filterAndBindApps(allowAutoLaunch = before < count)
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        val listFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        appListAdapter = AppListAdapter(
            onAppClick = { entry ->
                hideKeyboard()
                repo.launchApp(entry)
            },
            onAppLongClick = { entry ->
                showAppContextDialog(entry)
            }
        )

        appGridLayoutManager = GridLayoutManager(this, 1).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    return if (appListAdapter.getItemViewType(position) == 0) spanCount else 1
                }
            }
        }

        appsRecycler = RecyclerView(this).apply {
            layoutManager = appGridLayoutManager
            adapter = appListAdapter
            itemAnimator = null
            overScrollMode = View.OVER_SCROLL_NEVER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        alphaScroller = AlphabetScrollerView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                UiUtils.dp(this@MainActivity, 24),
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.END or Gravity.CENTER_VERTICAL
            )
            onLetterSelected = { letter ->
                val pos = appListAdapter.getPositionForLetter(letter)
                if (pos >= 0) {
                    appGridLayoutManager.scrollToPositionWithOffset(pos, 0)
                }
            }
        }

        appsEmptyText = TextView(this).apply {
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        listFrame.addView(appsRecycler)
        listFrame.addView(appsEmptyText)
        listFrame.addView(alphaScroller)

        appsRoot.addView(appsHeaderRow)
        appsRoot.addView(searchBarTopSlot)
        appsRoot.addView(listFrame)
        appsRoot.addView(searchBarBottomSlot)
    }

    private fun applyConfiguration(jumpToDefault: Boolean) {
        // Theme background & system bars
        val bgColor = UiUtils.resolveBaseBackground(config)
        rootFrame.setBackgroundColor(bgColor)

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = config.themePreset.isLight
        controller.isAppearanceLightNavigationBars = config.themePreset.isLight
        if (config.showStatusBar) {
            controller.show(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.statusBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        // Swipe orientation
        pager.orientation = if (config.swipeOrientation == SwipeOrientation.VERTICAL) {
            ViewPager2.ORIENTATION_VERTICAL
        } else {
            ViewPager2.ORIENTATION_HORIZONTAL
        }

        // Page indicator
        pageIndicatorBar.visibility = if (config.showPageIndicator) View.VISIBLE else View.GONE
        updatePageIndicator(pager.currentItem)

        // Home Page styling
        applyHomeStyling()

        // Apps Page styling
        applyAppsStyling()

        // Padding insets
        applyInsetsPadding()

        // Data
        refreshAppsAndUi()
        refreshWidgets()

        if (jumpToDefault) {
            pager.setCurrentItem(config.defaultPage.index, false)
            updatePageIndicator(config.defaultPage.index)
        }
    }

    private fun applyInsetsPadding() {
        val padH = UiUtils.dp(this, config.screenPaddingHorizontalDp)
        val padV = UiUtils.dp(this, config.screenPaddingVerticalDp)
        val left = currentSystemBarsInsets[0] + padH
        val top = currentSystemBarsInsets[1] + padV
        val right = currentSystemBarsInsets[2] + padH
        val baseBottom = currentSystemBarsInsets[3] + padV
        val imeAwareBottom = maxOf(currentSystemBarsInsets[3], currentImeBottom) + padV

        homeRoot.setPadding(left, top, right, baseBottom)
        appsRoot.setPadding(left, top, right, imeAwareBottom)

        pageIndicatorBar.setPadding(
            0,
            0,
            0,
            currentSystemBarsInsets[3] + UiUtils.dp(this, 8)
        )
    }

    private fun applyHomeStyling() {
        val secondaryColor = UiUtils.resolveSecondaryText(config)

        homeTopBar.visibility = if (config.showSettingsButton || isWidgetEditMode) View.VISIBLE else View.GONE
        homeSettingsBtn.visibility = if (config.showSettingsButton) View.VISIBLE else View.GONE
        homeSettingsBtn.textSize = 22f
        homeSettingsBtn.setTextColor(secondaryColor)
        val btnPadH = UiUtils.dp(this, 8)
        val btnPadV = UiUtils.dp(this, 2)
        homeSettingsBtn.setPadding(btnPadH, btnPadV, 0, btnPadV)

        homeAddWidgetBtn.text = l10n.addWidget
        homeAddWidgetBtn.typeface = typeface
        homeAddWidgetBtn.textSize = 12f
        homeAddWidgetBtn.setTextColor(config.themePreset.textPrimary)
        homeAddWidgetBtn.setPadding(UiUtils.dp(this, 10), UiUtils.dp(this, 5), UiUtils.dp(this, 10), UiUtils.dp(this, 5))
        homeAddWidgetBtn.background = UiUtils.roundedBg(
            fillColor = config.themePreset.surfaceColor,
            radiusDp = 8f,
            context = this,
            strokeColor = config.themePreset.dividerColor
        )

        homeEditBtn.text = l10n.doneEditing
        homeEditBtn.typeface = typeface
        homeEditBtn.textSize = 12f
        homeEditBtn.setTextColor(config.accentColor)
        homeEditBtn.setPadding(UiUtils.dp(this, 10), UiUtils.dp(this, 5), UiUtils.dp(this, 10), UiUtils.dp(this, 5))
        homeEditBtn.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = UiUtils.dp(this@MainActivity, 8)
        }
        homeEditBtn.background = UiUtils.roundedBg(
            fillColor = config.themePreset.surfaceColor,
            radiusDp = 8f,
            context = this,
            strokeColor = config.accentColor
        )

        // Built-in clock header
        clockBlock.visibility = if (config.showClockHeader) View.VISIBLE else View.GONE
        clockBlock.gravity = config.textAlign.gravity
        clockBlock.setPadding(0, UiUtils.dp(this, 4), 0, UiUtils.dp(this, 14))

        clockView.format24Hour = if (config.use24HourClock) "HH:mm" else "h:mm"
        clockView.format12Hour = if (config.use24HourClock) "HH:mm" else "h:mm"
        UiUtils.applyTypography(clockView, config, typeface, config.clockTextSizeSp.toFloat(), isSecondary = false)
        clockView.gravity = config.textAlign.gravity

        dateView.visibility = if (config.showDate) View.VISIBLE else View.GONE
        dateView.format24Hour = "EEEE, d MMMM"
        dateView.format12Hour = "EEEE, d MMMM"
        UiUtils.applyTypography(dateView, config, typeface, 14f, isSecondary = true)
        dateView.gravity = config.textAlign.gravity
        dateView.setPadding(0, UiUtils.dp(this, 2), 0, 0)

        // Empty widget box styling
        emptyWidgetBox.setPadding(
            UiUtils.dp(this, 20),
            UiUtils.dp(this, 28),
            UiUtils.dp(this, 20),
            UiUtils.dp(this, 28)
        )
        emptyWidgetBox.background = UiUtils.roundedBg(
            fillColor = UiUtils.withAlpha(config.themePreset.surfaceColor, if (config.themePreset.usesWallpaper) 50 else 100),
            radiusDp = 16f,
            context = this,
            strokeColor = config.themePreset.dividerColor,
            strokeWidthDp = 1f
        )

        emptyWidgetTitle.text = config.textCase.transform(l10n.emptyWidgetTitle)
        UiUtils.applyTypography(emptyWidgetTitle, config, typeface, 17f, isSecondary = false)

        emptyWidgetHint.text = l10n.emptyWidgetHint
        UiUtils.applyTypography(emptyWidgetHint, config, typeface, 13f, isSecondary = true)
        emptyWidgetHint.setPadding(0, UiUtils.dp(this, 8), 0, 0)

        emptyAddBtn.text = l10n.addWidget
        emptyAddBtn.typeface = typeface
        emptyAddBtn.textSize = 13f
        emptyAddBtn.setTextColor(config.accentColor)
        emptyAddBtn.setPadding(UiUtils.dp(this, 14), UiUtils.dp(this, 9), UiUtils.dp(this, 14), UiUtils.dp(this, 9))
        emptyAddBtn.background = UiUtils.roundedBg(
            fillColor = 0x00000000,
            radiusDp = 10f,
            context = this,
            strokeColor = config.accentColor,
            strokeWidthDp = 1f
        )

        emptyAppsHintBtn.text = l10n.openAppList
        emptyAppsHintBtn.typeface = typeface
        emptyAppsHintBtn.textSize = 13f
        emptyAppsHintBtn.setTextColor(secondaryColor)
        emptyAppsHintBtn.setPadding(UiUtils.dp(this, 14), UiUtils.dp(this, 9), UiUtils.dp(this, 14), UiUtils.dp(this, 9))
        emptyAppsHintBtn.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = UiUtils.dp(this@MainActivity, 10)
        }
    }

    private fun applyAppsStyling() {
        val secondaryColor = UiUtils.resolveSecondaryText(config)

        appsHeaderRow.findViewWithTag<TextView>("back_home")?.setTextColor(secondaryColor)
        appsSettingsBtn.visibility = if (config.showSettingsButton) View.VISIBLE else View.GONE
        appsSettingsBtn.textSize = 22f
        appsSettingsBtn.setTextColor(secondaryColor)

        // Move search bar to top/bottom slot or hide
        (searchInput.parent as? ViewGroup)?.removeView(searchInput)
        searchBarTopSlot.removeAllViews()
        searchBarBottomSlot.removeAllViews()

        searchInput.hint = l10n.searchHint
        UiUtils.applyTypography(searchInput, config, typeface, (config.appTextSizeSp * 0.85f).coerceIn(14f, 20f))
        searchInput.setHintTextColor(secondaryColor)
        val spH = UiUtils.dp(this, 14)
        val spV = UiUtils.dp(this, 11)
        searchInput.setPadding(spH, spV, spH, spV)
        searchInput.background = UiUtils.roundedBg(
            fillColor = UiUtils.withAlpha(config.themePreset.surfaceColor, if (config.themePreset.usesWallpaper) 65 else 100),
            radiusDp = 10f,
            context = this,
            strokeColor = config.themePreset.dividerColor
        )

        when (config.searchPosition) {
            SearchPosition.TOP -> {
                searchBarTopSlot.visibility = View.VISIBLE
                searchBarBottomSlot.visibility = View.GONE
                searchBarTopSlot.setPadding(0, UiUtils.dp(this, 8), 0, UiUtils.dp(this, 10))
                searchBarTopSlot.addView(searchInput)
            }
            SearchPosition.BOTTOM -> {
                searchBarTopSlot.visibility = View.GONE
                searchBarBottomSlot.visibility = View.VISIBLE
                searchBarBottomSlot.setPadding(0, UiUtils.dp(this, 10), 0, UiUtils.dp(this, 10))
                searchBarBottomSlot.addView(searchInput)
            }
            SearchPosition.HIDDEN -> {
                searchBarTopSlot.visibility = View.GONE
                searchBarBottomSlot.visibility = View.GONE
            }
        }

        // Dynamic grid columns
        appGridLayoutManager.spanCount = config.appGridColumns.coerceIn(1, 4)

        // Right-edge alphabet scroller padding so text never collides
        val rightPad = if (config.showAlphaScroller) UiUtils.dp(this, 26) else 0
        appsRecycler.setPadding(0, UiUtils.dp(this, 4), rightPad, UiUtils.dp(this, 18))
        alphaScroller.setStyle(secondaryColor, config.accentColor, typeface)

        appsEmptyText.text = l10n.noAppsFound
        UiUtils.applyTypography(appsEmptyText, config, typeface, 15f, isSecondary = true)
    }

    private fun updatePageIndicator(activePage: Int) {
        val activeW = UiUtils.dp(this, 18)
        val inactiveW = UiUtils.dp(this, 6)
        val h = UiUtils.dp(this, 4)
        val gap = UiUtils.dp(this, 6)

        dot0.layoutParams = LinearLayout.LayoutParams(if (activePage == 0) activeW else inactiveW, h).apply {
            marginEnd = gap
        }
        dot0.background = UiUtils.roundedBg(
            fillColor = if (activePage == 0) config.accentColor else UiUtils.withAlpha(config.themePreset.textPrimary, 28),
            radiusDp = 4f,
            context = this
        )

        dot1.layoutParams = LinearLayout.LayoutParams(if (activePage == 1) activeW else inactiveW, h)
        dot1.background = UiUtils.roundedBg(
            fillColor = if (activePage == 1) config.accentColor else UiUtils.withAlpha(config.themePreset.textPrimary, 28),
            radiusDp = 4f,
            context = this
        )
    }

    private fun refreshAppsAndUi() {
        allApps = repo.loadAllApps()
        renderFavoritesOnHome()
        filterAndBindApps(allowAutoLaunch = false)
    }

    private fun renderFavoritesOnHome() {
        favoritesContainer.removeAllViews()
        if (!config.showFavoritesOnHome) {
            favoritesContainer.visibility = View.GONE
            return
        }
        val favKeys = prefs.getFavorites()
        val favApps = favKeys.mapNotNull { key -> allApps.firstOrNull { it.componentKey == key } }
        if (favApps.isEmpty()) {
            favoritesContainer.visibility = View.GONE
            return
        }

        favoritesContainer.visibility = View.VISIBLE
        favoritesContainer.setPadding(0, 0, 0, UiUtils.dp(this, 14))

        if (config.favoritesHorizontal) {
            val hsv = HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = config.textAlign.gravity or Gravity.CENTER_VERTICAL
            }
            favApps.forEach { app ->
                val tv = TextView(this).apply {
                    text = config.textCase.transform(app.displayLabel)
                    UiUtils.applyTypography(this, config, typeface, (config.appTextSizeSp * 0.8f).coerceIn(13f, 20f), isSecondary = true)
                    setTextColor(config.themePreset.textPrimary)
                    setPadding(0, UiUtils.dp(this@MainActivity, 4), UiUtils.dp(this@MainActivity, 16), UiUtils.dp(this@MainActivity, 4))
                    setOnClickListener { repo.launchApp(app) }
                    setOnLongClickListener {
                        showAppContextDialog(app)
                        true
                    }
                }
                row.addView(tv)
            }
            hsv.addView(row)
            favoritesContainer.addView(hsv)
        } else {
            favApps.forEach { app ->
                val tv = TextView(this).apply {
                    text = config.textCase.transform(app.displayLabel)
                    UiUtils.applyTypography(this, config, typeface, (config.appTextSizeSp * 0.88f).coerceIn(14f, 22f))
                    gravity = config.textAlign.gravity
                    setPadding(0, UiUtils.dp(this@MainActivity, 5), 0, UiUtils.dp(this@MainActivity, 5))
                    setOnClickListener { repo.launchApp(app) }
                    setOnLongClickListener {
                        showAppContextDialog(app)
                        true
                    }
                }
                favoritesContainer.addView(tv)
            }
        }
    }

    private fun filterAndBindApps(allowAutoLaunch: Boolean) {
        val query = currentSearchQuery.trim().lowercase()
        val visible = allApps.filter { !it.isHidden }
        val filtered = if (query.isEmpty()) {
            visible
        } else {
            visible.filter {
                it.displayLabel.lowercase().contains(query) ||
                    it.originalLabel.lowercase().contains(query)
            }
        }

        if (allowAutoLaunch && config.autoLaunchSingleMatch && query.isNotEmpty() && filtered.size == 1) {
            val target = filtered.first()
            clearSearch()
            hideKeyboard()
            repo.launchApp(target)
            return
        }

        val showHeaders = config.showAlphaHeaders && query.isEmpty() && config.appGridColumns == 1
        appListAdapter.submit(filtered, config, typeface, showHeaders)
        appsEmptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE

        if (config.showAlphaScroller && query.isEmpty()) {
            alphaScroller.setLetters(appListAdapter.getAvailableLetters())
        } else {
            alphaScroller.visibility = View.GONE
        }
    }

    private fun refreshWidgets() {
        val placed = prefs.getPlacedWidgets()
        homeAddWidgetBtn.visibility = if (isWidgetEditMode) View.VISIBLE else View.GONE
        homeEditBtn.visibility = if (isWidgetEditMode) View.VISIBLE else View.GONE
        homeTopBar.visibility = if (config.showSettingsButton || isWidgetEditMode) View.VISIBLE else View.GONE

        if (placed.isEmpty()) {
            widgetGrid.visibility = View.GONE
            emptyWidgetBox.visibility = if (config.showWidgetEmptyHint || isWidgetEditMode) View.VISIBLE else View.GONE
            return
        }

        emptyWidgetBox.visibility = View.GONE
        widgetGrid.visibility = View.VISIBLE

        widgetGrid.setWidgets(
            widgets = placed,
            config = config,
            l10n = l10n,
            editMode = isWidgetEditMode
        ) { meta ->
            createHostViewSafe(meta.appWidgetId)
        }
    }

    private fun createHostViewSafe(appWidgetId: Int): AppWidgetHostView? {
        return try {
            val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return null
            val hostView = appWidgetHost.createView(applicationContext, appWidgetId, info)
            hostView.setAppWidget(appWidgetId, info)
            hostView
        } catch (_: Exception) {
            null
        }
    }

    // --- Widget Add / Bind / Configure / Remove Flow ---

    private fun launchWidgetPicker() {
        val intent = Intent(this, WidgetPickerActivity::class.java)
        widgetPickerLauncher.launch(intent)
    }

    private fun beginAddWidget(info: AppWidgetProviderInfo, cols: Int, rows: Int) {
        val widgetId = appWidgetHost.allocateAppWidgetId()
        pendingWidgetId = widgetId
        pendingCols = cols.coerceIn(1, config.widgetGridColumns)
        pendingRows = rows.coerceIn(1, 6)

        val allowed = try {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, info.provider)
        } catch (_: Exception) {
            false
        }

        if (allowed) {
            configureOrPlaceWidget(widgetId, info, pendingCols, pendingRows)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            }
            try {
                bindWidgetLauncher.launch(bindIntent)
            } catch (_: Exception) {
                Toast.makeText(this, l10n.widgetBindError, Toast.LENGTH_SHORT).show()
                cleanupPendingWidget()
            }
        }
    }

    private fun configureOrPlaceWidget(widgetId: Int, info: AppWidgetProviderInfo, cols: Int, rows: Int) {
        if (info.configure != null) {
            val configIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            try {
                configureWidgetLauncher.launch(configIntent)
            } catch (_: Exception) {
                finalizePlaceWidget(widgetId, info, cols, rows)
            }
        } else {
            finalizePlaceWidget(widgetId, info, cols, rows)
        }
    }

    private fun finalizePlaceWidget(widgetId: Int, info: AppWidgetProviderInfo?, cols: Int, rows: Int) {
        val list = prefs.getPlacedWidgets().toMutableList()
        list.add(
            PlacedWidget(
                appWidgetId = widgetId,
                providerComponent = info?.provider?.flattenToString().orEmpty(),
                colSpan = cols.coerceIn(1, config.widgetGridColumns),
                rowSpan = rows.coerceIn(1, 6),
                order = list.size
            )
        )
        prefs.savePlacedWidgets(list)
        pendingWidgetId = -1
        refreshWidgets()
    }

    private fun cleanupPendingWidget() {
        if (pendingWidgetId != -1) {
            try {
                appWidgetHost.deleteAppWidgetId(pendingWidgetId)
            } catch (_: Exception) {
            }
            pendingWidgetId = -1
        }
    }

    private fun removeWidgetById(widgetId: Int) {
        val list = prefs.getPlacedWidgets().filterNot { it.appWidgetId == widgetId }
        prefs.savePlacedWidgets(list)
        try {
            appWidgetHost.deleteAppWidgetId(widgetId)
        } catch (_: Exception) {
        }
        if (list.isEmpty()) isWidgetEditMode = false
        refreshWidgets()
    }

    // --- Dialogs & Shortcuts ---

    private fun showHomeContextDialog() {
        val hasWidgets = prefs.getPlacedWidgets().isNotEmpty()
        val options = mutableListOf<String>()
        options.add(l10n.addWidget)
        if (hasWidgets) {
            options.add(if (isWidgetEditMode) l10n.doneEditing else l10n.editWidgets)
        }
        options.add(l10n.settings)

        AlertDialog.Builder(this)
            .setTitle(l10n.homeOptionsTitle)
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    l10n.addWidget -> launchWidgetPicker()
                    l10n.editWidgets -> {
                        isWidgetEditMode = true
                        refreshWidgets()
                    }
                    l10n.doneEditing -> {
                        isWidgetEditMode = false
                        refreshWidgets()
                    }
                    l10n.settings -> openSettings()
                }
            }
            .show()
    }

    private fun showAppContextDialog(entry: AppEntry) {
        val favLabel = if (entry.isFavorite) l10n.unpinFavorite else l10n.pinFavorite
        val actions = arrayOf(
            favLabel,
            l10n.renameApp,
            l10n.hideApp,
            l10n.appInfo,
            l10n.uninstall
        )
        AlertDialog.Builder(this)
            .setTitle(entry.displayLabel)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> {
                        prefs.toggleFavorite(entry.componentKey)
                        refreshAppsAndUi()
                    }
                    1 -> showRenameDialog(entry)
                    2 -> {
                        prefs.setAppHidden(entry.componentKey, true)
                        refreshAppsAndUi()
                    }
                    3 -> repo.openAppInfo(entry)
                    4 -> repo.requestUninstall(entry)
                }
            }
            .show()
    }

    private fun showRenameDialog(entry: AppEntry) {
        val input = EditText(this).apply {
            setText(entry.displayLabel)
            setSelection(text.length)
            hint = entry.originalLabel
            val p = UiUtils.dp(this@MainActivity, 16)
            setPadding(p, p, p, p)
        }
        AlertDialog.Builder(this)
            .setTitle(l10n.renameApp)
            .setMessage(l10n.renamePrompt)
            .setView(input)
            .setPositiveButton(l10n.save) { _, _ ->
                prefs.setCustomLabel(entry.componentKey, input.text.toString())
                refreshAppsAndUi()
            }
            .setNegativeButton(l10n.cancel, null)
            .show()
    }

    private fun openSettings() {
        hideKeyboard()
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    private fun openClockApp() {
        try {
            startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    private fun openCalendarApp() {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun clearSearch() {
        currentSearchQuery = ""
        if (::searchInput.isInitialized && searchInput.text.isNotEmpty()) {
            searchInput.setText("")
        }
    }

    private fun focusSearchKeyboard() {
        searchInput.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(searchInput, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val token = currentFocus?.windowToken ?: rootFrame.windowToken
        imm?.hideSoftInputFromWindow(token, 0)
        if (::searchInput.isInitialized) searchInput.clearFocus()
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 1024
        const val EXTRA_OPEN_WIDGET_PICKER = "open_widget_picker"
    }
}
