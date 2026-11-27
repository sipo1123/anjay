package com.example.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.TonemapCurve
import android.net.Uri
import android.os.Build
import android.util.Range
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.ExtendableBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.pow

object ColorToneEngine {

    /**
     * Builds an Apple/iPhone Photographic Style tone curve:
     * - Gently lifted blacks (0.018) so shadows stay clean rather than crushed
     * - Natural midtone micro-contrast
     * - Smooth highlight roll-off (protects skin & sky highlights)
     * - Subtle warm skin-tone midtone balance (+R, neutral G, -B)
     */
    fun buildTonemapCurve(profile: ColorToneProfile, maxPoints: Int): TonemapCurve? {
        if (profile == ColorToneProfile.STANDARD || maxPoints < 4) return null
        val pointCount = min(maxPoints, 16).coerceAtLeast(4)

        val redCurve = FloatArray(pointCount * 2)
        val greenCurve = FloatArray(pointCount * 2)
        val blueCurve = FloatArray(pointCount * 2)

        val warmthR = if (profile == ColorToneProfile.IPHONE_WARM) 0.032f else 0.018f
        val warmthG = if (profile == ColorToneProfile.IPHONE_WARM) 0.010f else 0.005f
        val warmthB = if (profile == ColorToneProfile.IPHONE_WARM) -0.028f else -0.014f

        for (i in 0 until pointCount) {
            val x = i.toFloat() / (pointCount - 1)
            // Filmic S-curve with lifted blacks and rolled-off highlights
            val shadowLift = 0.016f * (1f - x).pow(2.4f)
            val sCurve = if (x < 0.5f) {
                0.5f * (2f * x).pow(1.08f)
            } else {
                1f - 0.5f * (2f * (1f - x)).pow(1.14f)
            }
            val base = (sCurve + shadowLift).coerceIn(0f, 1f)
            // Midtone weighting bell curve peaks at x=0.5 so blacks (0) and whites (1) stay anchored
            val midWeight = 4f * x * (1f - x)

            val r = (base + warmthR * midWeight).coerceIn(0f, 1f)
            val g = (base + warmthG * midWeight).coerceIn(0f, 1f)
            val b = (base + warmthB * midWeight).coerceIn(0f, 1f)

            redCurve[i * 2] = x
            redCurve[i * 2 + 1] = r
            greenCurve[i * 2] = x
            greenCurve[i * 2 + 1] = g
            blueCurve[i * 2] = x
            blueCurve[i * 2 + 1] = b
        }

        return TonemapCurve(redCurve, greenCurve, blueCurve)
    }

    /**
     * ColorMatrix approximation for live PreviewView RenderEffect and software JPEG fallback
     * when hardware TONEMAP_MODE_CONTRAST_CURVE is unavailable.
     */
    fun createColorMatrix(profile: ColorToneProfile): ColorMatrix {
        if (profile == ColorToneProfile.STANDARD) return ColorMatrix()

        val contrast = if (profile == ColorToneProfile.IPHONE_WARM) 1.07f else 1.05f
        val brightness = 3f
        val saturation = if (profile == ColorToneProfile.IPHONE_WARM) 1.12f else 1.07f

        val rGain = if (profile == ColorToneProfile.IPHONE_WARM) 1.045f else 1.022f
        val gGain = if (profile == ColorToneProfile.IPHONE_WARM) 1.012f else 1.006f
        val bGain = if (profile == ColorToneProfile.IPHONE_WARM) 0.945f else 0.974f

        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }

        val t = (1f - contrast) * 128f + brightness
        val toneMatrix = ColorMatrix(
            floatArrayOf(
                contrast * rGain, 0f, 0f, 0f, t,
                0f, contrast * gGain, 0f, 0f, t,
                0f, 0f, contrast * bGain, 0f, t - 1.5f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        toneMatrix.preConcat(satMatrix)
        return toneMatrix
    }

    fun createPreviewRenderEffect(profile: ColorToneProfile): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || profile == ColorToneProfile.STANDARD) {
            return null
        }
        val filter = ColorMatrixColorFilter(createColorMatrix(profile))
        return RenderEffect.createColorFilterEffect(filter)
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun <T> applyCamera2Settings(
        builder: ExtendableBuilder<T>,
        toneProfile: ColorToneProfile,
        supportsHardwareToneCurve: Boolean,
        maxToneCurvePoints: Int,
        targetFpsRange: Range<Int>?,
        videoStabilizationMode: Int? = null
    ) {
        val extender = Camera2Interop.Extender(builder)

        if (targetFpsRange != null) {
            extender.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                targetFpsRange
            )
        }

        if (videoStabilizationMode != null) {
            extender.setCaptureRequestOption(
                CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
                videoStabilizationMode
            )
        }

        if (toneProfile != ColorToneProfile.STANDARD) {
            // Avoid harsh Android digital oversharpening halos for a natural iPhone optical texture
            extender.setCaptureRequestOption(
                CaptureRequest.EDGE_MODE,
                CameraMetadata.EDGE_MODE_FAST
            )
            extender.setCaptureRequestOption(
                CaptureRequest.NOISE_REDUCTION_MODE,
                CameraMetadata.NOISE_REDUCTION_MODE_FAST
            )

            if (supportsHardwareToneCurve) {
                buildTonemapCurve(toneProfile, maxToneCurvePoints)?.let { curve ->
                    extender.setCaptureRequestOption(
                        CaptureRequest.TONEMAP_MODE,
                        CameraMetadata.TONEMAP_MODE_CONTRAST_CURVE
                    )
                    extender.setCaptureRequestOption(
                        CaptureRequest.TONEMAP_CURVE,
                        curve
                    )
                }
            }
        }
    }

    fun resolveBestFpsRange(
        supportedRanges: List<Range<Int>>,
        desiredFps: Int
    ): Range<Int> {
        if (supportedRanges.isEmpty()) {
            return Range(desiredFps, desiredFps)
        }
        // Prefer exact fixed range [60, 60] first, then [30, 60], then closest upper >= desiredFps
        return supportedRanges.firstOrNull { it.lower == desiredFps && it.upper == desiredFps }
            ?: supportedRanges.filter { it.upper >= desiredFps }.maxByOrNull { it.lower }
            ?: supportedRanges.firstOrNull { it.lower == 30 && it.upper == 30 }
            ?: supportedRanges.maxByOrNull { it.upper }
            ?: Range(30, 30)
    }

    suspend fun applySoftwareToneToSavedPhotoIfNeeded(
        context: Context,
        uri: Uri,
        profile: ColorToneProfile,
        hardwareCurveApplied: Boolean
    ) = withContext(Dispatchers.IO) {
        if (hardwareCurveApplied || profile == ColorToneProfile.STANDARD) return@withContext
        runCatching {
            val resolver = context.contentResolver
            val originalBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext

            val mutableBitmap = Bitmap.createBitmap(
                originalBitmap.width,
                originalBitmap.height,
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(mutableBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(createColorMatrix(profile))
            }
            canvas.drawBitmap(originalBitmap, 0f, 0f, paint)
            originalBitmap.recycle()

            resolver.openOutputStream(uri, "w")?.use { out ->
                mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            mutableBitmap.recycle()
        }
    }
}
