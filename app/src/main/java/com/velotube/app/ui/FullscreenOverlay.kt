package com.velotube.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import java.util.Locale
import kotlin.math.roundToInt

fun formatCountdown(seconds: Long): String {
    val total = seconds.coerceAtLeast(0L)
    val mins = total / 60L
    val secs = total % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private enum class ActiveMeter { NONE, BRIGHTNESS, VOLUME }

/**
 * Zero-obstruction Fullscreen Cinema HUD.
 * - Completely hidden while watching video (no persistent pill blocking the frame).
 * - Fades in automatically ONLY when YouTube's player controls are tapped visible,
 *   and fades out automatically alongside them (or after 4s of inactivity).
 * - Left/right vertical edge swipes adjust Brightness & Volume anytime with a temporary glass meter.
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
    var hudVisible by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var activeMeter by remember { mutableStateOf(ActiveMeter.NONE) }
    var meterTick by remember { mutableIntStateOf(0) }

    // Sync HUD visibility strictly with YouTube's fullscreen controls (and auto-hide after 4s)
    LaunchedEffect(playerControlsVisible) {
        hudVisible = playerControlsVisible
    }

    LaunchedEffect(hudVisible, interactionTick) {
        if (hudVisible) {
            delay(4_000L)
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

        // Floating vertical Liquid-Glass meter for Brightness (left)
        AnimatedVisibility(
            visible = activeMeter == ActiveMeter.BRIGHTNESS,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
        ) {
            VerticalGlassMeter(
                icon = VeloIcons.Brightness,
                label = "Độ sáng",
                fraction = brightness,
                accentColor = VeloColors.AmberWarn
            )
        }

        // Floating vertical Liquid-Glass meter for Volume (right)
        AnimatedVisibility(
            visible = activeMeter == ActiveMeter.VOLUME,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
        ) {
            VerticalGlassMeter(
                icon = VeloIcons.Volume,
                label = "Âm lượng",
                fraction = volume,
                accentColor = VeloColors.RoseHighlight
            )
        }

        // Top-left Liquid-Glass Cinema Toolbar (appears ONLY when controls are active, auto-hides completely)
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
                .padding(top = 12.dp, start = 12.dp, end = 148.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xDC0B0B12),
                border = BorderStroke(1.dp, Color(0x38FFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudStepperCapsule(
                        icon = VeloIcons.Brightness,
                        iconTint = VeloColors.AmberWarn,
                        valueText = "${(brightness * 100f).roundToInt()}%",
                        decrementDesc = "Giảm độ sáng",
                        incrementDesc = "Tăng độ sáng",
                        onDecrement = {
                            onAdjustBrightness(-0.1f)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                            interactionTick++
                        },
                        onIncrement = {
                            onAdjustBrightness(0.1f)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                            interactionTick++
                        }
                    )

                    HudStepperCapsule(
                        icon = VeloIcons.Volume,
                        iconTint = VeloColors.RoseHighlight,
                        valueText = "${(volume * 100f).roundToInt()}%",
                        decrementDesc = "Giảm âm lượng",
                        incrementDesc = "Tăng âm lượng",
                        onDecrement = {
                            onAdjustVolume(-1)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                            interactionTick++
                        },
                        onIncrement = {
                            onAdjustVolume(1)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                            interactionTick++
                        }
                    )

                    HudChipButton(
                        icon = VeloIcons.Quality,
                        label = videoQuality.label,
                        active = videoQuality != VideoQuality.AUTO,
                        onClick = {
                            onCycleQuality()
                            interactionTick++
                        }
                    )

                    HudChipButton(
                        icon = VeloIcons.AspectRatio,
                        label = aspectRatioMode.label,
                        active = aspectRatioMode != AspectRatioMode.FIT,
                        onClick = {
                            onCycleAspectRatio()
                            interactionTick++
                        }
                    )

                    HudChipButton(
                        icon = VeloIcons.Timer,
                        label = timerBadge ?: "Hẹn giờ",
                        active = sleepTimerOption != SleepTimerOption.OFF,
                        onClick = {
                            onCycleSleepTimer()
                            interactionTick++
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HudStepperCapsule(
    icon: ImageVector,
    iconTint: Color,
    valueText: String,
    decrementDesc: String,
    incrementDesc: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x18FFFFFF),
        border = BorderStroke(1.dp, Color(0x22FFFFFF))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDecrement)
                    .semantics { contentDescription = decrementDesc },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = VeloIcons.Minus,
                    contentDescription = null,
                    tint = VeloColors.TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = VeloColors.TextPrimary
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onIncrement)
                    .semantics { contentDescription = incrementDesc },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = VeloIcons.Plus,
                    contentDescription = null,
                    tint = VeloColors.TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun HudChipButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) VeloColors.CrimsonAccent else Color(0x18FFFFFF),
        border = BorderStroke(
            1.dp,
            if (active) VeloColors.RoseHighlight else Color(0x22FFFFFF)
        ),
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) Color.White else VeloColors.TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) Color.White else VeloColors.TextPrimary
            )
        }
    }
}

@Composable
private fun VerticalGlassMeter(
    icon: ImageVector,
    label: String,
    fraction: Float,
    accentColor: Color
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xD90A0A12),
        border = BorderStroke(1.dp, Color(0x36FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(104.dp)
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
                                listOf(accentColor, VeloColors.CrimsonAccent)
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
