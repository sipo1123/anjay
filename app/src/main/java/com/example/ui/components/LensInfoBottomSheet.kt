package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Camera
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.camera.DetectedLensSpec
import com.example.camera.LensRoutingStrategy
import com.example.camera.RearLensConfiguration
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldDim
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.GraphiteSurfaceElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LevelGreen
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OpticalCyanDim
import com.example.ui.theme.OpticalWhite
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LensInfoBottomSheet(
    lensConfig: RearLensConfiguration?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GraphiteSurface,
        contentColor = OpticalWhite
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Camera,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = stringResource(R.string.lens_sheet_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OpticalWhite
                )
            }

            if (lensConfig != null) {
                val (strategyTitle, strategyDesc, strategyColor) = when (lensConfig.strategy) {
                    LensRoutingStrategy.LOGICAL_ZOOM -> Triple(
                        "Logical Multi-Camera (Transisi Kontinu)",
                        "Sistem mengekspos lensa normal 1× dan ultra-wide 0,6× dalam satu kurva zoom optik. Perpindahan berjalan mulus secara real-time.",
                        LevelGreen
                    )

                    LensRoutingStrategy.DISCRETE_DUAL_SENSOR -> Triple(
                        "Dual-Sensor Fisik + Morph Crossfade",
                        "Sensor normal 1× dan ultra-wide 0,6× terdeteksi sebagai ID fisik terpisah (khas firmware Poco/Xiaomi). Sifa Kamera memakai frame-morph crossfade agar perpindahan tetap halus tanpa layar hitam.",
                        OpticalCyan
                    )

                    LensRoutingStrategy.SINGLE_REAR_SENSOR -> Triple(
                        "Sensor Belakang Tunggal",
                        "Perangkat/HAL hanya mengekspos 1 sensor belakang kepada aplikasi pihak ketiga. Zoom 1× ke atas tetap berjalan mulus.",
                        AmberGold
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (lensConfig.ultraWideAvailable) OpticalCyanDim else AmberGoldDim
                        )
                        .border(1.dp, strategyColor.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (lensConfig.ultraWideAvailable) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.Info
                            },
                            contentDescription = null,
                            tint = strategyColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strategyTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = strategyColor
                        )
                    }
                    Text(
                        text = strategyDesc,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = OpticalWhite.copy(alpha = 0.9f)
                    )
                }

                Text(
                    text = "Sensor Terdeteksi (${lensConfig.allDetectedLenses.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MutedSilver
                )

                lensConfig.allDetectedLenses.forEach { spec ->
                    LensSpecRow(spec = spec)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGold,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("close_lens_sheet_button")
            ) {
                Text(
                    text = stringResource(R.string.lens_sheet_close),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LensSpecRow(spec: DetectedLensSpec) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GraphiteSurfaceElevated)
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = spec.label,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = OpticalWhite
            )
            Text(
                text = "ID ${spec.cameraId}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = if (spec.isUltraWide) OpticalCyan else AmberGold
            )
        }

        val apertureText = spec.aperture?.let { String.format(Locale.US, "f/%.1f", it) } ?: "-"
        val videoCapsText = buildList {
            add(if (spec.supports4k) "4K" else "1080p")
            add(if (spec.supports60fps) "60fps" else "30fps")
            if (spec.supportsAnyEis) add("EIS")
            if (spec.supportsHardwareToneCurve) add("ISP ToneCurve")
        }.joinToString(" • ")

        Text(
            text = String.format(
                Locale.US,
                "%.2fmm (%dmm eq) • %s • FOV %d° • Zoom %.2f×–%.1f×\nVideo & Tone: %s",
                spec.focalLengthMm,
                spec.equivalent35mm,
                apertureText,
                spec.horizontalFovDeg.roundToInt(),
                spec.minZoomRatio,
                spec.maxZoomRatio,
                videoCapsText
            ),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = MutedSilver
        )
    }
}
