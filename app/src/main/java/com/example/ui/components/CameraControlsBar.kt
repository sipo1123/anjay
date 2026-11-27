package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Camera
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.camera.AspectRatioOption
import com.example.camera.CameraMode
import com.example.camera.ColorToneProfile
import com.example.camera.FlashModeOption
import com.example.camera.GridModeOption
import com.example.camera.TimerOption
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDim
import com.example.ui.theme.GraphiteSurfaceElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LeicaAnodizedSurface
import com.example.ui.theme.LeicaBrass
import com.example.ui.theme.LeicaBrassDim
import com.example.ui.theme.LeicaRed
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OpticalCyanDim
import com.example.ui.theme.OpticalWhite
import com.example.ui.theme.SmokedGlass
import com.example.ui.theme.TallyRed
import java.util.Locale

@Composable
fun TopControlBar(
    mode: CameraMode,
    flashMode: FlashModeOption,
    hasFlashUnit: Boolean,
    isTorchEnabled: Boolean,
    timerOption: TimerOption,
    aspectRatio: AspectRatioOption,
    gridMode: GridModeOption,
    colorTone: ColorToneProfile,
    isMicEnabled: Boolean,
    isEisEnabled: Boolean,
    activeLensSupportsEis: Boolean,
    isRecording: Boolean,
    recordingDurationSec: Long,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onCycleGrid: () -> Unit,
    onCycleColorTone: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleEis: () -> Unit,
    onOpenLensInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isRecording) {
        val mins = recordingDurationSec / 60
        val secs = recordingDurationSec % 60
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SmokedGlass)
                    .border(1.dp, LeicaRed.copy(alpha = 0.75f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(LeicaRed)
                )
                Text(
                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = OpticalWhite
                )
            }
        }
        return
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Iconic Leica Red-Dot Header + iPhone Tone Selector Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Leica Red Dot Emblem
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(LeicaRed)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Text(
                        text = "S",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Text(
                    text = "SIFA • LEICA OPTICS",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    color = OpticalWhite.copy(alpha = 0.88f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Hardware EIS Stabilization Pill (Video & Photo/Pro Preview)
                val eisActive = isEisEnabled && activeLensSupportsEis
                val eisAccent = when {
                    !activeLensSupportsEis -> MutedSilver.copy(alpha = 0.55f)
                    eisActive -> com.example.ui.theme.LevelGreen
                    else -> MutedSilver
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(
                            if (eisActive) {
                                com.example.ui.theme.LevelGreen.copy(alpha = 0.16f)
                            } else {
                                SmokedGlass
                            }
                        )
                        .border(1.dp, eisAccent.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onToggleEis)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("eis_toggle_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(eisAccent)
                        )
                        Text(
                            text = "EIS",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = eisAccent
                        )
                    }
                }

                // Color Tone Selector Pill (iOS Natural / iOS Warm / Standar)
                val toneAccent = when (colorTone) {
                    ColorToneProfile.IPHONE_NATURAL -> OpticalCyan
                    ColorToneProfile.IPHONE_WARM -> LeicaBrass
                    ColorToneProfile.STANDARD -> MutedSilver
                }
                val toneBg = when (colorTone) {
                    ColorToneProfile.IPHONE_NATURAL -> OpticalCyanDim
                    ColorToneProfile.IPHONE_WARM -> LeicaBrassDim
                    ColorToneProfile.STANDARD -> SmokedGlass
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(toneBg)
                        .border(1.dp, toneAccent.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onCycleColorTone)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("color_tone_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = stringResource(R.string.cd_color_tone),
                            tint = toneAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = colorTone.shortLabel,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = toneAccent
                        )
                    }
                }
            }
        }

        // Leica Anodized Control Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(LeicaAnodizedSurface.copy(alpha = 0.92f))
                .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            // Flash / Torch Toggle Pill (Auto, On, Off)
            val flashLabel = if (mode == CameraMode.VIDEO) {
                if (isTorchEnabled) stringResource(R.string.flash_on) else stringResource(R.string.flash_off)
            } else {
                when (flashMode) {
                    FlashModeOption.AUTO -> stringResource(R.string.flash_auto)
                    FlashModeOption.ON -> stringResource(R.string.flash_on)
                    FlashModeOption.OFF -> stringResource(R.string.flash_off)
                }
            }
            val flashIcon = when {
                mode == CameraMode.VIDEO -> if (isTorchEnabled) {
                    Icons.Rounded.FlashlightOn
                } else {
                    Icons.Rounded.FlashOff
                }

                flashMode == FlashModeOption.AUTO -> Icons.Rounded.FlashAuto
                flashMode == FlashModeOption.ON -> Icons.Rounded.FlashOn
                else -> Icons.Rounded.FlashOff
            }
            val flashTint by animateColorAsState(
                targetValue = when {
                    !hasFlashUnit -> MutedSilver.copy(alpha = 0.45f)
                    mode == CameraMode.VIDEO && isTorchEnabled -> AmberGold
                    mode != CameraMode.VIDEO && flashMode == FlashModeOption.ON -> AmberGold
                    mode != CameraMode.VIDEO && flashMode == FlashModeOption.AUTO -> OpticalCyan
                    else -> MutedSilver
                },
                label = "flash_tint"
            )
            val flashBg by animateColorAsState(
                targetValue = when {
                    !hasFlashUnit -> Color.Transparent
                    mode == CameraMode.VIDEO && isTorchEnabled -> AmberGoldDim
                    mode != CameraMode.VIDEO && flashMode == FlashModeOption.ON -> AmberGoldDim
                    mode != CameraMode.VIDEO && flashMode == FlashModeOption.AUTO -> OpticalCyanDim
                    else -> Color.Transparent
                },
                label = "flash_bg"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(flashBg)
                    .clickable(onClick = onCycleFlash)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("flash_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = flashIcon,
                        contentDescription = stringResource(R.string.cd_flash_mode_value, flashLabel),
                        tint = flashTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = flashLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = flashTint
                    )
                }
            }

            // Timer (Photo / Pro) or Mic (Video)
            if (mode != CameraMode.VIDEO) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCycleTimer)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("timer_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = stringResource(R.string.cd_timer_mode),
                            tint = if (timerOption != TimerOption.OFF) LeicaBrass else OpticalWhite,
                            modifier = Modifier.size(19.dp)
                        )
                        if (timerOption != TimerOption.OFF) {
                            Text(
                                text = timerOption.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LeicaBrass
                            )
                        }
                    }
                }
            } else {
                IconButton(
                    onClick = onToggleMic,
                    modifier = Modifier.testTag("mic_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isMicEnabled) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                        contentDescription = stringResource(R.string.cd_mic_toggle),
                        tint = if (isMicEnabled) OpticalWhite else TallyRed
                    )
                }
            }

            // Aspect Ratio
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onCycleAspectRatio)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("aspect_ratio_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AspectRatio,
                        contentDescription = stringResource(R.string.cd_aspect_ratio),
                        tint = OpticalWhite,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = aspectRatio.label,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = OpticalWhite
                    )
                }
            }

            // Grid / Horizon Level
            IconButton(
                onClick = onCycleGrid,
                modifier = Modifier.testTag("grid_mode_button")
            ) {
                val (icon, tint) = when (gridMode) {
                    GridModeOption.OFF -> Icons.Outlined.GridOff to MutedSilver
                    GridModeOption.THIRDS -> Icons.Outlined.GridOn to OpticalWhite
                    GridModeOption.GOLDEN -> Icons.Outlined.GridOn to LeicaBrass
                    GridModeOption.LEVEL -> Icons.Outlined.Straighten to OpticalCyan
                }
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_grid_mode),
                    tint = tint
                )
            }

            // Hardware Lens Info
            IconButton(
                onClick = onOpenLensInfo,
                modifier = Modifier.testTag("lens_info_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Camera,
                    contentDescription = stringResource(R.string.cd_lens_info),
                    tint = OpticalCyan
                )
            }
        }
    }
}

@Composable
fun BottomShutterDeck(
    mode: CameraMode,
    isRecording: Boolean,
    isFrontCamera: Boolean,
    latestThumbUri: Uri?,
    onSelectMode: (CameraMode) -> Unit,
    onShutterClick: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val flipRotation by animateFloatAsState(
        targetValue = if (isFrontCamera) 180f else 0f,
        animationSpec = spring(stiffness = 380f),
        label = "camera_flip_rot"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Leica Mode Dial: FOTO | PRO | VIDEO with Red Dot Active Indicator
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeTab(
                label = stringResource(R.string.mode_photo),
                isSelected = mode == CameraMode.PHOTO,
                enabled = !isRecording,
                testTag = "mode_photo_tab",
                onClick = { onSelectMode(CameraMode.PHOTO) }
            )
            ModeTab(
                label = stringResource(R.string.mode_pro),
                isSelected = mode == CameraMode.PRO,
                enabled = !isRecording,
                testTag = "mode_pro_tab",
                onClick = { onSelectMode(CameraMode.PRO) }
            )
            ModeTab(
                label = stringResource(R.string.mode_video),
                isSelected = mode == CameraMode.VIDEO,
                enabled = !isRecording,
                testTag = "mode_video_tab",
                onClick = { onSelectMode(CameraMode.VIDEO) }
            )
        }

        // Shutter Row: Gallery Thumb | Leica Mechanical Shutter | Switch Camera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // Gallery Thumbnail
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GraphiteSurfaceElevated)
                    .border(1.2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                    .clickable(enabled = !isRecording, onClick = onOpenGallery)
                    .testTag("gallery_thumb_button")
            ) {
                if (latestThumbUri != null) {
                    AsyncImage(
                        model = latestThumbUri,
                        contentDescription = stringResource(R.string.cd_gallery_thumb),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = stringResource(R.string.cd_gallery_thumb),
                        tint = MutedSilver,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Iconic Leica Mechanical Shutter Button (Brushed Silver Bezel + Leica Red Ring)
            val innerSize by animateDpAsState(
                targetValue = if (isRecording) 28.dp else 58.dp,
                animationSpec = tween(200),
                label = "shutter_inner_size"
            )
            val innerCorner by animateDpAsState(
                targetValue = if (isRecording) 8.dp else 29.dp,
                animationSpec = tween(200),
                label = "shutter_inner_corner"
            )
            val innerColor by animateColorAsState(
                targetValue = when {
                    mode == CameraMode.VIDEO -> LeicaRed
                    else -> OpticalWhite
                },
                label = "shutter_inner_color"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF3A3C42), Color(0xFF1A1B1F))
                        )
                    )
                    .border(
                        width = 2.5.dp,
                        color = if (mode == CameraMode.VIDEO) LeicaRed else Color(0xFF8E929B),
                        shape = CircleShape
                    )
                    .padding(5.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        color = LeicaRed.copy(alpha = 0.85f),
                        shape = CircleShape
                    )
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onShutterClick()
                    }
                    .testTag("shutter_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(innerSize)
                        .clip(RoundedCornerShape(innerCorner))
                        .background(innerColor)
                )
            }

            // Front/Back Flip Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(GraphiteSurfaceElevated)
                    .border(1.dp, HairlineBorder, CircleShape)
                    .clickable(enabled = !isRecording) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFlipCamera()
                    }
                    .testTag("switch_camera_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = stringResource(R.string.cd_switch_camera),
                    tint = if (isRecording) MutedSilver.copy(alpha = 0.4f) else OpticalWhite,
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(flipRotation)
                )
            }
        }
    }
}

@Composable
private fun ModeTab(
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 1.4.sp,
            color = if (isSelected) OpticalWhite else MutedSilver
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(if (isSelected) 6.dp else 0.dp)
                .clip(CircleShape)
                .background(if (isSelected) LeicaRed else Color.Transparent)
        )
    }
}
