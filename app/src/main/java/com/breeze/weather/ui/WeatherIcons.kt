package com.breeze.weather.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Breeze's weather icons, drawn in full colour from one shared cloud shape so the set reads as a
 * family and every icon sits inside the same ~20 × 20 optical frame of the 24 × 24 viewport.
 * Draw them with [WeatherIcon], which picks the right tint.
 */

/** What an icon shows. */
enum class IconKind { CLEAR, CLOUD, FOG, DRIZZLE, RAIN, SNOW, STORM }

/**
 * Icon recipe for a WMO weather code.
 *
 * @param peek the sun (day) or moon (night) peeks out from behind the cloud's top right: partly
 *   cloudy, rain showers and snow showers.
 * @param count drops, streaks or flakes under the cloud; grows with intensity.
 * @param hail a thunderstorm with hail adds ice pellets beside the bolt.
 * @param freezing freezing rain or drizzle: shorter rain lands on a line of ice.
 */
data class IconSpec(
    val kind: IconKind,
    val peek: Boolean = false,
    val count: Int = 0,
    val hail: Boolean = false,
    val freezing: Boolean = false,
)

fun iconSpec(code: Int): IconSpec = when (code) {
    0, 1 -> IconSpec(IconKind.CLEAR)
    2 -> IconSpec(IconKind.CLOUD, peek = true)
    3 -> IconSpec(IconKind.CLOUD)
    45, 48 -> IconSpec(IconKind.FOG)
    51, 53, 55 -> IconSpec(IconKind.DRIZZLE, count = 2)
    56, 57 -> IconSpec(IconKind.DRIZZLE, count = 2, freezing = true)
    61 -> IconSpec(IconKind.RAIN, count = 3)
    63 -> IconSpec(IconKind.RAIN, count = 4)
    66 -> IconSpec(IconKind.RAIN, count = 3, freezing = true)
    67 -> IconSpec(IconKind.RAIN, count = 4, freezing = true)
    65 -> IconSpec(IconKind.RAIN, count = 5)
    80 -> IconSpec(IconKind.RAIN, peek = true, count = 3)
    81 -> IconSpec(IconKind.RAIN, peek = true, count = 4)
    82 -> IconSpec(IconKind.RAIN, peek = true, count = 5)
    71 -> IconSpec(IconKind.SNOW, count = 2)
    73, 77 -> IconSpec(IconKind.SNOW, count = 3)
    75 -> IconSpec(IconKind.SNOW, count = 4)
    85 -> IconSpec(IconKind.SNOW, peek = true, count = 2)
    86 -> IconSpec(IconKind.SNOW, peek = true, count = 3)
    95 -> IconSpec(IconKind.STORM)
    96, 99 -> IconSpec(IconKind.STORM, hail = true)
    else -> IconSpec(IconKind.CLOUD)
}

/** Full-colour icon for a WMO weather [code]. */
@Composable
fun WeatherIcon(code: Int, isDay: Boolean, modifier: Modifier = Modifier, contentDescription: String? = null) {
    Icon(weatherIcon(code, isDay), contentDescription = contentDescription, tint = weatherIconTint(code, isDay), modifier = modifier)
}

/**
 * The tint to draw [weatherIcon] with: every icon in the set is drawn in full colour, so this is
 * always [Color.Unspecified].
 */
@Suppress("UNUSED_PARAMETER")
fun weatherIconTint(code: Int, isDay: Boolean, palette: IconPalette = IconPalette.Sky): Color =
    Color.Unspecified

private val cache = HashMap<Triple<IconSpec, Boolean, IconPalette>, ImageVector>()

/**
 * The icon for a WMO weather [code]. The default [palette] is for the app's dark, sky-coloured
 * backgrounds; widgets on light backgrounds use [IconPalette.OnLight] so white clouds stay visible.
 */
fun weatherIcon(code: Int, isDay: Boolean, palette: IconPalette = IconPalette.Sky): ImageVector {
    val spec = iconSpec(code)
    // Day and night only differ where a sun or moon is drawn.
    val day = isDay || !(spec.kind == IconKind.CLEAR || spec.peek)
    return synchronized(cache) { cache.getOrPut(Triple(spec, day, palette)) { buildIcon(spec, day, palette) } }
}

// ---------- Palette ----------

/** The colours an icon is drawn with. */
data class IconPalette(
    val sun: Color,
    val moon: Color,
    val drop: Color,
    val bolt: Color,
    val ice: Color,
    val iceLine: Color,
    val glint: Color,
    val fog: Color,
    val snow: Color,
    /** Top and bottom of a plain cloud's gradient. */
    val cloud: Pair<Color, Color>,
    /** A light rain cloud's gradient; heavier rain darkens it towards [heavyRainCloud]. */
    val lightRainCloud: Pair<Color, Color>,
    val heavyRainCloud: Pair<Color, Color>,
    val stormCloud: Pair<Color, Color>,
) {
    companion object {
        /** For the app's dark and sky-coloured backgrounds: white clouds and a silver-blue moon. */
        val Sky = IconPalette(
            sun = Color(0xFFFFD54F),
            moon = Color(0xFFBDD0F4),
            drop = Color(0xFF64B5F6),
            bolt = Color(0xFFFFCA28),
            ice = Color(0xFFE0F2FE),
            iceLine = Color(0xFFA5D8F3),
            glint = Color.White,
            fog = Color.White.copy(alpha = 0.9f),
            snow = Color.White,
            cloud = Color.White to Color(0xFFE2E8F0),
            lightRainCloud = Color(0xFFF7F9FC) to Color(0xFFD9E0EA),
            heavyRainCloud = Color(0xFFD3DAE4) to Color(0xFFA7B2C2),
            stormCloud = Color(0xFFB9C2D0) to Color(0xFF7F8A9D),
        )

        /** For light backgrounds: slate clouds, a deeper sun and stronger blues. */
        val OnLight = IconPalette(
            sun = Color(0xFFFFB300),
            moon = Color(0xFF8C98BE),
            drop = Color(0xFF3D8EE0),
            bolt = Color(0xFFFFB300),
            ice = Color(0xFF8CC4EA),
            iceLine = Color(0xFF7DB7DE),
            glint = Color(0xFFE8F4FC),
            fog = Color(0xFF9AA6B8),
            snow = Color(0xFF7FA8D4),
            cloud = Color(0xFFC6D0DD) to Color(0xFF9EACBF),
            lightRainCloud = Color(0xFFBFCAD8) to Color(0xFF97A5B9),
            heavyRainCloud = Color(0xFFA3AFC0) to Color(0xFF75839A),
            stormCloud = Color(0xFF8D98AB) to Color(0xFF5F6B80),
        )
    }
}

// ---------- Layout (24 × 24 viewport, unified ~20 × 20 optical frame) ----------

/** Cloud width for precipitation icons without a sun or moon. */
private const val CLOUD_W = 19.6f
/** Lone cloud has no precipitation or peeking sun/moon, so it uses the full optical width. */
private const val LONE_CLOUD_W = 20.4f
/** Shower icons share the optical frame with a peeking sun or moon, so their cloud is narrower. */
private const val PEEK_CLOUD_W = 16.6f
/** Space between the cloud's bottom and whatever falls from it. */
private const val PRECIP_GAP = 1.4f

private fun buildIcon(spec: IconSpec, day: Boolean, p: IconPalette): ImageVector =
    ImageVector.Builder("Weather_${spec.kind}_${spec.peek}_${spec.count}_${spec.hail}_${spec.freezing}_$day", 24.dp, 24.dp, 24f, 24f).apply {
        if (spec.kind == IconKind.CLEAR) {
            if (day) sun(12f, 12f, 4.6f, rayFrom = 6.7f, rayTo = 9.0f, rayWidth = 1.8f, color = p.sun)
            else crescent(12.2f, 11.9f, 8.8f, color = p.moon)
            return@apply
        }

        if (spec.kind == IconKind.CLOUD && spec.peek) {
            partlyCloudy(day, p)
            return@apply
        }

        val hasPrecip = spec.kind != IconKind.CLOUD
        val cloudW = when {
            spec.peek -> PEEK_CLOUD_W
            hasPrecip -> CLOUD_W
            else -> LONE_CLOUD_W
        }
        val cloudH = cloudW * CLOUD_ASPECT
        val left = when {
            spec.peek && !day -> 2.25f
            spec.peek -> 2.0f
            else -> (24f - cloudW) / 2f
        }
        val top = when {
            spec.peek -> 5.4f // showers: sun or moon top right, precipitation below
            hasPrecip -> 2.2f
            else -> (24f - cloudH) / 2f // lone cloud, centred
        }
        val bottom = top + cloudH
        val cx = left + cloudW / 2f

        // Sun or moon goes first so the cloud covers its lower left.
        if (spec.peek) {
            if (day) {
                sun(16.7f, 7.3f, 2.8f, rayFrom = 3.85f, rayTo = 4.65f, rayWidth = 1.3f, color = p.sun)
            } else {
                // Match Clear Night and Partly Cloudy Night orientation (opening to top right).
                crescent(17.5f, 6.6f, 4.4f, biteX = 0.55f, color = p.moon)
            }
        }

        cloud(left, top, cloudW, cloudFill(spec, top, bottom, p))

        val precipTop = bottom + if (spec.peek) 1.1f else PRECIP_GAP
        when (spec.kind) {
            IconKind.FOG -> path(stroke = SolidColor(p.fog), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, bottom + 2.4f); horizontalLineTo(20f)
                moveTo(6.5f, bottom + 5.6f); horizontalLineTo(17.5f)
            }
            IconKind.DRIZZLE -> {
                // Freezing drizzle tucks the drops up to leave room for the ice.
                drop(cx - 2.6f, precipTop + if (spec.freezing) 1.6f else 2.2f, p.drop)
                drop(cx + 2.6f, precipTop + if (spec.freezing) 2.4f else 4.2f, p.drop)
            }
            IconKind.RAIN -> {
                val scale = when {
                    spec.freezing -> 0.68f
                    spec.peek -> 0.85f
                    else -> 1f
                }
                rainStreaks(spec.count, cx, precipTop, p.drop, scale = scale, compact = spec.peek)
            }
            IconKind.SNOW -> snowflakes(spec.count, cx, precipTop, p.snow, compact = spec.peek)
            IconKind.STORM -> {
                bolt(cx, bottom - 2.4f, p.bolt)
                if (spec.hail) {
                    dot(cx - 4.6f, precipTop + 3.2f, 1f, p.ice)
                    dot(cx + 4.8f, precipTop + 1.9f, 1f, p.ice)
                }
            }
            IconKind.CLOUD, IconKind.CLEAR -> Unit
        }
        if (spec.freezing) iceLine(cx, 21.2f, p)
    }.build()

/**
 * Partly cloudy: during the day, the shared cloud with the sun peeking behind its top right;
 * at night, the stock moon-and-cloud shape centred and scaled to match the rest of the set.
 */
private fun ImageVector.Builder.partlyCloudy(day: Boolean, p: IconPalette) {
    if (!day) {
        // NightsStay's bounds are x=[1.0..19.8], y=[2.0..21.9] (center ~10.4, 11.95).
        // Centre it at (12, 12) and scale slightly to match the optical size of Clear Night / Cloudy.
        val cx = 10.4f
        val cy = 11.95f
        val scale = 0.94f
        group(
            pivotX = cx,
            pivotY = cy,
            translationX = 12f - cx,
            translationY = 12f - cy,
            scaleX = scale,
            scaleY = scale,
        ) {
            Icons.Rounded.NightsStay.root.forEach { node ->
                if (node is VectorPath) {
                    addPath(
                        pathData = node.pathData,
                        pathFillType = node.pathFillType,
                        fill = SolidColor(p.moon),
                    )
                }
            }
        }
        return
    }
    val cloudW = 17.4f
    val cloudH = cloudW * CLOUD_ASPECT
    val left = 2.0f
    val top = 9.2f
    val r = 3.2f
    sun(15.8f, 9.6f, r, rayFrom = r + 1.15f, rayTo = r + 2.25f, rayWidth = 1.4f, color = p.sun)
    cloud(
        left = left,
        top = top,
        width = cloudW,
        fill = Brush.verticalGradient(listOf(p.cloud.first, p.cloud.second), startY = top, endY = top + cloudH),
    )
}

private fun cloudFill(spec: IconSpec, top: Float, bottom: Float, p: IconPalette): Brush {
    val (hi, lo) = when (spec.kind) {
        // Rain clouds darken as the rain gets heavier: 0 light … 1 heavy.
        IconKind.RAIN -> {
            val heaviness = (spec.count - 3) / 2f
            lerp(p.lightRainCloud.first, p.heavyRainCloud.first, heaviness) to lerp(p.lightRainCloud.second, p.heavyRainCloud.second, heaviness)
        }
        IconKind.DRIZZLE -> p.lightRainCloud
        IconKind.STORM -> p.stormCloud
        else -> p.cloud
    }
    return Brush.verticalGradient(listOf(hi, lo), startY = top, endY = bottom)
}

// ---------- Shapes ----------

// The cloud outline at scale 1 spans x 3.14–20.53, y 2.06–13.50.
private const val CLOUD_X0 = 3.14f
private const val CLOUD_Y0 = 2.06f
private const val CLOUD_BASE_W = 17.39f
private const val CLOUD_ASPECT = 11.44f / CLOUD_BASE_W

/** The app's cloud, scaled to [width] with its bounding box's top-left at ([left], [top]). */
private fun ImageVector.Builder.cloud(left: Float, top: Float, width: Float, fill: Brush) {
    val k = width / CLOUD_BASE_W
    val ox = left - CLOUD_X0 * k
    val oy = top - CLOUD_Y0 * k
    path(fill = fill) {
        moveTo(ox + 7f * k, oy + 13.5f * k)
        horizontalLineTo(ox + 17f * k)
        arcToRelative(3.5f * k, 3.5f * k, 0f, false, false, 0.4f * k, -6.98f * k)
        arcToRelative(5.6f * k, 5.6f * k, 0f, false, false, -10.7f * k, -0.9f * k)
        arcToRelative(3.95f * k, 3.95f * k, 0f, false, false, 0.3f * k, 7.88f * k)
        close()
    }
}

private fun ImageVector.Builder.dot(cx: Float, cy: Float, r: Float, color: Color) = path(fill = SolidColor(color)) {
    moveTo(cx - r, cy)
    arcTo(r, r, 0f, true, true, cx + r, cy)
    arcTo(r, r, 0f, true, true, cx - r, cy)
    close()
}

private fun ImageVector.Builder.sun(cx: Float, cy: Float, r: Float, rayFrom: Float, rayTo: Float, rayWidth: Float, color: Color) {
    path(stroke = SolidColor(color), strokeLineWidth = rayWidth, strokeLineCap = StrokeCap.Round) {
        for (a in 0 until 360 step 45) {
            val rad = Math.toRadians(a.toDouble())
            val dx = cos(rad).toFloat()
            val dy = sin(rad).toFloat()
            moveTo(cx + dx * rayFrom, cy + dy * rayFrom)
            lineTo(cx + dx * rayTo, cy + dy * rayTo)
        }
    }
    dot(cx, cy, r, color)
}

/**
 * A crescent moon: a disc of radius [r] with a bite taken from its top right, or its top left when
 * [biteX] is negative.
 */
private fun ImageVector.Builder.crescent(cx: Float, cy: Float, r: Float, biteX: Float = 0.55f, color: Color) {
    val bx = cx + r * biteX
    val by = cy - r * 0.45f
    val r2 = r * 0.82f
    val dx = bx - cx
    val dy = by - cy
    val d = hypot(dx, dy)
    // Where the two circles cross.
    val l = (r * r - r2 * r2 + d * d) / (2 * d)
    val h = sqrt(r * r - l * l)
    val ux = dx / d
    val uy = dy / d
    val p1x = cx + l * ux - h * uy
    val p1y = cy + l * uy + h * ux
    val p2x = cx + l * ux + h * uy
    val p2y = cy + l * uy - h * ux
    path(fill = SolidColor(color)) {
        moveTo(p1x, p1y)
        arcTo(r, r, 0f, true, true, p2x, p2y) // the outer edge, away from the bite
        arcTo(r2, r2, 0f, false, false, p1x, p1y) // back along the bite
        close()
    }
}

/** An upright teardrop whose round bottom is centred at ([cx], [cy]). */
private fun ImageVector.Builder.drop(cx: Float, cy: Float, color: Color) {
    val r = 1.35f
    path(fill = SolidColor(color)) {
        moveTo(cx, cy - 2.7f)
        lineTo(cx + r * 0.87f, cy - r * 0.5f)
        arcTo(r, r, 0f, true, true, cx - r * 0.87f, cy - r * 0.5f)
        close()
    }
}

/**
 * Slanted rain streaks centred under the cloud at [cx]. Every streak shares the same length,
 * slant direction, and vertical height, spaced evenly across the width of the cloud.
 */
private fun ImageVector.Builder.rainStreaks(
    n: Int,
    cx: Float,
    top: Float,
    color: Color,
    scale: Float = 1f,
    compact: Boolean = false,
) {
    val spacing = when {
        compact && n >= 4 -> 2.6f
        compact -> 2.95f
        n >= 4 -> 3.0f
        else -> 3.3f
    }
    val len = 3.2f * scale
    val slant = 0.38f // leftward run per unit of fall
    val y = top + if (scale < 0.75f) 0.25f else 0.45f
    // Centre the streaks' midpoints (not their tops) under the cloud.
    val firstX = cx - spacing * (n - 1) / 2f + (len * slant) / 2f
    val strokeW = when {
        compact && n >= 4 -> 1.35f
        compact -> 1.5f
        n >= 4 -> 1.45f
        else -> 1.65f
    }
    path(stroke = SolidColor(color), strokeLineWidth = strokeW, strokeLineCap = StrokeCap.Round) {
        repeat(n) { i ->
            val x = firstX + i * spacing
            moveTo(x, y)
            lineTo(x - len * slant, y + len)
        }
    }
}

/** The glaze freezing rain leaves: a pale ice line with a bright glint, centred at [cx]. */
private fun ImageVector.Builder.iceLine(cx: Float, y: Float, p: IconPalette) {
    path(stroke = SolidColor(p.iceLine), strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round) {
        moveTo(cx - 7.5f, y); lineTo(cx + 7.5f, y)
    }
    path(stroke = SolidColor(p.glint), strokeLineWidth = 0.7f, strokeLineCap = StrokeCap.Round) {
        moveTo(cx - 5.6f, y - 0.25f); lineTo(cx - 3.4f, y - 0.25f)
    }
}

/** Small six-armed flakes in two staggered rows. */
private fun ImageVector.Builder.snowflakes(
    n: Int,
    cx: Float,
    top: Float,
    color: Color,
    compact: Boolean = false,
) {
    val heavy = n >= 4 && !compact
    val r = when {
        heavy -> 1.12f
        compact -> 1.3f
        else -> 1.5f
    }
    val upper = top + r
    val lower = top + r + when {
        heavy -> 2.9f
        compact -> 1.4f
        else -> 2.1f
    }
    val spots = when {
        n == 2 && compact -> listOf(cx - 2.3f to upper, cx + 2.3f to lower)
        n == 2 -> listOf(cx - 2.6f to upper, cx + 2.6f to lower)
        n == 3 && compact -> listOf(cx - 3.8f to upper, cx to lower, cx + 3.8f to upper)
        n == 3 -> listOf(cx - 4.4f to upper, cx to lower, cx + 4.4f to upper)
        else -> listOf(
            cx - 5.2f to upper, cx - 1.2f to upper, cx + 2.8f to upper,
            cx - 2.8f to lower, cx + 1.2f to lower, cx + 5.2f to lower,
        )
    }
    val strokeW = when {
        heavy -> 0.85f
        compact -> 1.0f
        else -> 1.1f
    }
    path(stroke = SolidColor(color), strokeLineWidth = strokeW, strokeLineCap = StrokeCap.Round) {
        spots.forEach { (x, y) ->
            for (a in listOf(90, 30, -30)) {
                val rad = Math.toRadians(a.toDouble())
                val dx = cos(rad).toFloat() * r
                val dy = sin(rad).toFloat() * r
                moveTo(x - dx, y - dy)
                lineTo(x + dx, y + dy)
            }
        }
    }
}

/** A lightning bolt hanging from the cloud's base, starting at [y0]. */
private fun ImageVector.Builder.bolt(cx: Float, y0: Float, color: Color) = path(fill = SolidColor(color)) {
    val k = 1.12f
    moveTo(cx + 0.8f * k, y0)
    lineTo(cx - 2.4f * k, y0 + 4.6f * k)
    lineTo(cx - 0.2f * k, y0 + 4.6f * k)
    lineTo(cx - 1.4f * k, y0 + 8.4f * k)
    lineTo(cx + 2.6f * k, y0 + 3.2f * k)
    lineTo(cx + 0.4f * k, y0 + 3.2f * k)
    lineTo(cx + 2f * k, y0)
    close()
}
