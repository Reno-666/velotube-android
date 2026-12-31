package com.velotube.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velotube.app.AspectRatioMode
import com.velotube.app.SleepTimerOption
import com.velotube.app.VideoQuality
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

fun formatCountdown(seconds: Long): String {
    val total = seconds.coerceAtLeast(0L)
    val mins = total / 60L
    val secs = total % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private enum class ActiveMeter { NONE, BRIGHTNESS, VOLUME }

/**
 * Messenger / Zalo style floating bubble popup for Fullscreen video (v1.3.2):
 * - Floating translucent bubble snaps cleanly to left or right edge and can be dragged freely.
 * - Tap bubble once -> opens vertical controls popup and keeps it open while you adjust
 *   Brightness, Volume (tap/hold +/- or 1-tap Mute), Quality, Aspect Ratio, and Sleep Timer.
 * - Tap bubble a second time -> immediately closes the popup back into the quiet edge bubble.
 * - Left/right edge vertical swipe gestures continue working smoothly when popup is closed.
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
    val density = LocalDensity.current

    var isPopupExpanded by remember { mutableStateOf(false) }
    var isOnRightEdge by remember { mutableStateOf(false) }
    var isDraggingBubble by remember { mutableStateOf(false) }
    var activeMeter by remember { mutableStateOf(ActiveMeter.NONE) }
    var meterTick by remember { mutableIntStateOf(0) }
    var volumeBeforeMute by remember { mutableFloatStateOf(0.5f) }

    LaunchedEffect(activeMeter, meterTick) {
        if (activeMeter != ActiveMeter.NONE) {
            delay(1_200L)
            activeMeter = ActiveMeter.NONE
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        val containerW = with(density) { maxWidth.toPx() }
        val containerH = with(density) { maxHeight.toPx() }
        val bubbleSizeDp = 44.dp
        val panelWidthDp = 56.dp
        val edgeMarginPx = with(density) { 10.dp.toPx() }
        val topMarginPx = with(density) { 10.dp.toPx() }
        val gapPx = with(density) { 6.dp.toPx() }
        val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
        val panelWidthPx = with(density) { panelWidthDp.toPx() }

        val maxBubbleX = (containerW - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val maxBubbleY = (containerH - bubbleSizePx - topMarginPx).coerceAtLeast(topMarginPx)

        var dragX by remember { mutableFloatStateOf(edgeMarginPx) }
        var bubbleY by remember { mutableFloatStateOf(topMarginPx) }

        val clampedBubbleY = bubbleY.coerceIn(topMarginPx, maxBubbleY)
        val restingX = if (isOnRightEdge) maxBubbleX else edgeMarginPx
        val snappedX by animateFloatAsState(
            targetValue = if (isDraggingBubble) dragX else restingX,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "bubbleSnapX"
        )
        val effectiveBubbleX = if (isDraggingBubble) dragX else snappedX

        // Idle bubble fades softly so it never distracts while watching, brightens on controls/open
        val bubbleAlpha by animateFloatAsState(
            targetValue = when {
                isPopupExpanded || isDraggingBubble -> 1f
                playerControlsVisible -> 0.92f
                else -> 0.42f
            },
            label = "bubbleAlpha"
        )

        // Left edge vertical swipe strip -> Brightness (when popup is closed)
        if (!isPopupExpanded) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(44.dp)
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

            // Right edge vertical swipe strip -> Volume (when popup is closed)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(44.dp)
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
        }

        // Floating vertical meter for Brightness
        AnimatedVisibility(
            visible = activeMeter == ActiveMeter.BRIGHTNESS,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = if (isPopupExpanded && !isOnRightEdge) 76.dp else 20.dp)
        ) {
            VerticalGlassMeter(
                icon = VeloIcons.Brightness,
                label = "Độ sáng",
                fraction = brightness,
                accentColor = VeloColors.AmberWarn
            )
        }

        // Floating vertical meter for Volume
        AnimatedVisibility(
            visible = activeMeter == ActiveMeter.VOLUME,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = if (isPopupExpanded && isOnRightEdge) 76.dp else 20.dp)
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

        // Vertical Popup Panel — opens below bubble when in upper half, or above bubble when in lower half.
        // Stays open indefinitely until the user taps the floating bubble again.
        val openUpward = (clampedBubbleY + bubbleSizePx / 2f) > (containerH * 0.52f)
        val panelX = if (isOnRightEdge) {
            (containerW - panelWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        } else {
            edgeMarginPx
        }
        val availablePopupHeightDp = with(density) {
            val px = if (openUpward) {
                (clampedBubbleY - gapPx - topMarginPx)
            } else {
                (containerH - (clampedBubbleY + bubbleSizePx + gapPx) - topMarginPx)
            }
            px.coerceAtLeast(110f).toDp()
        }

        if (openUpward) {
            val bottomOffsetPx = (containerH - clampedBubbleY + gapPx).roundToInt()
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(panelX.roundToInt(), -bottomOffsetPx) }
            ) {
                AnimatedVisibility(
                    visible = isPopupExpanded && !isDraggingBubble,
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
                ) {
                    VerticalPopupPanel(
                        maxHeight = availablePopupHeightDp,
                        brightness = brightness,
                        volume = volume,
                        qualityShort = qualityShort,
                        qualityActive = videoQuality != VideoQuality.AUTO,
                        aspectShort = aspectShort,
                        aspectActive = aspectRatioMode != AspectRatioMode.FIT,
                        timerShort = timerShort,
                        timerActive = sleepTimerOption != SleepTimerOption.OFF,
                        onAdjustBrightness = { delta ->
                            onAdjustBrightness(delta)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                        },
                        onToggleMute = {
                            if (volume > 0.01f) {
                                volumeBeforeMute = volume
                                onSetVolume(0f)
                            } else {
                                onSetVolume(volumeBeforeMute.coerceAtLeast(0.35f))
                            }
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                        },
                        onAdjustVolume = { steps ->
                            onAdjustVolume(steps)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                        },
                        onCycleQuality = onCycleQuality,
                        onCycleAspectRatio = onCycleAspectRatio,
                        onCycleSleepTimer = onCycleSleepTimer
                    )
                }
            }
        } else {
            val topOffsetPx = (clampedBubbleY + bubbleSizePx + gapPx).roundToInt()
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(panelX.roundToInt(), topOffsetPx) }
            ) {
                AnimatedVisibility(
                    visible = isPopupExpanded && !isDraggingBubble,
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
                ) {
                    VerticalPopupPanel(
                        maxHeight = availablePopupHeightDp,
                        brightness = brightness,
                        volume = volume,
                        qualityShort = qualityShort,
                        qualityActive = videoQuality != VideoQuality.AUTO,
                        aspectShort = aspectShort,
                        aspectActive = aspectRatioMode != AspectRatioMode.FIT,
                        timerShort = timerShort,
                        timerActive = sleepTimerOption != SleepTimerOption.OFF,
                        onAdjustBrightness = { delta ->
                            onAdjustBrightness(delta)
                            activeMeter = ActiveMeter.BRIGHTNESS
                            meterTick++
                        },
                        onToggleMute = {
                            if (volume > 0.01f) {
                                volumeBeforeMute = volume
                                onSetVolume(0f)
                            } else {
                                onSetVolume(volumeBeforeMute.coerceAtLeast(0.35f))
                            }
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                        },
                        onAdjustVolume = { steps ->
                            onAdjustVolume(steps)
                            activeMeter = ActiveMeter.VOLUME
                            meterTick++
                        },
                        onCycleQuality = onCycleQuality,
                        onCycleAspectRatio = onCycleAspectRatio,
                        onCycleSleepTimer = onCycleSleepTimer
                    )
                }
            }
        }

        // Messenger / Zalo style draggable floating bubble button
        val currentRestingX by rememberUpdatedState(restingX)
        val currentMaxX by rememberUpdatedState(maxBubbleX)
        val currentMaxY by rememberUpdatedState(maxBubbleY)
        val currentContainerW by rememberUpdatedState(containerW)
        val bubbleBrush = Brush.linearGradient(
            listOf(palette.accentPrimary, palette.accentSecondary)
        )

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(effectiveBubbleX.roundToInt(), clampedBubbleY.roundToInt()) }
                .size(bubbleSizeDp)
                .alpha(bubbleAlpha)
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var moved = false
                        dragX = currentRestingX
                        bubbleY = bubbleY.coerceIn(topMarginPx, currentMaxY)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                break
                            }
                            val delta = change.positionChange()
                            if (delta.x != 0f || delta.y != 0f) {
                                totalDx += delta.x
                                totalDy += delta.y
                                val threshold = if (isPopupExpanded) slop * 1.4f else slop
                                if (!moved && hypot(totalDx.toDouble(), totalDy.toDouble()) > threshold) {
                                    moved = true
                                    isDraggingBubble = true
                                }
                                if (moved) {
                                    change.consume()
                                    dragX = (dragX + delta.x).coerceIn(edgeMarginPx, currentMaxX)
                                    bubbleY = (bubbleY + delta.y).coerceIn(topMarginPx, currentMaxY)
                                }
                            }
                        }

                        if (moved) {
                            isOnRightEdge = (dragX + bubbleSizePx / 2f) > (currentContainerW / 2f)
                            isDraggingBubble = false
                        } else {
                            // Crisp single tap: toggle popup open/closed (stays open until tapped again)
                            isPopupExpanded = !isPopupExpanded
                        }
                    }
                }
                .semantics {
                    contentDescription = if (isPopupExpanded) "Đóng bảng điều khiển nổi" else "Mở bảng điều khiển nổi"
                },
            shape = CircleShape,
            color = if (isPopupExpanded) Color.Transparent else palette.glassDock.copy(alpha = 0.90f),
            border = BorderStroke(
                width = 1.2.dp,
                brush = if (isPopupExpanded) {
                    Brush.linearGradient(listOf(Color(0x66FFFFFF), Color(0x33FFFFFF)))
                } else {
                    bubbleBrush
                }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isPopupExpanded) Modifier.background(bubbleBrush)
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPopupExpanded) VeloIcons.Close else VeloIcons.Sliders,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun VerticalPopupPanel(
    maxHeight: androidx.compose.ui.unit.Dp,
    brightness: Float,
    volume: Float,
    qualityShort: String,
    qualityActive: Boolean,
    aspectShort: String,
    aspectActive: Boolean,
    timerShort: String,
    timerActive: Boolean,
    onAdjustBrightness: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onAdjustVolume: (Int) -> Unit,
    onCycleQuality: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onCycleSleepTimer: () -> Unit
) {
    val palette = LocalVeloPalette.current

    Surface(
        modifier = Modifier
            .width(56.dp)
            .heightIn(max = maxHeight),
        shape = RoundedCornerShape(24.dp),
        color = palette.glassDock.copy(alpha = 0.93f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    palette.accentPrimary.copy(alpha = 0.60f),
                    palette.accentSecondary.copy(alpha = 0.50f),
                    Color(0x33FFFFFF)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                onCenterClick = {},
                onIncrement = { onAdjustBrightness(0.08f) },
                onDecrement = { onAdjustBrightness(-0.08f) }
            )

            VerticalRailDivider()

            // Volume vertical stepper (+ / value with 1-tap Mute / -)
            VerticalRepeatableStepper(
                icon = if (volume <= 0.001f) VeloIcons.VolumeOff else VeloIcons.Volume,
                iconTint = if (volume <= 0.001f) VeloColors.TextMuted else palette.accentHighlight,
                valueText = "${(volume * 100f).roundToInt()}%",
                incrementDesc = "Tăng âm lượng",
                decrementDesc = "Giảm âm lượng",
                onCenterClick = onToggleMute,
                onIncrement = { onAdjustVolume(1) },
                onDecrement = { onAdjustVolume(-1) }
            )

            VerticalRailDivider()

            VerticalRailToggle(
                icon = VeloIcons.Quality,
                label = qualityShort,
                contentDesc = "Độ phân giải $qualityShort",
                tint = if (qualityActive) palette.accentHighlight else VeloColors.TextPrimary,
                onClick = onCycleQuality
            )

            VerticalRailToggle(
                icon = VeloIcons.AspectRatio,
                label = aspectShort,
                contentDesc = "Tỉ lệ $aspectShort",
                tint = if (aspectActive) palette.accentHighlight else VeloColors.TextPrimary,
                onClick = onCycleAspectRatio
            )

            VerticalRailToggle(
                icon = VeloIcons.Timer,
                label = timerShort,
                contentDesc = "Hẹn giờ tắt",
                tint = if (timerActive) VeloColors.AmberWarn else VeloColors.TextPrimary,
                onClick = onCycleSleepTimer
            )
        }
    }
}

@Composable
private fun VerticalRailDivider() {
    Box(
        modifier = Modifier
            .padding(vertical = 3.dp)
            .width(28.dp)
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
    onCenterClick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HoldRepeatableRailButton(
            icon = VeloIcons.Plus,
            contentDesc = incrementDesc,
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
    onTrigger: () -> Unit
) {
    val currentOnTrigger by rememberUpdatedState(onTrigger)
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
