package com.velotube.app.ui

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velotube.app.AspectRatioMode
import com.velotube.app.SleepTimerOption
import com.velotube.app.VideoQuality
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

fun formatCountdown(seconds: Long): String {
    val total = seconds.coerceAtLeast(0L)
    val mins = total / 60L
    val secs = total % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private enum class ActiveMeter { NONE, BRIGHTNESS, VOLUME }

private const val HUD_AUTO_HIDE_MS = 3_000L
private const val HUD_TAP_GRACE_MS = 2_800L

/**
 * Slim Vertical Fullscreen Cinema HUD (v1.3.1):
 * - Docked vertically along the left edge so it never blocks top/center video content or clips.
 * - Never auto-hides while holding/tapping `-`/`+`, and ALWAYS auto-hides 3s after inactivity.
 * - Supports press-and-hold auto-repeat, 1-tap Volume Mute, and edge vertical swipe gestures.
 */
@Composable
fun FullscreenCinemaOverlay(
    playerControlsVisible: Boolean,
    brightness: Float,
    volume: Float,
    videoQuality: VideoQuality,
    aspectRatioMode: AspectRatioMode,
    sleepTimerOption: SleepTimerOption,
    sleepRemainingSec: Long,
    onSetBrightness: (Float) -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onAdjustVolume: (Int) -> Unit,
    onCycleQuality: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVeloPalette.current
    var hudVisible by remember { mutableStateOf(false) }
    var isHoldingControl by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var lastHudInteractionMs by remember { mutableLongStateOf(0L) }
    var activeMeter by remember { mutableStateOf(ActiveMeter.NONE) }
    var meterTick by remember { mutableIntStateOf(0) }
    var volumeBeforeMute by remember { mutableFloatStateOf(0.5f) }

    fun markHudActive() {
        lastHudInteractionMs = SystemClock.uptimeMillis()
        hudVisible = true
        interactionTick++
    }

    // Sync with YouTube controls without cutting off an active tap/hold adjustment
    LaunchedEffect(playerControlsVisible) {
        if (playerControlsVisible) {
            hudVisible = true
            interactionTick++
        } else if (!isHoldingControl) {
            val elapsedSinceTap = SystemClock.uptimeMillis() - lastHudInteractionMs
            if (elapsedSinceTap >= HUD_TAP_GRACE_MS) {
                hudVisible = false
            }
        }
    }

    // Guaranteed auto-hide 3 seconds after last interaction (paused only while finger holds button)
    LaunchedEffect(hudVisible, interactionTick, isHoldingControl) {
        if (hudVisible && !isHoldingControl) {
            delay(HUD_AUTO_HIDE_MS)
            hudVisible = false
        }
    }

    LaunchedEffect(activeMeter, meterTick) {
        if (activeMeter != ActiveMeter.NONE) {
            delay(1_200L)
            activeMeter = ActiveMeter.NONE
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        // Left edge vertical swipe strip -> Brightness (active when vertical HUD is hidden)
        if (!hudVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(46.dp)
                    .fillMaxHeight(0.62f)
                    .pointerInput(brightness) {
                        var current = brightness
                        detectVerticalDragGestures(
                            onDragStart = {
                                current = brightness
                                activeMeter = ActiveMeter.BRIGHTNESS
                                meterTick++
                            },
                            onVerticalDrag = { _, dragAmount ->
                                val delta = -dragAmount / (size.height.coerceAtLeast(240) * 0.9f)
                                current = (current + delta).coerceIn(0.05f, 1.0f)
                                onSetBrightness(current)
                                activeMeter = ActiveMeter.BRIGHTNESS
                                meterTick++
                            }
                        )
                    }
            )
        }

        // Right edge vertical swipe strip -> Volume
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(46.dp)
                .fillMaxHeight(0.62f)
                .pointerInput(volume) {
                    var current = volume
                    detectVerticalDragGestures(
                        onDragStart = {
                            current = volume
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                        },
                        onVerticalDrag = { _, dragAmount ->
                            val delta = -dragAmount / (size.height.coerceAtLeast(240) * 0.9f)
                            current = (current + delta).coerceIn(0f, 1.0f)
                            onSetVolume(current)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                        }
                    )
                }
        )

        // Floating vertical meter for Brightness (offset clear of vertical rail when HUD is open)
        AnimatedVisibility(
            visible = activeMeter == ActiveMeter.BRIGHTNESS,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = if (hudVisible) 76.dp else 20.dp)
        ) {
            VerticalGlassMeter(
                icon = VeloIcons.Brightness,
                label = "Độ sáng",
                fraction = brightness,
                accentColor = VeloColors.AmberWarn
            )
        }

        // Floating vertical meter for Volume (right edge)
        AnimatedVisibility(
            visible = activeMeter == ActiveMeter.VOLUME,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
        ) {
            VerticalGlassMeter(
                icon = if (volume <= 0.001f) VeloIcons.VolumeOff else VeloIcons.Volume,
                label = "Âm lượng",
                fraction = volume,
                accentColor = palette.accentHighlight
            )
        }

        val qualityShort = when (videoQuality) {
            VideoQuality.AUTO -> "Auto"
            VideoQuality.BEST -> "Max"
            else -> videoQuality.label
        }
        val aspectShort = when (aspectRatioMode) {
            AspectRatioMode.FIT -> "Vừa"
            AspectRatioMode.FILL -> "Đầy"
            AspectRatioMode.STRETCH -> "Giãn"
        }
        val timerShort = when {
            sleepTimerOption == SleepTimerOption.END_OF_VIDEO -> "Hết"
            sleepTimerOption != SleepTimerOption.OFF && sleepRemainingSec > 0 -> formatCountdown(sleepRemainingSec)
            else -> "Hẹn"
        }

        // Slim vertical glass rail docked on the left side
        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.glassDock.copy(alpha = 0.90f),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.accentPrimary.copy(alpha = 0.55f),
                            palette.accentSecondary.copy(alpha = 0.50f),
                            Color(0x33FFFFFF)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .width(56.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Brightness vertical stepper (+ / value / -)
                    VerticalRepeatableStepper(
                        icon = VeloIcons.Brightness,
                        iconTint = VeloColors.AmberWarn,
                        valueText = "${(brightness * 100f).roundToInt()}%",
                        incrementDesc = "Tăng độ sáng",
                        decrementDesc = "Giảm độ sáng",
                        onHoldChanged = { holding ->
                            isHoldingControl = holding
                            if (!holding) markHudActive()
                        },
                        onCenterClick = { markHudActive() },
                        onIncrement = {
                            onAdjustBrightness(0.08f)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                            markHudActive()
                        },
                        onDecrement = {
                            onAdjustBrightness(-0.08f)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                            markHudActive()
                        }
                    )

                    VerticalRailDivider()

                    // Volume vertical stepper (+ / value with 1-tap mute / -)
                    VerticalRepeatableStepper(
                        icon = if (volume <= 0.001f) VeloIcons.VolumeOff else VeloIcons.Volume,
                        iconTint = if (volume <= 0.001f) VeloColors.TextMuted else palette.accentHighlight,
                        valueText = "${(volume * 100f).roundToInt()}%",
                        incrementDesc = "Tăng âm lượng",
                        decrementDesc = "Giảm âm lượng",
                        onHoldChanged = { holding ->
                            isHoldingControl = holding
                            if (!holding) markHudActive()
                        },
                        onCenterClick = {
                            if (volume > 0.01f) {
                                volumeBeforeMute = volume
                                onSetVolume(0f)
                            } else {
                                onSetVolume(volumeBeforeMute.coerceAtLeast(0.35f))
                            }
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                            markHudActive()
                        },
                        onIncrement = {
                            onAdjustVolume(1)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                            markHudActive()
                        },
                        onDecrement = {
                            onAdjustVolume(-1)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                            markHudActive()
                        }
                    )

                    VerticalRailDivider()

                    VerticalRailToggle(
                        icon = VeloIcons.Quality,
                        label = qualityShort,
                        contentDesc = "Độ phân giải ${videoQuality.label}",
                        tint = if (videoQuality != VideoQuality.AUTO) palette.accentHighlight else VeloColors.TextPrimary,
                        onClick = {
                            onCycleQuality()
                            markHudActive()
                        }
                    )

                    VerticalRailToggle(
                        icon = VeloIcons.AspectRatio,
                        label = aspectShort,
                        contentDesc = "Tỉ lệ ${aspectRatioMode.label}",
                        tint = if (aspectRatioMode != AspectRatioMode.FIT) palette.accentHighlight else VeloColors.TextPrimary,
                        onClick = {
                            onCycleAspectRatio()
                            markHudActive()
                        }
                    )

                    VerticalRailToggle(
                        icon = VeloIcons.Timer,
                        label = timerShort,
                        contentDesc = "Hẹn giờ tắt",
                        tint = if (sleepTimerOption != SleepTimerOption.OFF) VeloColors.AmberWarn else VeloColors.TextPrimary,
                        onClick = {
                            onCycleSleepTimer()
                            markHudActive()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalRailDivider() {
    Box(
        modifier = Modifier
            .padding(vertical = 3.dp)
            .width(26.dp)
            .height(1.dp)
            .background(Color(0x28FFFFFF))
    )
}

@Composable
private fun VerticalRepeatableStepper(
    icon: ImageVector,
    iconTint: Color,
    valueText: String,
    incrementDesc: String,
    decrementDesc: String,
    onHoldChanged: (Boolean) -> Unit,
    onCenterClick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HoldRepeatableRailButton(
            icon = VeloIcons.Plus,
            contentDesc = incrementDesc,
            onHoldChanged = onHoldChanged,
            onTrigger = onIncrement
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onCenterClick),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = VeloColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
        HoldRepeatableRailButton(
            icon = VeloIcons.Minus,
            contentDesc = decrementDesc,
            onHoldChanged = onHoldChanged,
            onTrigger = onDecrement
        )
    }
}

/**
 * Full-width rail stepper button supporting crisp single taps and press-and-hold auto-repeat.
 */
@Composable
private fun HoldRepeatableRailButton(
    icon: ImageVector,
    contentDesc: String,
    onHoldChanged: (Boolean) -> Unit,
    onTrigger: () -> Unit
) {
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val currentOnHoldChanged by rememberUpdatedState(onHoldChanged)
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (pressed) Color(0x33FFFFFF) else Color.Transparent)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnHoldChanged(true)
                    currentOnTrigger()
                    val repeatJob = scope.launch {
                        delay(300L)
                        while (isActive) {
                            currentOnTrigger()
                            delay(110L)
                        }
                    }
                    waitForUpOrCancellation()
                    repeatJob.cancel()
                    pressed = false
                    currentOnHoldChanged(false)
                }
            }
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (pressed) Color.White else VeloColors.TextSecondary,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun VerticalRailToggle(
    icon: ImageVector,
    label: String,
    contentDesc: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .padding(vertical = 5.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun VerticalGlassMeter(
    icon: ImageVector,
    label: String,
    fraction: Float,
    accentColor: Color
) {
    val palette = LocalVeloPalette.current
    val clamped = fraction.coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.glassDock.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, Color(0x33FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(100.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x28FFFFFF)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(clamped.coerceAtLeast(0.04f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(accentColor, palette.accentSecondary)
                            )
                        )
                )
            }
            Text(
                text = "${(clamped * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextPrimary
            )
        }
    }
}
