package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraMetadata
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.camera.AspectRatioOption
import com.example.camera.CameraMode
import com.example.camera.ColorToneEngine
import com.example.camera.LensRoutingStrategy
import com.example.ui.CameraUiState
import com.example.ui.CameraViewModel
import com.example.ui.components.BottomShutterDeck
import com.example.ui.components.CompositionGridOverlay
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.FocusAndEvOverlay
import com.example.ui.components.LeicaRangefinderFrameOverlay
import com.example.ui.components.LensControlBar
import com.example.ui.components.LensInfoBottomSheet
import com.example.ui.components.LensMorphTransitionOverlay
import com.example.ui.components.ManualControlsPanel
import com.example.ui.components.PermissionScreen
import com.example.ui.components.ShutterPulseOverlay
import com.example.ui.components.StatusToastPill
import com.example.ui.components.TopControlBar
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBackground

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onNavigateToGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRequestedOnce = true
        hasCameraPermission = granted
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                hasAudioPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.refreshGallery()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        val activity = context as? android.app.Activity
        val permanentlyDenied = permissionRequestedOnce && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)

        PermissionScreen(
            shouldShowSettingsButton = permanentlyDenied,
            onRequestPermission = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onOpenSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            modifier = modifier
        )
        return
    }

    // CameraX Core Holders
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Apply RenderEffect fallback on PreviewView when device HAL does not support hardware TonemapCurve
    LaunchedEffect(uiState.colorTone, uiState.activeLensSupportsHardwareTone) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            previewView.setRenderEffect(
                if (uiState.activeLensSupportsHardwareTone) {
                    null
                } else {
                    ColorToneEngine.createPreviewRenderEffect(uiState.colorTone)
                }
            )
        }
    }

    DisposableEffect(previewView) {
        val streamObserver = Observer<PreviewView.StreamState> { streamState ->
            viewModel.onPreviewStreamStateChanged(streamState)
        }
        previewView.previewStreamState.observe(lifecycleOwner, streamObserver)
        onDispose {
            previewView.previewStreamState.removeObserver(streamObserver)
        }
    }

    LaunchedEffect(context) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                runCatching {
                    val provider = future.get()
                    viewModel.onCameraProviderReady(provider)
                    cameraProvider = provider
                }.onFailure {
                    viewModel.showStatus("Gagal memuat layanan kamera")
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    val activeSelector: CameraSelector = remember(
        uiState.lensConfig,
        uiState.isFrontCamera,
        uiState.isUltraWideActive
    ) {
        val config = uiState.lensConfig
        when {
            uiState.isFrontCamera -> config?.frontLens?.selector ?: CameraSelector.DEFAULT_FRONT_CAMERA
            config?.strategy == LensRoutingStrategy.DISCRETE_DUAL_SENSOR && uiState.isUltraWideActive ->
                config.ultraWideLens?.selector ?: CameraSelector.DEFAULT_BACK_CAMERA

            else -> config?.primaryLens?.selector ?: CameraSelector.DEFAULT_BACK_CAMERA
        }
    }

    val activeLensSpec = remember(
        uiState.lensConfig,
        uiState.isFrontCamera,
        uiState.isUltraWideActive
    ) {
        val config = uiState.lensConfig
        when {
            uiState.isFrontCamera -> config?.frontLens
            config?.strategy == LensRoutingStrategy.DISCRETE_DUAL_SENSOR && uiState.isUltraWideActive ->
                config.ultraWideLens

            else -> config?.primaryLens
        }
    }

    LaunchedEffect(
        cameraProvider,
        activeSelector,
        uiState.mode,
        uiState.aspectRatio,
        uiState.videoResolution,
        uiState.videoFps,
        uiState.colorTone,
        uiState.isEisEnabled
    ) {
        if (uiState.isRecording) return@LaunchedEffect
        val provider = cameraProvider ?: return@LaunchedEffect

        val targetAspect = when (uiState.aspectRatio) {
            AspectRatioOption.RATIO_16_9 -> AspectRatio.RATIO_16_9
            AspectRatioOption.RATIO_4_3, AspectRatioOption.RATIO_1_1 -> AspectRatio.RATIO_4_3
        }
        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(
                AspectRatioStrategy(targetAspect, AspectRatioStrategy.FALLBACK_RULE_AUTO)
            )
            .build()

        val supportsHwTone = activeLensSpec?.supportsHardwareToneCurve ?: false
        val maxCurvePoints = activeLensSpec?.maxToneCurvePoints ?: 0
        val useEis = uiState.isEisEnabled && (activeLensSpec?.supportsAnyEis == true)
        val cxPreviewEis = useEis && (activeLensSpec?.supportsCameraXPreviewEis == true)
        val cxVideoEis = useEis && (activeLensSpec?.supportsCameraXVideoEis == true)
        val halEisMode = if (useEis && activeLensSpec?.supportsHalVideoEis == true) {
            CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON
        } else {
            null
        }
        val targetFpsRange = if (uiState.mode == CameraMode.VIDEO) {
            ColorToneEngine.resolveBestFpsRange(
                supportedRanges = activeLensSpec?.supportedFpsRanges.orEmpty(),
                desiredFps = uiState.videoFps.targetFps
            )
        } else {
            null
        }

        val previewBuilder = Preview.Builder()
            .setResolutionSelector(resolutionSelector)
        if (cxPreviewEis) {
            previewBuilder.setPreviewStabilizationEnabled(true)
        }
        ColorToneEngine.applyCamera2Settings(
            builder = previewBuilder,
            toneProfile = uiState.colorTone,
            supportsHardwareToneCurve = supportsHwTone,
            maxToneCurvePoints = maxCurvePoints,
            targetFpsRange = targetFpsRange,
            videoStabilizationMode = if (cxPreviewEis) null else halEisMode
        )
        val preview = previewBuilder.build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }

        var currentImageCapture: ImageCapture? = null
        val bound = runCatching {
            provider.unbindAll()
            if (uiState.mode != CameraMode.VIDEO) {
                val imgCapBuilder = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(uiState.flashMode.cameraXMode)
                    .setResolutionSelector(resolutionSelector)
                ColorToneEngine.applyCamera2Settings(
                    builder = imgCapBuilder,
                    toneProfile = uiState.colorTone,
                    supportsHardwareToneCurve = supportsHwTone,
                    maxToneCurvePoints = maxCurvePoints,
                    targetFpsRange = null,
                    videoStabilizationMode = null
                )
                val imgCap = imgCapBuilder.build()
                currentImageCapture = imgCap
                imageCapture = imgCap
                videoCapture = null
                provider.bindToLifecycle(lifecycleOwner, activeSelector, preview, imgCap)
            } else if (activeLensSpec?.hasVideoEncoderProfiles == true) {
                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.from(
                            uiState.videoResolution.quality,
                            FallbackStrategy.lowerQualityOrHigherThan(uiState.videoResolution.quality)
                        )
                    )
                    .build()
                val vidCapBuilder = VideoCapture.Builder(recorder)
                if (targetFpsRange != null) {
                    vidCapBuilder.setTargetFrameRate(targetFpsRange)
                }
                if (cxVideoEis) {
                    vidCapBuilder.setVideoStabilizationEnabled(true)
                }
                ColorToneEngine.applyCamera2Settings(
                    builder = vidCapBuilder,
                    toneProfile = uiState.colorTone,
                    supportsHardwareToneCurve = supportsHwTone,
                    maxToneCurvePoints = maxCurvePoints,
                    targetFpsRange = targetFpsRange,
                    videoStabilizationMode = if (cxVideoEis) null else halEisMode
                )
                val vidCap = vidCapBuilder.build()
                videoCapture = vidCap
                imageCapture = null
                provider.bindToLifecycle(lifecycleOwner, activeSelector, preview, vidCap)
            } else {
                videoCapture = null
                imageCapture = null
                provider.bindToLifecycle(lifecycleOwner, activeSelector, preview)
            }
        }.getOrElse {
            // Safe fallback if a specific quality/FPS combination is rejected by vendor HAL
            runCatching {
                provider.unbindAll()
                val fallbackSelector = if (uiState.isFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                val fallbackPreview = Preview.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }
                if (uiState.mode != CameraMode.VIDEO) {
                    val imgCap = ImageCapture.Builder()
                        .setFlashMode(uiState.flashMode.cameraXMode)
                        .setResolutionSelector(resolutionSelector)
                        .build()
                    currentImageCapture = imgCap
                    imageCapture = imgCap
                    videoCapture = null
                    provider.bindToLifecycle(lifecycleOwner, fallbackSelector, fallbackPreview, imgCap)
                } else if (activeLensSpec?.hasVideoEncoderProfiles == true &&
                    (uiState.videoResolution != com.example.camera.VideoResolutionOption.FHD_1080P ||
                        targetFpsRange != null || useEis)
                ) {
                    runCatching {
                        val recorder = Recorder.Builder()
                            .setQualitySelector(
                                QualitySelector.from(
                                    com.example.camera.VideoResolutionOption.FHD_1080P.quality,
                                    FallbackStrategy.lowerQualityOrHigherThan(
                                        com.example.camera.VideoResolutionOption.FHD_1080P.quality
                                    )
                                )
                            )
                            .build()
                        val vidCap = VideoCapture.withOutput(recorder)
                        videoCapture = vidCap
                        imageCapture = null
                        provider.bindToLifecycle(lifecycleOwner, fallbackSelector, fallbackPreview, vidCap)
                    }.getOrElse {
                        provider.unbindAll()
                        videoCapture = null
                        imageCapture = null
                        provider.bindToLifecycle(lifecycleOwner, fallbackSelector, fallbackPreview)
                    }
                } else {
                    videoCapture = null
                    imageCapture = null
                    provider.bindToLifecycle(lifecycleOwner, fallbackSelector, fallbackPreview)
                }
            }.getOrNull()
        }

        if (bound != null) {
            viewModel.onCameraBound(bound, currentImageCapture)
        }
    }

    val animatedAspect by animateFloatAsState(
        targetValue = if (uiState.mode == CameraMode.VIDEO) {
            9f / 16f
        } else {
            uiState.aspectRatio.ratioFloat
        },
        animationSpec = tween(260),
        label = "viewfinder_aspect"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        val isWideLandscape = maxWidth > maxHeight && maxWidth >= 600.dp

        if (isWideLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    ViewfinderFrame(
                        previewView = previewView,
                        aspectRatio = 1f / animatedAspect,
                        uiState = uiState,
                        onTapFocus = { x, y, w, h ->
                            viewModel.onTapToFocus(x, y, w, h, previewView.meteringPointFactory)
                        },
                        onPinchZoom = { scale ->
                            viewModel.onPinchZoom(scale, previewView)
                        },
                        onEvChanged = viewModel::onEvIndexChanged,
                        modifier = Modifier.fillMaxHeight()
                    )

                    TopControlBar(
                        mode = uiState.mode,
                        flashMode = uiState.flashMode,
                        hasFlashUnit = uiState.hasFlashUnit,
                        isTorchEnabled = uiState.isTorchEnabled,
                        timerOption = uiState.timerOption,
                        aspectRatio = uiState.aspectRatio,
                        gridMode = uiState.gridMode,
                        colorTone = uiState.colorTone,
                        isMicEnabled = uiState.isMicEnabled,
                        isEisEnabled = uiState.isEisEnabled,
                        activeLensSupportsEis = uiState.activeLensSupportsEis,
                        isRecording = uiState.isRecording,
                        recordingDurationSec = uiState.recordingDurationSec,
                        onCycleFlash = viewModel::cycleFlashMode,
                        onCycleTimer = viewModel::cycleTimer,
                        onCycleAspectRatio = viewModel::cycleAspectRatio,
                        onCycleGrid = viewModel::cycleGridMode,
                        onCycleColorTone = viewModel::cycleColorTone,
                        onToggleMic = viewModel::toggleMic,
                        onToggleEis = viewModel::toggleEis,
                        onOpenLensInfo = { viewModel.setShowLensInfoSheet(true) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(12.dp)
                    )

                    LensControlBar(
                        mode = uiState.mode,
                        activeVideoPreset = uiState.activeVideoPreset,
                        isFrontCamera = uiState.isFrontCamera,
                        isUltraWideActive = uiState.isUltraWideActive,
                        currentDisplayZoom = uiState.currentDisplayZoom,
                        lensConfig = uiState.lensConfig,
                        isDialExpanded = uiState.isZoomDialExpanded,
                        isRecording = uiState.isRecording,
                        onSelectPreset = { preset ->
                            viewModel.selectLensPreset(preset, previewView)
                        },
                        onSelectVideoPreset = { vp ->
                            viewModel.selectVideoPreset(vp, previewView)
                        },
                        onZoomSliderChange = { z ->
                            viewModel.onZoomSliderChanged(z, previewView)
                        },
                        onToggleDial = viewModel::toggleZoomDial,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    )

                    StatusToastPill(
                        message = uiState.statusMessage,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 100.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(if (uiState.mode == CameraMode.PRO) 264.dp else 220.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedVisibility(
                        visible = uiState.mode == CameraMode.PRO,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        ManualControlsPanel(
                            settings = uiState.manualSettings,
                            capabilities = uiState.manualCapabilities,
                            evIndex = uiState.evIndex,
                            evRange = uiState.evRange,
                            evStep = uiState.evStep,
                            onSelectTab = viewModel::selectManualTab,
                            onSetIsoAuto = viewModel::setManualIsoAuto,
                            onSetIsoValue = viewModel::setManualIsoValue,
                            onSetShutterAuto = viewModel::setManualShutterAuto,
                            onSetShutterValue = viewModel::setManualShutterValue,
                            onSetFocusAuto = viewModel::setManualFocusAuto,
                            onSetFocusDistance = viewModel::setManualFocusDistance,
                            onSetEvIndex = viewModel::setManualEvIndex
                        )
                    }

                    BottomShutterDeck(
                        mode = uiState.mode,
                        isRecording = uiState.isRecording,
                        isFrontCamera = uiState.isFrontCamera,
                        latestThumbUri = uiState.latestThumbUri,
                        onSelectMode = { mode ->
                            if (mode == CameraMode.VIDEO && !hasAudioPermission) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                            viewModel.setMode(mode)
                        },
                        onShutterClick = {
                            if (uiState.mode != CameraMode.VIDEO) {
                                viewModel.takePhotoWithTimer(imageCapture)
                            } else {
                                viewModel.toggleVideoRecording(videoCapture, hasAudioPermission)
                            }
                        },
                        onFlipCamera = { viewModel.toggleFrontBackCamera(previewView) },
                        onOpenGallery = onNavigateToGallery
                    )
                }
            }
        } else {
            // Portrait Handheld Leica Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TopControlBar(
                    mode = uiState.mode,
                    flashMode = uiState.flashMode,
                    hasFlashUnit = uiState.hasFlashUnit,
                    isTorchEnabled = uiState.isTorchEnabled,
                    timerOption = uiState.timerOption,
                    aspectRatio = uiState.aspectRatio,
                    gridMode = uiState.gridMode,
                    colorTone = uiState.colorTone,
                    isMicEnabled = uiState.isMicEnabled,
                    isEisEnabled = uiState.isEisEnabled,
                    activeLensSupportsEis = uiState.activeLensSupportsEis,
                    isRecording = uiState.isRecording,
                    recordingDurationSec = uiState.recordingDurationSec,
                    onCycleFlash = viewModel::cycleFlashMode,
                    onCycleTimer = viewModel::cycleTimer,
                    onCycleAspectRatio = viewModel::cycleAspectRatio,
                    onCycleGrid = viewModel::cycleGridMode,
                    onCycleColorTone = viewModel::cycleColorTone,
                    onToggleMic = viewModel::toggleMic,
                    onToggleEis = viewModel::toggleEis,
                    onOpenLensInfo = { viewModel.setShowLensInfoSheet(true) }
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    ViewfinderFrame(
                        previewView = previewView,
                        aspectRatio = animatedAspect,
                        uiState = uiState,
                        onTapFocus = { x, y, w, h ->
                            viewModel.onTapToFocus(x, y, w, h, previewView.meteringPointFactory)
                        },
                        onPinchZoom = { scale ->
                            viewModel.onPinchZoom(scale, previewView)
                        },
                        onEvChanged = viewModel::onEvIndexChanged,
                        modifier = Modifier.fillMaxWidth()
                    )

                    StatusToastPill(
                        message = uiState.statusMessage,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 46.dp)
                    )

                    LensControlBar(
                        mode = uiState.mode,
                        activeVideoPreset = uiState.activeVideoPreset,
                        isFrontCamera = uiState.isFrontCamera,
                        isUltraWideActive = uiState.isUltraWideActive,
                        currentDisplayZoom = uiState.currentDisplayZoom,
                        lensConfig = uiState.lensConfig,
                        isDialExpanded = uiState.isZoomDialExpanded,
                        isRecording = uiState.isRecording,
                        onSelectPreset = { preset ->
                            viewModel.selectLensPreset(preset, previewView)
                        },
                        onSelectVideoPreset = { vp ->
                            viewModel.selectVideoPreset(vp, previewView)
                        },
                        onZoomSliderChange = { z ->
                            viewModel.onZoomSliderChanged(z, previewView)
                        },
                        onToggleDial = viewModel::toggleZoomDial,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedVisibility(
                    visible = uiState.mode == CameraMode.PRO,
                    enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                    exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
                ) {
                    ManualControlsPanel(
                        settings = uiState.manualSettings,
                        capabilities = uiState.manualCapabilities,
                        evIndex = uiState.evIndex,
                        evRange = uiState.evRange,
                        evStep = uiState.evStep,
                        onSelectTab = viewModel::selectManualTab,
                        onSetIsoAuto = viewModel::setManualIsoAuto,
                        onSetIsoValue = viewModel::setManualIsoValue,
                        onSetShutterAuto = viewModel::setManualShutterAuto,
                        onSetShutterValue = viewModel::setManualShutterValue,
                        onSetFocusAuto = viewModel::setManualFocusAuto,
                        onSetFocusDistance = viewModel::setManualFocusDistance,
                        onSetEvIndex = viewModel::setManualEvIndex,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                BottomShutterDeck(
                    mode = uiState.mode,
                    isRecording = uiState.isRecording,
                    isFrontCamera = uiState.isFrontCamera,
                    latestThumbUri = uiState.latestThumbUri,
                    onSelectMode = { mode ->
                        if (mode == CameraMode.VIDEO && !hasAudioPermission) {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        viewModel.setMode(mode)
                    },
                    onShutterClick = {
                        if (uiState.mode != CameraMode.VIDEO) {
                            viewModel.takePhotoWithTimer(imageCapture)
                        } else {
                            viewModel.toggleVideoRecording(videoCapture, hasAudioPermission)
                        }
                    },
                    onFlipCamera = { viewModel.toggleFrontBackCamera(previewView) },
                    onOpenGallery = onNavigateToGallery
                )
            }
        }
    }

    if (uiState.showLensInfoSheet) {
        LensInfoBottomSheet(
            lensConfig = uiState.lensConfig,
            onDismiss = { viewModel.setShowLensInfoSheet(false) }
        )
    }
}

@Composable
private fun ViewfinderFrame(
    previewView: PreviewView,
    aspectRatio: Float,
    uiState: CameraUiState,
    onTapFocus: (Float, Float, Float, Float) -> Unit,
    onPinchZoom: (Float) -> Unit,
    onEvChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(aspectRatio, matchHeightConstraintsFirst = false)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black)
            .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onTapFocus(
                        offset.x,
                        offset.y,
                        size.width.toFloat().coerceAtLeast(1f),
                        size.height.toFloat().coerceAtLeast(1f)
                    )
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (kotlin.math.abs(zoom - 1f) > 0.005f) {
                        onPinchZoom(zoom)
                    }
                }
            }
            .testTag("camera_viewfinder")
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        LensMorphTransitionOverlay(morphState = uiState.morphOverlay)

        LeicaRangefinderFrameOverlay(
            isUltraWide = uiState.isUltraWideActive,
            isFrontCamera = uiState.isFrontCamera,
            mode = uiState.mode,
            videoResolution = uiState.videoResolution,
            videoFps = uiState.videoFps,
            colorTone = uiState.colorTone,
            manualSettings = uiState.manualSettings,
            isEisActive = uiState.isEisEnabled && uiState.activeLensSupportsEis
        )

        CompositionGridOverlay(
            gridMode = uiState.gridMode,
            rollDegrees = uiState.rollDegrees
        )

        FocusAndEvOverlay(
            focusNormalized = uiState.focusPointNormalized,
            showEvSlider = uiState.showEvSlider,
            evIndex = uiState.evIndex,
            evRange = uiState.evRange,
            evStep = uiState.evStep,
            onEvChanged = onEvChanged
        )

        ShutterPulseOverlay(visible = uiState.shutterFlashPulse)

        CountdownOverlay(secondsRemaining = uiState.countdownSecondsRemaining)
    }
}
