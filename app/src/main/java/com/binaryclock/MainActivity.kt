package com.binaryclock

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, BinaryClockWidget::class.java)

        setContent {
            BinaryClockTheme {
                Column(
                    modifier = Modifier
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("Binary Clock", style = MaterialTheme.typography.headlineMedium)
                    ClockPreview(WidgetSettings())

                    Text("How to read it", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Each column is one digit of the time: two for hours, two for minutes. " +
                            "In a column the dots are worth 8, 4, 2 and 1 from top to bottom. " +
                            "Add up the filled dots to get that digit.\n\n" +
                            "In 12-hour mode, the small dot at the bottom right is filled after noon (PM). " +
                            "The dot circling below the clock shows the seconds.",
                        style = MaterialTheme.typography.bodyLarge,
                    )

                    Button(
                        onClick = { startActivity(Intent(this@MainActivity, DeskClockActivity::class.java)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Desk clock (with seconds)") }

                    Text("Add the widget", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Long-press your home screen, choose Widgets, then Binary Clock. " +
                            "Long-press a placed widget to change its style.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (manager.isRequestPinAppWidgetSupported) {
                        Button(
                            onClick = { manager.requestPinAppWidget(provider, null, null) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Add to home screen") }
                    }
                }
            }
        }
    }
}
