package com.sahl.tv

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal enum class OccasionStripStyle {
    SADU,
    CRESCENT_STARS,
    GEOMETRIC,
    NONE
}

internal enum class OccasionBadgeStyle {
    QATAR_FLAG,
    CRESCENT_LANTERN,
    STAR_CRESCENT,
    MINIMAL_CRESCENT
}

internal data class OccasionTheme(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val primaryColor: Int,
    val secondaryColor: Int,
    val glowAlpha: Int,
    val cardTintAlpha: Int,
    val stripStyle: OccasionStripStyle,
    val badgeStyle: OccasionBadgeStyle
)

internal val OCCASION_PRESETS: Map<String, OccasionTheme> = linkedMapOf(
    "national" to OccasionTheme(
        id = "national",
        titleEn = "Qatar National Day",
        titleAr = "اليوم الوطني لقطر",
        primaryColor = Color.parseColor("#8A1538"),
        secondaryColor = Color.parseColor("#D4AF37"),
        glowAlpha = 52,
        cardTintAlpha = 42,
        stripStyle = OccasionStripStyle.SADU,
        badgeStyle = OccasionBadgeStyle.QATAR_FLAG
    ),
    "ramadan" to OccasionTheme(
        id = "ramadan",
        titleEn = "Ramadan Kareem",
        titleAr = "رمضان كريم",
        primaryColor = Color.parseColor("#D4AF37"),
        secondaryColor = Color.parseColor("#0F172A"),
        glowAlpha = 48,
        cardTintAlpha = 38,
        stripStyle = OccasionStripStyle.CRESCENT_STARS,
        badgeStyle = OccasionBadgeStyle.CRESCENT_LANTERN
    ),
    "eid_fitr" to OccasionTheme(
        id = "eid_fitr",
        titleEn = "Eid al-Fitr",
        titleAr = "عيد الفطر المبارك",
        primaryColor = Color.parseColor("#0F766E"),
        secondaryColor = Color.parseColor("#D4AF37"),
        glowAlpha = 50,
        cardTintAlpha = 42,
        stripStyle = OccasionStripStyle.GEOMETRIC,
        badgeStyle = OccasionBadgeStyle.STAR_CRESCENT
    ),
    "eid_adha" to OccasionTheme(
        id = "eid_adha",
        titleEn = "Eid al-Adha",
        titleAr = "عيد الأضحى المبارك",
        primaryColor = Color.parseColor("#0F766E"),
        secondaryColor = Color.parseColor("#D4AF37"),
        glowAlpha = 50,
        cardTintAlpha = 42,
        stripStyle = OccasionStripStyle.GEOMETRIC,
        badgeStyle = OccasionBadgeStyle.STAR_CRESCENT
    ),
    "arafah" to OccasionTheme(
        id = "arafah",
        titleEn = "Day of Arafah",
        titleAr = "يوم عرفة",
        primaryColor = Color.parseColor("#1E3A5F"),
        secondaryColor = Color.parseColor("#CBD5E1"),
        glowAlpha = 46,
        cardTintAlpha = 38,
        stripStyle = OccasionStripStyle.NONE,
        badgeStyle = OccasionBadgeStyle.MINIMAL_CRESCENT
    ),
    "ashura" to OccasionTheme(
        id = "ashura",
        titleEn = "Day of Ashura",
        titleAr = "يوم عاشوراء",
        primaryColor = Color.parseColor("#1E3A5F"),
        secondaryColor = Color.parseColor("#CBD5E1"),
        glowAlpha = 46,
        cardTintAlpha = 38,
        stripStyle = OccasionStripStyle.NONE,
        badgeStyle = OccasionBadgeStyle.MINIMAL_CRESCENT
    ),
    "hijri_new_year" to OccasionTheme(
        id = "hijri_new_year",
        titleEn = "Hijri New Year",
        titleAr = "رأس السنة الهجرية",
        primaryColor = Color.parseColor("#1E3A5F"),
        secondaryColor = Color.parseColor("#CBD5E1"),
        glowAlpha = 46,
        cardTintAlpha = 38,
        stripStyle = OccasionStripStyle.NONE,
        badgeStyle = OccasionBadgeStyle.MINIMAL_CRESCENT
    )
)

internal var seasonPreview: String? = null
internal var seasonPreviewUntil = 0L

/** Active occasion key ("national", "ramadan", "eid_fitr", "eid_adha", "arafah", "ashura", "hijri_new_year") or null. */
internal fun MainActivity.season(today: LocalDate = LocalDate.now()): String? {
    val forced = seasonPreview?.takeIf { System.currentTimeMillis() < seasonPreviewUntil }
    if (forced != null) return forced.takeIf { OCCASION_PRESETS.containsKey(it) }
    if (!prefs.getBoolean("seasonOn", true)) return null
    val h = Islamic.hijri(today, hijriAdj)
    return when {
        h.m == 8 -> "ramadan"
        h.m == 9 && h.d <= 3 -> "eid_fitr"
        h.m == 11 && h.d in 10..13 -> "eid_adha"
        h.m == 11 && h.d == 9 -> "arafah"
        h.m == 0 && h.d == 10 -> "ashura"
        h.m == 0 && h.d == 1 -> "hijri_new_year"
        today.monthValue == 12 && today.dayOfMonth in 10..18 -> "national"
        else -> null
    }
}

internal fun MainActivity.activeOccasionTheme(today: LocalDate = LocalDate.now()): OccasionTheme? =
    season(today)?.let { OCCASION_PRESETS[it] }

internal fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

internal fun blendTintOverBase(baseColor: Int, tintColor: Int, tintAlpha: Int): Int {
    val t = tintAlpha.coerceIn(0, 255) / 255f
    val r = (Color.red(baseColor) * (1f - t) + Color.red(tintColor) * t).toInt().coerceIn(0, 255)
    val g = (Color.green(baseColor) * (1f - t) + Color.green(tintColor) * t).toInt().coerceIn(0, 255)
    val b = (Color.blue(baseColor) * (1f - t) + Color.blue(tintColor) * t).toInt().coerceIn(0, 255)
    return Color.argb(Color.alpha(baseColor), r, g, b)
}

/**
 * Wraps the base wallpaper with a lightweight top-down ambient glow for the active occasion.
 * No side borders and no full-screen bitmap allocation.
 */
internal class SeasonalBackdrop(
    private val base: Drawable,
    private val theme: OccasionTheme,
    private val density: Float
) : Drawable() {

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var glowHeight = 0f
    private var glowShader: Shader? = null

    private fun dp(v: Float) = v * density

    init {
        base.callback = object : Callback {
            override fun invalidateDrawable(who: Drawable) { invalidateSelf() }
            override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {}
            override fun unscheduleDrawable(who: Drawable, what: Runnable) {}
        }
    }

    override fun onBoundsChange(b: Rect) {
        base.bounds = b
        rebuildShader(b)
    }

    private fun rebuildShader(b: Rect) {
        if (b.width() <= 0 || b.height() <= 0) {
            glowShader = null
            glowHeight = 0f
            return
        }
        glowHeight = min(b.height() * 0.34f, dp(220f))
        val top = b.top.toFloat()
        val c0 = withAlpha(theme.primaryColor, theme.glowAlpha)
        val c1 = withAlpha(theme.primaryColor, theme.glowAlpha / 2)
        glowShader = LinearGradient(
            0f, top, 0f, top + glowHeight,
            intArrayOf(c0, c1, Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun draw(c: Canvas) {
        base.draw(c)
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        if (glowShader == null) rebuildShader(b)
        val shader = glowShader ?: return
        glowPaint.shader = shader
        c.drawRect(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.top + glowHeight, glowPaint)
        glowPaint.shader = null
    }

    override fun setAlpha(alpha: Int) { base.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { base.colorFilter = cf }
    @Deprecated("Deprecated in Java") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/**
 * Lightweight (~8dp) top decorative strip rendered with pre-allocated Paint/Path objects.
 */
internal class OccasionStripView(ctx: Context) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Float) = v * d

    private var theme: OccasionTheme? = null
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val clipPath = Path()
    private val shapePath = Path()
    private val cutoutPath = Path()
    private val rect = RectF()

    init {
        isFocusable = false
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setTheme(t: OccasionTheme?) {
        theme = t
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val t = theme ?: return
        if (t.stripStyle == OccasionStripStyle.NONE) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val radius = h / 2f
        rect.set(0f, 0f, w, h)
        clipPath.reset()
        clipPath.addRoundRect(rect, radius, radius, Path.Direction.CW)

        val save = c.save()
        c.clipPath(clipPath)

        when (t.stripStyle) {
            OccasionStripStyle.SADU -> drawSadu(c, w, h, t)
            OccasionStripStyle.CRESCENT_STARS -> drawCrescentStars(c, w, h, t)
            OccasionStripStyle.GEOMETRIC -> drawGeometric(c, w, h, t)
            OccasionStripStyle.NONE -> {}
        }

        c.restoreToCount(save)

        strokePaint.color = withAlpha(
            if (t.id == "ramadan") t.primaryColor else t.secondaryColor,
            70
        )
        strokePaint.strokeWidth = dp(0.75f)
        c.drawRoundRect(rect, radius, radius, strokePaint)
    }

    private fun drawSadu(c: Canvas, w: Float, h: Float, t: OccasionTheme) {
        bgPaint.color = withAlpha(t.primaryColor, 130)
        c.drawRect(0f, 0f, w, h, bgPaint)

        val step = dp(16f)
        val cy = h * 0.5f
        val r = h * 0.34f
        var x = step * 0.5f
        var i = 0
        while (x < w + step) {
            shapePath.reset()
            shapePath.moveTo(x, cy - r)
            shapePath.lineTo(x + r, cy)
            shapePath.lineTo(x, cy + r)
            shapePath.lineTo(x - r, cy)
            shapePath.close()
            accentPaint.color = if (i % 2 == 0) withAlpha(t.secondaryColor, 150) else Color.argb(115, 255, 255, 255)
            c.drawPath(shapePath, accentPaint)
            x += step
            i++
        }
    }

    private fun drawCrescentStars(c: Canvas, w: Float, h: Float, t: OccasionTheme) {
        bgPaint.color = withAlpha(t.secondaryColor, 145)
        c.drawRect(0f, 0f, w, h, bgPaint)

        val step = dp(22f)
        val cy = h * 0.5f
        val r = h * 0.32f
        accentPaint.color = withAlpha(t.primaryColor, 175)
        var x = step * 0.5f
        var i = 0
        while (x < w + step) {
            if (i % 2 == 0) {
                shapePath.reset()
                shapePath.addCircle(x, cy, r, Path.Direction.CW)
                cutoutPath.reset()
                cutoutPath.addCircle(x + r * 0.45f, cy - r * 0.15f, r * 0.82f, Path.Direction.CW)
                shapePath.op(cutoutPath, Path.Op.DIFFERENCE)
                c.drawPath(shapePath, accentPaint)
            } else {
                draw4Star(c, x, cy, r * 0.9f, accentPaint)
            }
            x += step
            i++
        }
    }

    private fun drawGeometric(c: Canvas, w: Float, h: Float, t: OccasionTheme) {
        bgPaint.color = withAlpha(t.primaryColor, 130)
        c.drawRect(0f, 0f, w, h, bgPaint)

        val step = dp(18f)
        val cy = h * 0.5f
        val r = h * 0.34f
        accentPaint.color = withAlpha(t.secondaryColor, 155)
        var x = step * 0.5f
        var i = 0
        while (x < w + step) {
            if (i % 2 == 0) {
                draw8Star(c, x, cy, r, accentPaint)
            } else {
                c.drawCircle(x, cy, r * 0.35f, accentPaint)
            }
            x += step
            i++
        }
    }

    private fun draw4Star(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        shapePath.reset()
        for (k in 0 until 8) {
            val a = Math.PI / 4.0 * k - Math.PI / 2.0
            val rr = if (k % 2 == 0) r else r * 0.36f
            val px = cx + (rr * cos(a)).toFloat()
            val py = cy + (rr * sin(a)).toFloat()
            if (k == 0) shapePath.moveTo(px, py) else shapePath.lineTo(px, py)
        }
        shapePath.close()
        c.drawPath(shapePath, p)
    }

    private fun draw8Star(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        shapePath.reset()
        for (k in 0 until 16) {
            val a = Math.PI / 8.0 * k - Math.PI / 2.0
            val rr = if (k % 2 == 0) r else r * 0.52f
            val px = cx + (rr * cos(a)).toFloat()
            val py = cy + (rr * sin(a)).toFloat()
            if (k == 0) shapePath.moveTo(px, py) else shapePath.lineTo(px, py)
        }
        shapePath.close()
        c.drawPath(shapePath, p)
    }
}

/**
 * Small circular vector emblem placed next to the countdown text under weather.
 */
internal class OccasionBadgeView(ctx: Context) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private fun dp(v: Float) = v * d

    private var theme: OccasionTheme? = null
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val clipPath = Path()
    private val shapePath = Path()
    private val cutoutPath = Path()

    init {
        isFocusable = false
        isClickable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setTheme(t: OccasionTheme?) {
        theme = t
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val t = theme ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = min(cx, cy) - dp(1f)
        if (r <= 0f) return

        when (t.badgeStyle) {
            OccasionBadgeStyle.QATAR_FLAG -> drawQatarFlag(c, cx, cy, r, t)
            OccasionBadgeStyle.CRESCENT_LANTERN -> drawCrescentLantern(c, cx, cy, r, t)
            OccasionBadgeStyle.STAR_CRESCENT -> drawStarCrescent(c, cx, cy, r, t)
            OccasionBadgeStyle.MINIMAL_CRESCENT -> drawMinimalCrescent(c, cx, cy, r, t)
        }
    }

    private fun drawQatarFlag(c: Canvas, cx: Float, cy: Float, r: Float, t: OccasionTheme) {
        clipPath.reset()
        clipPath.addCircle(cx, cy, r, Path.Direction.CW)
        val save = c.save()
        c.clipPath(clipPath)

        // Maroon field
        fillPaint.color = t.primaryColor
        c.drawRect(cx - r, cy - r, cx + r, cy + r, fillPaint)

        // White hoist with serrated edge
        val hoistX = cx - r * 0.28f
        val toothW = r * 0.22f
        val teeth = 5
        val step = (2f * r) / (teeth * 2f)
        shapePath.reset()
        shapePath.moveTo(cx - r, cy - r)
        shapePath.lineTo(hoistX, cy - r)
        for (i in 0 until teeth * 2) {
            val y = (cy - r) + step * (i + 1)
            val x = if (i % 2 == 0) hoistX + toothW else hoistX
            shapePath.lineTo(x, y)
        }
        shapePath.lineTo(cx - r, cy + r)
        shapePath.close()
        fillPaint.color = Color.WHITE
        c.drawPath(shapePath, fillPaint)

        c.restoreToCount(save)

        strokePaint.color = withAlpha(t.secondaryColor, 210)
        strokePaint.strokeWidth = dp(1.2f)
        c.drawCircle(cx, cy, r, strokePaint)
    }

    private fun drawCrescentLantern(c: Canvas, cx: Float, cy: Float, r: Float, t: OccasionTheme) {
        fillPaint.color = withAlpha(t.secondaryColor, 235)
        c.drawCircle(cx, cy, r, fillPaint)

        strokePaint.color = withAlpha(t.primaryColor, 210)
        strokePaint.strokeWidth = dp(1.2f)
        c.drawCircle(cx, cy, r, strokePaint)

        // Crescent on the left/top
        fillPaint.color = t.primaryColor
        val cr = r * 0.42f
        val mx = cx - r * 0.16f
        val my = cy - r * 0.05f
        shapePath.reset()
        shapePath.addCircle(mx, my, cr, Path.Direction.CW)
        cutoutPath.reset()
        cutoutPath.addCircle(mx + cr * 0.46f, my - cr * 0.16f, cr * 0.84f, Path.Direction.CW)
        shapePath.op(cutoutPath, Path.Op.DIFFERENCE)
        c.drawPath(shapePath, fillPaint)

        // Small lantern silhouette on the right
        val lx = cx + r * 0.30f
        val ly = cy - r * 0.16f
        val lw = r * 0.24f
        val lh = r * 0.42f
        strokePaint.color = t.primaryColor
        strokePaint.strokeWidth = dp(0.9f)
        c.drawLine(lx, cy - r * 0.48f, lx, ly, strokePaint)
        shapePath.reset()
        shapePath.moveTo(lx - lw * 0.55f, ly + lh * 0.22f)
        shapePath.lineTo(lx, ly)
        shapePath.lineTo(lx + lw * 0.55f, ly + lh * 0.22f)
        shapePath.lineTo(lx + lw * 0.45f, ly + lh * 0.88f)
        shapePath.lineTo(lx - lw * 0.45f, ly + lh * 0.88f)
        shapePath.close()
        c.drawPath(shapePath, fillPaint)
    }

    private fun drawStarCrescent(c: Canvas, cx: Float, cy: Float, r: Float, t: OccasionTheme) {
        fillPaint.color = withAlpha(t.primaryColor, 235)
        c.drawCircle(cx, cy, r, fillPaint)

        strokePaint.color = withAlpha(t.secondaryColor, 210)
        strokePaint.strokeWidth = dp(1.2f)
        c.drawCircle(cx, cy, r, strokePaint)

        // 8-point star
        fillPaint.color = t.secondaryColor
        val sr = r * 0.44f
        val sx = cx - r * 0.10f
        shapePath.reset()
        for (k in 0 until 16) {
            val a = Math.PI / 8.0 * k - Math.PI / 2.0
            val rr = if (k % 2 == 0) sr else sr * 0.52f
            val px = sx + (rr * cos(a)).toFloat()
            val py = cy + (rr * sin(a)).toFloat()
            if (k == 0) shapePath.moveTo(px, py) else shapePath.lineTo(px, py)
        }
        shapePath.close()
        c.drawPath(shapePath, fillPaint)

        // Small crescent accent
        val cr = r * 0.22f
        val mx = cx + r * 0.34f
        val my = cy - r * 0.24f
        shapePath.reset()
        shapePath.addCircle(mx, my, cr, Path.Direction.CW)
        cutoutPath.reset()
        cutoutPath.addCircle(mx + cr * 0.45f, my - cr * 0.15f, cr * 0.82f, Path.Direction.CW)
        shapePath.op(cutoutPath, Path.Op.DIFFERENCE)
        c.drawPath(shapePath, fillPaint)
    }

    private fun drawMinimalCrescent(c: Canvas, cx: Float, cy: Float, r: Float, t: OccasionTheme) {
        fillPaint.color = withAlpha(t.primaryColor, 230)
        c.drawCircle(cx, cy, r, fillPaint)

        strokePaint.color = withAlpha(t.secondaryColor, 200)
        strokePaint.strokeWidth = dp(1.1f)
        c.drawCircle(cx, cy, r, strokePaint)

        fillPaint.color = t.secondaryColor
        val cr = r * 0.48f
        shapePath.reset()
        shapePath.addCircle(cx, cy, cr, Path.Direction.CW)
        cutoutPath.reset()
        cutoutPath.addCircle(cx + cr * 0.46f, cy - cr * 0.18f, cr * 0.84f, Path.Direction.CW)
        shapePath.op(cutoutPath, Path.Op.DIFFERENCE)
        c.drawPath(shapePath, fillPaint)
    }
}

/**
 * Synchronizes the top occasion strip + pill, the weather countdown badge, and the Next Prayer card tint.
 */
internal fun MainActivity.applyOccasionTheme(theme: OccasionTheme?) {
    if (occasionReady) {
        if (theme == null) {
            occasionHeader.visibility = View.GONE
            mainCol.setPadding(0, dp(28), 0, 0)
        } else {
            occasionHeader.visibility = View.VISIBLE
            mainCol.setPadding(0, dp(20), 0, 0)

            val showStrip = theme.stripStyle != OccasionStripStyle.NONE
            occasionStrip.visibility = if (showStrip) View.VISIBLE else View.GONE
            occasionStrip.setTheme(if (showStrip) theme else null)

            val pillBase = if (theme.id == "ramadan") theme.secondaryColor else theme.primaryColor
            val pillBorder = if (theme.id == "ramadan") theme.primaryColor else theme.secondaryColor
            occasionPill.text = if (ar) theme.titleAr else theme.titleEn
            occasionPill.setTextColor(Color.parseColor("#F7F5EE"))
            occasionPill.background = GradientDrawable().apply {
                setColor(withAlpha(pillBase, 215))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), withAlpha(pillBorder, 165))
            }
        }
    }
    if (wxBoxReady) {
        if (theme == null) {
            occasionBadge.visibility = View.GONE
            occasionBadge.setTheme(null)
        } else {
            occasionBadge.visibility = View.VISIBLE
            occasionBadge.setTheme(theme)
        }
    }
    if (panelReady) {
        nextPrayerCard.background = nextPrayerCardBg(nextPrayerCard.hasFocus())
    }
}
