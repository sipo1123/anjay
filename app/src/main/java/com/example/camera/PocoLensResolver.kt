package com.example.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.media.CamcorderProfile
import android.media.MediaRecorder
import android.os.Build
import android.util.SizeF
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.Quality
import androidx.camera.video.Recorder
import kotlin.math.atan
import kotlin.math.hypot
import kotlin.math.roundToInt

object PocoLensResolver {

    @OptIn(ExperimentalCamera2Interop::class)
    fun resolve(context: Context, cameraProvider: ProcessCameraProvider): RearLensConfiguration {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val availableInfos = cameraProvider.availableCameraInfos
        val specs = mutableListOf<DetectedLensSpec>()

        for (info in availableInfos) {
            val cam2 = runCatching { Camera2CameraInfo.from(info) }.getOrNull() ?: continue
            val cameraId = cam2.cameraId
            val facing = cam2.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
            val isFront = facing == CameraCharacteristics.LENS_FACING_FRONT

            val focalLengths = cam2.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
            )
            val focalLengthMm = focalLengths?.firstOrNull() ?: 4.5f

            val sensorSize: SizeF? = cam2.getCameraCharacteristic(
                CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE
            )
            val sensorWidth = sensorSize?.width?.takeIf { it > 0f } ?: 5.6f
            val sensorHeight = sensorSize?.height?.takeIf { it > 0f } ?: 4.2f
            val sensorDiag = hypot(sensorWidth.toDouble(), sensorHeight.toDouble()).toFloat()

            val equivalent35mm = if (sensorDiag > 0f) {
                (focalLengthMm * (43.27f / sensorDiag)).roundToInt().coerceIn(10, 200)
            } else {
                26
            }

            val fovDeg = (2.0 * Math.toDegrees(
                atan((sensorWidth / (2.0 * focalLengthMm)).coerceAtLeast(0.05))
            )).toFloat()

            val aperture = cam2.getCameraCharacteristic(
                CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES
            )?.firstOrNull()

            val zoomState = info.zoomState.value
            val minZoom = zoomState?.minZoomRatio ?: 1.0f
            val maxZoom = zoomState?.maxZoomRatio ?: 1.0f

            val hasEncoderProfiles = hasSupportedEncoderProfiles(cameraId)
            val videoCaps = if (hasEncoderProfiles) {
                runCatching { Recorder.getVideoCapabilities(info) }.getOrNull()
            } else {
                null
            }
            val supports4k = if (videoCaps != null) {
                videoCaps.getSupportedQualities(DynamicRange.SDR).contains(Quality.UHD)
            } else {
                supports4kFromStreamMap(cam2)
            }

            val stabModes = cam2.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
            )?.toList().orEmpty()
            val halVideoEis = stabModes.contains(CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    stabModes.contains(CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION))
            val cxPreviewEis = runCatching {
                Preview.getPreviewCapabilities(info).isStabilizationSupported
            }.getOrDefault(false)
            val cxVideoEis = videoCaps?.isStabilizationSupported == true

            val supportedFpsRanges = runCatching { info.supportedFrameRateRanges.toList() }
                .getOrDefault(emptyList())
            val supports60fps = supportedFpsRanges.any { it.upper >= 60 }

            val tonemapModes = cam2.getCameraCharacteristic(
                CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES
            )
            val supportsHardwareToneCurve = tonemapModes?.contains(
                CameraMetadata.TONEMAP_MODE_CONTRAST_CURVE
            ) == true
            val maxToneCurvePoints = cam2.getCameraCharacteristic(
                CameraCharacteristics.TONEMAP_MAX_CURVE_POINTS
            ) ?: 0

            val physicalSubIds = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching {
                    cameraManager?.getCameraCharacteristics(cameraId)?.physicalCameraIds?.toList()
                        ?: emptyList()
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            val selector = CameraSelector.Builder()
                .addCameraFilter { cameraInfos ->
                    cameraInfos.filter { candidate ->
                        runCatching { Camera2CameraInfo.from(candidate).cameraId == cameraId }
                            .getOrDefault(false)
                    }
                }
                .build()

            val label = when {
                isFront -> "Kamera Depan"
                minZoom <= 0.72f -> "Summilux Multi-Cam (0.6×–1×)"
                fovDeg >= 92f -> "Elmarit Ultra-Wide (0.6×)"
                else -> "Summilux Normal (1×)"
            }

            specs += DetectedLensSpec(
                cameraId = cameraId,
                label = label,
                focalLengthMm = focalLengthMm,
                equivalent35mm = equivalent35mm,
                aperture = aperture,
                horizontalFovDeg = fovDeg,
                minZoomRatio = minZoom,
                maxZoomRatio = maxZoom,
                isFront = isFront,
                isUltraWide = !isFront && (fovDeg >= 92f || minZoom <= 0.72f),
                physicalSubIds = physicalSubIds,
                selector = selector,
                supports4k = supports4k,
                supports60fps = supports60fps,
                hasVideoEncoderProfiles = hasEncoderProfiles,
                supportsCameraXVideoEis = cxVideoEis,
                supportsCameraXPreviewEis = cxPreviewEis,
                supportsHalVideoEis = halVideoEis,
                supportedFpsRanges = supportedFpsRanges,
                supportsHardwareToneCurve = supportsHardwareToneCurve,
                maxToneCurvePoints = maxToneCurvePoints
            )
        }

        val rearSpecs = specs.filter { !it.isFront }
        val frontLens = specs.firstOrNull { it.isFront }
            ?: DetectedLensSpec(
                cameraId = "front_default",
                label = "Kamera Depan",
                focalLengthMm = 3.5f,
                equivalent35mm = 26,
                aperture = null,
                horizontalFovDeg = 76f,
                minZoomRatio = 1f,
                maxZoomRatio = 4f,
                isFront = true,
                isUltraWide = false,
                physicalSubIds = emptyList(),
                selector = CameraSelector.DEFAULT_FRONT_CAMERA
            )

        val primaryLens = rearSpecs.firstOrNull { it.cameraId == "0" }
            ?: rearSpecs.maxByOrNull { it.maxZoomRatio }
            ?: rearSpecs.firstOrNull()

        if (primaryLens == null) {
            return RearLensConfiguration(
                strategy = LensRoutingStrategy.SINGLE_REAR_SENSOR,
                primaryLens = null,
                ultraWideLens = null,
                frontLens = frontLens,
                allDetectedLenses = specs,
                ultraWideAvailable = false,
                ultraWideZoomRatio = 1.0f,
                maxRearZoomRatio = 4.0f
            )
        }

        if (primaryLens.minZoomRatio <= 0.72f) {
            val uwRatio = primaryLens.minZoomRatio.coerceIn(0.5f, 0.65f)
            return RearLensConfiguration(
                strategy = LensRoutingStrategy.LOGICAL_ZOOM,
                primaryLens = primaryLens,
                ultraWideLens = primaryLens,
                frontLens = frontLens,
                allDetectedLenses = specs,
                ultraWideAvailable = true,
                ultraWideZoomRatio = uwRatio,
                maxRearZoomRatio = primaryLens.maxZoomRatio.coerceAtLeast(2.0f)
            )
        }

        val discreteUltraWide = rearSpecs
            .filter { it.cameraId != primaryLens.cameraId }
            .filter { candidate ->
                candidate.horizontalFovDeg > primaryLens.horizontalFovDeg + 10f ||
                    candidate.focalLengthMm < primaryLens.focalLengthMm * 0.75f
            }
            .maxByOrNull { it.horizontalFovDeg }

        if (discreteUltraWide != null) {
            return RearLensConfiguration(
                strategy = LensRoutingStrategy.DISCRETE_DUAL_SENSOR,
                primaryLens = primaryLens,
                ultraWideLens = discreteUltraWide.copy(isUltraWide = true),
                frontLens = frontLens,
                allDetectedLenses = specs,
                ultraWideAvailable = true,
                ultraWideZoomRatio = 0.6f,
                maxRearZoomRatio = primaryLens.maxZoomRatio.coerceAtLeast(2.0f)
            )
        }

        return RearLensConfiguration(
            strategy = LensRoutingStrategy.SINGLE_REAR_SENSOR,
            primaryLens = primaryLens,
            ultraWideLens = null,
            frontLens = frontLens,
            allDetectedLenses = specs,
            ultraWideAvailable = false,
            ultraWideZoomRatio = 1.0f,
            maxRearZoomRatio = primaryLens.maxZoomRatio.coerceAtLeast(2.0f)
        )
    }

    fun hasSupportedEncoderProfiles(cameraId: String): Boolean {
        val intId = cameraId.toIntOrNull() ?: return false
        val videoQualities = intArrayOf(
            CamcorderProfile.QUALITY_2160P,
            CamcorderProfile.QUALITY_1080P,
            CamcorderProfile.QUALITY_720P,
            CamcorderProfile.QUALITY_480P
        )
        return videoQualities.any { quality ->
            runCatching {
                @Suppress("DEPRECATION")
                if (!CamcorderProfile.hasProfile(intId, quality)) return@runCatching false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    CamcorderProfile.getAll(cameraId, quality)?.videoProfiles?.isNotEmpty() == true
                } else {
                    true
                }
            }.getOrDefault(false)
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun supports4kFromStreamMap(cam2: Camera2CameraInfo?): Boolean {
        val streamMap = cam2?.getCameraCharacteristic(
            CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP
        ) ?: return false
        val sizes = runCatching {
            streamMap.getOutputSizes(MediaRecorder::class.java)?.toList().orEmpty()
        }.getOrDefault(emptyList())
        return sizes.any { it.width >= 3840 && it.height >= 2160 }
    }
}
