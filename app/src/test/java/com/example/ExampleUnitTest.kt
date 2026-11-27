package com.example

import androidx.camera.core.ImageCapture
import com.example.camera.AspectRatioOption
import com.example.camera.CameraMode
import com.example.camera.ColorToneProfile
import com.example.camera.FlashModeOption
import com.example.camera.LensPreset
import com.example.camera.ManualExposureStops
import com.example.camera.ManualParameterTab
import com.example.camera.VideoFpsOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun lensPresets_matchExpectedFocalEquivalents() {
        assertEquals(0.6f, LensPreset.ULTRA_WIDE_0_6.displayZoom, 0.001f)
        assertEquals(16, LensPreset.ULTRA_WIDE_0_6.equivMm)
        assertEquals(1.0f, LensPreset.NORMAL_1_0.displayZoom, 0.001f)
        assertEquals(26, LensPreset.NORMAL_1_0.equivMm)
        assertEquals(2.0f, LensPreset.ZOOM_2_0.displayZoom, 0.001f)
        assertEquals(52, LensPreset.ZOOM_2_0.equivMm)
    }

    @Test
    fun aspectRatioOptions_haveValidRatios() {
        assertEquals(0.75f, AspectRatioOption.RATIO_4_3.ratioFloat, 0.001f)
        assertEquals(9f / 16f, AspectRatioOption.RATIO_16_9.ratioFloat, 0.001f)
        assertEquals(1.0f, AspectRatioOption.RATIO_1_1.ratioFloat, 0.001f)
    }

    @Test
    fun flashModeOptions_cycleAndMapToCameraX() {
        assertEquals(ImageCapture.FLASH_MODE_AUTO, FlashModeOption.AUTO.cameraXMode)
        assertEquals(ImageCapture.FLASH_MODE_ON, FlashModeOption.ON.cameraXMode)
        assertEquals(ImageCapture.FLASH_MODE_OFF, FlashModeOption.OFF.cameraXMode)

        assertEquals(FlashModeOption.ON, FlashModeOption.AUTO.next())
        assertEquals(FlashModeOption.OFF, FlashModeOption.ON.next())
        assertEquals(FlashModeOption.AUTO, FlashModeOption.OFF.next())
    }

    @Test
    fun videoFpsOptions_haveExpectedTargets() {
        assertEquals(30, VideoFpsOption.FPS_30.targetFps)
        assertEquals(60, VideoFpsOption.FPS_60.targetFps)
        assertEquals("60fps", VideoFpsOption.FPS_60.label)
    }

    @Test
    fun colorToneProfiles_cycleCorrectly() {
        assertEquals(ColorToneProfile.IPHONE_WARM, ColorToneProfile.IPHONE_NATURAL.next())
        assertEquals(ColorToneProfile.STANDARD, ColorToneProfile.IPHONE_WARM.next())
        assertEquals(ColorToneProfile.IPHONE_NATURAL, ColorToneProfile.STANDARD.next())
    }

    @Test
    fun manualExposureStops_formatShutterAndFocusCorrectly() {
        assertEquals("1/1000", ManualExposureStops.formatShutterSpeed(1_000_000L))
        assertEquals("1/60", ManualExposureStops.formatShutterSpeed(16_666_667L))
        assertEquals("1/2", ManualExposureStops.formatShutterSpeed(500_000_000L))
        assertEquals("1\"", ManualExposureStops.formatShutterSpeed(1_000_000_000L))
        assertEquals("4\"", ManualExposureStops.formatShutterSpeed(4_000_000_000L))

        assertEquals("∞", ManualExposureStops.formatFocusDistance(0.02f, 10f))
        assertEquals("MACRO", ManualExposureStops.formatFocusDistance(9.8f, 10f))
        assertEquals("0.50m", ManualExposureStops.formatFocusDistance(2.0f, 10f))

        assertEquals(4, ManualParameterTab.entries.size)
        assertTrue(CameraMode.entries.contains(CameraMode.PRO))
    }
}
