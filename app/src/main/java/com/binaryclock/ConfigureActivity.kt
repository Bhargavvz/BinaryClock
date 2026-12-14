package com.binaryclock

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/** Opens when a widget is added, and from long-press → widget settings. */
class ConfigureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        setResult(Activity.RESULT_CANCELED, result)

        enableEdgeToEdge()
        setContent {
            BinaryClockTheme {
                SettingsScreen(initial = WidgetStore.load(this, widgetId)) { settings ->
                    WidgetStore.save(this, widgetId, settings)
                    AppWidgetManager.getInstance(this)
                        .updateAppWidget(widgetId, BinaryClockWidget.buildViews(this, widgetId, reveal = false))
                    setResult(Activity.RESULT_OK, result)
                    finish()
                }
            }
        }
    }
}
