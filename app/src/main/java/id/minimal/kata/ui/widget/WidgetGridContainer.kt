package id.minimal.kata.ui.widget

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import id.minimal.kata.data.LauncherConfig
import id.minimal.kata.data.PlacedWidget
import id.minimal.kata.util.L10n
import id.minimal.kata.util.UiUtils
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Custom grid container that packs Android AppWidgets cleanly into N columns
 * with configurable cell height and gap, plus inline edit-mode resize/reorder controls.
 */
class WidgetGridContainer(context: Context) : ViewGroup(context) {

    interface WidgetActionListener {
        fun onResize(widgetId: Int, newColSpan: Int, newRowSpan: Int)
        fun onMove(widgetId: Int, delta: Int)
        fun onRemove(widgetId: Int)
        fun onEnterEditMode()
    }

    var listener: WidgetActionListener? = null

    private var columns: Int = 4
    private var rowHeightPx: Int = UiUtils.dp(context, 76)
    private var gapPx: Int = UiUtils.dp(context, 10)
    private var isEditMode: Boolean = false
    private val items = mutableListOf<ItemRecord>()

    private class ItemRecord(
        val meta: PlacedWidget,
        val wrapper: FrameLayout,
        val hostView: AppWidgetHostView?
    )

    fun configureGrid(config: LauncherConfig, editMode: Boolean) {
        columns = config.widgetGridColumns.coerceIn(2, 6)
        rowHeightPx = UiUtils.dp(context, config.widgetRowHeightDp)
        gapPx = UiUtils.dp(context, config.widgetGapDp)
        isEditMode = editMode
        requestLayout()
    }

    fun setWidgets(
        widgets: List<PlacedWidget>,
        config: LauncherConfig,
        l10n: L10n,
        editMode: Boolean,
        hostViewFactory: (PlacedWidget) -> AppWidgetHostView?
    ) {
        removeAllViews()
        items.clear()
        columns = config.widgetGridColumns.coerceIn(2, 6)
        rowHeightPx = UiUtils.dp(context, config.widgetRowHeightDp)
        gapPx = UiUtils.dp(context, config.widgetGapDp)
        isEditMode = editMode

        widgets.forEachIndexed { index, meta ->
            val wrapper = FrameLayout(context)
            val hostView = hostViewFactory(meta)

            if (hostView != null) {
                (hostView.parent as? ViewGroup)?.removeView(hostView)
                wrapper.addView(
                    hostView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            } else {
                val fallback = TextView(context).apply {
                    text = l10n.widgetMissing
                    gravity = Gravity.CENTER
                    setTextColor(UiUtils.resolveSecondaryText(config))
                    textSize = 13f
                    background = UiUtils.roundedBg(
                        fillColor = config.themePreset.surfaceColor,
                        radiusDp = 12f,
                        context = context,
                        strokeColor = config.themePreset.dividerColor
                    )
                }
                wrapper.addView(
                    fallback,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            }

            if (editMode) {
                wrapper.background = UiUtils.roundedBg(
                    fillColor = 0x00000000,
                    radiusDp = 14f,
                    context = context,
                    strokeColor = config.accentColor,
                    strokeWidthDp = 1.5f
                )
                val pad = UiUtils.dp(context, 4)
                wrapper.setPadding(pad, pad, pad, pad)
                wrapper.addView(
                    buildEditOverlay(meta, index, widgets.size, config, l10n),
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            } else {
                wrapper.setOnLongClickListener {
                    listener?.onEnterEditMode()
                    true
                }
            }

            addView(wrapper)
            items.add(ItemRecord(meta, wrapper, hostView))
        }

        requestLayout()
    }

    private fun buildEditOverlay(
        meta: PlacedWidget,
        index: Int,
        total: Int,
        config: LauncherConfig,
        l10n: L10n
    ): View {
        val overlay = FrameLayout(context).apply {
            background = UiUtils.roundedBg(
                fillColor = 0xA60E0E10.toInt(),
                radiusDp = 10f,
                context = context
            )
            isClickable = true
            isFocusable = true
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val p = UiUtils.dp(context, 8)
            setPadding(p, p, p, p)
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        fun pillButton(label: String, accent: Boolean = false, onClick: () -> Unit): TextView {
            return TextView(context).apply {
                text = label
                textSize = 12f
                setTextColor(if (accent) config.accentColor else 0xFFF2F2EE.toInt())
                val hp = UiUtils.dp(context, 10)
                val vp = UiUtils.dp(context, 6)
                setPadding(hp, vp, hp, vp)
                background = UiUtils.roundedBg(
                    fillColor = if (accent) 0x33FFFFFF else 0x22FFFFFF,
                    radiusDp = 8f,
                    context = context,
                    strokeColor = if (accent) config.accentColor else 0x44FFFFFF,
                    strokeWidthDp = 0.8f
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = UiUtils.dp(context, 6)
                }
                setOnClickListener { onClick() }
            }
        }

        if (index > 0) {
            topRow.addView(pillButton("↑ ${l10n.moveUp}") { listener?.onMove(meta.appWidgetId, -1) })
        }
        if (index < total - 1) {
            topRow.addView(pillButton("↓ ${l10n.moveDown}") { listener?.onMove(meta.appWidgetId, 1) })
        }
        topRow.addView(pillButton("× ${l10n.removeWidget}", accent = true) {
            listener?.onRemove(meta.appWidgetId)
        })

        val sizeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiUtils.dp(context, 8)
            }
        }

        val currentCol = meta.colSpan.coerceIn(1, columns)
        sizeRow.addView(pillButton("${l10n.widgetWidth} −") {
            if (currentCol > 1) listener?.onResize(meta.appWidgetId, currentCol - 1, meta.rowSpan)
        })
        sizeRow.addView(TextView(context).apply {
            text = "${currentCol}×${meta.rowSpan}"
            textSize = 12f
            setTextColor(0xFFF2F2EE.toInt())
            val hp = UiUtils.dp(context, 6)
            setPadding(hp, 0, hp, 0)
        })
        sizeRow.addView(pillButton("${l10n.widgetWidth} +") {
            if (currentCol < columns) listener?.onResize(meta.appWidgetId, currentCol + 1, meta.rowSpan)
        })

        val heightRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = UiUtils.dp(context, 6)
            }
        }
        heightRow.addView(pillButton("${l10n.widgetHeight} −") {
            if (meta.rowSpan > 1) listener?.onResize(meta.appWidgetId, currentCol, meta.rowSpan - 1)
        })
        heightRow.addView(pillButton("${l10n.widgetHeight} +") {
            if (meta.rowSpan < 8) listener?.onResize(meta.appWidgetId, currentCol, meta.rowSpan + 1)
        })

        container.addView(topRow)
        container.addView(sizeRow)
        container.addView(heightRow)
        overlay.addView(
            container,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        return overlay
    }

    private data class PlacedRect(val left: Int, val top: Int, val width: Int, val height: Int)

    private fun computeLayout(availableWidth: Int): Pair<List<PlacedRect>, Int> {
        if (items.isEmpty() || availableWidth <= 0) return emptyList<PlacedRect>() to 0

        val totalGapW = gapPx * (columns - 1)
        val cellW = max(1f, (availableWidth - totalGapW).toFloat() / columns)

        // Track occupancy per grid cell (dynamic rows)
        val occupied = mutableListOf<BooleanArray>()
        fun ensureRows(rowCount: Int) {
            while (occupied.size < rowCount) occupied.add(BooleanArray(columns))
        }

        fun canPlace(row: Int, col: Int, cSpan: Int, rSpan: Int): Boolean {
            if (col + cSpan > columns) return false
            ensureRows(row + rSpan)
            for (r in row until row + rSpan) {
                for (c in col until col + cSpan) {
                    if (occupied[r][c]) return false
                }
            }
            return true
        }

        fun mark(row: Int, col: Int, cSpan: Int, rSpan: Int) {
            ensureRows(row + rSpan)
            for (r in row until row + rSpan) {
                for (c in col until col + cSpan) {
                    occupied[r][c] = true
                }
            }
        }

        val rects = mutableListOf<PlacedRect>()
        var maxBottom = 0

        for (item in items) {
            val cSpan = item.meta.colSpan.coerceIn(1, columns)
            val rSpan = item.meta.rowSpan.coerceIn(1, 8)
            var placedRow = 0
            var placedCol = 0
            var found = false
            while (!found) {
                for (c in 0..(columns - cSpan)) {
                    if (canPlace(placedRow, c, cSpan, rSpan)) {
                        placedCol = c
                        found = true
                        break
                    }
                }
                if (!found) placedRow++
            }
            mark(placedRow, placedCol, cSpan, rSpan)

            val left = (placedCol * (cellW + gapPx)).roundToInt()
            val top = placedRow * (rowHeightPx + gapPx)
            val width = (cSpan * cellW + (cSpan - 1) * gapPx).roundToInt()
            val height = rSpan * rowHeightPx + (rSpan - 1) * gapPx
            rects.add(PlacedRect(left, top, width, height))
            maxBottom = max(maxBottom, top + height)
        }

        return rects to maxBottom
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val availableWidth = (MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight).coerceAtLeast(0)
        val (rects, totalHeight) = computeLayout(availableWidth)

        items.forEachIndexed { i, item ->
            val rect = rects.getOrNull(i) ?: return@forEachIndexed
            item.wrapper.measure(
                MeasureSpec.makeMeasureSpec(rect.width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(rect.height, MeasureSpec.EXACTLY)
            )
            // Inform widget host view of exact dp size so widgets render responsively
            val density = resources.displayMetrics.density
            val wDp = (rect.width / density).roundToInt().coerceAtLeast(40)
            val hDp = (rect.height / density).roundToInt().coerceAtLeast(40)
            item.hostView?.let { hv ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        hv.updateAppWidgetSize(Bundle(), listOf(SizeF(wDp.toFloat(), hDp.toFloat())))
                    } else {
                        @Suppress("DEPRECATION")
                        hv.updateAppWidgetSize(Bundle(), wDp, hDp, wDp, hDp)
                    }
                } catch (_: Exception) {
                }
            }
        }

        val finalH = totalHeight + paddingTop + paddingBottom
        setMeasuredDimension(
            resolveSize(availableWidth + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(finalH, heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val availableWidth = (r - l - paddingLeft - paddingRight).coerceAtLeast(0)
        val (rects, _) = computeLayout(availableWidth)
        items.forEachIndexed { i, item ->
            val rect = rects.getOrNull(i) ?: return@forEachIndexed
            item.wrapper.layout(
                paddingLeft + rect.left,
                paddingTop + rect.top,
                paddingLeft + rect.left + rect.width,
                paddingTop + rect.top + rect.height
            )
        }
    }
}
