package id.minimal.kata.util

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import id.minimal.kata.data.FontFamilyOption
import id.minimal.kata.data.LauncherConfig
import java.io.File
import kotlin.math.roundToInt

object UiUtils {

    private var cachedCustomTypeface: Typeface? = null
    private var cachedCustomFontTimestamp: Long = -1L

    fun dp(context: Context, value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).roundToInt()
    }

    fun dpF(context: Context, value: Float): Float {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        )
    }

    fun withAlpha(color: Int, alphaPercent: Int): Int {
        val alpha = ((alphaPercent.coerceIn(0, 100) / 100f) * 255f).roundToInt()
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun resolveBaseBackground(config: LauncherConfig): Int {
        return if (config.themePreset.usesWallpaper) {
            withAlpha(0xFF000000.toInt(), config.wallpaperScrimPercent)
        } else {
            config.themePreset.bgColor
        }
    }

    fun resolveSecondaryText(config: LauncherConfig): Int {
        return withAlpha(config.themePreset.textPrimary, config.secondaryOpacityPercent)
    }

    fun resolveTypeface(config: LauncherConfig, customFontFile: File): Typeface {
        val base = when (config.fontFamily) {
            FontFamilyOption.SANS -> Typeface.create("sans-serif", Typeface.NORMAL)
            FontFamilyOption.SANS_LIGHT -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            FontFamilyOption.SANS_CONDENSED -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            FontFamilyOption.SERIF -> Typeface.create("serif", Typeface.NORMAL)
            FontFamilyOption.MONO -> Typeface.create("monospace", Typeface.NORMAL)
            FontFamilyOption.CUSTOM -> {
                if (customFontFile.exists() && customFontFile.length() > 0) {
                    val modified = customFontFile.lastModified()
                    if (cachedCustomTypeface == null || cachedCustomFontTimestamp != modified) {
                        cachedCustomTypeface = try {
                            Typeface.createFromFile(customFontFile)
                        } catch (_: Exception) {
                            Typeface.create("sans-serif-light", Typeface.NORMAL)
                        }
                        cachedCustomFontTimestamp = modified
                    }
                    cachedCustomTypeface ?: Typeface.SANS_SERIF
                } else {
                    Typeface.create("sans-serif-light", Typeface.NORMAL)
                }
            }
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, config.fontWeight.weight, false)
        } else {
            val style = if (config.fontWeight.weight >= 600) Typeface.BOLD else Typeface.NORMAL
            Typeface.create(base, style)
        }
    }

    fun invalidateCustomFontCache() {
        cachedCustomTypeface = null
        cachedCustomFontTimestamp = -1L
    }

    fun applyTypography(
        tv: TextView,
        config: LauncherConfig,
        typeface: Typeface,
        sizeSp: Float = config.appTextSizeSp.toFloat(),
        isSecondary: Boolean = false
    ) {
        tv.typeface = typeface
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        tv.letterSpacing = config.letterSpacingEm
        tv.setTextColor(
            if (isSecondary) resolveSecondaryText(config) else config.themePreset.textPrimary
        )
    }

    fun roundedBg(
        fillColor: Int,
        radiusDp: Float,
        context: Context,
        strokeColor: Int? = null,
        strokeWidthDp: Float = 1f
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpF(context, radiusDp)
            setColor(fillColor)
            if (strokeColor != null) {
                setStroke(dpF(context, strokeWidthDp).roundToInt().coerceAtLeast(1), strokeColor)
            }
        }
    }

    fun applyPressRippleFallback(view: View, rippleColor: Int) {
        val color = withAlpha(rippleColor, 55)
        val mask = android.graphics.drawable.ColorDrawable(Color.WHITE)
        view.background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(color),
            null,
            mask
        )
    }
}
