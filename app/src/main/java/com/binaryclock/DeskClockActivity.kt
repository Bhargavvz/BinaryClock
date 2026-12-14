package com.binaryclock

import android.os.Bundle
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.random.Random

/** Settings for desk-clock mode are stored like a widget's, under this id. */
private const val DESK_ID = -1

/** Full-screen binary clock with live seconds, for a desk or nightstand. */
class DeskClockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            BinaryClockTheme { DeskClock(onExit = ::finish) }
        }
    }
}

/** Desk mode is always dark, so it doesn't light up a bedroom. */
@Composable
private fun deskColors(color: ClockColor): Pair<Color, Color> {
    val context = LocalContext.current
    return if (color == ClockColor.WALLPAPER) {
        Color.Black to dynamicDarkColorScheme(context).primary
    } else {
        Color(color.darkBg) to Color(color.darkFg)
    }
}

@Composable
private fun DeskClock(onExit: () -> Unit) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(WidgetStore.load(context, DESK_ID)) }
    fun change(new: WidgetSettings) {
        settings = new
        WidgetStore.save(context, DESK_ID, new)
    }

    val now = rememberSecondTicker()
    val minute = now / 60_000
    val face = remember(settings.hourMode, now / 1_000) {
        BinaryRenderer.faceNow(context, settings.hourMode, withSeconds = true)
    }
    val image = remember(settings.style, face) { BinaryRenderer.render(settings.style, face).asImageBitmap() }
    val date = remember(minute) { DateFormat.format(datePattern(), Date()).toString() }
    val (bg, fg) = deskColors(settings.color)

    // Move a little each minute so nothing burns into an OLED screen overnight.
    val shiftX = remember(minute) { Random.nextInt(-14, 15) }
    val shiftY = remember(minute) { Random.nextInt(-14, 15) }

    var controls by remember { mutableStateOf(false) }
    LaunchedEffect(controls, settings) {
        if (controls) {
            delay(6_000)
            controls = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                controls = !controls
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize(0.82f)
                .offset(shiftX.dp, shiftY.dp),
        ) {
            Image(
                bitmap = image,
                contentDescription = "Binary clock",
                colorFilter = ColorFilter.tint(fg),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(image.width.toFloat() / image.height),
            )
            if (settings.showDate) {
                Text(
                    date,
                    color = fg.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = controls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.widthIn(max = 560.dp),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        ClockStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.style == style,
                                onClick = { change(settings.copy(style = style)) },
                                label = { Text(style.label) },
                            )
                        }
                        FilterChip(
                            selected = settings.showDate,
                            onClick = { change(settings.copy(showDate = !settings.showDate)) },
                            label = { Text("Date") },
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        ClockColor.entries.forEach { color ->
                            ColorSwatch(color, settings.color == color) { change(settings.copy(color = color)) }
                        }
                    }
                    Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("Exit desk clock") }
                }
            }
        }
    }
}
