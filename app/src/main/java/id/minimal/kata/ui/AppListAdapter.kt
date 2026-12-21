package id.minimal.kata.ui

import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import id.minimal.kata.data.AppEntry
import id.minimal.kata.data.LauncherConfig
import id.minimal.kata.util.UiUtils

sealed class AppListItem {
    data class Header(val letter: String) : AppListItem()
    data class App(val entry: AppEntry) : AppListItem()
}

class AppListAdapter(
    private val onAppClick: (AppEntry) -> Unit,
    private val onAppLongClick: (AppEntry) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val items = mutableListOf<AppListItem>()
    private val letterPositions = mutableMapOf<String, Int>()
    private var config = LauncherConfig()
    private var typeface: Typeface = Typeface.SANS_SERIF

    fun submit(
        apps: List<AppEntry>,
        newConfig: LauncherConfig,
        newTypeface: Typeface,
        useHeaders: Boolean
    ) {
        config = newConfig
        typeface = newTypeface
        items.clear()
        letterPositions.clear()

        if (useHeaders && newConfig.appGridColumns == 1) {
            var lastLetter = ""
            apps.forEach { app ->
                val firstChar = app.displayLabel.firstOrNull()?.uppercaseChar() ?: '#'
                val letter = if (firstChar.isLetter()) firstChar.toString() else "#"
                if (letter != lastLetter) {
                    letterPositions[letter] = items.size
                    items.add(AppListItem.Header(letter))
                    lastLetter = letter
                }
                items.add(AppListItem.App(app))
            }
        } else {
            apps.forEach { app ->
                val firstChar = app.displayLabel.firstOrNull()?.uppercaseChar() ?: '#'
                val letter = if (firstChar.isLetter()) firstChar.toString() else "#"
                if (!letterPositions.containsKey(letter)) {
                    letterPositions[letter] = items.size
                }
                items.add(AppListItem.App(app))
            }
        }

        notifyDataSetChanged()
    }

    fun getAvailableLetters(): List<String> = letterPositions.keys.toList()

    fun getPositionForLetter(letter: String): Int = letterPositions[letter] ?: -1

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is AppListItem.Header -> TYPE_HEADER
            is AppListItem.App -> TYPE_APP
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val ctx = parent.context
        if (viewType == TYPE_HEADER) {
            val tv = TextView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            return HeaderVH(tv)
        }

        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            isClickable = true
            isFocusable = true
        }
        val title = TextView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        val divider = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            )
        }
        container.addView(title)
        container.addView(divider)
        return AppVH(container, title, divider)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val ctx = holder.itemView.context
        when (val item = items[position]) {
            is AppListItem.Header -> {
                val tv = (holder as HeaderVH).tv
                tv.text = config.textCase.transform(item.letter)
                tv.typeface = typeface
                tv.textSize = (config.appTextSizeSp * 0.62f).coerceIn(10f, 14f)
                tv.letterSpacing = 0.16f
                tv.setTextColor(config.accentColor)
                tv.gravity = config.textAlign.gravity or Gravity.CENTER_VERTICAL
                val topPad = UiUtils.dp(ctx, (config.appRowSpacingDp + 10).coerceAtLeast(14))
                val botPad = UiUtils.dp(ctx, 4)
                tv.setPadding(0, topPad, 0, botPad)
            }
            is AppListItem.App -> {
                val vh = holder as AppVH
                val entry = item.entry
                val display = config.textCase.transform(entry.displayLabel)
                vh.title.text = display
                UiUtils.applyTypography(vh.title, config, typeface, config.appTextSizeSp.toFloat())
                vh.title.gravity = config.textAlign.gravity or Gravity.CENTER_VERTICAL

                val vPad = UiUtils.dp(ctx, (config.appRowSpacingDp / 2).coerceAtLeast(4))
                val hPad = if (config.appGridColumns > 1) {
                    UiUtils.dp(ctx, (config.appColSpacingDp / 2).coerceAtLeast(2))
                } else {
                    0
                }
                vh.title.setPadding(hPad, vPad, hPad, vPad)

                UiUtils.applyPressRippleFallback(vh.itemView, config.themePreset.dividerColor)

                vh.divider.visibility = if (config.showAppDividers && config.appGridColumns == 1) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
                vh.divider.setBackgroundColor(config.themePreset.dividerColor)

                vh.itemView.setOnClickListener { onAppClick(entry) }
                vh.itemView.setOnLongClickListener {
                    onAppLongClick(entry)
                    true
                }
            }
        }
    }

    private class HeaderVH(val tv: TextView) : RecyclerView.ViewHolder(tv)
    private class AppVH(
        root: View,
        val title: TextView,
        val divider: View
    ) : RecyclerView.ViewHolder(root)

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_APP = 1
    }
}
