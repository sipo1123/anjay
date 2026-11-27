package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.camera.ManualControlSettings
import com.example.camera.ManualExposureStops
import com.example.camera.ManualHardwareCapabilities
import com.example.camera.ManualParameterTab
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LeicaAnodizedSurface
import com.example.ui.theme.LeicaBrass
import com.example.ui.theme.LeicaBrassDim
import com.example.ui.theme.LeicaRed
import com.example.ui.theme.LeicaRedDim
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OpticalWhite
import com.example.ui.theme.SmokedGlass
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ManualControlsPanel(
    settings: ManualControlSettings,
    capabilities: ManualHardwareCapabilities,
    evIndex: Int,
    evRange: IntRange,
    evStep: Float,
    onSelectTab: (ManualParameterTab) -> Unit,
    onSetIsoAuto: () -> Unit,
    onSetIsoValue: (Int) -> Unit,
    onSetShutterAuto: () -> Unit,
    onSetShutterValue: (Long) -> Unit,
    onSetFocusAuto: () -> Unit,
    onSetFocusDistance: (Float) -> Unit,
    onSetEvIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Active Knurled Leica Scale Slider
        AnimatedVisibility(
            visible = settings.isDialOpen,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            ManualScaleDial(
                settings = settings,
                capabilities = capabilities,
                evIndex = evIndex,
                evRange = evRange,
                evStep = evStep,
                onSetIsoAuto = onSetIsoAuto,
                onSetIsoValue = onSetIsoValue,
                onSetShutterAuto = onSetShutterAuto,
                onSetShutterValue = onSetShutterValue,
                onSetFocusAuto = onSetFocusAuto,
                onSetFocusDistance = onSetFocusDistance,
                onSetEvIndex = onSetEvIndex
            )
        }

        // 4 Leica Manual Parameter Chips: ISO | S | MF | EV
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LeicaAnodizedSurface.copy(alpha = 0.94f))
                .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            ManualChip(
                title = "ISO",
                valueText = if (settings.isoAuto) "AUTO" else settings.isoValue.toString(),
                isSelected = settings.isDialOpen && settings.selectedTab == ManualParameterTab.ISO,
                isManualActive = !settings.isoAuto,
                testTag = "manual_iso_chip",
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(ManualParameterTab.ISO)
                }
            )

            ManualChip(
                title = "S",
                valueText = if (settings.shutterAuto) {
                    "AUTO"
                } else {
                    ManualExposureStops.formatShutterSpeed(settings.shutterSpeedNs)
                },
                isSelected = settings.isDialOpen && settings.selectedTab == ManualParameterTab.SHUTTER,
                isManualActive = !settings.shutterAuto,
                testTag = "manual_shutter_chip",
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(ManualParameterTab.SHUTTER)
                }
            )

            ManualChip(
                title = "MF",
                valueText = when {
                    !capabilities.supportsManualFocus -> "FIX"
                    settings.focusAuto -> "AF"
                    else -> ManualExposureStops.formatFocusDistance(
                        settings.focusDistanceDiopters,
                        capabilities.minFocusDistanceDiopters
                    )
                },
                isSelected = settings.isDialOpen && settings.selectedTab == ManualParameterTab.FOCUS,
                isManualActive = !settings.focusAuto && capabilities.supportsManualFocus,
                testTag = "manual_focus_chip",
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(ManualParameterTab.FOCUS)
                }
            )

            ManualChip(
                title = "EV",
                valueText = if (!settings.isoAuto || !settings.shutterAuto) {
                    "MAN"
                } else {
                    String.format(Locale.US, "%+.1f", evIndex * evStep)
                },
                isSelected = settings.isDialOpen && settings.selectedTab == ManualParameterTab.EXPOSURE,
                isManualActive = (settings.isoAuto && settings.shutterAuto) && evIndex != 0,
                testTag = "manual_ev_chip",
                modifier = Modifier.weight(1f),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectTab(ManualParameterTab.EXPOSURE)
                }
            )
        }
    }
}

@Composable
private fun ManualChip(
    title: String,
    valueText: String,
    isSelected: Boolean,
    isManualActive: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> LeicaRedDim
            isManualActive -> LeicaBrassDim
            else -> Color.Transparent
        },
        label = "mc_bg"
    )
    val border by animateColorAsState(
        targetValue = when {
            isSelected -> LeicaRed
            isManualActive -> LeicaBrass.copy(alpha = 0.55f)
            else -> Color.Transparent
        },
        label = "mc_border"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 4.dp)
            .semantics(mergeDescendants = true) {}
            .testTag(testTag)
    ) {
        Text(
            text = title,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) LeicaRed else MutedSilver
        )
        Text(
            text = valueText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isManualActive) LeicaBrass else OpticalWhite
        )
    }
}

@Composable
private fun ManualScaleDial(
    settings: ManualControlSettings,
    capabilities: ManualHardwareCapabilities,
    evIndex: Int,
    evRange: IntRange,
    evStep: Float,
    onSetIsoAuto: () -> Unit,
    onSetIsoValue: (Int) -> Unit,
    onSetShutterAuto: () -> Unit,
    onSetShutterValue: (Long) -> Unit,
    onSetFocusAuto: () -> Unit,
    onSetFocusDistance: (Float) -> Unit,
    onSetEvIndex: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var lastHapticStep by remember(settings.selectedTab) { mutableIntStateOf(-1) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SmokedGlass)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = settings.selectedTab.fullLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = MutedSilver
            )

            val (isAuto, readout, onAutoReset) = when (settings.selectedTab) {
                ManualParameterTab.ISO -> Triple(
                    settings.isoAuto,
                    if (settings.isoAuto) "AUTO" else "ISO ${settings.isoValue}",
                    onSetIsoAuto
                )

                ManualParameterTab.SHUTTER -> Triple(
                    settings.shutterAuto,
                    if (settings.shutterAuto) "AUTO" else ManualExposureStops.formatShutterSpeed(settings.shutterSpeedNs),
                    onSetShutterAuto
                )

                ManualParameterTab.FOCUS -> Triple(
                    settings.focusAuto,
                    when {
                        !capabilities.supportsManualFocus -> "FIXED FOCUS"
                        settings.focusAuto -> "AF AUTO"
                        else -> ManualExposureStops.formatFocusDistance(
                            settings.focusDistanceDiopters,
                            capabilities.minFocusDistanceDiopters
                        )
                    },
                    onSetFocusAuto
                )

                ManualParameterTab.EXPOSURE -> Triple(
                    evIndex == 0 && settings.isoAuto && settings.shutterAuto,
                    String.format(Locale.US, "%+.1f EV", evIndex * evStep),
                    { onSetEvIndex(0) }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = readout,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = LeicaBrass
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isAuto) OpticalCyan.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f))
                        .border(
                            1.dp,
                            if (isAuto) OpticalCyan else HairlineBorder,
                            CircleShape
                        )
                        .clickable(onClick = onAutoReset)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("manual_auto_reset_button")
                ) {
                    Text(
                        text = if (settings.selectedTab == ManualParameterTab.FOCUS) "AF" else "AUTO",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isAuto) OpticalCyan else OpticalWhite
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Knurled ruler ticks
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val ticks = 28
            val step = size.width / ticks
            for (i in 0..ticks) {
                val x = i * step
                val major = i % 7 == 0
                drawLine(
                    color = if (major) LeicaRed.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.26f),
                    start = Offset(x, if (major) 0f else 3.dp.toPx()),
                    end = Offset(x, size.height),
                    strokeWidth = if (major) 1.5.dp.toPx() else 1.dp.toPx()
                )
            }
        }

        when (settings.selectedTab) {
            ManualParameterTab.ISO -> {
                val stops = remember(capabilities.isoRange) {
                    ManualExposureStops.availableIsoSteps(capabilities.isoRange)
                }
                if (!capabilities.supportsManualIso || stops.size <= 1) {
                    Text(
                        text = "Sensor ini hanya mendukung ISO otomatis",
                        fontSize = 11.sp,
                        color = MutedSilver,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    val currentIndex = stops.indexOfFirst { it >= settings.isoValue }
                        .takeIf { it >= 0 } ?: (stops.size / 2)
                    Slider(
                        value = currentIndex.toFloat(),
                        onValueChange = { raw ->
                            val idx = raw.roundToInt().coerceIn(0, stops.lastIndex)
                            if (idx != lastHapticStep) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastHapticStep = idx
                            }
                            onSetIsoValue(stops[idx])
                        },
                        valueRange = 0f..stops.lastIndex.toFloat(),
                        steps = (stops.size - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = LeicaRed,
                            activeTrackColor = LeicaBrass,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_iso_slider")
                    )
                }
            }

            ManualParameterTab.SHUTTER -> {
                val stops = remember(capabilities.exposureTimeRangeNs) {
                    ManualExposureStops.availableShutterStops(capabilities.exposureTimeRangeNs)
                }
                if (!capabilities.supportsManualShutter || stops.size <= 1) {
                    Text(
                        text = "Sensor ini hanya mendukung Shutter Speed otomatis",
                        fontSize = 11.sp,
                        color = MutedSilver,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    val currentIndex = stops.indexOfFirst { it >= settings.shutterSpeedNs }
                        .takeIf { it >= 0 } ?: (stops.size / 2)
                    Slider(
                        value = currentIndex.toFloat(),
                        onValueChange = { raw ->
                            val idx = raw.roundToInt().coerceIn(0, stops.lastIndex)
                            if (idx != lastHapticStep) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastHapticStep = idx
                            }
                            onSetShutterValue(stops[idx])
                        },
                        valueRange = 0f..stops.lastIndex.toFloat(),
                        steps = (stops.size - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = LeicaRed,
                            activeTrackColor = LeicaBrass,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_shutter_slider")
                    )
                }
            }

            ManualParameterTab.FOCUS -> {
                if (!capabilities.supportsManualFocus || capabilities.minFocusDistanceDiopters <= 0f) {
                    Text(
                        text = "Lensa ini berfokus tetap (Fixed Focus)",
                        fontSize = 11.sp,
                        color = MutedSilver,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    val maxD = capabilities.minFocusDistanceDiopters
                    Slider(
                        value = settings.focusDistanceDiopters.coerceIn(0f, maxD),
                        onValueChange = { d ->
                            val bucket = (d * 10f).roundToInt()
                            if (bucket != lastHapticStep) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastHapticStep = bucket
                            }
                            onSetFocusDistance(d)
                        },
                        valueRange = 0f..maxD,
                        colors = SliderDefaults.colors(
                            thumbColor = LeicaRed,
                            activeTrackColor = LeicaBrass,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_focus_slider")
                    )
                }
            }

            ManualParameterTab.EXPOSURE -> {
                if (evRange.first >= evRange.last) {
                    Text(
                        text = "Kompensasi eksposur tidak tersedia",
                        fontSize = 11.sp,
                        color = MutedSilver,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Slider(
                        value = evIndex.toFloat().coerceIn(evRange.first.toFloat(), evRange.last.toFloat()),
                        onValueChange = { raw ->
                            val idx = raw.roundToInt().coerceIn(evRange.first, evRange.last)
                            if (idx != lastHapticStep) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastHapticStep = idx
                            }
                            onSetEvIndex(idx)
                        },
                        valueRange = evRange.first.toFloat()..evRange.last.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = LeicaRed,
                            activeTrackColor = LeicaBrass,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_ev_slider")
                    )
                }
            }
        }
    }
}
