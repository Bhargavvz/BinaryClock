package com.binaryclock

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import java.util.Date
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Wallpaper colours (Material You), light or dark to match the phone. */
@Composable
fun BinaryClockTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    MaterialTheme(colorScheme = colors) {
        Surface(modifier = Modifier.fillMaxSize(), content = content)
    }
}

/** (background, dots) for a colour choice in the phone's current light/dark mode. */
@Composable
fun widgetColors(color: ClockColor): Pair<Color, Color> {
    if (color == ClockColor.WALLPAPER) {
        return colorResource(R.color.widget_bg) to colorResource(R.color.widget_fg)
    }
    return if (isSystemInDarkTheme()) Color(color.darkBg) to Color(color.darkFg)
    else Color(color.lightBg) to Color(color.lightFg)
}

/** A live preview drawn by the same code as the widget. */
@Composable
fun ClockPreview(settings: WidgetSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now = rememberSecondTicker()
    val face = remember(settings.hourMode, now / 60_000) {
        BinaryRenderer.faceNow(context, settings.hourMode)
    }
    val image = remember(settings.style, face) { BinaryRenderer.render(settings.style, face).asImageBitmap() }
    val date = remember(face) { DateFormat.format(datePattern(), Date()).toString() }
    val (bg, fg) = widgetColors(settings.color)
    val scheme = MaterialTheme.colorScheme

    // A stand-in wallpaper behind the widget, so see-through backgrounds are visible.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(scheme.tertiaryContainer, scheme.primary, scheme.secondaryContainer)))
            .padding(18.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(26.dp))
                .background(bg.copy(alpha = bg.alpha * settings.background.alpha))
                .padding(16.dp),
        ) {
            Image(
                bitmap = image,
                contentDescription = "Binary clock preview",
                colorFilter = ColorFilter.tint(fg),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().height(26.dp).padding(top = 6.dp),
            ) {
                if (settings.showDate) {
                    Text(date, color = fg, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
                if (settings.showSecondsDot) {
                    SecondsDot(now, fg, Modifier.align(Alignment.CenterEnd).size(20.dp))
                }
            }
        }
    }
}

/** The current time in milliseconds, updated on each new second. */
@Composable
fun rememberSecondTicker(): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000 - System.currentTimeMillis() % 1_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

/** Matches the widget's seconds dot: a dot circling a faint track once a minute. */
@Composable
fun SecondsDot(now: Long, color: Color, modifier: Modifier = Modifier) {
    val second = (now / 1_000) % 60
    Canvas(modifier) {
        val r = size.minDimension / 2 * 0.84f
        drawCircle(color.copy(alpha = 0.35f), radius = r, style = Stroke(width = size.minDimension * 0.05f))
        val angle = Math.toRadians(second * 6.0 - 90)
        drawCircle(
            color,
            radius = size.minDimension * 0.11f,
            center = center + Offset((r * cos(angle)).toFloat(), (r * sin(angle)).toFloat()),
        )
    }
}

@Composable
fun ColorSwatch(color: ClockColor, selected: Boolean, onClick: () -> Unit) {
    val (bg, fg) = widgetColors(color)
    val ring = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(if (selected) 3.dp else 1.dp, ring, CircleShape)
            .clickable(role = Role.RadioButton, onClickLabel = color.label, onClick = onClick)
            .padding(5.dp)
            .clip(CircleShape)
            .background(bg),
    ) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(fg))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(initial: WidgetSettings, onSave: (WidgetSettings) -> Unit) {
    var settings by remember { mutableStateOf(initial) }

    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Widget settings", style = MaterialTheme.typography.headlineSmall)
        ClockPreview(settings)

        Text("Style", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ClockStyle.entries.forEach { style ->
                FilterChip(
                    selected = settings.style == style,
                    onClick = { settings = settings.copy(style = style) },
                    label = { Text(style.label) },
                )
            }
        }

        Text("Colour: ${settings.color.label}", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            ClockColor.entries.forEach { color ->
                ColorSwatch(color, settings.color == color) { settings = settings.copy(color = color) }
            }
        }
        Text(
            "Every colour has a light and a dark version that follows your phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Background", style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            Background.entries.forEachIndexed { i, bg ->
                SegmentedButton(
                    selected = settings.background == bg,
                    onClick = { settings = settings.copy(background = bg) },
                    shape = SegmentedButtonDefaults.itemShape(i, Background.entries.size),
                    label = { Text(bg.label) },
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show day and date", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = settings.showDate,
                onCheckedChange = { settings = settings.copy(showDate = it) },
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Seconds dot", style = MaterialTheme.typography.titleMedium)
                Text(
                    "A dot that circles once a minute",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.showSecondsDot,
                onCheckedChange = { settings = settings.copy(showSecondsDot = it) },
            )
        }

        Text("Hours", style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            HourMode.entries.forEachIndexed { i, mode ->
                SegmentedButton(
                    selected = settings.hourMode == mode,
                    onClick = { settings = settings.copy(hourMode = mode) },
                    shape = SegmentedButtonDefaults.itemShape(i, HourMode.entries.size),
                    label = { Text(mode.label) },
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tap to show the time", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Off: tapping does nothing. On: shows the normal time for 3 seconds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.tapToReveal,
                onCheckedChange = { settings = settings.copy(tapToReveal = it) },
            )
        }

        Spacer(Modifier.height(4.dp))
        Button(onClick = { onSave(settings) }, modifier = Modifier.fillMaxWidth()) {
            Text("Save")
        }
    }
}
