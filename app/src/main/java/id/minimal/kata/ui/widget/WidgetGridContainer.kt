package id.minimal.kata.ui.widget

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import id.minimal.kata.data.LauncherConfig
import id.minimal.kata.data.PlacedWidget
import id.minimal.kata.util.L10n
import id.minimal.kata.util.UiUtils
import kotlin.math.max
import kotlin.math.roundToInt

class WidgetGridContainer(context: Context) : ViewGroup(context) {

    interface WidgetActionListener {
        fun onResize(widgetId: Int, newColSpan: Int, newRowSpan: Int)
        fun onMove(widgetId: Int, delta: Int)
        fun onRemove(widgetId: Int)
        fun onEnterEditMode()
    }

    var listener: WidgetActionListener? = null

    private var columns = 4
    private var rowHeightPx = UiUtils.dp(context, 76)
    private var gapPx = UiUtils.dp(context, 10)
    private var isEditMode = false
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
                wrapper.addView(
                    TextView(context).apply {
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
                    },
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
                val inset = UiUtils.dp(context, 4)
                wrapper.setPadding(inset, inset, inset, inset)
                addEditControls(wrapper, meta, index, config)
                installGestureHandling(wrapper, meta, index)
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

    private fun addEditControls(
        wrapper: FrameLayout,
        meta: PlacedWidget,
        index: Int,
        config: LauncherConfig
    ) {
        val remove = TextView(context).apply {
            text = "×"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = UiUtils.roundedBg(
                fillColor = 0xCC292929.toInt(),
                radiusDp = 18f,
                context = context,
                strokeColor = config.accentColor
            )
            contentDescription = "Remove widget"
            setOnClickListener { listener?.onRemove(meta.appWidgetId) }
        }
        val removeSize = UiUtils.dp(context, 32)
        wrapper.addView(
            remove,
            FrameLayout.LayoutParams(removeSize, removeSize, Gravity.TOP or Gravity.END).apply {
                val margin = UiUtils.dp(context, 6)
                topMargin = margin
                marginEnd = margin
            }
        )

        // Bottom-right drag handle. Its touch events are handled by the parent wrapper.
        val handle = TextView(context).apply {
            text = "⤢"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = UiUtils.roundedBg(
                fillColor = config.accentColor,
                radiusDp = 8f,
                context = context
            )
            contentDescription = "Drag to resize widget"
            isClickable = false
            isFocusable = false
        }
        val handleSize = UiUtils.dp(context, 34)
        wrapper.addView(
            handle,
            FrameLayout.LayoutParams(handleSize, handleSize, Gravity.BOTTOM or Gravity.END).apply {
                val margin = UiUtils.dp(context, 4)
                bottomMargin = margin
                marginEnd = margin
            }
        )

        // Display current dimensions unobtrusively in the top-left corner.
        val size = TextView(context).apply {
            text = "${meta.colSpan} × ${meta.rowSpan}"
            textSize = 11f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(
                UiUtils.dp(context, 7), UiUtils.dp(context, 4),
                UiUtils.dp(context, 7), UiUtils.dp(context, 4)
            )
            background = UiUtils.roundedBg(
                fillColor = 0xCC292929.toInt(),
                radiusDp = 7f,
                context = context
            )
            isClickable = false
        }
        wrapper.addView(
            size,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply {
                val margin = UiUtils.dp(context, 6)
                topMargin = margin
                marginStart = margin
            }
        )
    }

    private fun installGestureHandling(
        wrapper: FrameLayout,
        meta: PlacedWidget,
        initialIndex: Int
    ) {
        val touchSlop = UiUtils.dp(context, 12).toFloat()
        val resizeZone = UiUtils.dp(context, 48).toFloat()
        var downX = 0f
        var downY = 0f
        var lastResizeX = 0f
        var lastResizeY = 0f
        var resizing = false
        var dragging = false
        var moved = false
        var lastMoveDirection = 0

        wrapper.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    lastResizeX = event.rawX
                    lastResizeY = event.rawY
                    resizing = event.x >= view.width - resizeZone &&
                        event.y >= view.height - resizeZone
                    dragging = false
                    moved = false
                    lastMoveDirection = 0
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY

                    if (resizing) {
                        val stepX = UiUtils.dp(context, 56).toFloat()
                        val stepY = (rowHeightPx + gapPx).toFloat()
                        val deltaX = event.rawX - lastResizeX
                        val deltaY = event.rawY - lastResizeY
                        val colSteps = (deltaX / stepX).toInt()
                        val rowSteps = (deltaY / stepY).toInt()

                        if (colSteps != 0 || rowSteps != 0) {
                            val newCols = (meta.colSpan + colSteps).coerceIn(1, columns)
                            val newRows = (meta.rowSpan + rowSteps).coerceIn(1, 8)
                            if (newCols != meta.colSpan || newRows != meta.rowSpan) {
                                listener?.onResize(meta.appWidgetId, newCols, newRows)
                                lastResizeX += colSteps * stepX
                                lastResizeY += rowSteps * stepY
                            }
                        }
                        moved = true
                    } else if (kotlin.math.abs(dy) > touchSlop &&
                        kotlin.math.abs(dy) > kotlin.math.abs(dx)
                    ) {
                        dragging = true
                        val direction = if (dy > 0) 1 else -1
                        val threshold = max(view.height / 2f, UiUtils.dp(context, 48).toFloat())
                        if (kotlin.math.abs(dy) >= threshold && direction != lastMoveDirection) {
                            listener?.onMove(meta.appWidgetId, direction)
                            lastMoveDirection = direction
                            moved = true
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (!moved && !resizing && !dragging && initialIndex >= 0) {
                        // Consume the gesture in edit mode; taps do not launch widget content.
                    }
                    view.performClick()
                    true
                }

                else -> true
            }
        }
    }

    private data class PlacedRect(
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int
    )

    private fun computeLayout(availableWidth: Int): Pair<List<PlacedRect>, Int> {
        if (items.isEmpty() || availableWidth <= 0) return emptyList<PlacedRect>() to 0

        val totalGapW = gapPx * (columns - 1)
        val cellW = max(1f, (availableWidth - totalGapW).toFloat() / columns)
        val occupied = mutableListOf<BooleanArray>()

        fun ensureRows(rowCount: Int) {
            while (occupied.size < rowCount) occupied.add(BooleanArray(columns))
        }

        fun canPlace(row: Int, col: Int, colSpan: Int, rowSpan: Int): Boolean {
            if (col + colSpan > columns) return false
            ensureRows(row + rowSpan)
            for (r in row until row + rowSpan) {
                for (c in col until col + colSpan) {
                    if (occupied[r][c]) return false
                }
            }
            return true
        }

        fun mark(row: Int, col: Int, colSpan: Int, rowSpan: Int) {
            ensureRows(row + rowSpan)
            for (r in row until row + rowSpan) {
                for (c in col until col + colSpan) occupied[r][c] = true
            }
        }

        val rects = mutableListOf<PlacedRect>()
        var maxBottom = 0
        items.forEach { item ->
            val colSpan = item.meta.colSpan.coerceIn(1, columns)
            val rowSpan = item.meta.rowSpan.coerceIn(1, 8)
            var row = 0
            var col = 0
            var found = false

            while (!found) {
                for (candidateCol in 0..(columns - colSpan)) {
                    if (canPlace(row, candidateCol, colSpan, rowSpan)) {
                        col = candidateCol
                        found = true
                        break
                    }
                }
                if (!found) row++
            }

            mark(row, col, colSpan, rowSpan)
            val left = (col * (cellW + gapPx)).roundToInt()
            val top = row * (rowHeightPx + gapPx)
            val width = (colSpan * cellW + (colSpan - 1) * gapPx).roundToInt()
            val height = rowSpan * rowHeightPx + (rowSpan - 1) * gapPx
            rects.add(PlacedRect(left, top, width, height))
            maxBottom = max(maxBottom, top + height)
        }
        return rects to maxBottom
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val availableWidth = (
            MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        ).coerceAtLeast(0)
        val (rects, totalHeight) = computeLayout(availableWidth)

        items.forEachIndexed { index, item ->
            val rect = rects.getOrNull(index) ?: return@forEachIndexed
            item.wrapper.measure(
                MeasureSpec.makeMeasureSpec(rect.width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(rect.height, MeasureSpec.EXACTLY)
            )

            val density = resources.displayMetrics.density
            val widthDp = (rect.width / density).roundToInt().coerceAtLeast(40)
            val heightDp = (rect.height / density).roundToInt().coerceAtLeast(40)
            item.hostView?.let { host ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        host.updateAppWidgetSize(
                            Bundle(),
                            listOf(android.util.SizeF(widthDp.toFloat(), heightDp.toFloat()))
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        host.updateAppWidgetSize(Bundle(), widthDp, heightDp, widthDp, heightDp)
                    }
                } catch (_: Exception) {
                }
            }
        }

        val finalHeight = totalHeight + paddingTop + paddingBottom
        setMeasuredDimension(
            resolveSize(availableWidth + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(finalHeight, heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val availableWidth = (right - left - paddingLeft - paddingRight).coerceAtLeast(0)
        val (rects, _) = computeLayout(availableWidth)
        items.forEachIndexed { index, item ->
            val rect = rects.getOrNull(index) ?: return@forEachIndexed
            item.wrapper.layout(
                paddingLeft + rect.left,
                paddingTop + rect.top,
                paddingLeft + rect.left + rect.width,
                paddingTop + rect.top + rect.height
            )
        }
    }
}
