package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.camera.CameraMode
import com.example.camera.LensPreset
import com.example.camera.LensRoutingStrategy
import com.example.camera.RearLensConfiguration
import com.example.camera.VideoModePreset
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LeicaBrass
import com.example.ui.theme.LeicaBrassDim
import com.example.ui.theme.LeicaRed
import com.example.ui.theme.LeicaRedDim
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OpticalWhite
import com.example.ui.theme.SmokedGlass
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LensControlBar(
    mode: CameraMode,
    activeVideoPreset: VideoModePreset,
    isFrontCamera: Boolean,
    isUltraWideActive: Boolean,
    currentDisplayZoom: Float,
    lensConfig: RearLensConfiguration?,
    isDialExpanded: Boolean,
    isRecording: Boolean,
    onSelectPreset: (LensPreset) -> Unit,
    onSelectVideoPreset: (VideoModePreset) -> Unit,
    onZoomSliderChange: (Float) -> Unit,
    onToggleDial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val maxZoom = (lensConfig?.maxRearZoomRatio ?: 4f).coerceAtMost(8f)
    val minZoom = if (lensConfig?.ultraWideAvailable == true) 0.6f else 1.0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        // Video Resolution & FPS Quick Strip (1080p 60 | 4K 60 | UW 1080p 60 | UW 4K 60)
        AnimatedVisibility(
            visible = mode == CameraMode.VIDEO && !isRecording && !isFrontCamera,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            LeicaVideoPresetStrip(
                activePreset = activeVideoPreset,
                ultraWideAvailable = lensConfig?.ultraWideAvailable == true,
                onSelectPreset = { vp ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectVideoPreset(vp)
                }
            )
        }

        // Expandable Precision Focal-Length Dial
        AnimatedVisibility(
            visible = isDialExpanded && !isFrontCamera,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            PrecisionZoomDial(
                currentZoom = currentDisplayZoom,
                minZoom = minZoom,
                maxZoom = maxZoom,
                onZoomChanged = { z -> onZoomSliderChange(z) }
            )
        }

        // Leica Knurled Focal-Length Lens Pill
        if (isFrontCamera) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SmokedGlass)
                    .border(1.dp, HairlineBorder, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f× DEPAN", currentDisplayZoom),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LeicaBrass
                )
            }
        } else {
            val equivMm = (currentDisplayZoom * 26f).roundToInt()
            val lensDescriptor = when {
                isUltraWideActive || currentDisplayZoom < 0.85f -> "ELMARIT UW"
                currentDisplayZoom >= 1.75f -> "APO TELE"
                else -> "SUMMILUX"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SmokedGlass)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(50))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val ultraWideEnabled = lensConfig?.ultraWideAvailable == true
                val lockDiscreteSwitch = isRecording &&
                    lensConfig?.strategy == LensRoutingStrategy.DISCRETE_DUAL_SENSOR

                LensChip(
                    label = if (isUltraWideActive) {
                        String.format(Locale.US, "%.1f×", currentDisplayZoom)
                    } else {
                        "0.6×"
                    },
                    isSelected = isUltraWideActive || currentDisplayZoom < 0.85f,
                    isAvailable = ultraWideEnabled,
                    isLocked = lockDiscreteSwitch && !isUltraWideActive,
                    testTag = "lens_ultrawide_button",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPreset(LensPreset.ULTRA_WIDE_0_6)
                    }
                )

                LensChip(
                    label = if (!isUltraWideActive && currentDisplayZoom in 0.85f..1.55f) {
                        if (kotlin.math.abs(currentDisplayZoom - 1.0f) < 0.06f) "1×"
                        else String.format(Locale.US, "%.1f×", currentDisplayZoom)
                    } else {
                        "1×"
                    },
                    isSelected = !isUltraWideActive && currentDisplayZoom in 0.85f..1.55f,
                    isAvailable = true,
                    isLocked = lockDiscreteSwitch && isUltraWideActive,
                    testTag = "lens_normal_button",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPreset(LensPreset.NORMAL_1_0)
                    }
                )

                LensChip(
                    label = if (currentDisplayZoom > 1.55f) {
                        String.format(Locale.US, "%.1f×", currentDisplayZoom)
                    } else {
                        "2×"
                    },
                    isSelected = currentDisplayZoom > 1.55f,
                    isAvailable = maxZoom >= 1.8f,
                    isLocked = lockDiscreteSwitch && isUltraWideActive,
                    testTag = "lens_2x_button",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPreset(LensPreset.ZOOM_2_0)
                    }
                )

                IconButton(
                    onClick = onToggleDial,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("toggle_zoom_dial_button")
                ) {
                    Icon(
                        imageVector = if (isDialExpanded) {
                            Icons.Rounded.ExpandMore
                        } else {
                            Icons.Rounded.ExpandLess
                        },
                        contentDescription = "Buka pengatur zoom presisi",
                        tint = OpticalWhite.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${equivMm}mm",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (isUltraWideActive) OpticalCyan else LeicaBrass
                )
                Text(
                    text = "•",
                    fontSize = 10.sp,
                    color = MutedSilver
                )
                Text(
                    text = lensDescriptor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = MutedSilver
                )
            }
        }
    }
}

@Composable
private fun LeicaVideoPresetStrip(
    activePreset: VideoModePreset,
    ultraWideAvailable: Boolean,
    onSelectPreset: (VideoModePreset) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(18.dp))
            .background(SmokedGlass)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        VideoModePreset.entries.forEach { preset ->
            val isSelected = preset == activePreset
            val available = !preset.isUltraWide || ultraWideAvailable
            val tag = when (preset) {
                VideoModePreset.NORMAL_1080_60 -> "video_preset_1080_60"
                VideoModePreset.NORMAL_4K_60 -> "video_preset_4k_60"
                VideoModePreset.UW_1080_60 -> "video_preset_uw_1080_60"
                VideoModePreset.UW_4K_60 -> "video_preset_uw_4k_60"
            }

            val bgColor by animateColorAsState(
                targetValue = if (isSelected) LeicaRedDim else Color.Transparent,
                label = "vp_bg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) LeicaRed else Color.Transparent,
                label = "vp_border"
            )
            val textColor = when {
                isSelected -> OpticalWhite
                !available -> MutedSilver.copy(alpha = 0.45f)
                else -> MutedSilver
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                    .clickable { onSelectPreset(preset) }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag(tag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(LeicaRed)
                        )
                    }
                    Text(
                        text = preset.label,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun LensChip(
    label: String,
    isSelected: Boolean,
    isAvailable: Boolean,
    isLocked: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> LeicaBrass
            else -> Color.Transparent
        },
        label = "chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> ObsidianBackground
            !isAvailable -> MutedSilver.copy(alpha = 0.45f)
            else -> OpticalWhite
        },
        label = "chip_text"
    )
    val widthDp by animateDpAsState(
        targetValue = if (isSelected) 54.dp else 44.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chip_width"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(widthDp)
            .height(36.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier
                        .size(11.dp)
                        .padding(end = 2.dp)
                )
            }
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (isSelected) 12.sp else 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
        }
    }
}

@Composable
private fun PrecisionZoomDial(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChanged: (Float) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var lastHapticMark by remember { mutableStateOf(-1) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .clip(RoundedCornerShape(20.dp))
            .background(SmokedGlass)
            .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (minZoom < 0.8f) "0.6× Ultra-Wide" else "1.0× Normal",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = if (currentZoom < 0.85f) OpticalCyan else MutedSilver
            )
            Text(
                text = String.format(Locale.US, "%.2f×", currentZoom),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = LeicaBrass
            )
            Text(
                text = String.format(Locale.US, "%.0f× Max", maxZoom),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = MutedSilver
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val totalTicks = 24
            val step = size.width / totalTicks
            for (i in 0..totalTicks) {
                val x = i * step
                val isMajor = i % 6 == 0
                drawLine(
                    color = if (isMajor) LeicaRed.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.28f),
                    start = Offset(x, if (isMajor) 0f else 4.dp.toPx()),
                    end = Offset(x, size.height),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
                )
            }
        }

        Slider(
            value = currentZoom.coerceIn(minZoom, maxZoom),
            onValueChange = { z ->
                val mark = when {
                    kotlin.math.abs(z - 0.6f) < 0.04f -> 6
                    kotlin.math.abs(z - 1.0f) < 0.04f -> 10
                    kotlin.math.abs(z - 2.0f) < 0.06f -> 20
                    else -> -1
                }
                if (mark != -1 && mark != lastHapticMark) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                lastHapticMark = mark
                onZoomChanged(z)
            },
            valueRange = minZoom..maxZoom,
            colors = SliderDefaults.colors(
                thumbColor = LeicaRed,
                activeTrackColor = LeicaBrass,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("precision_zoom_slider")
        )
    }
}
