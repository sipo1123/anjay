package com.example.camera

import android.util.Range
import java.util.Locale
import kotlin.math.roundToInt

enum class ManualParameterTab(val shortLabel: String, val fullLabel: String) {
    ISO("ISO", "Sensitivitas ISO"),
    SHUTTER("S", "Shutter Speed"),
    FOCUS("MF", "Fokus Manual"),
    EXPOSURE("EV", "Kompensasi Eksposur")
}

data class ManualHardwareCapabilities(
    val isoRange: Range<Int> = Range(100, 3200),
    val supportsManualIso: Boolean = false,
    val exposureTimeRangeNs: Range<Long> = Range(1_000_000L, 1_000_000_000L),
    val supportsManualShutter: Boolean = false,
    val minFocusDistanceDiopters: Float = 0f,
    val supportsManualFocus: Boolean = false
)

data class ManualControlSettings(
    val selectedTab: ManualParameterTab = ManualParameterTab.ISO,
    val isDialOpen: Boolean = true,
    val isoAuto: Boolean = true,
    val isoValue: Int = 200,
    val shutterAuto: Boolean = true,
    val shutterSpeedNs: Long = 8_000_000L, // ~1/125s
    val focusAuto: Boolean = true,
    val focusDistanceDiopters: Float = 0f // 0f = Infinity
)

object ManualExposureStops {
    val standardIsoSteps = listOf(50, 100, 160, 200, 320, 400, 640, 800, 1250, 1600, 3200, 6400, 12800)

    // Shutter speeds in nanoseconds (from 1/4000s up to 4s)
    val standardShutterStopsNs = listOf(
        250_000L,        // 1/4000
        500_000L,        // 1/2000
        1_000_000L,      // 1/1000
        2_000_000L,      // 1/500
        4_000_000L,      // 1/250
        8_000_000L,      // 1/125
        16_666_667L,     // 1/60
        33_333_333L,     // 1/30
        66_666_667L,     // 1/15
        125_000_000L,    // 1/8
        250_000_000L,    // 1/4
        500_000_000L,    // 1/2
        1_000_000_000L,  // 1"
        2_000_000_000L,  // 2"
        4_000_000_000L   // 4"
    )

    fun availableIsoSteps(range: Range<Int>): List<Int> {
        val filtered = standardIsoSteps.filter { it in range.lower..range.upper }
        return if (filtered.isNotEmpty()) filtered else listOf(range.lower, range.upper).distinct()
    }

    fun availableShutterStops(rangeNs: Range<Long>): List<Long> {
        val filtered = standardShutterStopsNs.filter { it in rangeNs.lower..rangeNs.upper }
        return if (filtered.isNotEmpty()) filtered else listOf(8_000_000L.coerceIn(rangeNs.lower, rangeNs.upper))
    }

    fun formatShutterSpeed(ns: Long): String {
        if (ns >= 1_000_000_000L) {
            val sec = ns / 1_000_000_000f
            return if (sec >= 1f && sec % 1f < 0.05f) {
                "${sec.roundToInt()}\""
            } else {
                String.format(Locale.US, "%.1f\"", sec)
            }
        }
        val denom = (1_000_000_000.0 / ns.coerceAtLeast(1L)).roundToInt().coerceAtLeast(1)
        return "1/$denom"
    }

    fun formatFocusDistance(diopters: Float, maxDiopters: Float): String {
        if (diopters <= 0.08f) return "∞"
        val meters = 1f / diopters
        return when {
            meters >= 1.5f -> String.format(Locale.US, "%.1fm", meters)
            diopters >= maxDiopters * 0.88f -> "MACRO"
            else -> String.format(Locale.US, "%.2fm", meters)
        }
    }
}
