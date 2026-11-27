package com.example.camera

import android.graphics.Bitmap
import android.util.Range
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.video.Quality

enum class CameraMode {
    PHOTO,
    PRO,
    VIDEO
}

enum class LensPreset(val displayZoom: Float, val shortLabel: String, val equivMm: Int) {
    ULTRA_WIDE_0_6(0.6f, "0.6×", 16),
    NORMAL_1_0(1.0f, "1×", 26),
    ZOOM_2_0(2.0f, "2×", 52)
}

enum class FlashModeOption(val label: String, val cameraXMode: Int) {
    AUTO("Auto", ImageCapture.FLASH_MODE_AUTO),
    ON("On", ImageCapture.FLASH_MODE_ON),
    OFF("Off", ImageCapture.FLASH_MODE_OFF);

    fun next(): FlashModeOption = when (this) {
        AUTO -> ON
        ON -> OFF
        OFF -> AUTO
    }
}

enum class VideoResolutionOption(val label: String, val quality: Quality) {
    FHD_1080P("1080p", Quality.FHD),
    UHD_4K("4K", Quality.UHD)
}

enum class VideoFpsOption(val label: String, val targetFps: Int) {
    FPS_30("30fps", 30),
    FPS_60("60fps", 60)
}

enum class VideoModePreset(
    val label: String,
    val isUltraWide: Boolean,
    val resolution: VideoResolutionOption,
    val fps: VideoFpsOption
) {
    NORMAL_1080_60("1080p 60", false, VideoResolutionOption.FHD_1080P, VideoFpsOption.FPS_60),
    NORMAL_4K_60("4K 60", false, VideoResolutionOption.UHD_4K, VideoFpsOption.FPS_60),
    UW_1080_60("UW 1080p 60", true, VideoResolutionOption.FHD_1080P, VideoFpsOption.FPS_60),
    UW_4K_60("UW 4K 60", true, VideoResolutionOption.UHD_4K, VideoFpsOption.FPS_60)
}

enum class ColorToneProfile(val shortLabel: String, val description: String) {
    IPHONE_NATURAL("iOS Natural", "Tone natural hangat & highlight lembut ala iPhone"),
    IPHONE_WARM("iOS Warm", "Tone rich warm golden-hour ala iPhone"),
    STANDARD("Standar", "Tone warna standar sensor perangkat");

    fun next(): ColorToneProfile = when (this) {
        IPHONE_NATURAL -> IPHONE_WARM
        IPHONE_WARM -> STANDARD
        STANDARD -> IPHONE_NATURAL
    }
}

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE_SEC(3, "3d"),
    TEN_SEC(10, "10d")
}

enum class AspectRatioOption(val label: String, val ratioFloat: Float) {
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    RATIO_1_1("1:1", 1f)
}

enum class GridModeOption(val label: String) {
    OFF("Mati"),
    THIRDS("3×3"),
    GOLDEN("Golden"),
    LEVEL("Level")
}

enum class LensRoutingStrategy {
    LOGICAL_ZOOM,
    DISCRETE_DUAL_SENSOR,
    SINGLE_REAR_SENSOR
}

data class DetectedLensSpec(
    val cameraId: String,
    val label: String,
    val focalLengthMm: Float,
    val equivalent35mm: Int,
    val aperture: Float?,
    val horizontalFovDeg: Float,
    val minZoomRatio: Float,
    val maxZoomRatio: Float,
    val isFront: Boolean,
    val isUltraWide: Boolean,
    val physicalSubIds: List<String>,
    val selector: CameraSelector,
    val supports4k: Boolean = true,
    val supports60fps: Boolean = true,
    val hasVideoEncoderProfiles: Boolean = true,
    val supportsCameraXVideoEis: Boolean = false,
    val supportsCameraXPreviewEis: Boolean = false,
    val supportsHalVideoEis: Boolean = false,
    val supportedFpsRanges: List<Range<Int>> = emptyList(),
    val supportsHardwareToneCurve: Boolean = false,
    val maxToneCurvePoints: Int = 0
) {
    val supportsAnyEis: Boolean
        get() = supportsCameraXVideoEis || supportsCameraXPreviewEis || supportsHalVideoEis
}

data class RearLensConfiguration(
    val strategy: LensRoutingStrategy,
    val primaryLens: DetectedLensSpec?,
    val ultraWideLens: DetectedLensSpec?,
    val frontLens: DetectedLensSpec?,
    val allDetectedLenses: List<DetectedLensSpec>,
    val ultraWideAvailable: Boolean,
    val ultraWideZoomRatio: Float,
    val maxRearZoomRatio: Float
)

data class LensMorphOverlayState(
    val snapshot: Bitmap? = null,
    val isExpandingToUltraWide: Boolean = false,
    val isVisible: Boolean = false
)
