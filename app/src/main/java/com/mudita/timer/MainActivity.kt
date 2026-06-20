package com.mudita.timer

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.ThemeMMD
import com.mudita.mmd.components.buttons.FloatingActionButtonMMD
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.text.TextMMD
import kotlinx.coroutines.delay

private enum class Phase { SETUP, RUNNING, PAUSED, DONE }

private enum class Glyph { PLAY, PAUSE, STOP }

private const val MIN_MINUTES = 1
private const val MAX_MINUTES = 99

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThemeMMD {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    TimerScreen()
                }
            }
        }
    }
}

@Composable
private fun TimerScreen() {
    val context = LocalContext.current
    var phase by remember { mutableStateOf(Phase.SETUP) }
    var minutes by remember { mutableIntStateOf(10) }
    var total by remember { mutableIntStateOf(10 * 60) }
    var remaining by remember { mutableIntStateOf(10 * 60) }

    LaunchedEffect(phase) {
        if (phase == Phase.RUNNING) {
            while (remaining > 0) {
                delay(1000)
                remaining -= 1
            }
            phase = Phase.DONE
        }
    }

    val alarm = remember { Alarm(context) }
    DisposableEffect(phase) {
        if (phase == Phase.DONE) alarm.start() else alarm.stop()
        onDispose { alarm.stop() }
    }

    val view = LocalView.current
    val keepAwake = phase != Phase.SETUP
    DisposableEffect(keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose { view.keepScreenOn = false }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val statusLabel = when (phase) {
            Phase.PAUSED -> "Paused"
            Phase.DONE -> "Done"
            else -> null
        }
        if (statusLabel != null) {
            TextMMD(
                text = statusLabel,
                fontSize = 20.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 108.dp),
            )
        }

        FocalCircle(
            phase = phase,
            minutes = minutes,
            remaining = remaining,
            total = total,
            onDecrease = { if (minutes > MIN_MINUTES) minutes -= 1 },
            onIncrease = { if (minutes < MAX_MINUTES) minutes += 1 },
            modifier = Modifier.align(BiasAlignment(0f, -0.051f)),
        )

        Controls(
            phase = phase,
            onStart = {
                total = minutes * 60
                remaining = total
                phase = Phase.RUNNING
            },
            onPause = { phase = Phase.PAUSED },
            onResume = { phase = Phase.RUNNING },
            onStop = {
                remaining = minutes * 60
                total = minutes * 60
                phase = Phase.SETUP
            },
            onReplay = {
                remaining = total
                phase = Phase.RUNNING
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp),
        )

        if (phase == Phase.SETUP) {
            PresetRow(
                minutes = minutes,
                onPreset = { minutes = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 39.dp),
            )
        }
    }
}

@Composable
private fun FocalCircle(
    phase: Phase,
    minutes: Int,
    remaining: Int,
    total: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(0.602f)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        if (phase == Phase.SETUP) {
            Box(
                Modifier
                    .fillMaxSize()
                    .border(width = 8.dp, color = Color.Black, shape = CircleShape),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StepperArrow(left = true, enabled = minutes > MIN_MINUTES, onClick = onDecrease)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextMMD(
                        text = "$minutes",
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    TextMMD(
                        text = if (minutes == 1) "MINUTE" else "MINUTES",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 3.sp,
                    )
                }
                StepperArrow(left = false, enabled = minutes < MAX_MINUTES, onClick = onIncrease)
            }
        } else {
            val fraction = if (total > 0) remaining.toFloat() / total else 0f
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 8.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawArc(
                    color = Color.Black.copy(alpha = 0.12f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke),
                )
                drawArc(
                    color = Color.Black,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TextMMD(
                    text = formatTime(remaining),
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun Controls(
    phase: Phase,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (phase) {
            Phase.SETUP -> {
                CircleIconButton(glyph = Glyph.PLAY, onClick = onStart)
            }
            Phase.RUNNING -> {
                CircleIconButton(glyph = Glyph.PAUSE, onClick = onPause)
            }
            Phase.PAUSED -> {
                Row(horizontalArrangement = Arrangement.spacedBy(42.dp)) {
                    CircleIconButton(glyph = Glyph.STOP, onClick = onStop)
                    CircleIconButton(glyph = Glyph.PLAY, onClick = onResume)
                }
            }
            Phase.DONE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(42.dp)) {
                    CircleIconButton(glyph = Glyph.STOP, onClick = onStop)
                    CircleIconButton(glyph = Glyph.PLAY, onClick = onReplay)
                }
            }
        }
    }
}

@Composable
private fun PresetRow(
    minutes: Int,
    onPreset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(3, 5, 10, 20).forEach { preset ->
            PresetButton(
                label = preset.toString(),
                selected = preset == minutes,
                onClick = { onPreset(preset) },
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    glyph: Glyph,
    modifier: Modifier = Modifier,
    diameter: Dp = 58.dp,
    onClick: () -> Unit,
) {
    FloatingActionButtonMMD(
        onClick = onClick,
        shape = CircleShape,
        modifier = modifier.size(diameter),
        containerColor = Color.White,
        contentColor = Color.Black,
        border = BorderStroke(3.dp, Color.Black),
    ) {
        Canvas(Modifier.size(diameter * 0.36f)) {
            when (glyph) {
                Glyph.PLAY -> drawPlay()
                Glyph.PAUSE -> drawPause()
                Glyph.STOP -> drawStop()
            }
        }
    }
}

@Composable
private fun StepperArrow(left: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.size(46.dp),
        shape = CircleShape,
        color = Color.Transparent,
        onClick = onClick,
        enabled = enabled,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(20.dp)) {
                drawChevron(left, if (enabled) Color.Black else Color.Black.copy(alpha = 0.25f))
            }
        }
    }
}

@Composable
private fun PresetButton(label: String, selected: Boolean, onClick: () -> Unit) {
    OutlinedButtonMMD(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    ) {
        TextMMD(
            text = label,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

private fun DrawScope.drawPlay() {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.14f, 0f)
        lineTo(w * 0.96f, h / 2f)
        lineTo(w * 0.14f, h)
        close()
    }
    drawPath(path, Color.Black)
}

private fun DrawScope.drawPause() {
    val w = size.width
    val h = size.height
    val barW = w * 0.30f
    val radius = CornerRadius(barW * 0.35f, barW * 0.35f)
    drawRoundRect(
        color = Color.Black,
        topLeft = Offset(w * 0.10f, 0f),
        size = Size(barW, h),
        cornerRadius = radius,
    )
    drawRoundRect(
        color = Color.Black,
        topLeft = Offset(w * 0.60f, 0f),
        size = Size(barW, h),
        cornerRadius = radius,
    )
}

private fun DrawScope.drawStop() {
    val s = size.minDimension
    val radius = CornerRadius(s * 0.16f, s * 0.16f)
    drawRoundRect(
        color = Color.Black,
        topLeft = Offset((size.width - s) / 2f, (size.height - s) / 2f),
        size = Size(s, s),
        cornerRadius = radius,
    )
}

private fun DrawScope.drawChevron(left: Boolean, color: Color) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.17f
    val midY = h / 2f
    if (left) {
        drawLine(color, Offset(w * 0.66f, h * 0.16f), Offset(w * 0.30f, midY), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.30f, midY), Offset(w * 0.66f, h * 0.84f), stroke, StrokeCap.Round)
    } else {
        drawLine(color, Offset(w * 0.34f, h * 0.16f), Offset(w * 0.70f, midY), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.70f, midY), Offset(w * 0.34f, h * 0.84f), stroke, StrokeCap.Round)
    }
}

private fun formatTime(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return "%d:%02d".format(m, s)
}

private class Alarm(private val context: Context) {
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }
    private var player: MediaPlayer? = null

    fun start() {
        if (player != null) return
        val uri = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
        if (uri != null) {
            player = try {
                MediaPlayer().apply {
                    setDataSource(context, uri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    isLooping = true
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                null
            }
        }
        val pattern = longArrayOf(0, 500, 300, 500, 300)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, 1)
        }
    }

    fun stop() {
        player?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            mp.release()
        }
        player = null
        vibrator.cancel()
    }
}
