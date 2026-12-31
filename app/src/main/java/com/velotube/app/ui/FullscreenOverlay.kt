package com.velotube.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velotube.app.AspectRatioMode
import com.velotube.app.SleepTimerOption
import com.velotube.app.VideoQuality
import kotlinx.coroutines.delay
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
 * Clean-screen Fullscreen Cinema Overlay with Messenger/Zalo-style floating toggle bubble
 * and iOS Control Center / HyperOS style vertical drag sliders (v1.3.3):
 * - Clean watching screen: bubble is completely hidden whenever YouTube controls are hidden.
 * - Tap video to show controls -> bubble appears; tap bubble once -> opens the sleek Control Center
 *   popup with big vertical Brightness & Volume drag sliders and keeps it open until tapped again.
 * - Tap bubble a second time -> closes popup (and returns to a 100% clean screen if controls hid).
 * - Bubble can also be dragged smoothly to snap to either left or right screen edge.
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
    @Suppress("UNUSED_PARAMETER") onAdjustBrightness: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    @Suppress("UNUSED_PARAMETER") onAdjustVolume: (Int) -> Unit,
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
        val bubbleSizeDp = 42.dp
        val panelWidthDp = 166.dp
        val edgeMarginPx = with(density) { 12.dp.toPx() }
        val topMarginPx = with(density) { 12.dp.toPx() }
        val gapPx = with(density) { 8.dp.toPx() }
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

        // Bubble is 100% hidden on clean screen; appears only with player controls, drag, or open popup
        val showBubble = playerControlsVisible || isPopupExpanded || isDraggingBubble

        // Left & right edge vertical swipe strips remain active when popup is closed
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

        // Edge-swipe meters (only shown when swiping edges while popup is closed)
        AnimatedVisibility(
            visible = !isPopupExpanded && activeMeter == ActiveMeter.BRIGHTNESS,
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

        AnimatedVisibility(
            visible = !isPopupExpanded && activeMeter == ActiveMeter.VOLUME,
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

        // Sleek Control Center Popup with vertical Brightness & Volume drag sliders
        val openUpward = (clampedBubbleY + bubbleSizePx / 2f) > (containerH * 0.55f)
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
            px.coerceAtLeast(150f).toDp()
        }
        val pivotX = if (isOnRightEdge) 0.9f else 0.1f
        val pivotY = if (openUpward) 1f else 0f

        val popupEnter = fadeIn() + scaleIn(
            initialScale = 0.90f,
            transformOrigin = TransformOrigin(pivotX, pivotY)
        )
        val popupExit = fadeOut() + scaleOut(
            targetScale = 0.90f,
            transformOrigin = TransformOrigin(pivotX, pivotY)
        )

        if (openUpward) {
            val bottomOffsetPx = (containerH - clampedBubbleY + gapPx).roundToInt()
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(panelX.roundToInt(), -bottomOffsetPx) }
            ) {
                AnimatedVisibility(
                    visible = isPopupExpanded && !isDraggingBubble,
                    enter = popupEnter,
                    exit = popupExit
                ) {
                    ControlCenterSliderPopup(
                        width = panelWidthDp,
                        maxHeight = availablePopupHeightDp,
                        brightness = brightness,
                        volume = volume,
                        qualityShort = qualityShort,
                        qualityActive = videoQuality != VideoQuality.AUTO,
                        aspectShort = aspectShort,
                        aspectActive = aspectRatioMode != AspectRatioMode.FIT,
                        timerShort = timerShort,
                        timerActive = sleepTimerOption != SleepTimerOption.OFF,
                        onSetBrightness = onSetBrightness,
                        onSetVolume = onSetVolume,
                        onToggleMute = {
                            if (volume > 0.01f) {
                                volumeBeforeMute = volume
                                onSetVolume(0f)
                            } else {
                                onSetVolume(volumeBeforeMute.coerceAtLeast(0.35f))
                            }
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
                    enter = popupEnter,
                    exit = popupExit
                ) {
                    ControlCenterSliderPopup(
                        width = panelWidthDp,
                        maxHeight = availablePopupHeightDp,
                        brightness = brightness,
                        volume = volume,
                        qualityShort = qualityShort,
                        qualityActive = videoQuality != VideoQuality.AUTO,
                        aspectShort = aspectShort,
                        aspectActive = aspectRatioMode != AspectRatioMode.FIT,
                        timerShort = timerShort,
                        timerActive = sleepTimerOption != SleepTimerOption.OFF,
                        onSetBrightness = onSetBrightness,
                        onSetVolume = onSetVolume,
                        onToggleMute = {
                            if (volume > 0.01f) {
                                volumeBeforeMute = volume
                                onSetVolume(0f)
                            } else {
                                onSetVolume(volumeBeforeMute.coerceAtLeast(0.35f))
                            }
                        },
                        onCycleQuality = onCycleQuality,
                        onCycleAspectRatio = onCycleAspectRatio,
                        onCycleSleepTimer = onCycleSleepTimer
                    )
                }
            }
        }

        // Messenger / Zalo style toggle bubble — completely hidden on clean screen
        val currentRestingX by rememberUpdatedState(restingX)
        val currentMaxX by rememberUpdatedState(maxBubbleX)
        val currentMaxY by rememberUpdatedState(maxBubbleY)
        val currentContainerW by rememberUpdatedState(containerW)
        val bubbleBrush = Brush.linearGradient(
            listOf(palette.accentPrimary, palette.accentSecondary)
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(effectiveBubbleX.roundToInt(), clampedBubbleY.roundToInt()) }
        ) {
            AnimatedVisibility(
                visible = showBubble,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f)
            ) {
                Surface(
                    modifier = Modifier
                        .size(bubbleSizeDp)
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
                                    if (!change.pressed) break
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
                                    isPopupExpanded = !isPopupExpanded
                                }
                            }
                        }
                        .semantics {
                            contentDescription = if (isPopupExpanded) "Đóng bảng chỉnh nổi" else "Mở bảng chỉnh nổi"
                        },
                    shape = CircleShape,
                    color = if (isPopupExpanded) Color.Transparent else palette.glassDock.copy(alpha = 0.88f),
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Modern iOS Control Center / HyperOS style glass popup featuring two tall vertical drag sliders
 * for Brightness & Volume plus a compact 3-chip quick bar underneath.
 */
@Composable
private fun ControlCenterSliderPopup(
    width: Dp,
    maxHeight: Dp,
    brightness: Float,
    volume: Float,
    qualityShort: String,
    qualityActive: Boolean,
    aspectShort: String,
    aspectActive: Boolean,
    timerShort: String,
    timerActive: Boolean,
    onSetBrightness: (Float) -> Unit,
    onSetVolume: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onCycleQuality: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onCycleSleepTimer: () -> Unit
) {
    val palette = LocalVeloPalette.current
    val brightnessBrush = Brush.verticalGradient(
        listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))
    )
    val volumeBrush = Brush.verticalGradient(
        listOf(palette.accentHighlight, palette.accentPrimary, palette.accentSecondary)
    )

    Surface(
        modifier = Modifier
            .width(width)
            .heightIn(max = maxHeight),
        shape = RoundedCornerShape(24.dp),
        color = palette.glassDock.copy(alpha = 0.93f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color(0x40FFFFFF),
                    palette.accentPrimary.copy(alpha = 0.42f),
                    Color(0x20FFFFFF)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Side-by-side tall vertical liquid drag sliders (Brightness & Volume)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                VerticalLiquidSlider(
                    value = brightness,
                    minValue = 0.05f,
                    icon = VeloIcons.Brightness,
                    label = "${(brightness * 100f).roundToInt()}%",
                    contentDesc = "Kéo chỉnh độ sáng",
                    fillBrush = brightnessBrush,
                    onValueChange = onSetBrightness,
                    onLabelClick = null,
                    modifier = Modifier.weight(1f)
                )
                VerticalLiquidSlider(
                    value = volume,
                    minValue = 0f,
                    icon = if (volume <= 0.001f) VeloIcons.VolumeOff else VeloIcons.Volume,
                    label = if (volume <= 0.001f) "Tắt" else "${(volume * 100f).roundToInt()}%",
                    contentDesc = "Kéo chỉnh âm lượng",
                    fillBrush = volumeBrush,
                    onValueChange = onSetVolume,
                    onLabelClick = onToggleMute,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0x1FFFFFFF))
            )

            // Compact bottom quick-action chips (Quality, Aspect Ratio, Sleep Timer)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                QuickPopupChip(
                    icon = VeloIcons.Quality,
                    label = qualityShort,
                    active = qualityActive,
                    activeColor = palette.accentHighlight,
                    onClick = onCycleQuality,
                    modifier = Modifier.weight(1f)
                )
                QuickPopupChip(
                    icon = VeloIcons.AspectRatio,
                    label = aspectShort,
                    active = aspectActive,
                    activeColor = palette.accentHighlight,
                    onClick = onCycleAspectRatio,
                    modifier = Modifier.weight(1f)
                )
                QuickPopupChip(
                    icon = VeloIcons.Timer,
                    label = timerShort,
                    active = timerActive,
                    activeColor = VeloColors.AmberWarn,
                    onClick = onCycleSleepTimer,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Tactile vertical liquid glass slider (tap anywhere or drag smoothly up/down).
 */
@Composable
private fun VerticalLiquidSlider(
    value: Float,
    minValue: Float,
    icon: ImageVector,
    label: String,
    contentDesc: String,
    fillBrush: Brush,
    onValueChange: (Float) -> Unit,
    onLabelClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val clamped = value.coerceIn(minValue, 1f)
    val iconOnFill = clamped >= 0.24f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x1EFFFFFF))
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp))
                .pointerInput(minValue) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun applyAt(yPx: Float) {
                            val h = size.height.coerceAtLeast(1).toFloat()
                            val fraction = (1f - (yPx / h)).coerceIn(minValue, 1f)
                            currentOnValueChange(fraction)
                        }
                        down.consume()
                        applyAt(down.position.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            applyAt(change.position.y)
                        }
                    }
                }
                .semantics { contentDescription = contentDesc }
        ) {
            // Liquid fill rising smoothly from the bottom
            if (clamped > 0.005f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(clamped)
                        .background(fillBrush)
                ) {
                    // Subtle grip bar near the top of the liquid fill
                    if (clamped >= 0.16f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 7.dp)
                                .width(20.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color(0x55FFFFFF))
                        )
                    }
                }
            }

            // Adaptive-contrast icon anchored cleanly near the bottom of the capsule
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (iconOnFill) Color(0xFF0A0C16) else Color(0xEBFFFFFF),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 11.dp)
                    .size(19.dp)
            )
        }

        // Percentage / 1-tap Mute pill below the slider
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .then(
                    if (onLabelClick != null) {
                        Modifier
                            .background(Color(0x18FFFFFF))
                            .clickable(role = Role.Button, onClick = onLabelClick)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    } else {
                        Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = VeloColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickPopupChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (active) activeColor.copy(alpha = 0.18f) else Color(0x14FFFFFF)
    val border = if (active) activeColor.copy(alpha = 0.45f) else Color(0x1FFFFFFF)
    val tint = if (active) activeColor else VeloColors.TextSecondary

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            ),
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
