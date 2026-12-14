package com.binaryclock

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.util.SizeF
import androidx.core.graphics.ColorUtils
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews

/**
 * Android widgets can't use custom fonts, so the dots are drawn as an image
 * and redrawn at the start of every minute by an alarm.
 */
class BinaryClockWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, buildViews(context, it, reveal = false)) }
        scheduleNextTick(context)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { WidgetStore.delete(context, it) }
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(tickIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TICK,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> updateAll(context)

            ACTION_REVEAL -> reveal(context, intent)
            else -> super.onReceive(context, intent)
        }
    }

    /** Show the normal time, then switch back to binary after 3 seconds. */
    private fun reveal(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        if (!WidgetStore.load(context, id).tapToReveal) return
        val manager = AppWidgetManager.getInstance(context)
        manager.updateAppWidget(id, buildViews(context, id, reveal = true))
        val pending = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({
            manager.updateAppWidget(id, buildViews(context, id, reveal = false))
            pending.finish()
        }, REVEAL_MILLIS)
    }

    companion object {
        private const val ACTION_REVEAL = "com.binaryclock.action.REVEAL"
        private const val ACTION_TICK = "com.binaryclock.action.TICK"
        private const val REVEAL_MILLIS = 3_000L

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BinaryClockWidget::class.java))
            ids.forEach { manager.updateAppWidget(it, buildViews(context, it, reveal = false)) }
            if (ids.isNotEmpty()) scheduleNextTick(context)
        }

        private fun tickIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, BinaryClockWidget::class.java).setAction(ACTION_TICK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** Wake at the start of the next minute. Not a wake-up alarm: it waits while the screen is off. */
        private fun scheduleNextTick(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val now = System.currentTimeMillis()
            val next = (now / 60_000 + 1) * 60_000 + 50
            if (alarms.canScheduleExactAlarms()) {
                alarms.setExact(AlarmManager.RTC, next, tickIntent(context))
            } else {
                alarms.setWindow(AlarmManager.RTC, next, 5_000, tickIntent(context))
            }
        }

        /**
         * One layout per size; the home screen shows the largest that fits:
         * small (about 2x2 and under), standard (3x2 and up), wide (a 4x1 strip).
         */
        fun buildViews(context: Context, widgetId: Int, reveal: Boolean): RemoteViews {
            val settings = WidgetStore.load(context, widgetId)
            // One bitmap shared by all three layouts; it is only sent once.
            val image = BinaryRenderer.render(settings.style, BinaryRenderer.faceNow(context, settings.hourMode))
            fun layout(res: Int, roomForDate: Boolean) =
                layoutViews(context, widgetId, settings, image, reveal, res, roomForDate)

            return RemoteViews(
                mapOf(
                    SizeF(60f, 60f) to layout(R.layout.widget_small, roomForDate = false),
                    SizeF(150f, 130f) to layout(R.layout.widget_clock, roomForDate = true),
                    SizeF(230f, 56f) to layout(R.layout.widget_wide, roomForDate = true),
                ),
            )
        }

        private fun layoutViews(
            context: Context,
            widgetId: Int,
            settings: WidgetSettings,
            image: Bitmap,
            reveal: Boolean,
            layoutRes: Int,
            roomForDate: Boolean,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutRes)
            views.setImageViewBitmap(R.id.clock_image, image)
            views.setViewVisibility(R.id.seconds, if (settings.showSecondsDot) View.VISIBLE else View.GONE)

            val (normal12, normal24) = settings.revealFormats()
            views.setCharSequence(R.id.reveal, "setFormat12Hour", normal12)
            views.setCharSequence(R.id.reveal, "setFormat24Hour", normal24)

            val date = datePattern()
            views.setCharSequence(R.id.date, "setFormat12Hour", date)
            views.setCharSequence(R.id.date, "setFormat24Hour", date)
            views.setViewVisibility(R.id.date, if (settings.showDate && roomForDate) View.VISIBLE else View.GONE)

            applyColors(views, settings.color, settings.background)

            views.setViewVisibility(R.id.content, if (reveal) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.reveal, if (reveal) View.VISIBLE else View.GONE)

            // Taps do nothing unless "Tap to show the time" is switched on for this widget.
            if (settings.tapToReveal) {
                val tap = Intent(context, BinaryClockWidget::class.java)
                    .setAction(ACTION_REVEAL)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                views.setOnClickPendingIntent(
                    android.R.id.background,
                    PendingIntent.getBroadcast(
                        context, widgetId, tap,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            }
            return views
        }

        /** Light and dark colours are both sent; the home screen picks one by the phone's mode. */
        private fun applyColors(views: RemoteViews, color: ClockColor, background: Background) {
            fun csl(c: Int) = ColorStateList.valueOf(c)
            fun faded(c: Int) = ColorUtils.setAlphaComponent(c, (background.alpha * 255).toInt())
            val bg = android.R.id.background
            val foreground = listOf(
                R.id.clock_image to "setImageTintList",
                R.id.date to "setTextColor",
                R.id.reveal to "setTextColor",
                R.id.seconds to "setDialTintList",
                R.id.seconds to "setSecondHandTintList",
            )

            if (color == ClockColor.WALLPAPER) {
                when (background) {
                    Background.SOLID -> views.setColorStateList(bg, "setBackgroundTintList", R.color.widget_bg)
                    Background.SEE_THROUGH -> views.setColorStateList(bg, "setBackgroundTintList", R.color.widget_bg_see_through)
                    Background.NONE -> views.setColorStateList(bg, "setBackgroundTintList", csl(Color.TRANSPARENT))
                }
                foreground.forEach { (id, method) -> views.setColorStateList(id, method, R.color.widget_fg) }
            } else {
                views.setColorStateList(bg, "setBackgroundTintList", csl(faded(color.lightBg)), csl(faded(color.darkBg)))
                foreground.forEach { (id, method) ->
                    views.setColorStateList(id, method, csl(color.lightFg), csl(color.darkFg))
                }
            }
        }
    }
}
