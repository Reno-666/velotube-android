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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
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

private const val HUD_INTERACTION_GRACE_MS = 5_500L

/**
 * Ergonomic Liquid-Glass Fullscreen Cinema HUD (v1.3.0):
 * - Fixes premature auto-hide when tapping/holding Volume/Brightness controls:
 *   ignores YouTube's WebView autohide signal for 5.5s after any HUD interaction (or indefinitely when pinned).
 * - Supports press-and-hold auto-repeat on `-` / `+` buttons + 1-tap Volume Mute toggle + Pin toggle.
 * - Left/right edge vertical swipe strips adjust Brightness & Volume smoothly anytime.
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
    var isHudPinned by remember { mutableStateOf(false) }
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

    // Sync with YouTube controls WITHOUT abruptly hiding while the user is actively adjusting controls!
    LaunchedEffect(playerControlsVisible) {
        if (playerControlsVisible) {
            hudVisible = true
            interactionTick++
        } else if (!isHudPinned) {
            val elapsedSinceTap = SystemClock.uptimeMillis() - lastHudInteractionMs
            if (elapsedSinceTap >= HUD_INTERACTION_GRACE_MS) {
                hudVisible = false
            }
        }
    }

    // Auto-hide 5.5 seconds after the LAST tap/hold unless the user pinned the HUD
    LaunchedEffect(hudVisible, interactionTick, isHudPinned) {
        if (hudVisible && !isHudPinned) {
            delay(HUD_INTERACTION_GRACE_MS)
            hudVisible = false
        }
    }

    LaunchedEffect(activeMeter, meterTick) {
        if (activeMeter != ActiveMeter.NONE) {
            delay(1_400L)
            activeMeter = ActiveMeter.NONE
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        // Left edge vertical swipe strip -> Brightness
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

        // Floating vertical meter for Brightness (left)
        AnimatedVisibility(
            visible = activeMeter == ActiveMeter.BRIGHTNESS,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
        ) {
            VerticalGlassMeter(
                icon = VeloIcons.Brightness,
                label = "Độ sáng",
                fraction = brightness,
                accentColor = VeloColors.AmberWarn
            )
        }

        // Floating vertical meter for Volume (right)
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

        val timerBadge = when {
            sleepTimerOption == SleepTimerOption.END_OF_VIDEO -> "Hết video"
            sleepTimerOption != SleepTimerOption.OFF && sleepRemainingSec > 0 -> formatCountdown(sleepRemainingSec)
            else -> null
        }

        AnimatedVisibility(
            visible = hudVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 10.dp, start = 12.dp, end = 176.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.glassDock.copy(alpha = 0.90f),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            palette.accentPrimary.copy(alpha = 0.55f),
                            palette.accentSecondary.copy(alpha = 0.55f),
                            Color(0x38FFFFFF)
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Brightness stepper (tap or press-and-hold)
                    RepeatableInlineStepper(
                        icon = VeloIcons.Brightness,
                        iconTint = VeloColors.AmberWarn,
                        valueText = "${(brightness * 100f).roundToInt()}%",
                        decrementDesc = "Giảm độ sáng",
                        incrementDesc = "Tăng độ sáng",
                        onCenterClick = { markHudActive() },
                        onDecrement = {
                            onAdjustBrightness(-0.08f)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                            markHudActive()
                        },
                        onIncrement = {
                            onAdjustBrightness(0.08f)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                            markHudActive()
                        }
                    )

                    HudDivider()

                    // Volume stepper (tap or press-and-hold, tap center icon to instant Mute/Unmute)
                    RepeatableInlineStepper(
                        icon = if (volume <= 0.001f) VeloIcons.VolumeOff else VeloIcons.Volume,
                        iconTint = if (volume <= 0.001f) VeloColors.TextMuted else palette.accentHighlight,
                        valueText = "${(volume * 100f).roundToInt()}%",
                        decrementDesc = "Giảm âm lượng",
                        incrementDesc = "Tăng âm lượng",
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
                        onDecrement = {
                            onAdjustVolume(-1)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                            markHudActive()
                        },
                        onIncrement = {
                            onAdjustVolume(1)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                            markHudActive()
                        }
                    )

                    HudDivider()

                    InlineHudToggle(
                        icon = VeloIcons.Quality,
                        label = videoQuality.label,
                        tint = if (videoQuality != VideoQuality.AUTO) palette.accentHighlight else VeloColors.TextPrimary,
                        onClick = {
                            onCycleQuality()
                            markHudActive()
                        }
                    )

                    HudDivider()

                    InlineHudToggle(
                        icon = VeloIcons.AspectRatio,
                        label = aspectRatioMode.label,
                        tint = if (aspectRatioMode != AspectRatioMode.FIT) palette.accentHighlight else VeloColors.TextPrimary,
                        onClick = {
                            onCycleAspectRatio()
                            markHudActive()
                        }
                    )

                    HudDivider()

                    InlineHudToggle(
                        icon = VeloIcons.Timer,
                        label = timerBadge ?: "Hẹn giờ",
                        tint = if (sleepTimerOption != SleepTimerOption.OFF) VeloColors.AmberWarn else VeloColors.TextPrimary,
                        onClick = {
                            onCycleSleepTimer()
                            markHudActive()
                        }
                    )

                    HudDivider()

                    // Pin HUD button so user can keep controls open indefinitely while fine-tuning
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isHudPinned) palette.accentPrimary.copy(alpha = 0.28f) else Color.Transparent)
                            .clickable(role = Role.Button) {
                                isHudPinned = !isHudPinned
                                markHudActive()
                            }
                            .semantics {
                                contentDescription = if (isHudPinned) "Bỏ ghim thanh điều khiển" else "Ghim thanh điều khiển"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VeloIcons.Pin,
                            contentDescription = null,
                            tint = if (isHudPinned) palette.accentHighlight else VeloColors.TextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 3.dp)
            .width(1.dp)
            .height(18.dp)
            .background(Color(0x26FFFFFF))
    )
}

@Composable
private fun RepeatableInlineStepper(
    icon: ImageVector,
    iconTint: Color,
    valueText: String,
    decrementDesc: String,
    incrementDesc: String,
    onCenterClick: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        HoldRepeatableIconButton(
            icon = VeloIcons.Minus,
            contentDesc = decrementDesc,
            onTrigger = onDecrement
        )
        Row(
            modifier = Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onCenterClick)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = VeloColors.TextPrimary
            )
        }
        HoldRepeatableIconButton(
            icon = VeloIcons.Plus,
            contentDesc = incrementDesc,
            onTrigger = onIncrement
        )
    }
}

/**
 * Ergonomic 42dp touch target supporting both crisp single taps and smooth press-and-hold auto-repeat.
 */
@Composable
private fun HoldRepeatableIconButton(
    icon: ImageVector,
    contentDesc: String,
    onTrigger: () -> Unit
) {
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (pressed) Color(0x33FFFFFF) else Color.Transparent)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnTrigger()
                    val repeatJob = scope.launch {
                        delay(320L)
                        while (isActive) {
                            currentOnTrigger()
                            delay(115L)
                        }
                    }
                    waitForUpOrCancellation()
                    repeatJob.cancel()
                    pressed = false
                }
            }
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (pressed) Color.White else VeloColors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun InlineHudToggle(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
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
