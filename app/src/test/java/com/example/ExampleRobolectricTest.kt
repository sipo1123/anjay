package com.example

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.camera.AspectRatioOption
import com.example.camera.CameraMode
import com.example.camera.FlashModeOption
import com.example.camera.GridModeOption
import com.example.camera.TimerOption
import com.example.ui.CameraViewModel
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Sifa Kamera", appName)
    }

    @Test
    fun `camera viewmodel cycles optical controls cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = CameraViewModel(app)

        assertEquals(CameraMode.PHOTO, vm.uiState.value.mode)
        vm.setMode(CameraMode.VIDEO)
        assertEquals(CameraMode.VIDEO, vm.uiState.value.mode)
        vm.setMode(CameraMode.PHOTO)

        assertEquals(FlashModeOption.AUTO, vm.uiState.value.flashMode)
        vm.cycleFlashMode()
        assertEquals(FlashModeOption.ON, vm.uiState.value.flashMode)
        vm.cycleFlashMode()
        assertEquals(FlashModeOption.OFF, vm.uiState.value.flashMode)

        assertEquals(TimerOption.OFF, vm.uiState.value.timerOption)
        vm.cycleTimer()
        assertEquals(TimerOption.THREE_SEC, vm.uiState.value.timerOption)
        vm.cycleTimer()
        assertEquals(TimerOption.TEN_SEC, vm.uiState.value.timerOption)

        assertEquals(AspectRatioOption.RATIO_4_3, vm.uiState.value.aspectRatio)
        vm.cycleAspectRatio()
        assertEquals(AspectRatioOption.RATIO_16_9, vm.uiState.value.aspectRatio)

        assertEquals(GridModeOption.THIRDS, vm.uiState.value.gridMode)
        vm.cycleGridMode()
        assertEquals(GridModeOption.GOLDEN, vm.uiState.value.gridMode)
    }
}
