package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.camera.CameraMode
import com.example.camera.ColorToneProfile
import com.example.camera.GridModeOption
import com.example.camera.LensMorphOverlayState
import com.example.camera.VideoFpsOption
import com.example.camera.VideoResolutionOption
import com.example.ui.theme.AmberGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LeicaBrass
import com.example.ui.theme.LeicaRed
import com.example.ui.theme.LevelGreen
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OpticalWhite
import com.example.ui.theme.SmokedGlass
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LeicaRangefinderFrameOverlay(
    isUltraWide: Boolean,
    isFrontCamera: Boolean,
    mode: CameraMode,
    videoResolution: VideoResolutionOption,
    videoFps: VideoFpsOption,
    colorTone: ColorToneProfile,
    manualSettings: com.example.camera.ManualControlSettings,
    isEisActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Classic Leica M rangefinder corner brackets
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            val w = size.width
            val h = size.height
            val bracket = 16.dp.toPx()
            val stroke = 1.25.dp.toPx()
            val frameColor = Color.White.copy(alpha = 0.42f)

            // Top-left
            drawLine(frameColor, Offset(0f, 0f), Offset(bracket, 0f), stroke)
            drawLine(frameColor, Offset(0f, 0f), Offset(0f, bracket), stroke)
            // Top-right
            drawLine(frameColor, Offset(w - bracket, 0f), Offset(w, 0f), stroke)
            drawLine(frameColor, Offset(w, 0f), Offset(w, bracket), stroke)
            // Bottom-left
            drawLine(frameColor, Offset(0f, h), Offset(bracket, h), stroke)
            drawLine(frameColor, Offset(0f, h - bracket), Offset(0f, h), stroke)
            // Bottom-right
            drawLine(frameColor, Offset(w - bracket, h), Offset(w, h), stroke)
            drawLine(frameColor, Offset(w, h - bracket), Offset(w, h), stroke)
        }

        // Top-left lens engraving badge + top-right telemetry
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            val lensEngraving = when {
                isFrontCamera -> "LEICA FRONT 26mm"
                isUltraWide -> "ELMARIT 1:2.2/16"
                else -> "SUMMILUX 1:1.9/26"
            }
            Text(
                text = lensEngraving,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = OpticalWhite.copy(alpha = 0.72f),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.38f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )

            val eisSuffix = if (isEisActive) " • EIS" else ""
            val rightBadge = when (mode) {
                CameraMode.VIDEO -> "${videoResolution.label} • ${videoFps.targetFps}FPS$eisSuffix"
                CameraMode.PRO -> {
                    val isoStr = if (manualSettings.isoAuto) "AUTO" else "${manualSettings.isoValue}"
                    val sStr = if (manualSettings.shutterAuto) {
                        "AUTO"
                    } else {
                        com.example.camera.ManualExposureStops.formatShutterSpeed(manualSettings.shutterSpeedNs)
                    }
                    "PRO $isoStr • $sStr$eisSuffix"
                }
                CameraMode.PHOTO -> "${colorTone.shortLabel.uppercase()}$eisSuffix"
            }
            Text(
                text = rightBadge,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
                color = if (mode == CameraMode.VIDEO) LeicaRed else LeicaBrass,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.44f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun CompositionGridOverlay(
    gridMode: GridModeOption,
    rollDegrees: Float,
    modifier: Modifier = Modifier
) {
    if (gridMode == GridModeOption.OFF) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = Color.White.copy(alpha = 0.24f)
        val strokePx = 1.dp.toPx()

        when (gridMode) {
            GridModeOption.THIRDS -> {
                val x1 = w / 3f
                val x2 = 2f * w / 3f
                val y1 = h / 3f
                val y2 = 2f * h / 3f
                drawLine(lineColor, Offset(x1, 0f), Offset(x1, h), strokePx)
                drawLine(lineColor, Offset(x2, 0f), Offset(x2, h), strokePx)
                drawLine(lineColor, Offset(0f, y1), Offset(w, y1), strokePx)
                drawLine(lineColor, Offset(0f, y2), Offset(w, y2), strokePx)
            }

            GridModeOption.GOLDEN -> {
                val r1 = 0.382f
                val r2 = 0.618f
                drawLine(lineColor, Offset(w * r1, 0f), Offset(w * r1, h), strokePx)
                drawLine(lineColor, Offset(w * r2, 0f), Offset(w * r2, h), strokePx)
                drawLine(lineColor, Offset(0f, h * r1), Offset(w, h * r1), strokePx)
                drawLine(lineColor, Offset(0f, h * r2), Offset(w, h * r2), strokePx)
            }

            GridModeOption.LEVEL -> {
                val cx = w / 2f
                val cy = h / 2f
                val isLevel = abs(rollDegrees) <= 1.4f
                val levelColor = if (isLevel) LevelGreen else OpticalWhite.copy(alpha = 0.85f)
                val gap = 22.dp.toPx()
                val arm = 48.dp.toPx()

                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(cx - gap - arm, cy),
                    end = Offset(cx - gap, cy),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(cx + gap, cy),
                    end = Offset(cx + gap + arm, cy),
                    strokeWidth = 1.5.dp.toPx()
                )

                val rad = Math.toRadians((-rollDegrees).toDouble())
                val dx = (cos(rad) * 34.dp.toPx()).toFloat()
                val dy = (sin(rad) * 34.dp.toPx()).toFloat()
                drawLine(
                    color = levelColor,
                    start = Offset(cx - dx, cy - dy),
                    end = Offset(cx + dx, cy + dy),
                    strokeWidth = 2.5.dp.toPx()
                )
                drawCircle(
                    color = levelColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            GridModeOption.OFF -> Unit
        }
    }
}

@Composable
fun LensMorphTransitionOverlay(
    morphState: LensMorphOverlayState,
    modifier: Modifier = Modifier
) {
    val bmp = morphState.snapshot ?: return
    var targetScale by remember(morphState.snapshot) { mutableFloatStateOf(1f) }

    LaunchedEffect(morphState.snapshot, morphState.isExpandingToUltraWide) {
        targetScale = if (morphState.isExpandingToUltraWide) 0.68f else 1.42f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "lens_morph_scale"
    )

    val animatedAlpha by animateFloatAsState(
        targetValue = if (morphState.isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "lens_morph_alpha"
    )

    if (animatedAlpha > 0.01f) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = animatedAlpha * 0.45f))
        ) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = animatedScale
                        scaleY = animatedScale
                        alpha = animatedAlpha
                    }
            )
        }
    }
}

@Composable
fun FocusAndEvOverlay(
    focusNormalized: Pair<Float, Float>?,
    showEvSlider: Boolean,
    evIndex: Int,
    evRange: IntRange,
    evStep: Float,
    onEvChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (focusNormalized == null) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val boxHeightPx = with(density) { maxHeight.toPx() }
        val reticleSizePx = with(density) { 68.dp.toPx() }

        val centerX = focusNormalized.first * boxWidthPx
        val centerY = focusNormalized.second * boxHeightPx

        val evOnLeft = focusNormalized.first > 0.72f
        val evOffsetX = if (evOnLeft) (-56).dp else 56.dp

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (centerX - reticleSizePx / 2f).roundToInt(),
                        y = (centerY - reticleSizePx / 2f).roundToInt()
                    )
                }
        ) {
            Canvas(modifier = Modifier.size(68.dp)) {
                val s = size.width
                val corner = 14.dp.toPx()
                val stroke = 2.dp.toPx()
                val color = LeicaBrass

                drawLine(color, Offset(0f, 0f), Offset(corner, 0f), stroke)
                drawLine(color, Offset(0f, 0f), Offset(0f, corner), stroke)
                drawLine(color, Offset(s - corner, 0f), Offset(s, 0f), stroke)
                drawLine(color, Offset(s, 0f), Offset(s, corner), stroke)
                drawLine(color, Offset(0f, s), Offset(corner, s), stroke)
                drawLine(color, Offset(0f, s - corner), Offset(0f, s), stroke)
                drawLine(color, Offset(s - corner, s), Offset(s, s), stroke)
                drawLine(color, Offset(s, s - corner), Offset(s, s), stroke)

                drawCircle(
                    color = LeicaRed,
                    radius = 2.8.dp.toPx(),
                    center = Offset(s / 2f, s / 2f)
                )
            }

            if (showEvSlider && evRange.first < evRange.last) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = evOffsetX)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SmokedGlass)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = String.format("%+.1f", evIndex * evStep),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = OpticalWhite
                    )
                    Slider(
                        value = evIndex.toFloat(),
                        onValueChange = { onEvChanged(it.roundToInt()) },
                        valueRange = evRange.first.toFloat()..evRange.last.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = AmberGold,
                            activeTrackColor = AmberGold,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .width(104.dp)
                            .height(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ShutterPulseOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 0.55f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "shutter_pulse"
    )
    if (alpha > 0.01f) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = alpha))
        )
    }
}

@Composable
fun CountdownOverlay(
    secondsRemaining: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = secondsRemaining > 0,
        enter = fadeIn(tween(150)) + scaleIn(spring()),
        exit = fadeOut(tween(150)),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = secondsRemaining.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 96.sp,
                color = OpticalWhite.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
fun StatusToastPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(240)),
        modifier = modifier
    ) {
        if (message != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SmokedGlass)
                    .border(1.dp, LeicaBrass.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(LeicaRed)
                )
                Text(
                    text = message,
                    color = OpticalWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
