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
 * Unobtrusive Liquid-Glass Cinema HUD overlaid on HTML5 Fullscreen video.
 * - Left edge vertical swipe adjusts screen brightness; right edge adjusts media volume.
 * - Top-left collapsible glass toolbar provides 1-tap buttons for Brightness (-/+),
 *   Volume (-/+), Aspect Ratio (Vừa khung / Lấp đầy / Kéo giãn), Sleep Timer, and PiP
 *   without stealing center play/pause/seek or top-right YouTube controls.
 */
@Composable
fun FullscreenCinemaOverlay(
    brightness: Float,
    volume: Float,
    aspectRatioMode: AspectRatioMode,
    sleepTimerOption: SleepTimerOption,
    sleepRemainingSec: Long,
    onSetBrightness: (Float) -> Unit,
    onAdjustBrightness: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onAdjustVolume: (Int) -> Unit,
    onCycleAspectRatio: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    var toolbarExpanded by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var activeMeter by remember { mutableStateOf(ActiveMeter.NONE) }
    var meterTick by remember { mutableIntStateOf(0) }

    // Auto-collapse toolbar after 5 seconds of inactivity so video stays clean
    LaunchedEffect(toolbarExpanded, interactionTick) {
        if (toolbarExpanded) {
            delay(5_000L)
            toolbarExpanded = false
        }
    }

    // Auto-hide floating brightness/volume meter after 1.3s
    LaunchedEffect(activeMeter, meterTick) {
        if (activeMeter != ActiveMeter.NONE) {
            delay(1_300L)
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

        // Top-left Liquid-Glass Cinema Toolbar (empty quadrant on YouTube fullscreen)
        val timerBadge = when {
            sleepTimerOption == SleepTimerOption.END_OF_VIDEO -> "Hết video"
            sleepTimerOption != SleepTimerOption.OFF && sleepRemainingSec > 0 -> formatCountdown(sleepRemainingSec)
            else -> null
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 12.dp, start = 12.dp, end = 148.dp)
        ) {
            if (!toolbarExpanded) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xA60B0B12),
                    border = BorderStroke(1.dp, Color(0x38FFFFFF)),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button) {
                            toolbarExpanded = true
                            interactionTick++
                        }
                        .semantics { contentDescription = "Mở thanh công cụ phát" }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = VeloIcons.Sliders,
                            contentDescription = null,
                            tint = VeloColors.RoseHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = timerBadge ?: aspectRatioMode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = VeloColors.TextPrimary
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xDE0B0B12),
                    border = BorderStroke(1.dp, Color(0x38FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Brightness stepper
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

                        // Volume stepper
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

                        // Aspect ratio cycle button
                        HudChipButton(
                            icon = VeloIcons.AspectRatio,
                            label = aspectRatioMode.label,
                            active = aspectRatioMode != AspectRatioMode.FIT,
                            onClick = {
                                onCycleAspectRatio()
                                interactionTick++
                            }
                        )

                        // Sleep timer cycle button
                        HudChipButton(
                            icon = VeloIcons.Timer,
                            label = timerBadge ?: "Hẹn giờ",
                            active = sleepTimerOption != SleepTimerOption.OFF,
                            onClick = {
                                onCycleSleepTimer()
                                interactionTick++
                            }
                        )

                        // PiP quick button
                        HudChipButton(
                            icon = VeloIcons.Pip,
                            label = "PiP",
                            active = false,
                            onClick = {
                                toolbarExpanded = false
                                onEnterPip()
                            }
                        )

                        // Collapse HUD
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x1FFFFFFF))
                                .clickable(role = Role.Button) { toolbarExpanded = false }
                                .semantics { contentDescription = "Thu gọn thanh công cụ" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = VeloIcons.Close,
                                contentDescription = null,
                                tint = VeloColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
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
