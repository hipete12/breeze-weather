package com.breeze.weather.widget

import com.breeze.weather.data.Place
import kotlinx.serialization.Serializable

/**
 * The widgets Breeze offers. Each is its own entry in the launcher's widget picker (with its own
 * provider class, preview and default size), but they share one renderer: a kind only sets the
 * defaults and which section matters most when space is short.
 *
 * @param defaultWidthDp / defaultHeightDp a typical size at the default cell span, used for
 *   previews and before the launcher reports the real size.
 */
enum class WidgetKind(
    val title: String,
    val description: String,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int,
) {
    NOW("Now", "Temperature and conditions at a glance", 170, 80),
    CONDITIONS("Current conditions", "Today's temperature, conditions and high and low", 170, 170),
    HOURLY("Hourly forecast", "Current conditions and the next hours", 350, 170),
    DAILY("Daily forecast", "Current conditions and the days ahead", 350, 260),
    DETAILS("Weather details", "Feels like, humidity, wind, UV and more", 170, 170),
    FORECAST("Complete forecast", "Now, hourly and daily in one large widget", 350, 350),
    HOURLY_STRIP("Hourly strip", "Temperature, high and low, and the next hours in one row", 350, 80),
    DAILY_STRIP("Daily strip", "Temperature, high and low, and the next days in one row", 350, 80),
    MINI("Mini", "Temperature with today's high and low, in a single cell", 80, 80),
    CLOCK("Clock", "Time, date and day of the week at a glance", 170, 170);

    /**
     * Strips are one row: the current temperature with today's high and low, then (for the hourly
     * and daily strips) a few forecast columns. No place or condition text, so they stay compact.
     */
    val isStrip: Boolean get() = this == HOURLY_STRIP || this == DAILY_STRIP || this == MINI

    /** Clock shows only the local time, date and day of the week — no weather or location needed. */
    val isClock: Boolean get() = this == CLOCK

    /** Whether this widget needs a place and weather forecast. */
    val needsWeather: Boolean get() = !isClock

    /** The 4×1 strips can show the place name under the temperature (the Mini has no room). */
    val stripCanShowPlace: Boolean get() = this == HOURLY_STRIP || this == DAILY_STRIP

    /** Sections shown by default, before the user changes anything. */
    val defaultSections: Set<WidgetSection>
        get() = when (this) {
            NOW, CONDITIONS, CLOCK -> setOf(WidgetSection.HEADER)
            HOURLY -> setOf(WidgetSection.HEADER, WidgetSection.HOURLY)
            DAILY -> setOf(WidgetSection.HEADER, WidgetSection.DAILY)
            DETAILS -> setOf(WidgetSection.DETAILS)
            FORECAST -> setOf(WidgetSection.HEADER, WidgetSection.HOURLY, WidgetSection.DAILY)
            HOURLY_STRIP, DAILY_STRIP, MINI -> setOf(WidgetSection.HEADER)
        }

    /** The section kept first when the widget is too small for everything the user turned on. */
    val primarySection: WidgetSection
        get() = when (this) {
            NOW, CONDITIONS, HOURLY_STRIP, DAILY_STRIP, MINI, CLOCK -> WidgetSection.HEADER
            HOURLY, FORECAST -> WidgetSection.HOURLY
            DAILY -> WidgetSection.DAILY
            DETAILS -> WidgetSection.DETAILS
        }

    /** Whether the user can choose sections; "Now", "Clock" and the strips have a fixed arrangement. */
    val hasSections: Boolean get() = this != NOW && !isStrip && !isClock

    fun defaultConfig(): WidgetConfig = WidgetConfig(
        theme = if (isClock) WidgetTheme.DARK else WidgetTheme.SKY,
        sections = defaultSections,
        showHighLow = this != NOW && !isClock,
        showPlace = !isClock,
        showCondition = !isClock,
        metrics = if (this == DETAILS) Metric.DETAILS_DEFAULT else Metric.DEFAULT,
    )

    companion object {
        fun fromName(name: String?): WidgetKind? = entries.firstOrNull { it.name == name }
    }
}

/** Parts of a widget, top to bottom. */
@Serializable
enum class WidgetSection(val label: String) {
    HEADER("Current conditions"),
    HOURLY("Hourly forecast"),
    DAILY("Daily forecast"),
    DETAILS("Details"),
}

/** Background and text colours. */
@Serializable
enum class WidgetTheme {
    /** The app's look: a gradient that follows the current conditions and time of day. */
    SKY,

    /** Follows the system: Material You colours on Android 12+, otherwise light or dark mode. */
    SYSTEM,
    DARK,
    LIGHT,
}

@Serializable
enum class TextScale(val factor: Float, val label: String) {
    SMALL(0.88f, "Small"),
    DEFAULT(1f, "Default"),
    LARGE(1.15f, "Large"),
}

@Serializable
enum class TapAction(val label: String) {
    OPEN_APP("Open Breeze"),
    REFRESH("Refresh"),
    SETTINGS("Widget settings"),
}

/**
 * Readings the details section (and the side of a wide current-conditions widget) can show.
 *
 * @param shortLabel for tiles and the side column, where space is tight.
 */
@Serializable
enum class Metric(val label: String, val shortLabel: String = label) {
    FEELS_LIKE("Feels like"),
    HUMIDITY("Humidity"),
    WIND("Wind"),
    UV("UV index"),
    RAIN_CHANCE("Chance of rain", "Rain"),
    PRECIPITATION("Precipitation", "Rain today"),
    SUNRISE("Sunrise"),
    SUNSET("Sunset"),
    CLOUD_COVER("Cloud cover", "Clouds"),
    HIGH_LOW("High / low", "High/low");

    companion object {
        val DEFAULT = listOf(FEELS_LIKE, HUMIDITY, WIND, RAIN_CHANCE)
        val DETAILS_DEFAULT = listOf(FEELS_LIKE, HUMIDITY, WIND, UV)
    }
}

/**
 * One widget's settings. Stored as JSON per widget id, so new fields need defaults; unknown
 * fields from newer versions are ignored.
 *
 * @param place the place to show, or null to follow the device's location.
 * @param opacity background opacity, 0 (none: text straight on the wallpaper) to 100.
 * @param hourStep hours between columns in the hourly forecast (1, 2 or 3).
 * @param metrics readings for the details section, in the order the user picked them.
 * @param colorTemps strips: colour high and low temperatures from cold blue to hot red.
 * @param stripCount strips: the most hours or days to show; fewer when they don't fit.
 * @param stripPlace hourly and daily strips: the place name under the temperature. Separate from
 *   [showPlace] (on by default for the other widgets) so strips stay compact unless asked.
 * @param showWeekDots clock widget: show the 7-day week progress indicator beside the weekday.
 */
@Serializable
data class WidgetConfig(
    val place: Place? = null,
    val theme: WidgetTheme = WidgetTheme.SKY,
    val opacity: Int = 100,
    val textScale: TextScale = TextScale.DEFAULT,
    val sections: Set<WidgetSection> = setOf(WidgetSection.HEADER),
    val showPlace: Boolean = true,
    val showCondition: Boolean = true,
    val showHighLow: Boolean = true,
    val showFeelsLike: Boolean = false,
    val showUpdated: Boolean = false,
    val hourStep: Int = 1,
    val showRainChance: Boolean = true,
    val showRangeBars: Boolean = true,
    val metrics: List<Metric> = Metric.DEFAULT,
    val tapAction: TapAction = TapAction.OPEN_APP,
    val colorTemps: Boolean = true,
    val stripCount: Int = 5,
    val stripPlace: Boolean = false,
    val showWeekDots: Boolean = true,
) {
    val followsLocation: Boolean get() = place == null

    /** Drops out-of-range values (from hand-edited or future data) back into range. */
    fun sanitized(): WidgetConfig = copy(
        opacity = opacity.coerceIn(0, 100),
        hourStep = hourStep.coerceIn(1, 3),
        stripCount = stripCount.coerceIn(MIN_STRIP_COUNT, MAX_STRIP_COUNT),
        metrics = metrics.distinct(),
        sections = sections.ifEmpty { setOf(WidgetSection.HEADER) },
    )

    companion object {
        const val MIN_STRIP_COUNT = 3
        const val MAX_STRIP_COUNT = 8
    }
}
