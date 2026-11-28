package com.example.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.media.CamcorderProfile
import android.media.MediaCodecList
import android.media.MediaRecorder
import android.os.Build
import android.util.SizeF
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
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

            val hasEncoderProfiles = hasSupportedEncoderProfiles(cameraId, cam2)
            val supports4k = supports4kFromStreamMap(cam2) ||
                (hasEncoderProfiles && (cameraId.toIntOrNull()?.let { id ->
                    @Suppress("DEPRECATION")
                    CamcorderProfile.hasProfile(id, CamcorderProfile.QUALITY_2160P)
                } == true))

            val stabModes = cam2.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
            )?.toList().orEmpty()
            val halVideoEis = stabModes.contains(CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    stabModes.contains(CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION))
            val cxPreviewEis = runCatching {
                Preview.getPreviewCapabilities(info).isStabilizationSupported
            }.getOrDefault(false)
            val cxVideoEis = false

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

    @OptIn(ExperimentalCamera2Interop::class)
    fun hasSupportedEncoderProfiles(
        cameraId: String,
        cam2: Camera2CameraInfo? = null
    ): Boolean {
        val intId = cameraId.toIntOrNull() ?: return false
        val supportedSizes = cam2?.getCameraCharacteristic(
            CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP
        )?.let { map ->
            runCatching { map.getOutputSizes(MediaRecorder::class.java)?.toList().orEmpty() }
                .getOrDefault(emptyList())
        }.orEmpty()
        val codecInfos = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { it.isEncoder }
        }.getOrDefault(emptyList())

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
                    val profiles = CamcorderProfile.getAll(cameraId, quality)?.videoProfiles
                        .orEmpty()
                    profiles.any { vp ->
                        val sizeOk = supportedSizes.isEmpty() ||
                            supportedSizes.any { it.width == vp.width && it.height == vp.height }
                        val encoderOk = isEncoderSupported(codecInfos, vp.mediaType, vp.width, vp.height)
                        sizeOk && encoderOk
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val legacy = CamcorderProfile.get(intId, quality) ?: return@runCatching false
                    val mime = videoCodecToMime(legacy.videoCodec)
                    val sizeOk = supportedSizes.isEmpty() ||
                        supportedSizes.any {
                            it.width == legacy.videoFrameWidth && it.height == legacy.videoFrameHeight
                        }
                    val encoderOk = isEncoderSupported(
                        codecInfos,
                        mime,
                        legacy.videoFrameWidth,
                        legacy.videoFrameHeight
                    )
                    sizeOk && encoderOk
                }
            }.getOrDefault(false)
        }
    }

    private fun isEncoderSupported(
        encoders: List<android.media.MediaCodecInfo>,
        mimeType: String,
        width: Int,
        height: Int
    ): Boolean {
        if (width <= 0 || height <= 0) return false
        return encoders.any { info ->
            if (!info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }) {
                return@any false
            }
            val videoCaps = runCatching {
                info.getCapabilitiesForType(mimeType).videoCapabilities
            }.getOrNull() ?: return@any false
            runCatching { videoCaps.isSizeSupported(width, height) }.getOrDefault(false)
        }
    }

    private fun videoCodecToMime(codec: Int): String = when (codec) {
        MediaRecorder.VideoEncoder.H263 -> "video/3gpp"
        MediaRecorder.VideoEncoder.MPEG_4_SP -> "video/mp4v-es"
        MediaRecorder.VideoEncoder.VP8 -> "video/x-vnd.on2.vp8"
        MediaRecorder.VideoEncoder.HEVC -> "video/hevc"
        else -> "video/avc"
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
