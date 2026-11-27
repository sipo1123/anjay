package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Range
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.camera.AspectRatioOption
import com.example.camera.CameraMode
import com.example.camera.ColorToneEngine
import com.example.camera.ColorToneProfile
import com.example.camera.FlashModeOption
import com.example.camera.GridModeOption
import com.example.camera.HorizonSensorTracker
import com.example.camera.LensMorphOverlayState
import com.example.camera.LensPreset
import com.example.camera.LensRoutingStrategy
import com.example.camera.ManualControlSettings
import com.example.camera.ManualHardwareCapabilities
import com.example.camera.ManualParameterTab
import com.example.camera.PocoLensResolver
import com.example.camera.RearLensConfiguration
import com.example.camera.TimerOption
import com.example.camera.VideoFpsOption
import com.example.camera.VideoModePreset
import com.example.camera.VideoResolutionOption
import com.example.media.CapturedMediaItem
import com.example.media.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class CameraUiState(
    val mode: CameraMode = CameraMode.PHOTO,
    val isFrontCamera: Boolean = false,
    val lensConfig: RearLensConfiguration? = null,
    val activePreset: LensPreset = LensPreset.NORMAL_1_0,
    val currentDisplayZoom: Float = 1.0f,
    val isUltraWideActive: Boolean = false,
    val morphOverlay: LensMorphOverlayState = LensMorphOverlayState(),
    val isRebindingCamera: Boolean = false,
    val flashMode: FlashModeOption = FlashModeOption.AUTO,
    val hasFlashUnit: Boolean = true,
    val isTorchEnabled: Boolean = false,
    val timerOption: TimerOption = TimerOption.OFF,
    val countdownSecondsRemaining: Int = 0,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val gridMode: GridModeOption = GridModeOption.THIRDS,
    val isMicEnabled: Boolean = true,
    val isEisEnabled: Boolean = true,
    val videoResolution: VideoResolutionOption = VideoResolutionOption.FHD_1080P,
    val videoFps: VideoFpsOption = VideoFpsOption.FPS_60,
    val colorTone: ColorToneProfile = ColorToneProfile.IPHONE_NATURAL,
    val activeLensSupports4k: Boolean = true,
    val activeLensSupports60fps: Boolean = true,
    val activeLensHasVideoProfiles: Boolean = true,
    val activeLensSupportsEis: Boolean = false,
    val activeLensSupportsHardwareTone: Boolean = false,
    val activeMaxToneCurvePoints: Int = 0,
    val activeSupportedFpsRanges: List<Range<Int>> = emptyList(),
    val isRecording: Boolean = false,
    val recordingDurationSec: Long = 0L,
    val shutterFlashPulse: Boolean = false,
    val focusPointNormalized: Pair<Float, Float>? = null,
    val evIndex: Int = 0,
    val evRange: IntRange = 0..0,
    val evStep: Float = 0.25f,
    val showEvSlider: Boolean = false,
    val manualCapabilities: ManualHardwareCapabilities = ManualHardwareCapabilities(),
    val manualSettings: ManualControlSettings = ManualControlSettings(),
    val isZoomDialExpanded: Boolean = false,
    val showLensInfoSheet: Boolean = false,
    val statusMessage: String? = null,
    val rollDegrees: Float = 0f,
    val mediaItems: List<CapturedMediaItem> = emptyList(),
    val latestThumbUri: Uri? = null
) {
    val activeVideoPreset: VideoModePreset
        get() = when {
            isUltraWideActive && videoResolution == VideoResolutionOption.UHD_4K ->
                VideoModePreset.UW_4K_60

            isUltraWideActive ->
                VideoModePreset.UW_1080_60

            videoResolution == VideoResolutionOption.UHD_4K ->
                VideoModePreset.NORMAL_4K_60

            else ->
                VideoModePreset.NORMAL_1080_60
        }
}

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var boundCamera: Camera? = null
    private var boundImageCapture: ImageCapture? = null
    private var zoomAnimationJob: Job? = null
    private var focusHideJob: Job? = null
    private var statusClearJob: Job? = null
    private var timerJob: Job? = null
    private var recordingTimerJob: Job? = null
    private var morphSafetyJob: Job? = null
    private var activeRecording: Recording? = null
    private var pendingZoomAfterRebind: Float? = null

    init {
        refreshGallery()
        viewModelScope.launch {
            HorizonSensorTracker.observeRollDegrees(getApplication()).collect { roll ->
                _uiState.update { it.copy(rollDegrees = roll) }
            }
        }
    }

    fun onCameraProviderReady(provider: ProcessCameraProvider) {
        if (_uiState.value.lensConfig != null) return
        val resolved = PocoLensResolver.resolve(getApplication(), provider)
        val primary = resolved.primaryLens
        _uiState.update {
            it.copy(
                lensConfig = resolved,
                currentDisplayZoom = 1.0f,
                activePreset = LensPreset.NORMAL_1_0,
                activeLensSupports4k = primary?.supports4k ?: true,
                activeLensSupports60fps = primary?.supports60fps ?: true,
                activeLensHasVideoProfiles = primary?.hasVideoEncoderProfiles ?: false,
                activeLensSupportsEis = primary?.supportsAnyEis ?: false,
                activeLensSupportsHardwareTone = primary?.supportsHardwareToneCurve ?: false,
                activeMaxToneCurvePoints = primary?.maxToneCurvePoints ?: 0,
                activeSupportedFpsRanges = primary?.supportedFpsRanges ?: emptyList()
            )
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun onCameraBound(camera: Camera, imageCapture: ImageCapture? = null) {
        boundCamera = camera
        boundImageCapture = imageCapture
        val hasFlash = camera.cameraInfo.hasFlashUnit()
        val exposureState = camera.cameraInfo.exposureState
        val range = if (exposureState.isExposureCompensationSupported) {
            exposureState.exposureCompensationRange.lower..exposureState.exposureCompensationRange.upper
        } else {
            0..0
        }
        val step = exposureState.exposureCompensationStep.toFloat().takeIf { it > 0f } ?: 0.25f

        val cam2 = runCatching { Camera2CameraInfo.from(camera.cameraInfo) }.getOrNull()
        val hasEncoderProfiles = cam2?.cameraId
            ?.let { PocoLensResolver.hasSupportedEncoderProfiles(it) }
            ?: false
        val videoCaps = if (hasEncoderProfiles) {
            runCatching { Recorder.getVideoCapabilities(camera.cameraInfo) }.getOrNull()
        } else {
            null
        }
        val supports4k = if (videoCaps != null) {
            videoCaps.getSupportedQualities(DynamicRange.SDR).contains(Quality.UHD)
        } else {
            PocoLensResolver.supports4kFromStreamMap(cam2)
        }
        val stabModes = cam2?.getCameraCharacteristic(
            CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
        )?.toList().orEmpty()
        val halEis = stabModes.contains(CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                stabModes.contains(CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_PREVIEW_STABILIZATION))
        val cxPreviewEis = runCatching {
            Preview.getPreviewCapabilities(camera.cameraInfo).isStabilizationSupported
        }.getOrDefault(false)
        val cxVideoEis = videoCaps?.isStabilizationSupported == true
        val supportsEis = halEis || cxPreviewEis || cxVideoEis

        val fpsRanges = runCatching { camera.cameraInfo.supportedFrameRateRanges.toList() }
            .getOrDefault(emptyList())
        val supports60fps = fpsRanges.any { it.upper >= 60 }

        val tonemapModes = cam2?.getCameraCharacteristic(
            CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES
        )
        val supportsTone = tonemapModes?.contains(
            CameraMetadata.TONEMAP_MODE_CONTRAST_CURVE
        ) == true
        val maxCurvePts = cam2?.getCameraCharacteristic(
            CameraCharacteristics.TONEMAP_MAX_CURVE_POINTS
        ) ?: 0

        val isoRange = cam2?.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
        )
        val expRangeNs = cam2?.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE
        )
        val minFocusDist = cam2?.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
        ) ?: 0f

        val manualCaps = ManualHardwareCapabilities(
            isoRange = isoRange ?: Range(100, 3200),
            supportsManualIso = isoRange != null && isoRange.upper > isoRange.lower,
            exposureTimeRangeNs = expRangeNs ?: Range(1_000_000L, 1_000_000_000L),
            supportsManualShutter = expRangeNs != null && expRangeNs.upper > expRangeNs.lower,
            minFocusDistanceDiopters = minFocusDist,
            supportsManualFocus = minFocusDist > 0.05f
        )

        _uiState.update {
            it.copy(
                hasFlashUnit = hasFlash,
                activeLensSupports4k = supports4k,
                activeLensSupports60fps = supports60fps,
                activeLensHasVideoProfiles = hasEncoderProfiles,
                activeLensSupportsEis = supportsEis,
                activeSupportedFpsRanges = fpsRanges,
                activeLensSupportsHardwareTone = supportsTone,
                activeMaxToneCurvePoints = maxCurvePts,
                manualCapabilities = manualCaps,
                manualSettings = it.manualSettings.copy(
                    isoValue = it.manualSettings.isoValue.coerceIn(
                        manualCaps.isoRange.lower,
                        manualCaps.isoRange.upper
                    ),
                    shutterSpeedNs = it.manualSettings.shutterSpeedNs.coerceIn(
                        manualCaps.exposureTimeRangeNs.lower,
                        manualCaps.exposureTimeRangeNs.upper
                    ),
                    focusAuto = if (!manualCaps.supportsManualFocus) true else it.manualSettings.focusAuto,
                    focusDistanceDiopters = it.manualSettings.focusDistanceDiopters.coerceIn(
                        0f,
                        manualCaps.minFocusDistanceDiopters.coerceAtLeast(0f)
                    )
                ),
                evRange = range,
                evStep = step,
                evIndex = 0,
                isRebindingCamera = false
            )
        }

        val state = _uiState.value
        val targetZoom = pendingZoomAfterRebind
        pendingZoomAfterRebind = null

        if (targetZoom != null) {
            applyRawCameraZoom(targetZoom)
        } else if (!state.isFrontCamera && state.lensConfig?.strategy == LensRoutingStrategy.LOGICAL_ZOOM) {
            applyRawCameraZoom(state.currentDisplayZoom)
        }

        imageCapture?.flashMode = if (hasFlash) {
            state.flashMode.cameraXMode
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
        if (state.mode == CameraMode.VIDEO && state.isTorchEnabled && hasFlash) {
            camera.cameraControl.enableTorch(true)
        }
        if (state.mode == CameraMode.PRO) {
            applyManualCamera2Options()
        }
    }

    fun onPreviewStreamStateChanged(streamState: PreviewView.StreamState) {
        if (streamState == PreviewView.StreamState.STREAMING && _uiState.value.morphOverlay.isVisible) {
            morphSafetyJob?.cancel()
            viewModelScope.launch {
                delay(55)
                _uiState.update {
                    it.copy(morphOverlay = it.morphOverlay.copy(isVisible = false))
                }
                delay(280)
                _uiState.update {
                    it.copy(morphOverlay = LensMorphOverlayState())
                }
            }
        }
    }

    fun selectVideoPreset(preset: VideoModePreset, previewView: PreviewView?) {
        val state = _uiState.value
        if (state.isRecording) return
        val config = state.lensConfig

        if (preset.isUltraWide && config?.ultraWideAvailable == false) {
            showStatus(getApplication<Application>().getString(R.string.ultrawide_unavailable_msg))
            return
        }

        _uiState.update {
            it.copy(
                isFrontCamera = false,
                videoResolution = preset.resolution,
                videoFps = preset.fps
            )
        }

        val targetLensPreset = if (preset.isUltraWide) {
            LensPreset.ULTRA_WIDE_0_6
        } else {
            LensPreset.NORMAL_1_0
        }
        selectLensPreset(targetLensPreset, previewView)

        val targetLensSpec = if (preset.isUltraWide) config?.ultraWideLens else config?.primaryLens
        if (targetLensSpec != null) {
            val resNote = if (preset.resolution == VideoResolutionOption.UHD_4K && !targetLensSpec.supports4k) {
                "4K tidak didukung sensor ini, memakai resolusi tertinggi"
            } else if (!targetLensSpec.supports60fps) {
                "60fps tidak diekspos sensor ini, memakai FPS tertinggi"
            } else {
                "Video: ${preset.label}fps • ${state.colorTone.shortLabel}"
            }
            showStatus(resNote)
        }
    }

    fun cycleColorTone() {
        val next = _uiState.value.colorTone.next()
        _uiState.update { it.copy(colorTone = next) }
        showStatus("Tone: ${next.shortLabel}")
    }

    fun selectLensPreset(preset: LensPreset, previewView: PreviewView?) {
        val state = _uiState.value
        if (state.isFrontCamera) return
        val config = state.lensConfig ?: return

        if (state.isRecording && config.strategy == LensRoutingStrategy.DISCRETE_DUAL_SENSOR &&
            (preset == LensPreset.ULTRA_WIDE_0_6) != state.isUltraWideActive
        ) {
            showStatus("Tidak dapat ganti sensor fisik saat merekam")
            return
        }

        if (preset == LensPreset.ULTRA_WIDE_0_6 && !config.ultraWideAvailable) {
            showStatus(getApplication<Application>().getString(R.string.ultrawide_unavailable_msg))
            return
        }

        when (config.strategy) {
            LensRoutingStrategy.LOGICAL_ZOOM -> {
                val targetRatio = when (preset) {
                    LensPreset.ULTRA_WIDE_0_6 -> config.ultraWideZoomRatio
                    LensPreset.NORMAL_1_0 -> 1.0f
                    LensPreset.ZOOM_2_0 -> 2.0f.coerceAtMost(config.maxRearZoomRatio)
                }
                animateZoomSmoothly(targetRatio, preset)
            }

            LensRoutingStrategy.DISCRETE_DUAL_SENSOR -> {
                val wantsUltraWide = preset == LensPreset.ULTRA_WIDE_0_6
                if (wantsUltraWide != state.isUltraWideActive) {
                    performSmoothDiscreteLensSwitch(
                        toUltraWide = wantsUltraWide,
                        targetPreset = preset,
                        targetDisplayZoom = if (wantsUltraWide) 0.6f else preset.displayZoom,
                        previewView = previewView
                    )
                } else if (!wantsUltraWide) {
                    animateZoomSmoothly(preset.displayZoom.coerceAtMost(config.maxRearZoomRatio), preset)
                } else {
                    animateDiscreteUltraWideZoom(0.6f)
                }
            }

            LensRoutingStrategy.SINGLE_REAR_SENSOR -> {
                if (preset != LensPreset.ULTRA_WIDE_0_6) {
                    animateZoomSmoothly(preset.displayZoom.coerceAtMost(config.maxRearZoomRatio), preset)
                }
            }
        }
    }

    fun onZoomSliderChanged(displayZoom: Float, previewView: PreviewView?) {
        val state = _uiState.value
        val config = state.lensConfig ?: return
        if (state.isFrontCamera) {
            val frontMax = config.frontLens?.maxZoomRatio ?: 4f
            val clamped = displayZoom.coerceIn(1f, frontMax)
            applyRawCameraZoom(clamped)
            _uiState.update { it.copy(currentDisplayZoom = clamped) }
            return
        }

        zoomAnimationJob?.cancel()

        when (config.strategy) {
            LensRoutingStrategy.LOGICAL_ZOOM -> {
                val clamped = displayZoom.coerceIn(config.ultraWideZoomRatio, config.maxRearZoomRatio)
                applyRawCameraZoom(clamped)
                _uiState.update {
                    it.copy(
                        currentDisplayZoom = clamped,
                        isUltraWideActive = clamped < 0.85f,
                        activePreset = closestPreset(clamped)
                    )
                }
            }

            LensRoutingStrategy.DISCRETE_DUAL_SENSOR -> {
                val clamped = displayZoom.coerceIn(0.6f, config.maxRearZoomRatio)
                if (clamped < 0.82f && !state.isUltraWideActive && !state.isRecording) {
                    performSmoothDiscreteLensSwitch(
                        toUltraWide = true,
                        targetPreset = LensPreset.ULTRA_WIDE_0_6,
                        targetDisplayZoom = clamped,
                        previewView = previewView
                    )
                } else if (clamped >= 0.85f && state.isUltraWideActive && !state.isRecording) {
                    performSmoothDiscreteLensSwitch(
                        toUltraWide = false,
                        targetPreset = closestPreset(clamped),
                        targetDisplayZoom = clamped,
                        previewView = previewView
                    )
                } else if (state.isUltraWideActive) {
                    val uwSensorZoom = (clamped / 0.6f).coerceIn(1.0f, config.ultraWideLens?.maxZoomRatio ?: 2f)
                    applyRawCameraZoom(uwSensorZoom)
                    _uiState.update {
                        it.copy(
                            currentDisplayZoom = clamped,
                            activePreset = LensPreset.ULTRA_WIDE_0_6
                        )
                    }
                } else {
                    val mainSensorZoom = clamped.coerceAtLeast(1.0f)
                    applyRawCameraZoom(mainSensorZoom)
                    _uiState.update {
                        it.copy(
                            currentDisplayZoom = mainSensorZoom,
                            activePreset = closestPreset(mainSensorZoom)
                        )
                    }
                }
            }

            LensRoutingStrategy.SINGLE_REAR_SENSOR -> {
                val clamped = displayZoom.coerceIn(1.0f, config.maxRearZoomRatio)
                applyRawCameraZoom(clamped)
                _uiState.update {
                    it.copy(
                        currentDisplayZoom = clamped,
                        activePreset = closestPreset(clamped)
                    )
                }
            }
        }
    }

    fun onPinchZoom(scaleFactor: Float, previewView: PreviewView?) {
        val state = _uiState.value
        val nextZoom = state.currentDisplayZoom * scaleFactor
        onZoomSliderChanged(nextZoom, previewView)
    }

    private fun performSmoothDiscreteLensSwitch(
        toUltraWide: Boolean,
        targetPreset: LensPreset,
        targetDisplayZoom: Float,
        previewView: PreviewView?
    ) {
        if (_uiState.value.isRebindingCamera) return
        zoomAnimationJob?.cancel()

        capturePreviewSnapshot(previewView) { snapshot ->
            pendingZoomAfterRebind = if (toUltraWide) {
                (targetDisplayZoom / 0.6f).coerceAtLeast(1.0f)
            } else {
                targetDisplayZoom.coerceAtLeast(1.0f)
            }

            _uiState.update {
                it.copy(
                    isRebindingCamera = true,
                    isUltraWideActive = toUltraWide,
                    activePreset = targetPreset,
                    currentDisplayZoom = targetDisplayZoom,
                    morphOverlay = LensMorphOverlayState(
                        snapshot = snapshot,
                        isExpandingToUltraWide = toUltraWide,
                        isVisible = snapshot != null
                    )
                )
            }

            morphSafetyJob?.cancel()
            morphSafetyJob = viewModelScope.launch {
                delay(950)
                if (_uiState.value.morphOverlay.isVisible) {
                    _uiState.update {
                        it.copy(morphOverlay = LensMorphOverlayState(), isRebindingCamera = false)
                    }
                }
            }
        }
    }

    private fun animateZoomSmoothly(targetZoom: Float, targetPreset: LensPreset) {
        zoomAnimationJob?.cancel()
        val startZoom = _uiState.value.currentDisplayZoom
        if (abs(startZoom - targetZoom) < 0.01f) {
            applyRawCameraZoom(targetZoom)
            _uiState.update {
                it.copy(
                    currentDisplayZoom = targetZoom,
                    activePreset = targetPreset,
                    isUltraWideActive = targetZoom < 0.85f
                )
            }
            return
        }

        zoomAnimationJob = viewModelScope.launch {
            val steps = 20
            val stepDelayMs = 15L
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val eased = if (t < 0.5f) {
                    4f * t * t * t
                } else {
                    1f - (-2f * t + 2f).let { it * it * it } / 2f
                }
                val z = startZoom + (targetZoom - startZoom) * eased
                applyRawCameraZoom(z)
                _uiState.update {
                    it.copy(
                        currentDisplayZoom = z,
                        isUltraWideActive = z < 0.85f,
                        activePreset = if (i == steps) targetPreset else closestPreset(z)
                    )
                }
                delay(stepDelayMs)
            }
        }
    }

    private fun animateDiscreteUltraWideZoom(targetDisplayZoom: Float) {
        zoomAnimationJob?.cancel()
        val startDisplay = _uiState.value.currentDisplayZoom
        zoomAnimationJob = viewModelScope.launch {
            val steps = 14
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val z = startDisplay + (targetDisplayZoom - startDisplay) * t
                applyRawCameraZoom((z / 0.6f).coerceAtLeast(1.0f))
                _uiState.update { it.copy(currentDisplayZoom = z) }
                delay(15L)
            }
        }
    }

    private fun applyRawCameraZoom(zoomRatio: Float) {
        val cam = boundCamera ?: return
        val state = cam.cameraInfo.zoomState.value ?: return
        val clamped = zoomRatio.coerceIn(state.minZoomRatio, state.maxZoomRatio)
        cam.cameraControl.setZoomRatio(clamped)
    }

    private fun closestPreset(zoom: Float): LensPreset = when {
        zoom < 0.85f -> LensPreset.ULTRA_WIDE_0_6
        zoom < 1.55f -> LensPreset.NORMAL_1_0
        else -> LensPreset.ZOOM_2_0
    }

    private fun capturePreviewSnapshot(
        previewView: PreviewView?,
        onReady: (Bitmap?) -> Unit
    ) {
        if (previewView == null || previewView.width <= 0 || previewView.height <= 0) {
            onReady(null)
            return
        }
        val directBitmap = runCatching { previewView.bitmap }.getOrNull()
        if (directBitmap != null) {
            onReady(directBitmap)
            return
        }
        val surfaceView = (0 until previewView.childCount)
            .map { previewView.getChildAt(it) }
            .filterIsInstance<SurfaceView>()
            .firstOrNull()
        if (surfaceView != null && surfaceView.holder.surface.isValid) {
            val bmp = Bitmap.createBitmap(
                previewView.width,
                previewView.height,
                Bitmap.Config.ARGB_8888
            )
            runCatching {
                PixelCopy.request(
                    surfaceView,
                    bmp,
                    { result ->
                        if (result == PixelCopy.SUCCESS) onReady(bmp) else onReady(null)
                    },
                    Handler(Looper.getMainLooper())
                )
            }.onFailure {
                onReady(null)
            }
        } else {
            onReady(null)
        }
    }

    fun toggleZoomDial() {
        _uiState.update { it.copy(isZoomDialExpanded = !it.isZoomDialExpanded) }
    }

    fun toggleFrontBackCamera(previewView: PreviewView?) {
        if (_uiState.value.isRecording) return
        val nextFront = !_uiState.value.isFrontCamera
        capturePreviewSnapshot(previewView) { snapshot ->
            pendingZoomAfterRebind = 1.0f
            _uiState.update {
                it.copy(
                    isFrontCamera = nextFront,
                    isUltraWideActive = false,
                    activePreset = LensPreset.NORMAL_1_0,
                    currentDisplayZoom = 1.0f,
                    isTorchEnabled = false,
                    isZoomDialExpanded = false,
                    morphOverlay = LensMorphOverlayState(
                        snapshot = snapshot,
                        isExpandingToUltraWide = false,
                        isVisible = snapshot != null
                    )
                )
            }
            morphSafetyJob?.cancel()
            morphSafetyJob = viewModelScope.launch {
                delay(900)
                if (_uiState.value.morphOverlay.isVisible) {
                    _uiState.update { it.copy(morphOverlay = LensMorphOverlayState()) }
                }
            }
        }
    }

    fun setMode(mode: CameraMode) {
        if (_uiState.value.isRecording || _uiState.value.mode == mode) return
        if (mode != CameraMode.VIDEO && _uiState.value.isTorchEnabled) {
            boundCamera?.cameraControl?.enableTorch(false)
        }
        _uiState.update {
            it.copy(
                mode = mode,
                isTorchEnabled = false,
                countdownSecondsRemaining = 0
            )
        }
        timerJob?.cancel()
        if (mode == CameraMode.PRO) {
            applyManualCamera2Options()
        } else {
            clearManualCamera2Options()
        }
    }

    fun selectManualTab(tab: ManualParameterTab) {
        _uiState.update { state ->
            val current = state.manualSettings
            val nextOpen = if (current.selectedTab == tab) !current.isDialOpen else true
            state.copy(
                manualSettings = current.copy(
                    selectedTab = tab,
                    isDialOpen = nextOpen
                )
            )
        }
    }

    fun setManualIsoAuto() {
        _uiState.update {
            it.copy(manualSettings = it.manualSettings.copy(isoAuto = true))
        }
        applyManualCamera2Options()
    }

    fun setManualIsoValue(iso: Int) {
        val caps = _uiState.value.manualCapabilities
        val clamped = iso.coerceIn(caps.isoRange.lower, caps.isoRange.upper)
        _uiState.update {
            it.copy(manualSettings = it.manualSettings.copy(isoAuto = false, isoValue = clamped))
        }
        applyManualCamera2Options()
    }

    fun setManualShutterAuto() {
        _uiState.update {
            it.copy(manualSettings = it.manualSettings.copy(shutterAuto = true))
        }
        applyManualCamera2Options()
    }

    fun setManualShutterValue(ns: Long) {
        val caps = _uiState.value.manualCapabilities
        val clamped = ns.coerceIn(caps.exposureTimeRangeNs.lower, caps.exposureTimeRangeNs.upper)
        _uiState.update {
            it.copy(
                manualSettings = it.manualSettings.copy(
                    shutterAuto = false,
                    shutterSpeedNs = clamped
                )
            )
        }
        applyManualCamera2Options()
    }

    fun setManualFocusAuto() {
        _uiState.update {
            it.copy(manualSettings = it.manualSettings.copy(focusAuto = true))
        }
        applyManualCamera2Options()
    }

    fun setManualFocusDistance(diopters: Float) {
        val maxD = _uiState.value.manualCapabilities.minFocusDistanceDiopters.coerceAtLeast(0f)
        val clamped = diopters.coerceIn(0f, maxD)
        _uiState.update {
            it.copy(
                manualSettings = it.manualSettings.copy(
                    focusAuto = false,
                    focusDistanceDiopters = clamped
                )
            )
        }
        applyManualCamera2Options()
    }

    fun setManualEvIndex(newIndex: Int) {
        val state = _uiState.value
        if (!state.manualSettings.isoAuto || !state.manualSettings.shutterAuto) {
            // Reset manual AE lock to Auto so EV compensation takes effect smoothly
            _uiState.update {
                it.copy(
                    manualSettings = it.manualSettings.copy(isoAuto = true, shutterAuto = true)
                )
            }
            applyManualCamera2Options()
        }
        onEvIndexChanged(newIndex)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun applyManualCamera2Options() {
        val camera = boundCamera ?: return
        val state = _uiState.value
        val manual = state.manualSettings
        val caps = state.manualCapabilities
        val cam2Control = Camera2CameraControl.from(camera.cameraControl)

        if (state.mode != CameraMode.PRO) {
            cam2Control.clearCaptureRequestOptions()
            return
        }

        val builder = CaptureRequestOptions.Builder()
        val isManualExposure = !manual.isoAuto || !manual.shutterAuto

        if (isManualExposure && (caps.supportsManualIso || caps.supportsManualShutter)) {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_MODE,
                CameraMetadata.CONTROL_AE_MODE_OFF
            )
            if (caps.supportsManualIso) {
                builder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_SENSITIVITY,
                    manual.isoValue.coerceIn(caps.isoRange.lower, caps.isoRange.upper)
                )
            }
            if (caps.supportsManualShutter) {
                builder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_EXPOSURE_TIME,
                    manual.shutterSpeedNs.coerceIn(
                        caps.exposureTimeRangeNs.lower,
                        caps.exposureTimeRangeNs.upper
                    )
                )
            }
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_MODE,
                CameraMetadata.CONTROL_AE_MODE_ON
            )
        }

        if (!manual.focusAuto && caps.supportsManualFocus) {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CameraMetadata.CONTROL_AF_MODE_OFF
            )
            builder.setCaptureRequestOption(
                CaptureRequest.LENS_FOCUS_DISTANCE,
                manual.focusDistanceDiopters.coerceIn(0f, caps.minFocusDistanceDiopters)
            )
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            )
        }

        cam2Control.setCaptureRequestOptions(builder.build())
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun clearManualCamera2Options() {
        val camera = boundCamera ?: return
        Camera2CameraControl.from(camera.cameraControl).clearCaptureRequestOptions()
    }

    fun cycleFlashMode() {
        val state = _uiState.value
        val camera = boundCamera
        val hasFlash = camera?.cameraInfo?.hasFlashUnit() ?: state.hasFlashUnit

        if (camera != null && !hasFlash) {
            showStatus(getApplication<Application>().getString(R.string.flash_unavailable_msg))
            return
        }

        if (state.mode == CameraMode.VIDEO) {
            val nextTorch = !state.isTorchEnabled
            camera?.cameraControl?.enableTorch(nextTorch)
            _uiState.update { it.copy(isTorchEnabled = nextTorch) }
            showStatus(if (nextTorch) "Senter: On" else "Senter: Off")
        } else {
            setFlashMode(state.flashMode.next())
        }
    }

    fun setFlashMode(option: FlashModeOption) {
        val state = _uiState.value
        val camera = boundCamera
        val hasFlash = camera?.cameraInfo?.hasFlashUnit() ?: state.hasFlashUnit

        if (camera != null && !hasFlash && option != FlashModeOption.OFF) {
            showStatus(getApplication<Application>().getString(R.string.flash_unavailable_msg))
            return
        }

        boundImageCapture?.flashMode = if (hasFlash) {
            option.cameraXMode
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
        _uiState.update { it.copy(flashMode = option) }
        showStatus("Flash: ${option.label}")
    }

    fun cycleTimer() {
        val next = when (_uiState.value.timerOption) {
            TimerOption.OFF -> TimerOption.THREE_SEC
            TimerOption.THREE_SEC -> TimerOption.TEN_SEC
            TimerOption.TEN_SEC -> TimerOption.OFF
        }
        _uiState.update { it.copy(timerOption = next) }
    }

    fun cycleAspectRatio() {
        if (_uiState.value.isRecording) return
        val next = when (_uiState.value.aspectRatio) {
            AspectRatioOption.RATIO_4_3 -> AspectRatioOption.RATIO_16_9
            AspectRatioOption.RATIO_16_9 -> AspectRatioOption.RATIO_1_1
            AspectRatioOption.RATIO_1_1 -> AspectRatioOption.RATIO_4_3
        }
        _uiState.update { it.copy(aspectRatio = next) }
    }

    fun cycleGridMode() {
        val next = when (_uiState.value.gridMode) {
            GridModeOption.OFF -> GridModeOption.THIRDS
            GridModeOption.THIRDS -> GridModeOption.GOLDEN
            GridModeOption.GOLDEN -> GridModeOption.LEVEL
            GridModeOption.LEVEL -> GridModeOption.OFF
        }
        _uiState.update { it.copy(gridMode = next) }
    }

    fun toggleMic() {
        if (_uiState.value.isRecording) return
        _uiState.update { it.copy(isMicEnabled = !it.isMicEnabled) }
    }

    fun toggleEis() {
        val state = _uiState.value
        if (state.isRecording) return
        if (!state.activeLensSupportsEis) {
            showStatus(getApplication<Application>().getString(R.string.eis_unavailable_msg))
            return
        }
        val next = !state.isEisEnabled
        _uiState.update { it.copy(isEisEnabled = next) }
        showStatus(
            getApplication<Application>().getString(
                if (next) R.string.eis_on_msg else R.string.eis_off_msg
            )
        )
    }

    fun setShowLensInfoSheet(show: Boolean) {
        _uiState.update { it.copy(showLensInfoSheet = show) }
    }

    fun onTapToFocus(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        meteringPointFactory: MeteringPointFactory
    ) {
        val camera = boundCamera ?: return
        if (_uiState.value.mode == CameraMode.PRO && !_uiState.value.manualSettings.focusAuto) {
            // Restore AF when user explicitly taps the viewfinder to focus
            _uiState.update {
                it.copy(manualSettings = it.manualSettings.copy(focusAuto = true))
            }
            applyManualCamera2Options()
        }
        val point = meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()

        camera.cameraControl.startFocusAndMetering(action)
        _uiState.update {
            it.copy(
                focusPointNormalized = (x / width).coerceIn(0.08f, 0.92f) to
                    (y / height).coerceIn(0.08f, 0.92f),
                showEvSlider = it.evRange.first < it.evRange.last
            )
        }
        scheduleFocusHide()
    }

    fun onEvIndexChanged(newIndex: Int) {
        val camera = boundCamera ?: return
        val clamped = newIndex.coerceIn(_uiState.value.evRange.first, _uiState.value.evRange.last)
        camera.cameraControl.setExposureCompensationIndex(clamped)
        _uiState.update { it.copy(evIndex = clamped) }
        scheduleFocusHide()
    }

    private fun scheduleFocusHide() {
        focusHideJob?.cancel()
        focusHideJob = viewModelScope.launch {
            delay(3200)
            _uiState.update { it.copy(focusPointNormalized = null, showEvSlider = false) }
        }
    }

    fun takePhotoWithTimer(imageCapture: ImageCapture?) {
        if (imageCapture == null) return
        if (_uiState.value.countdownSecondsRemaining > 0) {
            timerJob?.cancel()
            _uiState.update { it.copy(countdownSecondsRemaining = 0) }
            return
        }
        val seconds = _uiState.value.timerOption.seconds
        if (seconds == 0) {
            executeTakePhoto(imageCapture)
        } else {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                for (rem in seconds downTo 1) {
                    _uiState.update { it.copy(countdownSecondsRemaining = rem) }
                    delay(1000)
                }
                _uiState.update { it.copy(countdownSecondsRemaining = 0) }
                executeTakePhoto(imageCapture)
            }
        }
    }

    private fun executeTakePhoto(imageCapture: ImageCapture) {
        val app = getApplication<Application>()
        val state = _uiState.value
        imageCapture.flashMode = if (state.hasFlashUnit) {
            state.flashMode.cameraXMode
        } else {
            ImageCapture.FLASH_MODE_OFF
        }

        _uiState.update { it.copy(shutterFlashPulse = true) }
        viewModelScope.launch {
            delay(130)
            _uiState.update { it.copy(shutterFlashPulse = false) }
        }

        val toneAtCapture = state.colorTone
        val hwToneAtCapture = state.activeLensSupportsHardwareTone

        val contentValues = MediaRepository.createPhotoContentValues()
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            app.contentResolver,
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(app),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val uri = outputFileResults.savedUri
                    if (uri != null) {
                        viewModelScope.launch {
                            ColorToneEngine.applySoftwareToneToSavedPhotoIfNeeded(
                                context = app,
                                uri = uri,
                                profile = toneAtCapture,
                                hardwareCurveApplied = hwToneAtCapture
                            )
                            _uiState.update { it.copy(latestThumbUri = uri) }
                            refreshGallery()
                        }
                    } else {
                        refreshGallery()
                    }
                    showStatus(app.getString(R.string.photo_saved_msg))
                }

                override fun onError(exception: ImageCaptureException) {
                    showStatus("${app.getString(R.string.capture_error_msg)}: ${exception.message ?: ""}")
                }
            }
        )
    }

    fun toggleVideoRecording(
        videoCapture: VideoCapture<Recorder>?,
        hasAudioPermission: Boolean
    ) {
        if (videoCapture == null) {
            showStatus(getApplication<Application>().getString(R.string.video_profile_unavailable_msg))
            return
        }
        val currentRec = activeRecording
        if (currentRec != null && _uiState.value.isRecording) {
            currentRec.stop()
            activeRecording = null
            return
        }

        val app = getApplication<Application>()
        val contentValues = MediaRepository.createVideoContentValues()
        val outputOptions = MediaStoreOutputOptions.Builder(
            app.contentResolver,
            android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        var pendingRecording = videoCapture.output.prepareRecording(app, outputOptions)
        if (hasAudioPermission && _uiState.value.isMicEnabled) {
            pendingRecording = pendingRecording.withAudioEnabled()
        }

        activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(app)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    _uiState.update { it.copy(isRecording = true, recordingDurationSec = 0L) }
                    recordingTimerJob?.cancel()
                    recordingTimerJob = viewModelScope.launch {
                        while (true) {
                            delay(1000)
                            _uiState.update {
                                it.copy(recordingDurationSec = it.recordingDurationSec + 1L)
                            }
                        }
                    }
                }

                is VideoRecordEvent.Finalize -> {
                    recordingTimerJob?.cancel()
                    activeRecording = null
                    _uiState.update { it.copy(isRecording = false, recordingDurationSec = 0L) }
                    if (!event.hasError()) {
                        val uri = event.outputResults.outputUri
                        if (uri != Uri.EMPTY) {
                            _uiState.update { it.copy(latestThumbUri = uri) }
                        }
                        refreshGallery()
                        showStatus(app.getString(R.string.video_saved_msg))
                    } else {
                        showStatus(app.getString(R.string.capture_error_msg))
                    }
                }
            }
        }
    }

    fun refreshGallery() {
        viewModelScope.launch {
            val items = MediaRepository.loadSifaMedia(getApplication())
            _uiState.update {
                it.copy(
                    mediaItems = items,
                    latestThumbUri = items.firstOrNull()?.uri ?: it.latestThumbUri
                )
            }
        }
    }

    fun deleteMediaItem(item: CapturedMediaItem) {
        viewModelScope.launch {
            val deleted = MediaRepository.deleteMedia(getApplication(), item.uri)
            if (deleted) {
                refreshGallery()
                showStatus("Media dihapus")
            } else {
                showStatus("Tidak dapat menghapus media")
            }
        }
    }

    fun showStatus(message: String) {
        statusClearJob?.cancel()
        _uiState.update { it.copy(statusMessage = message) }
        statusClearJob = viewModelScope.launch {
            delay(2600)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeRecording?.stop()
        zoomAnimationJob?.cancel()
        timerJob?.cancel()
        recordingTimerJob?.cancel()
    }
}
