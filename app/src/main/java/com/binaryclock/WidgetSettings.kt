package com.binaryclock

import android.content.Context
import android.text.format.DateFormat
import java.util.Locale

/** Day and date in the phone's language and order, e.g. "Tuesday, 15 Dec". */
fun datePattern(): String = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMM")

enum class ClockStyle(val label: String) {
    DOTS("Dots"),
    PIXELS("Pixels"),
    BULBS("Bulbs"),
}

enum class HourMode(val label: String) {
    SYSTEM("Follow phone"),
    H12("12-hour"),
    H24("24-hour"),
}

/**
 * Colour choices. Each has a light and a dark version, so the widget still
 * follows the phone's dark mode. WALLPAPER uses Android's wallpaper colours.
 */
enum class ClockColor(
    val label: String,
    val lightBg: Int, val lightFg: Int,
    val darkBg: Int, val darkFg: Int,
) {
    WALLPAPER("Wallpaper", 0, 0, 0, 0),
    MINT("Mint", 0xFFE3F5EC.toInt(), 0xFF1B7A55.toInt(), 0xFF10241C.toInt(), 0xFF6EE2B0.toInt()),
    OCEAN("Ocean", 0xFFE2EEFB.toInt(), 0xFF1F5FA8.toInt(), 0xFF0E1A2A.toInt(), 0xFF8CC4FF.toInt()),
    ROSE("Rose", 0xFFFBE6EC.toInt(), 0xFFB3264F.toInt(), 0xFF2A1018.toInt(), 0xFFFF9FB8.toInt()),
    AMBER("Amber", 0xFFFCF0DC.toInt(), 0xFF9A5B00.toInt(), 0xFF2A1C08.toInt(), 0xFFFFC56B.toInt()),
    LAVENDER("Lavender", 0xFFEEE8FB.toInt(), 0xFF5B3DB0.toInt(), 0xFF1A1428.toInt(), 0xFFC9B5FF.toInt()),
    MONO("Mono", 0xFFF2F2F2.toInt(), 0xFF1A1A1A.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt()),
}

enum class Background(val label: String, val alpha: Float) {
    SOLID("Solid", 1f),
    SEE_THROUGH("See-through", 0.55f),
    NONE("None", 0f),
}

/** One widget's own settings: each widget on the home screen can differ. */
data class WidgetSettings(
    val style: ClockStyle = ClockStyle.DOTS,
    val color: ClockColor = ClockColor.WALLPAPER,
    val background: Background = Background.SOLID,
    val hourMode: HourMode = HourMode.SYSTEM,
    val showDate: Boolean = true,
    val showSecondsDot: Boolean = true,
    /** Off by default: tapping the widget does nothing unless this is on. */
    val tapToReveal: Boolean = false,
) {
    /** TextClock formats (12-hour, 24-hour) for the normal time shown by tap to reveal. */
    fun revealFormats(): Pair<String, String> = when (hourMode) {
        HourMode.SYSTEM -> "h:mm a" to "HH:mm"
        HourMode.H12 -> "h:mm a" to "h:mm a"
        HourMode.H24 -> "HH:mm" to "HH:mm"
    }
}

object WidgetStore {
    private fun prefs(context: Context) =
        context.getSharedPreferences("widgets", Context.MODE_PRIVATE)

    private inline fun <reified E : Enum<E>> read(value: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == value } ?: default

    fun load(context: Context, widgetId: Int): WidgetSettings {
        val p = prefs(context)
        val d = WidgetSettings()
        return WidgetSettings(
            style = read(p.getString("$widgetId.style", null), d.style),
            color = read(p.getString("$widgetId.color", null), d.color),
            background = read(p.getString("$widgetId.background", null), d.background),
            hourMode = read(p.getString("$widgetId.hours", null), d.hourMode),
            showDate = p.getBoolean("$widgetId.date", d.showDate),
            showSecondsDot = p.getBoolean("$widgetId.secondsDot", d.showSecondsDot),
            tapToReveal = p.getBoolean("$widgetId.tapReveal", d.tapToReveal),
        )
    }

    fun save(context: Context, widgetId: Int, settings: WidgetSettings) {
        prefs(context).edit()
            .putString("$widgetId.style", settings.style.name)
            .putString("$widgetId.color", settings.color.name)
            .putString("$widgetId.background", settings.background.name)
            .putString("$widgetId.hours", settings.hourMode.name)
            .putBoolean("$widgetId.date", settings.showDate)
            .putBoolean("$widgetId.secondsDot", settings.showSecondsDot)
            .putBoolean("$widgetId.tapReveal", settings.tapToReveal)
            .apply()
    }

    fun delete(context: Context, widgetId: Int) {
        prefs(context).edit()
            .remove("$widgetId.style")
            .remove("$widgetId.color")
            .remove("$widgetId.background")
            .remove("$widgetId.hours")
            .remove("$widgetId.date")
            .remove("$widgetId.secondsDot")
            .remove("$widgetId.tapReveal")
            .apply()
    }
}
